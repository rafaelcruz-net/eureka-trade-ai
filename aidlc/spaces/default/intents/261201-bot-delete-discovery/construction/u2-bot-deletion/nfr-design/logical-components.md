# Componentes lógicos — U2 `u2-bot-deletion`

Todos os componentes rodam nos executáveis existentes. Não há serviço, fila externa nem recurso de nuvem novo.

| Componente | Módulo / processo | Responsabilidade | Recursos compartilhados | Domínio de falha |
|---|---|---|---|---|
| `BotController` (rotas `DELETE` e `undo`) | `bots.web` / API | Autenticação, `Idempotency-Key`, `If-Match`, 404 de tempo igual (SD-2) | pool principal | o pedido |
| `BotDeletionService` | `bots.application` / API | Regras BR1 a BR3, transação RD-1 | pool principal; trava do bot | o pedido; a trava do bot por milissegundos |
| `BotOwnership` (impl. `BotDirectoryImpl`) | `bots.api` / API | Consulta de dono, só sim ou não | pool principal | o pedido |
| `DeletionAuditExecutor` | `bots.infra` / API | Auditoria limitada fora da thread do pedido (SD-3) | 1 das 2 conexões do pool `pnl-mismatch-audit` | perda de evento contada; nunca afeta a resposta |
| `bot_deletion` (tabela) | `bots` / banco | A marca (fonte única) | PostgreSQL | — |
| Leituras de produto (lista, contagens, despacho) | `bots.application`, `bots.worker` | Anti-junção com a marca (PD-1) | pool principal / pool do worker | — |
| `CycleRunner` | `bots.worker` / worker | Pula o ciclo de bot marcado (RD-2) | trava do bot | um ciclo |
| Diretório do P&L com `deletedAt` | `bots.application` → `pnl.api` | Linha "Excluído" e omissão do sem ordem | pool principal | a leitura do P&L |
| App web: diálogo, aviso "Desfazer", P&L e "Bot não encontrado" | `apps/web` | Telas M5, M7, M8 e M11 | — | a tela |

## Raio de impacto

- **Trava sem espera.** Uma exclusão nunca segura a trava do bot além da própria transação, de milissegundos. Um ciclo ou comando nunca espera por ela mais do que isso (NFR4.4).
- **Auditoria.** Uma rajada de tentativas contra bots de outras contas enche no máximo a fila de 64 do `DeletionAuditExecutor`.
  - As tarefas com mais de 1 s de espera na fila são descartadas e contadas.
  - Pela raia `REFUSAL` (um semáforo de 1 no `MismatchAuditWriter`), as recusas do P&L e da exclusão, somadas, ocupam no máximo 1 das 2 conexões do pool `pnl-mismatch-audit`.
  - Esse pool é servido por 4 threads: 2 do `ReconciliationAuditGate`, 1 do `ReadRefusalAudit` e 1 do `DeletionAuditExecutor`.
  - A divergência do P&L REAL (raia `RECONCILIATION`) sempre tem a outra conexão.
- **Dependência entre módulos.** `pnl.web` passa a depender de `bots.api` só pelo `BotOwnership`, e `bots.application` já depende de `pnl.api` pelo `BotDirectory`. Essa dependência nos dois sentidos é aceita (ADR-006). Uma regra ArchUnit nova, `PNL_SEES_ONLY_BOT_OWNERSHIP`, permite ao `pnl` só a classe `bots.api.BotOwnership`, para a dependência não crescer.
- **Leituras de produto.** Uma falha na marca, como a tabela ausente numa implantação fora de ordem, faz as leituras falharem com 5xx em vez de mostrar bots excluídos. A migração roda antes das imagens novas, como sempre (expand-contract).

## Sources

- `security-design.md`, `performance-design.md`, `reliability-design.md` e `scalability-design.md` deste estágio.
- `inception/domain-design/components.md` (Bots, Pnl).

## Assumptions & Open Questions

None.
