# Desenho de monitoramento — `u1-launch-hardening` e o lançamento

Conversa: português (Brasil). Estágio: Infrastructure Design. Data: 2026-12-01.

## Sources

- `nfr-design/observability-design.md` e `reliability-design.md` desta Unit; `inception/requirements-analysis/requirements.md` (NFR5, NFR7).
- Observabilidade que já existe no Terraform (sidecar `metrics-agent` com EMF, 62 alarmes ativos do 261113 e 3 do 261121, tópico `eureka-real-alarms`).

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| Tarefas saudáveis de `api-worker`, `web`, `admin`, `txsigner` | ECS / CloudWatch | < desejado por 2 leituras | revela a recusa de partida da U1 (TLS ou `TRUSTED_PROXIES`) |
| `metrics-absent-api`, `-worker`, `-txsigner` (já existem) | CloudWatch | ausência por 2 × 240 s | idem |
| Requisições bloqueadas pelo WAF | WAF | só registro | ver tráfego hostil e falsos positivos na janela |
| Consultas bloqueadas pelo DNS Firewall | Resolver logs | > 0 em operação normal | um domínio legítimo fora da lista quebra a coleta de mercado |
| Uso do CoinGecko (respostas 429) | filtro de métrica no grupo de log do worker (mensagem de limite da fonte `coingecko`), métrica `market-source-rate-limited` | ≥ 1 em 1 hora | cota do plano Demo (Q3) |
| Gasto do mês | AWS Budgets | 80% da previsão, 100% do real de US$ 400 | Q2 |

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| Uso do usuário raiz (novo) | evento do CloudTrail `userIdentity.type = Root` | P1 | tópico do fundador |
| Login no console sem MFA (novo) | `ConsoleLogin` com `MFAUsed = No` | P1 | tópico do fundador |
| Idade do token do TxSigner (novo) | > 80 dias desde a última rotação | P3 | tópico do fundador |
| Achados do GuardDuty ≥ 7 (já existe, agora com Runtime Monitoring) | EventBridge | P2 | tópico do fundador |
| Bloqueio do DNS Firewall (novo) | ≥ 1 bloqueio em 5 min (filtro no log de consultas do Resolver) | P3 | tópico do fundador |
| Cota do CoinGecko (novo) | `market-source-rate-limited` ≥ 1 em 1 hora | P3 | tópico do fundador |
| Orçamento (Budgets) | 80% previsão / 100% real | P3 | e-mail do fundador |

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Latência de C4, C5 e C6 (SLO-PNL-1) | 95% ≤ 1 s | por execução de carga; 30 dias em operação |
| Blocos REAL entregues (SLO-PNL-2) | 99,5% | idem |
| Critério da fase 2 (NFR7) | 0 incidentes P1 com convidados | 14 dias corridos depois dos convites |

## Logs & Tracing

- Logs JSON dos contêineres no CloudWatch Logs, como hoje; a recusa de partida da U1 é uma linha `ERROR` sem URL nem senha.
- Logs do WAF e o log de consultas do Resolver (`aws_route53_resolver_query_log_config` associado à VPC, que inclui as ações do DNS Firewall) em grupos próprios com retenção de 30 dias.
- Painel "Visão REAL" e a linha "P&L por modo" do 261121 não mudam; ganha uma linha "Borda" com WAF, DNS Firewall e tarefas saudáveis.
