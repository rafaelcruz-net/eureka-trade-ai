# Desenho de observabilidade — U2 `u2-scanner-trend`

Base:
- `nfr-requirements/observability-requirements.md` (NFR8.1 a NFR8.8);
- `functional-design/entities.md` (`PriceChange`, `TokenTrend`);
- `nfr-design-questions.md` (onde cada métrica é contada; nomes finais);
- as métricas Micrometer e o log estruturado de hoje (o `scanner_rate_limited_total` do `ScannerRateLimitFilter`, o `http_server_requests` do Actuator e o `charts_series_reads_total` da U1);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s, janelas dos alarmes).

## Métricas (Micrometer, nomes finais)

| ID | Nome | Tipo | Rótulos | Onde é contada |
|---|---|---|---|---|
| NFR8.1 | `scanner_trend_reads_total` | contador | `outcome="ok\|rate_limited\|invalid\|error"` | `rate_limited` no `ScannerRateLimitFilter`, só quando o caminho é o da tendência; `invalid` na validação; `ok` e `error` no controlador da rota |
| NFR8.2 | `scanner_change24h_total` | contador, uma unidade por linha entregue | `status="KNOWN\|UNKNOWN"`, `reason="NONE\|NO_CURRENT_PRICE\|NO_REFERENCE\|NON_POSITIVE_REFERENCE"` | `scanner`, no momento da entrega da página da lista; `reason="NONE"` para `KNOWN` |
| NFR8.3 | `scanner_trend_directions_total` | contador, uma unidade por item entregue | `direction="UP\|DOWN\|FLAT\|INSUFFICIENT"` | `scanner`, no momento da entrega da resposta da tendência |
| NFR8.4 | `http_server_requests` (já existe) | temporizador | os de hoje; o `uri` é o modelo do endereço, sem a query | Actuator |

- **Rótulos só de enum:** nenhum rótulo leva o token, o mint, a lista pedida nem a conta, para não estourar a cardinalidade nem expor dado.
- **Latência:** o p95 por rota sai de `http_server_requests`, sem métrica nova.
- **Limite:** o `scanner_rate_limited_total{route="scanner"}` de hoje continua e passa a contar também a tendência, porque as duas rotas dividem o grupo; o `scanner_trend_reads_total{outcome="rate_limited"}` separa a parte da tendência.
- **Leitura:** o CloudWatch Agent lê as métricas a cada 120 s, como hoje.

## Log estruturado (NFR8.5, NFR8.6)

- **Falha da tendência:** uma linha `WARN`, `event=scanner_trend_read_failed`, com `reason="timeout"` (SQLState `57014`) ou `reason="database"`, a classe da exceção e o `correlationId`. A linha não leva a lista de tokens recebida, nem SQL, nem identificador de conta, nem dado pessoal.
- **Falha da lista:** mantém o registro de hoje; a consulta da referência da variação usa o mesmo caminho de erro da lista.
- **Sem linha a mais:** um `400` de validação e um `429` não geram linha além da contagem de NFR8.1 (o `INFO` de hoje do filtro para o `429` continua, só com o nome do grupo).
- **Correlação:** o log segue o formato estruturado de hoje, com o `correlationId` da requisição no MDC.

## Alarme candidato para a etapa de observabilidade (NFR8.7)

| Alarme | Condição | Janela |
|---|---|---|
| Razão `NO_REFERENCE` alta | `scanner_change24h_total{reason="NO_REFERENCE"}` sobre o total de `scanner_change24h_total` acima de 50% | 1 hora seguida, em períodos de pelo menos 180 s; avaliado só 24 h depois de uma implantação, porque antes disso a referência ainda não existe |

Com a CoinGecko real, essa razão alta indica que a coleta de 5 min ou a limpeza de 24 h falhou, o que a tela só mostra como selo neutro. O alarme fica só descrito; a publicação e o roteiro são da etapa de observabilidade, sem publicação neste intent. Com dado ausente, a janela segue a regra do projeto (pelo menos 240 s, duas leituras).

## SLI e SLO candidatos (NFR8.8)

- **SLI:** `ok / (ok + error)` em `scanner_trend_reads_total`; o `429` e o `400` ficam fora, porque não são falha do serviço.
- **SLO candidato:** 99% em 30 dias corridos, confirmado na etapa de observabilidade.

## Painel

- A etapa de observabilidade monta um widget com `scanner_trend_reads_total` por resultado, a razão de `NO_REFERENCE` e o p95 das duas rotas do scanner, ao lado dos de hoje. Não há painel novo neste intent.

## Assumptions & Open Questions

None.
