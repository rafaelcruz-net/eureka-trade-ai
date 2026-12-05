# Componentes lógicos — U4 `u4-real-close-delete`

| Componente | Módulo | Processo | Papel | Falha e alcance |
|---|---|---|---|---|
| `BotController` (rotas de encerramento e exclusão) | `bots.web` | API | recebe o pedido, a leitura e a exclusão; mapeia os códigos | 4xx/503 só para a pessoa |
| `PositionCloseService` | `bots.application` | API | dono, flags, leitura das posições, trava do bot, gravação do pedido e da versão, chamada a `requestClose` | rollback inteiro; nenhum item sem pedido |
| `BotDeletionService` (estendido) | `bots.application` | API | exclusão REAL com posições, pedido aberto e ordem em andamento | 409/503; marca só com tudo conferido |
| `BotHoldingsAdapter` (implementa `CloseQuantitySource`) | `bots.infra` | API e worker | delega a `pnl.api.RealBotHoldings` | `Unavailable` vira 503 ou espera |
| `RealBotHoldingsReader` | `pnl.application` | API e worker | cálculo atual das posições do bot | orçamento por processo |
| `PositionClose` (API) e `CloseItemStore` | `realexecution.api` / `infra` | API e worker | grava e lê os itens, `hasOpen`, `status`, recibo de fim | tabelas próprias, sem FK entre módulos |
| `CloseRequestJob` | `realexecution.application` | worker | passagens de 5 s, espera, fim dos itens, criação da ordem | concessão em coluna de 30 s por item; leitura sempre fora de transação |
| `OrderDriver`, barreira, TxSigner (existentes) | `realexecution`, `riskcontrol`, `txsigner` | worker e TxSigner | cotação, barreira com o ramo `CLOSE_REQUEST`, assinatura e envio | caminho atual da ordem REAL |
| Caminhos de cancelamento (existentes) | `riskcontrol`, `botwallet`, `realexecution` | API e worker | filtro de origem explícito (SD-3) | sem filtro, comportamento atual |
| `BotRefusalAuditExecutor` (existente) | `bots.infra` | API | recusas com a operação `CLOSE_REQUEST` | fila de 64; a fila cheia não muda a resposta |
| `CloseRequestMetrics` | `realexecution.infra` | worker e API | métricas do OD-1 | só contagem |

## Recursos compartilhados

- **Leitura `RealBotHoldings`.**
  - Dono: `pnl`.
  - Usos: o ciclo do bot (worker), o pedido e a exclusão (API) e o job, pelo `bots`.
- **Índice de uma ordem em andamento por bot e de uma venda em andamento por pessoa e mint.**
  - Dono: o `realexecution`.
  - Ele ordena as vendas de encerramento, as vendas dos bots e a liquidação.
- **Pool do agendador do worker.** Passa a 31 threads.

## Sources

- `nfr-design/security-design.md`, `reliability-design.md`, `performance-design.md`, `scalability-design.md` e `observability-design.md`.
- `nfr-design-questions.md` (Q1).
- `functional-design/functional-spec.md` (seção 2).

## Assumptions & Open Questions

None.
