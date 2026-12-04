# Especificação de infraestrutura — U3 `u3-real-discovery`

A U3 não cria nem muda recurso da AWS [Q1]. Tudo roda nos processos e no banco que já existem. A prova é o ambiente local com o validador Solana local e o KMS simulado (`bash scripts/verify.sh`), a CI e o `load-test`, como manda a `team.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Compute | **API:** na tarefa ECS Fargate `api_worker`, sem mudança. Ganha o aceite na etapa 3 do rascunho, na edição da seleção e no `start`/`resume`, e passa a usar o `BotRefusalAuditExecutor` (o executor da U2 renomeado, mesma thread e fila de 64).<br>**Worker:** na mesma tarefa. Ganha um passo de leitura, a lista de bloqueio, só para bot REAL em descoberta. | O trabalho novo é um `INSERT` na transação do comando e uma leitura curta, de até 1 s, por ciclo de bot REAL em descoberta. |
| Rede | Sem mudança: mesmos hosts, balanceador e prefixo `/api/v1/`. | Nenhum tráfego de saída novo. A compra REAL usa o RPC, a Jupiter e o TxSigner de hoje. |
| Armazenamento | **Banco `app`:** sem aumento de disco.<br>**Tabela nova:** `bot_real_discovery_acceptance`, uma linha por gravação aceita, sem expurgo.<br>**Colunas novas** no registro de seleção do ciclo (`blocked_removed` e `unavailable_detail`), que mantém o expurgo de 30 dias. A restrição de estado não muda (RD-4).<br>**Migração:** `0033-real-discovery-acceptance.sql`, só de expansão. | No teto do beta (20 pessoas), a tabela dos aceites fica abaixo de 1 MB. |
| Ambientes | **Local:** Docker Compose com o validador e o KMS simulado.<br>**CI.**<br>**Mainnet:** só pelo `deploy.yml`, quando o responsável decidir, e a descoberta no REAL vale primeiro só para a carteira do fundador, com teto baixo (`project.md`).<br>Não existe devnet. | `team.md`, Deployment. |
| IaC | Terraform sem mudança. As flags do REAL (`memetrade.real.enabled`, `txsigner.real.enabled`) não mudam. Não há configuração nova: o prazo de 1 s da leitura já é `memetrade.discovery.selection-read-timeout` [Q1]. | Q1. |
| Custo | Sem custo incremental de computação, disco ou rede.<br>Os contadores novos aparecem no endpoint `/actuator/prometheus`. Levá-los ao CloudWatch depende da lista de permissão `app_metric_declarations`, como na U2. | Sem alerta novo (Q3 dos requisitos). |
| Dimensionamento | **Pool do worker:** sem mudança. A lista usa uma transação curta própria, como os outros passos da leitura.<br>**Pool `pnl-mismatch-audit`:** 2 conexões, sem mudança. As recusas do aceite entram na raia `REFUSAL` da U2, que já limita as recusas a 1 conexão. | NFR4.5 e NFR4.8. O orçamento do PostgreSQL não muda. |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| RDS `app` | database | PostgreSQL 17, 20 GB `gp3`, PITR de 7 dias, sem mudança | A migração só acrescenta:<br>• a tabela nova, com índices, gatilhos de UPDATE e TRUNCATE, `GRANT SELECT, INSERT` à aplicação e `REVOKE TRUNCATE`;<br>• as duas colunas do registro do ciclo, sem mudar a restrição de estado, para que a imagem anterior continue lendo todas as linhas. |
| ECS `api_worker` | compute | sem mudança | Nenhum job agendado novo. |
| TxSigner e KMS | assinatura REAL | sem mudança | A U3 não muda a política do TxSigner. A compra de um token descoberto passa pela mesma política. |
| CloudWatch Agent | metrics | leitura a cada 120 s, sem mudança | Ver `monitoring-design.md`. |
| Balanceador | load-balancer | sem mudança | — |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Lista de bloqueio do REAL (`real_blocked_token`) | `261113-trading-real-bot` U3 (`riskcontrol`) | administração (escrita), barreira do REAL, U3 deste intent (só leitura dos mints) | só por `riskcontrol.api.RealRiskGate`; o método `blockedSolanaMints()` é chamado só pelo `DiscoverySelectionReader` (ArchUnit) |
| Pool `pnl-mismatch-audit` (2 conexões) | `261121-paper-real-unico` U2 | P&L, U2 e U3 deste intent (raia `REFUSAL`) | só por `audit.api.RateLimitedAuditPublisher`; a raia `REFUSAL` usa no máximo 1 conexão |
| Registro de seleção do ciclo | U1 deste intent (`decision`) | U3 (estado e contagem novos) | só por `decision.api.CycleSelectionHistory` |

## Rollback [Q3]

- **Como se volta.** Primeiro se desliga o flag do REAL ou se aciona o kill switch, como em todo rollback que toca o REAL (`team.md`). Depois voltam as imagens da API e do worker. A migração `0033` não é revertida em produção, e o saque continua disponível.
- **O que a versão anterior faz:**
  - ignora a tabela dos aceites e as colunas novas, e lê o registro do ciclo sem erro: o estado da lista indisponível aparece como `LISTING_UNAVAILABLE` (RD-4);
  - não deixa validar um bot REAL novo em descoberta;
  - um bot REAL em descoberta já ativo continuaria rodando ciclos sem a lista de bloqueio na seleção, mas a barreira do REAL continua recusando a compra de token bloqueado.
- **O que o runbook manda.** Antes de religar o REAL numa versão anterior à U3, pausar os bots REAL em descoberta. Uma consulta só de leitura lista esses bots. Nenhuma correção é feita direto no banco.
- **Quando a U3 volta.** Os aceites e a lista na seleção valem de novo, sem ação manual.
- **Ensaio.** O ensaio do rollback acrescenta o roteiro na carteira do fundador:
  1. criar o bot em descoberta;
  2. desligar o REAL e voltar as imagens;
  3. pausar o bot;
  4. com a imagem anterior, abrir "Tokens do último ciclo" de um bot cujo último ciclo teve a lista indisponível e conferir que a tela carrega;
  5. voltar a U3 e conferir o bot.

## Sources

- `infrastructure-design-questions.md`, Q1 e Q3 [Q1, Q3].
- `construction/u3-real-discovery/nfr-design/`: `security-design.md`, `performance-design.md`, `reliability-design.md` e `logical-components.md`.
- `aidlc/spaces/default/memory/team.md` (Deployment) e `project.md` (REAL primeiro na carteira do fundador).

## Assumptions & Open Questions

None.
