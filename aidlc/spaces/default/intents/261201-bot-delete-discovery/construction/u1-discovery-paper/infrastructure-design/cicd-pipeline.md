# Esteira de CI/CD — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

A U1 não altera nenhum arquivo de `.github/workflows/`, que só o responsável altera (`team.md`) [Q3]. Os testes novos entram nos jobs que já existem.

## Etapas e portões

| Etapa | Onde | O que a U1 acrescenta | Portão |
|---|---|---|---|
| Lint, formatação e tipos | `ci` jobs `backend` (Spotless), `frontend` (ESLint, Prettier, `tsc`) | código novo no padrão atual | falha bloqueia o commit verde |
| Testes de unidade, integração e ArchUnit | `ci` job `backend` (`mvnw verify`) | `SelectionValidator`, seleção do `decision`, `DiscoverySelectionReader`, `MarketTokenResolvedRefresherIT`, regras `SYSTEM_TASKS_ONLY_IN_WORKER` e o `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` ampliado, migração dos três casos da BR4.4, exclusão de conta, limite de 16 KB | verde e JaCoCo ≥ 80% |
| Medidas sem portão | `ci` job `backend` (Failsafe) | `DiscoveryListingMeasurementIT` e `DiscoveryStarvationMeasurementIT` gravam plano e p95 no log | falham só por resultado errado |
| Testes do app web | `ci` job `frontend` (Jest) | telas da seleção, estados de carregando, erro e `unknown` | verde e Jest ≥ 80% |
| Contrato | `ci` jobs `frontend` e `contract` (`check:api`) | `openapi-guest.yaml` com as rotas e os códigos novos | tipos gerados iguais ao contrato |
| Ponta a ponta | `ci` jobs `smoke` e `e2e` (`bash scripts/verify.sh`) | spec `e2e/zz-discovery-paper` pronto no repositório; o responsável o acrescenta ao `verify.sh` depois de `zz-paper-real-unico` | `verify.sh` verde |
| Segurança | workflow `security` | dependências sem mudança de versão na U1 | Crítico ou Alto bloqueia |
| Carga | workflow manual `load-test` | cenário `u5` com bots em descoberta (PD-3) e o cenário `real` do mesmo SHA | portões (a) e (b) do NFR4.1 e `real` verde, exigidos para implantar |
| Regras de alerta | à mão no Build and Test (`promtool check rules` e `promtool test rules`) | `discovery-alerts.yml` e os testes | pendência do responsável: pôr na CI |

## Implantação na mainnet

Ordem, quando o responsável decidir implantar um SHA que contenha a U1:

1. **Portões** (`team.md`, Deployment): `ci` e `security` verdes no SHA, `load-test` verde nos cenários `u5` e `real` do mesmo SHA e aprovação do fundador. O `deploy.yml`, que o responsável acrescenta antes da primeira implantação, é o único caminho.
2. **TxSigner:** a U1 não muda o TxSigner, então o passo do fundador com MFA só confere a revisão em serviço.
3. **Migrações:** rodam antes da troca das tarefas. Elas só acrescentam, então a versão antiga continua funcionando durante a troca.
4. **Troca rolling da tarefa `api_worker`:** a tarefa nova fica saudável antes de a antiga sair, com circuit breaker e volta automática.
5. **Primeiro ciclo do refresher:** a tarefa nova preenche `market_token_resolved` por completo na primeira execução, porque sem estado gravado o refresher faz o preenchimento completo (PD-1). Até isso acontecer, a descoberta não seleciona nada e nada é comprado.
6. **Smoke e observação:** o smoke da implantação roda primeiro. A janela de observação só começa depois que `market_resolved_refresh_state` tiver a primeira linha gravada; o fundador confere isso no log do refresher. A janela dura 10 minutos e acompanha os sinais abaixo.
   - `discovery_cycle_unavailable_total` sem aumento.
   - `discovery_selected_tokens` com pelo menos um ciclo acima de 0, quando houver bot em descoberta ativo.
   - Os gatilhos de rollback abaixo.

## Rollback

- **Como se volta:** só as imagens da API e do worker voltam, e nenhuma migração é revertida (`infrastructure-specification.md`, Rollback).
- **Quando:** gatilhos para voltar durante a janela de observação, todos lidos em sinais que existem hoje. A linha de base é a mesma leitura nas 24 horas antes da implantação.
  - **Erros 5xx:** `HTTPCode_Target_5XX_Count` do balanceador (métrica nativa `AWS/ApplicationELB`) acima de 1% de `RequestCount` em 5 minutos.
  - **Ciclos com erro:** a contagem de linhas `Bot cycle rolled back` no grupo de logs do worker, por uma consulta do CloudWatch Logs Insights que o fundador roda na janela, acima do dobro da linha de base em 10 minutos. Essa contagem ainda não é métrica: a lista `app_metric_declarations` não tem contador de falhas de ciclo.
  - **Compra `EXIT_ONLY` descartada:** qualquer linha `ERROR` de compra `EXIT_ONLY` descartada no mesmo grupo de logs. A métrica `discovery_exit_only_buy_discarded_total` só passa a valer no CloudWatch depois do Observability Setup.
- **Sem flag do REAL:** a U1 não mexe nas flags do REAL. Com o REAL desligado na mainnet, nenhum bot REAL opera durante a troca.

## Segredos

A U1 não cria segredo, variável de ambiente nem permissão nova. Os segredos atuais continuam no Secrets Manager e chegam às tarefas pelas definições do Terraform. Nenhum segredo fica nos workflows disparados por branch ou fork.

## Sources

- `infrastructure-design-questions.md`: Q3 e Q4 e o resumo confirmado [Q3, Q4].
- `nfr-design/performance-design.md` (PD-3, PD-4), `nfr-design/reliability-design.md`, `nfr-design/observability-design.md`.
- `.github/workflows/` (lidos, não alterados).
- `aidlc/spaces/default/memory/team.md`: Way of Working (CI, pendências do responsável), Testing Posture, Deployment.

## Assumptions & Open Questions

1. A inclusão de `discovery-alerts.yml` e dos testes de regra na CI depende do responsável, que é o único que altera os workflows.
2. A inclusão do spec `zz-discovery-paper` no `verify.sh` também depende do responsável, como nos intents anteriores.
