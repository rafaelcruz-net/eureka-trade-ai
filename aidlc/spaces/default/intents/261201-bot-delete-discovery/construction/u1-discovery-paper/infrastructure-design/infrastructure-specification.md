# Especificação de infraestrutura — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

A U1 não cria nem muda recurso da AWS [Q1]. Tudo roda nos processos e no banco que já existem. A fatia do esqueleto é provada só no ambiente local (Docker Compose, `bash scripts/verify.sh`), como manda a `team.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Compute | API e worker na tarefa ECS Fargate `api_worker` (1 vCPU, 3 GB, dois contêineres de 1 GB), sem mudança. Os jobs novos do worker entram no agendador atual: `MarketTokenResolvedRefresher` a cada 60 s com varredura a cada 15 min, `DiscoveryStarvationJob` a cada 5 min e `cycleSelectionPurge` diário. | O trabalho novo é pequeno: até 20 lotes de 500 tokens a cada 15 min, uma consulta de até 11 linhas por ciclo e uma contagem a cada 5 min. Uma tarefa separada custaria mais sem ganho no beta [Q1]. |
| Rede | Sem mudança: mesmos hosts públicos, balanceador e sub-redes privadas. As rotas novas entram no mesmo prefixo `/api/v1/`. | Nenhum tráfego novo de saída, porque a descoberta usa só o banco. |
| Armazenamento | Banco `app` (RDS PostgreSQL 17, `db.t4g.micro`, 20 GB `gp3`), sem aumento [Q2]. Tabelas novas: `default_filter_version`, `bot_creation_fact`, `cycle_selection_record`, `market_token_resolved` e `market_resolved_refresh_state`. Colunas novas: `bot.active_since` e `market_observation.recorded_at`. | Teto do beta com o ciclo a cada 5 min: 20 pessoas × 10 bots × 288 ciclos por dia × 30 dias ≈ 1,73 milhão de registros de ciclo, menos de 3 GB com os índices; `market_token_resolved` com 10.000 tokens fica abaixo de 10 MB. O Build and Test mede o tamanho real de 100.000 registros. |
| Ambientes | Local (Docker Compose, validador Solana local e KMS simulado) para a fatia e os testes; CI; mainnet só pelo `deploy.yml`, quando o responsável decidir. Não existe devnet. | `team.md`, Deployment e Walking Skeleton. |
| IaC | Terraform em `infra/terraform/` sem mudança na U1. A lista de permissão das métricas, os alarmes, o painel e o alarme de disco entram no Observability Setup deste intent, antes de qualquer implantação na mainnet. | A U1 não precisa de recurso novo; a fatia é provada só no ambiente local. |
| Custo | Sem custo incremental de computação nem de disco. No CloudWatch, as métricas `discovery_*` declaradas no Observability Setup somam cerca de 15 séries (por modo e por motivo) e 5 alarmes. A estimativa em dólares fica para aquele estágio, dentro do orçamento de US$ 400 por mês. | A tarefa e o banco não mudam. |
| Dimensionamento | Sem mudança no pool de conexões do worker. Cada ciclo usa no máximo uma conexão de cada vez: a leitura prévia devolve a dela antes de a transação do ciclo pedir outra. | O `u5` (NFR4.1) e o cenário `real` (NFR4.13) confirmam a folga antes da implantação. |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| RDS `app` | database | PostgreSQL 17, 20 GB `gp3`, PITR de 7 dias, sem mudança | Migrações da U1 só acrescentam (NFR10.1): tabelas novas já com índices e colunas com valor padrão; nenhum `CREATE INDEX` em tabela grande existente. |
| ECS `api_worker` | compute | sem mudança | Os jobs novos usam o mesmo lock de agendamento, uma execução por vez. |
| CloudWatch Agent | metrics | leitura a cada 120 s | O agente só publica as métricas da lista de permissão `app_metric_declarations` (`infra/terraform/modules/observability/app-metrics.tf`). Para as métricas `discovery_*` chegarem ao CloudWatch, a lista precisa ganhar os nomes e as dimensões novas, o que gera uma revisão nova da tarefa `api_worker`. Essa mudança de Terraform, os alarmes, o bloco do painel e o alarme `RdsFreeStorageLow` são feitos no Observability Setup deste intent, não na U1. Ordem: o Terraform entra no mesmo SHA implantado, e o fundador roda o `apply` antes ou junto da implantação. Enquanto isso não acontece, as métricas existem só no endpoint do worker (ambiente local e CI). |
| Balanceador | load-balancer | sem mudança | O limite de 16 KB do corpo fica na aplicação (`SelectionBodyLimitFilter`), não no balanceador. |

Não há infraestrutura compartilhada nova entre Units: as Units U2 a U5 usam os mesmos processos e o mesmo banco.

## Rollback [Q4]

- **Volta da imagem:** só as imagens da API e do worker voltam; nenhuma migração é revertida (`team.md`, Deployment).
- **Esquema:** a versão anterior roda com o esquema novo. Ela ignora as tabelas e colunas novas e lê a seleção como árvore JSON (`BotJson.selection`), então o campo `kind` é ignorado.
- **Bot em descoberta:** na versão anterior, ele tem seleção vazia, e o `TokenSelectionResolver` não compra nada com seleção vazia. É falha segura.
- **Seleção gravada pela versão anterior:** se a versão anterior gravar a seleção durante a troca rolling, o `kind` some. Ao ler, a versão nova o deriva pela BR4.4: com mints vira `TOKENS`, só com regras vira `CUSTOM_RULES` e vazia vira `DISCOVERY`.
- **Ensaio:** o rollback é ensaiado pelo runbook antes da implantação. A descoberta não ganha flag, porque é do PAPER e as flags da `team.md` são do REAL.

## Sources

- `infrastructure-design-questions.md`: Q1, Q2 e Q4 e o resumo confirmado [Q1, Q2, Q4].
- `nfr-design/`: `performance-design.md` (PD-1, PD-2), `scalability-design.md`, `reliability-design.md`, `logical-components.md`.
- Código e IaC lidos: `infra/terraform/modules/data/main.tf` (RDS `db.t4g.micro`, 20 GB), `infra/terraform/modules/services/api-worker.tf` (tarefa de 1 vCPU e 3 GB), `infra/terraform/modules/observability/dashboards.tf` (`FreeStorageSpace` só no painel), `bots/worker/CycleRunner.java` (`SLOT` de 5 min), `bots/infra/BotJson.java`.
- `aidlc/spaces/default/memory/team.md`: Deployment, Walking Skeleton.

## Assumptions & Open Questions

1. [assumption] O tamanho médio de 1 KB por registro de ciclo (até 10 tokens com cinco campos em jsonb) é estimativa; o Build and Test mede e, se passar de 2 KB, o fato vai ao fundador antes da implantação.
2. Correção da estimativa de NFR4.10: aquela linha supôs 1 ciclo por minuto por bot (8,64 milhões de registros); o ciclo real é a cada 5 minutos, então o teto é cerca de 1,73 milhão. O expurgo e os índices desenhados continuam valendo, com folga.
