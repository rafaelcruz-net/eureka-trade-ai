# Dependências entre as Units — Gráficos do canvas

Base: `unit-of-work.md`, `inception/domain-design/components.md` e `units-generation-questions.md` (Q2 B).

## Grafo

```mermaid
graph LR
  u2["U2 u2-scanner-trend"] -->|ChartKit, agendador, cenário de carga| u1["U1 u1-pnl-chart"]
  u3["U3 u3-token-price-chart"] -->|MarketPriceHistory, regra de direção| u2
```

<!-- Texto alternativo: a U2 depende da U1, que traz o ChartKit, o ChartSeriesScheduler e o cenário de carga. A U3 depende da U2, que cria o MarketPriceHistory e a regra de direção de 1%. Não há ciclo. -->

```yaml
units:
  - name: u1-pnl-chart
    kind: service
    depends_on: []
  - name: u2-scanner-trend
    kind: service
    depends_on: [u1-pnl-chart]
  - name: u3-token-price-chart
    kind: service
    depends_on: [u2-scanner-trend]
```

## Pontos de integração

| De | Para | Integração |
|---|---|---|
| U2 | U1 | A `Sparkline` entra no `ChartKit` criado pela U1. O cenário de carga da U1 ganha a lista e a tendência. A U2 não usa o agendador. |
| U3 | U2 | A U3 estende o `MarketPriceHistory` criado pela U2 e reaproveita a regra de direção de 1% no nome acessível do gráfico de preço. |
| U3 | U1 | A U3 acrescenta a segunda passada no `ChartSeriesScheduler` da U1 e usa o `LineChart` e o `PeriodToggle` do `ChartKit`. A ligação é transitiva, pela U2. |

Entre os módulos Java, toda integração passa pelas interfaces públicas (`pnl.api`, `marketdata.api`, `BotDirectory`). Não há dado compartilhado entre Units fora dessas interfaces, nem evento novo.

## Desenvolvimento em paralelo

Com a cadeia U1 → U2 → U3 decidida na Q2, não há Units independentes entre si: só existe uma ordem topológica. Dentro de cada Unit, a parte do servidor e a parte do `apps/web` podem andar juntas, porque o contrato OpenAPI é fixado no desenho de contratos.

## Fatia de ponta a ponta

A U1 é a primeira Unit da ordem do grafo e é a fatia integrada (practices Q2). Ela roda sozinha, de ponta a ponta:
- a passada grava retratos com o mercado simulado;
- a rota entrega a série;
- o cartão desenha o gráfico;
- o spec novo confere a lacuna `unknown` e nenhuma violação de CSP com `bash scripts/verify.sh`.

Nada da U2 ou da U3 é necessário para isso.

## Assumptions & Open Questions

None.
