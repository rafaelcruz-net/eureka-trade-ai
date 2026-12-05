# Desenho de monitoramento — U5 `u5-admin-filter`

Base: `nfr-design/observability-design.md` (OB-1 a OB-3), `reliability-design.md`, `security-design.md`, `performance-design.md`, `scalability-design.md` e `logical-components.md` desta Unit, `functional-design/functional-spec.md` (seção 8), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C5).

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `http_server_requests_seconds` das rotas `/api/v1/admin/discovery/**` e `/api/v1/admin/beta-goals` | Actuator da API, já coletado pelo CloudWatch Agent | p95 acima das metas da NFR4.2 a NFR4.5 só é olhado na consulta, sem alarme | rotas de uma pessoa; um alarme geraria ruído sem dono |
| Status 5xx das mesmas rotas | mesma métrica | entra no alarme de 5xx da API que já existe | falha de leitura de pesos ou de contagem (RD-2) |
| `discovery_bots_without_selection_24h` | worker (U1) | alerta existente `DiscoveryBotStarved` | depois de uma versão que aperta o filtro, mostra bots que ficaram sem token |

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| (nenhum novo) | — | — | — |
| `DiscoveryBotStarved` (existente, U1) | bot em descoberta 24 h sem token | medium | e-mail do fundador |
| 5xx da API (existente) | regra atual | regra atual | regra atual |

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Disponibilidade da API (existente), que passa a incluir as rotas da U5 | o alvo já definido para a API | a janela já definida |

## Logs & Tracing

- Logs INFO de versão criada e de recusa, e ERROR de falha da auditoria da recusa (OB-2), vão para o grupo de logs da API que já existe, com o `correlationId` do MDC.
- Consulta útil no CloudWatch Logs Insights: `filter @message like /Default filter version/ | fields @timestamp, version, actor, loosened`.
- Sem tracing novo. A trilha das mudanças é a auditoria e o histórico da tela M9 (OB-3).
