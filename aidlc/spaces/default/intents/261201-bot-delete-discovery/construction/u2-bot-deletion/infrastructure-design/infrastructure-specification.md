# Especificação de infraestrutura — U2 `u2-bot-deletion`

A U2 não cria nem muda recurso da AWS [Q1]. Tudo roda nos processos e no banco que já existem, e a prova é o ambiente local (`bash scripts/verify.sh`) e a CI, como manda a `team.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Compute | **API:** na tarefa ECS Fargate `api_worker`, sem mudança. Ganha as rotas `DELETE /api/v1/bots/{botId}` e `POST /api/v1/bots/{botId}/deletion/undo` e o `DeletionAuditExecutor` (1 thread daemon, fila de 64).<br>**Worker:** na mesma tarefa. Ganha a leitura da marca no despacho e no início do ciclo. | O trabalho novo é uma transação curta por pedido e uma escrita de auditoria limitada fora da thread do pedido. |
| Rede | Sem mudança: mesmos hosts, balanceador e prefixo `/api/v1/`. | Nenhum tráfego de saída novo. |
| Armazenamento | **Banco `app`:** sem aumento de disco.<br>**Tabela nova:** `bot_deletion`, no máximo uma linha por bot, sem expurgo.<br>**Migração:** `0032-bot-deletion.sql`, com 3 changesets e rollback. | No teto do beta (20 pessoas × 10 bots), a tabela fica abaixo de 1 MB. |
| Ambientes | **Local:** Docker Compose, para a fatia e os testes.<br>**CI.**<br>**Mainnet:** só pelo `deploy.yml`, quando o responsável decidir.<br>Não existe devnet. | `team.md`, Deployment. |
| IaC | Terraform sem mudança.<br>A janela do desfazer (`memetrade.bots.deletion.undo-window`, padrão `PT15S`) tem o padrão no `application.yml`, e o `RuntimeSettingsGuard` exige de 10 s a 30 s. | Q1. |
| Custo | Sem custo incremental de computação, disco ou rede.<br>As 5 métricas novas aparecem no endpoint `/actuator/prometheus`. Levá-las ao CloudWatch depende da lista de permissão `app_metric_declarations`, que é decidida no Observability Setup deste intent. | Sem alerta novo (Q3 dos requisitos). |
| Dimensionamento | **Pool principal:** sem mudança.<br>**Pool `pnl-mismatch-audit`:** 2 conexões, sem mudança. A raia `REFUSAL` (semáforo de 1) limita as recusas do P&L e da exclusão, somadas, a 1 conexão. | NFR4.8. O orçamento do PostgreSQL continua em 69 de 100 (80 com o REAL). |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| RDS `app` | database | PostgreSQL 17, 20 GB `gp3`, PITR de 7 dias, sem mudança | A migração só acrescenta: tabela nova, índice criado já com a tabela vazia e `GRANT SELECT, INSERT, DELETE` ao papel da aplicação (expand-contract). |
| ECS `api_worker` | compute | sem mudança | Nenhum job agendado novo. |
| CloudWatch Agent | metrics | leitura a cada 120 s, sem mudança | Ver `monitoring-design.md`. |
| Balanceador | load-balancer | sem mudança | — |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Pool `pnl-mismatch-audit` (2 conexões) | `261121-paper-real-unico` U2 (P&L REAL) | P&L (raias `RECONCILIATION` e `REFUSAL`), U2 deste intent (raia `REFUSAL`) | só por `audit.api.RateLimitedAuditPublisher`; a raia `REFUSAL` usa no máximo 1 conexão |
| Tabela `bot_deletion` | U2 | U4 (exclusão REAL), U5 (contagem de quem usa o filtro padrão) | só pelo módulo `bots`; as outras Units leem pelas interfaces de `bots.api` |

## Rollback [Q3]

- **Como se volta.** Voltam só as imagens da API e do worker. A migração `0032` não é revertida em produção, como manda a `team.md`.
- **O que a versão anterior faz.** Ela ignora `bot_deletion`, então os bots marcados reaparecem na lista dela. Nenhum deles opera sozinho: só bots em `DRAFT`, `VALIDATED` e `STOPPED` foram excluídos, e nenhum desses estados roda ciclo. A pessoa poderia ver e ativar de novo um bot que tinha excluído.
- **Quando a U2 volta.** As marcas valem de novo. Um bot ativado no meio tempo está `ACTIVE` e marcado:
  - a lista o esconde;
  - o despacho não o roda;
  - o P&L mostra "Excluído".
- **O que o runbook manda.** Esse bot fica inerte: sem ciclo, fora da lista e fora da contagem de ativos.
  - Não há posição nova possível. Uma posição aberta durante o rollback continua no ledger e no P&L, mas não recebe mais ordem de saída automática.
  - O runbook manda conferir, com uma consulta só de leitura, se existe bot marcado em estado diferente de `DRAFT`, `VALIDATED` e `STOPPED`, ou com posição PAPER aberta. Se existir, o caso é registrado como incidente e decidido pelo fundador.
  - Nenhuma correção é feita direto no banco.
- **Ensaio.** O ensaio do rollback (seção 8 do runbook) acrescenta o roteiro: excluir um bot, voltar as imagens, conferir que ele reaparece parado e voltar a U2.

## Sources

- `infrastructure-design-questions.md`, Q1 a Q3 [Q1, Q2, Q3].
- `nfr-design/` deste Unit: `scalability-design.md` (NFR4.8), `reliability-design.md` (RD-3, RD-4) e `logical-components.md`.
- `aidlc/spaces/default/memory/team.md`: Deployment.

## Assumptions & Open Questions

1. [assumption] O caso "bot ativado durante o rollback e marcado depois" é raro, porque o rollback é curto e o beta só tem convidados PAPER. O tratamento manual pelo runbook basta nesta fase.
