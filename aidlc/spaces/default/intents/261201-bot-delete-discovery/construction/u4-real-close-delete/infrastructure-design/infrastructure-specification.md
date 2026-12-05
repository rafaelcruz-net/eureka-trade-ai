# Especificação de infraestrutura — U4 `u4-real-close-delete`

A U4 não cria recurso novo na AWS. Ela muda o seguinte:
- variáveis de ambiente da tarefa `api_worker`: uma flag nova, o pool do agendador do worker e o pool de conexões do worker;
- o banco, com a migração `0034`, só de expansão.

A prova é feita em três lugares: o ambiente local com o validador Solana e o KMS simulado (`bash scripts/verify.sh`), a CI e o `load-test`, como manda a `team.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Compute | **API**, na tarefa ECS Fargate `api_worker`: ganha as rotas de encerramento e a exclusão REAL, e a leitura das posições do bot passa a rodar também na API.<br>**Worker**, na mesma tarefa: ganha o `CloseRequestJob`, um método agendado novo que roda a cada 5 s. | O trabalho novo é uma leitura curta e transações curtas. As vendas usam o caminho atual da ordem REAL. |
| Rede | Sem mudança. As vendas usam o RPC, a Jupiter e o TxSigner de hoje. | Nenhum tráfego de saída novo. |
| Armazenamento | **Banco `app`**, migração `0034-real-close-request.sql`, só de expansão. Ela cria:<br>• a tabela `bot_position_close_request`, append-only;<br>• a tabela `real_close_item`;<br>• a tabela `real_close_outcome`;<br>• a coluna `real_order.close_request_id`.<br>Ela também troca quatro restrições de origem: `real_order_origin_ck`, `real_order_origin_shape_ck`, `real_risk_evaluation_origin_ck` e `real_risk_evaluation_bot_ck` (RD-5). | No teto do beta, menos de 1 MB por ano. |
| Ambientes | **Local:** Docker Compose com o validador e o KMS simulado.<br>**CI.**<br>**Mainnet:** só pelo `deploy.yml`. Primeiro uso só na carteira do fundador, com teto baixo (`project.md`). | Não existe devnet. |
| IaC | Mudanças no `infra/terraform/main.tf`, detalhadas na tabela **Mudanças de configuração** abaixo. | NFR Design, SC-2 e RD-6. |
| Custo | **RDS `app`:** passa de `db.t4g.micro` para `db.t4g.small`, cerca de US$ 12 a mais por mês, dentro do orçamento de US$ 400 (decisão do fundador nesta etapa).<br>**Computação, disco e rede:** sem custo novo. | O job novo usa a tarefa que já existe. |
| Dimensionamento | **Conexões do PostgreSQL.** Os serviços da API e do worker usam `deployment_maximum_percent = 200`, então no rolling as tarefas antigas e as novas coexistem.<br>**Pico de hoje:** 2 × 20 (API) + 2 × 38 (worker) = 116, mais o TxSigner, o pool `pnl-mismatch-audit` (2) e o usuário de retenção.<br>**Pico com a U4:** 2 × 20 + 2 × 39 = 118, mais os mesmos.<br>O `db.t4g.micro` aceita algo como 80 a 110 conexões, porque o grupo de parâmetros não fixa `max_connections`. O problema já existia antes da U4.<br>**Decisão:** subir para `db.t4g.small` (2 GB, cerca de 200 conexões pelo padrão da AWS). | O pico de 118 a 130 conexões cabe com folga. A troca da classe é uma implantação de infraestrutura separada, com uma janela curta de reinício do banco, feita antes dos convites e antes da primeira implantação da U4. |

### Mudanças de configuração

| Onde | O quê | Antes | Depois |
|---|---|---|---|
| `infra/terraform/main.tf` | variável nova `real_close_requests_enabled` (bool), com descrição | — | padrão `false` |
| `infra/terraform/main.tf` | `MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED`, em `api_environment` e `worker_environment` (não em `app_environment`) | — | `tostring(var.real_close_requests_enabled)` |
| `infra/terraform/modules/data/main.tf` | `instance_class` do RDS `app`, numa implantação de infraestrutura separada e anterior | `db.t4g.micro` | `db.t4g.small` |
| `apps/api` (`RuntimeSettingsGuard`) | faixa do agendador do worker e pool mínimo, como mudança de código da Code Generation | 30 a 32; pool mínimo 38 | 31 a 33; pool mínimo 39 |
| `infra/terraform/main.tf` | `SCHEDULER_POOL_SIZE` do worker | 30 | 31 |
| `infra/terraform/main.tf` | `DB_POOL_MAX_SIZE` do worker | 38 | 39 |
| `infra/terraform/tests/services_secrets.tftest.hcl` | asserção do `DB_POOL_MAX_SIZE` do worker | 38 | 39 |
| `infra/terraform/tests/` | teste novo de que a flag vem `false` por padrão | — | novo |
| `docker-compose.yml` | `SCHEDULER_POOL_SIZE` do worker | 30 | 31 |
| `docker-compose.yml` | `DB_POOL_MAX_SIZE` do worker | 38 | 39 |
| `infra/docker-compose.real.yml` | `SCHEDULER_POOL_SIZE` | 31 | 32 |
| `infra/docker-compose.real.yml` | `DB_POOL_MAX_SIZE`, pela regra de uma conexão por método agendado mais 8 | 39 | 40 |
| `infra/docker-compose.real.yml` | `MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED` | — | `true`, porque o ambiente de teste do REAL liga o encerramento |
| `tfvars` da `mainnet` | sem mudança nesta Unit; ligar a flag é uma implantação separada (Q1) | — | — |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| RDS `app` | database | PostgreSQL 17, sem mudança de instância | Migração `0034` antes das imagens, como sempre (expand-contract) |
| ECS `api_worker` | compute | variáveis acima; tarefa sem mudança de tamanho | O worker sobe com 31 threads no agendador; o `RuntimeSettingsGuard` aceita de 31 a 33 |
| TxSigner e KMS | assinatura REAL | sem mudança | A venda de encerramento passa pela política atual |
| CloudWatch Agent | metrics | sem mudança | Ver `monitoring-design.md` |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Leitura `pnl.api.RealBotHoldings` | `261121-paper-real-unico` | ciclo do bot (worker), U4 pelo `bots` (API e worker) | só pela interface; o `realexecution` recebe a quantidade por `CloseQuantitySource`, implementada no `bots` |
| Índices de ordem em andamento por bot e de venda em andamento por pessoa e mint (0019) | `261113-trading-real-bot` | vendas dos bots, liquidação, encerramento | só pelo `realexecution` |
| Executor de recusas (`BotRefusalAuditExecutor`) e pool `pnl-mismatch-audit` | U2 deste intent | U2, U3, U4 | só por `audit.api.RateLimitedAuditPublisher`; raia `REFUSAL` |

## Rollback [Q1]

- **Ordem.** Primeiro desliga `real_close_requests_enabled` e o REAL (`memetrade.real.enabled`), ou aciona o kill switch. O kill switch não para uma venda de encerramento já criada, então desligar a flag e o REAL é o caminho para parar as vendas. Depois voltam as imagens. A migração não é revertida, e o saque continua disponível.
- **Rolling da flag.** A variável é uma só, mas a API e o worker são serviços separados e trocam de tarefa em momentos diferentes. Com a API ligada e o worker ainda desligado, o pedido é aceito e o item espera. Se o worker não ligar em 10 minutos, o item termina com `REAL_DISABLED`, e a pessoa tenta de novo. No desligamento acontece o contrário: o worker desligado deixa os itens esperando, e nenhuma venda nova é criada. Nos dois casos nenhuma venda sai fora das regras.
- **Tempo para parar e emergência.** Desligar a flag é uma implantação completa pelo `deploy.yml`, com rolling e janela de observação. O runbook registra a duração esperada, de cerca de 10 a 15 minutos. Durante esse tempo:
  - o saque continua disponível;
  - o fundador pode acionar o kill switch, que para as vendas dos bots, mas não o encerramento;
  - uma venda de encerramento que já saiu termina pelo caminho atual da ordem.

  O `deploy.yml` é pré-requisito do primeiro uso da flag, não só da primeira implantação.
- **Piso.** Antes de voltar para uma imagem anterior à U4, o runbook confere três consultas só de leitura:
  - `select count(*) from real_order where origin = 'CLOSE_REQUEST'`;
  - `select count(*) from bot_position_close_request`;
  - `select count(*) from real_close_item where ended_at is null`.

  Se qualquer uma der mais que zero, o rollback só volta até a primeira imagem da U4, porque uma imagem anterior não conhece a origem nem as tabelas novas.
- **Ensaio.** O ensaio do rollback ganha um roteiro na carteira do fundador, com a flag ligada:
  1. encerrar um bot REAL parado;
  2. desligar a flag;
  3. conferir que o item espera e termina com `REAL_DISABLED` em 10 minutos;
  4. ligar de novo e pedir de novo.

## Sources

- `infrastructure-design-questions.md` (Q1 e Q2).
- `construction/u4-real-close-delete/nfr-design/`: `reliability-design.md` (RD-5, RD-6), `scalability-design.md` (SC-2), `security-design.md` e `logical-components.md`.
- `infra/terraform/main.tf`, `docker-compose.yml` e `infra/docker-compose.real.yml`.
- `aidlc/spaces/default/memory/team.md` (Deployment, Flags) e `project.md` (REAL primeiro na carteira do fundador).

## Assumptions & Open Questions

1. [assumption] O `max_connections` padrão do `db.t4g.small` (cerca de 200) comporta o pico de 118 a 130 do rolling. A troca da classe é aplicada e conferida pelo fundador (`SHOW max_connections`) antes da primeira implantação da U4.
