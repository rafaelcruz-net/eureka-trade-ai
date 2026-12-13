# Observabilidade — U2 `u2-scanner-trend`

Base:
- `inception/requirements-analysis/requirements.md` (NFR8);
- `construction/u2-scanner-trend/functional-design/entities.md` (`PriceChange`, `TokenTrend`) e `rules.md` (BR1.2 a BR1.5, BR2.2, BR3.1, BR3.3);
- `construction/u1-pnl-chart/nfr-requirements/observability-requirements.md` (o padrão de `charts_series_reads_total`);
- a métrica HTTP de hoje do Actuator (`http_server_requests`, por endereço e por resposta);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s, janelas dos alarmes);
- `nfr-requirements-questions.md` (Q3).

## Métricas

| ID | Métrica (proposta; nome final no desenho não funcional) | Tipo | Rótulos |
|---|---|---|---|
| NFR8.1 | `scanner_trend_reads_total` | contador | `outcome` (`ok`, `rate_limited`, `invalid`, `error`) |
| NFR8.2 | `scanner_change24h_total` | contador, uma unidade por variação entregue numa linha da lista | `status` (`KNOWN`, `UNKNOWN`), `reason` (`NONE`, `NO_CURRENT_PRICE`, `NO_REFERENCE`, `NON_POSITIVE_REFERENCE`) |
| NFR8.3 | `scanner_trend_directions_total` | contador, uma unidade por tendência entregue | `direction` (`UP`, `DOWN`, `FLAT`, `INSUFFICIENT`) |
| NFR8.4 | `http_server_requests` (já existe) | temporizador | o de hoje: o `uri` é o modelo do endereço, sem a query, então a lista de tokens nunca vira rótulo |

Os rótulos são só esses enums: nunca o token, o mint, a lista pedida nem a conta [Q3]. A latência por rota (p95 de NFR1.1 e NFR1.2) sai de NFR8.4, sem métrica nova.

## Log

- **NFR8.5:** um estouro do tempo máximo ou uma falha do banco na tendência registra uma linha `WARN` com o motivo e o `correlationId`; uma falha do banco na lista mantém o registro de hoje. Nenhuma linha leva a lista de tokens recebida, o valor de um item inválido, identificador de conta nem dado pessoal (NFR13.1). Um `400` de validação e um `429` não geram linha além da contagem de NFR8.1.
- **NFR8.6:** o log segue o formato estruturado de hoje, com o `correlationId` da requisição.

## Alarme candidato (para a etapa de observabilidade, sem publicação neste intent)

- **NFR8.7:** razão `NO_REFERENCE` alta: a fração de `scanner_change24h_total{reason="NO_REFERENCE"}` sobre o total entregue acima de 50% por 1 hora, avaliada só a partir de 24 h depois de uma implantação (antes disso a referência ainda não existe). Com a CoinGecko real, essa razão alta indica que a coleta de 5 min ou a limpeza de 24 h falhou, o que a tela só mostra como selo neutro. Segue as janelas da regra do projeto (leitura a cada 120 s; com dado ausente, janela de 240 s; os demais, pelo menos 180 s). Fica só descrito; a publicação é da etapa de observabilidade [Q3].

## SLI e SLO

- **NFR8.8:** são candidatos, a confirmar na etapa de observabilidade:
  - **SLI:** `ok / (ok + error)` em `scanner_trend_reads_total` (o `429` e o `400` ficam fora, porque não são falha do serviço);
  - **SLO candidato:** 99% em 30 dias corridos.

## Assumptions & Open Questions

- [assumption] Os nomes finais das métricas, o limiar de 50% do alarme candidato e o SLO são fixados no desenho não funcional e na etapa de observabilidade, sem mudar o que é medido.
