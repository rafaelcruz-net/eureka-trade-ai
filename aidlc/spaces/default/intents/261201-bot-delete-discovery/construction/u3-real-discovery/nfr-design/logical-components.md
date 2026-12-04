# Componentes lógicos — U3 `u3-real-discovery`

Todos os componentes rodam nos executáveis existentes. Não há serviço, fila externa nem recurso de nuvem novo.

| Componente | Módulo / processo | Responsabilidade | Recursos compartilhados | Domínio de falha |
|---|---|---|---|---|
| `RealDiscoveryAcceptancePolicy` | `bots.domain` | Decide se o aceite é exigido e se foi dado (SD-1) | — | — |
| `BotCommandService` (etapa 3, `changeSelection`, `start`, `resume`) | `bots.application` / API | Confere o aceite sob a trava e grava a linha e o evento (SD-1, RD-3) | pool principal; trava do bot | o pedido |
| `JdbcRealDiscoveryAcceptanceRepository` e `bot_real_discovery_acceptance` | `bots.infra` / banco | Aceites append-only (SD-4) | PostgreSQL | — |
| `BotRefusalAuditExecutor` (antes `DeletionAuditExecutor`) | `bots.infra` / API | Auditoria limitada das recusas da exclusão e do aceite (SD-2) | 1 das 2 conexões do pool `pnl-mismatch-audit` (faixa `REFUSAL`) | perda de evento contada; nunca afeta a resposta |
| `RealRiskGate.blockedSolanaMints()` | `riskcontrol.api` / worker | Só os mints bloqueados, na transação de quem chama (SD-3) | conexão da leitura da U1 | a leitura do ciclo de um bot |
| `DiscoverySelectionReader` | `bots.worker` / worker | Leitura em passos com a lista e a contagem (PD-1, RD-1) | pool do worker | um ciclo, que passa a fazer só saídas |
| `MarketListingQuery` e `CycleMarketReader` | `marketdata.api`, `bots.worker` | Exclusão por array e contagem numa consulta (PD-1) | pool do worker | um ciclo |
| `decision.api` (`SelectionStatus`, `CycleSelectionHistory.NewRecord`) | `decision` | Estado novo e contagem no registro do ciclo | — | — |
| `RealDiscoveryAcceptanceMetrics` e `DiscoveryMetrics` | `bots.infra` | Métricas do OD-1 | — | — |
| App web: confirmação do assistente e edição da seleção | `apps/web` | Telas M3 e M10 | — | a tela |
| Cenário de carga `real` | `scripts/load` | Prova do NFR4.1 (PD-3) | ambiente do `load-test` | o run manual |

## Raio de impacto

- **Lista de bloqueio.** Uma falha da lista afeta só os ciclos de bots REAL em descoberta, que passam a fazer só saídas. Os bots PAPER e os REAL com regra própria ou tokens não leem a lista e não são afetados (BR2.5).
- **Aceite.** Uma falha ao gravar o aceite desfaz o comando inteiro (409 ou 5xx). Nunca fica um bot em descoberta sem aceite.
- **Auditoria.** As recusas do aceite somam-se às da exclusão na mesma fila de 64 e na mesma faixa de 1 conexão. Uma rajada perde eventos contados, sem afetar as respostas nem a faixa `RECONCILIATION` do P&L.
- **Dependência entre módulos.** O `bots.worker` passa a usar `riskcontrol.api` (o `bots.application` já usava para a criação REAL) e um campo novo de `marketdata.api`. Nenhum módulo lê tabela de outro. A regra ArchUnit `ONLY_SELECTION_READER_READS_BLOCKED_MINTS` limita o método novo a um único chamador.
- **Nota para a U5.** A regra do alerta de 24 horas sem token deve contar os dois modos (OD-3).

## Sources

- `security-design.md`, `performance-design.md`, `reliability-design.md` e `observability-design.md` desta pasta.
- `inception/domain-design/components.md` (Bots, Decision, RiskControl).
- `nfr-design-questions.md`, Q1 [Q1].

## Assumptions & Open Questions

None.
