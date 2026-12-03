# Componentes lógicos — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

| Componente | Módulo | Processo | Papel nas NFR | Domínio de falha |
|---|---|---|---|---|
| `market_token_resolved` + `MarketTokenResolvedRefresher` + `select(SelectionRequest)` | `marketdata` | worker (único escritor, a cada 60 s, e leitura) | PD-1 | refresher parado → linhas envelhecem e caem pelo frescor, nenhuma compra nova; falha da leitura → `LISTING_UNAVAILABLE` |
| `DefaultFilterQuery` + `default_filter_version` | `discovery` | worker e API | PD-2, NFR4.5 | falha → `FILTER_UNAVAILABLE` |
| `DiscoverySelectionReader` | `bots.worker` | worker | PD-2, Q2 | transação própria só de leitura, 1 s |
| `SelectionInput`, seleção do ciclo, `CycleSelectionRecord` | `decision` | worker | NFR5.6, NFR5.8, NFR5.9 | dentro da transação do ciclo |
| `SelectionValidator`, `PUT /selection`, `BotCreationFact`, `active_since` | `bots` | API | SD-3, SD-4, OD-2 | 4xx de domínio, sem efeito parcial |
| `SelectionBodyLimitFilter` | `shared.web` | API | SD-3 | 413 antes do domínio |
| `DiscoveryMetrics`, `DiscoveryStarvationJob` | `bots.infra` | worker | OD-1, OD-2 | falha só afeta a métrica |
| `CycleSelectionHistory` (consulta do gauge), `cycleSelectionPurge`, `SelectionRecordErasure` | `decision` (dono do `cycle_selection_record`) | worker; a exclusão de conta roda onde o `privacy` roda | SD-2, SD-6 | falha só afeta a métrica, o expurgo ou a exclusão, que segue o tratamento atual |
| Telas da seleção | `apps/web` | navegador | NFR6.1, NFR6.2 | estados distintos de carregando, erro e `unknown` |

Raio de impacto: a descoberta só pode deixar de comprar (falha segura); nenhuma falha dela bloqueia a avaliação de saída das posições, o saque ou outro bot. A mudança no `marketdata.api` (`select`, `Filters` estendido) é contrato de esquema compartilhado declarado; o `list` da tela do Scanner não muda.

```mermaid
flowchart LR
  W[worker: DiscoverySelectionReader] --> MD[marketdata: select]
  W --> DF[discovery: DefaultFilterQuery]
  W --> DC[decision: seleção e registro]
  API[API: bots] --> DF
  API --> DC
```

Texto alternativo: o worker lê o filtro do `discovery` e a seleção do `marketdata` e passa ao `decision`; a API usa o `discovery` e lê o último ciclo no `decision`.

## Sources

- `performance-design.md`, `security-design.md`, `reliability-design.md`, `observability-design.md`.
- `inception/domain-design/components.md`; `inception/contract-design/contract-summary.md`.

## Assumptions & Open Questions

None.
