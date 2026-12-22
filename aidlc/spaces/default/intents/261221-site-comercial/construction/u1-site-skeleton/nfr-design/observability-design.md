# Desenho de observabilidade: U1 `u1-site-skeleton`

Fontes: `observability-requirements.md`, `reliability-requirements.md` NFR8.1, `functional-spec.md` F3 e F5, `rules.md` BR2.7 e BR2.8, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## OD-1. Resultados da rota

`waitlist_requests_total{outcome}` conta cada chamada com a trava ligada, uma vez, no filtro de SD-1, depois que o resto da cadeia termina.

| `outcome` | Quando |
|---|---|
| `accepted` | `202`, novo ou repetido |
| `ip_limit` | `429` |
| `mode` | `403` da guarda de modo |
| `key` | `400` antes de a requisição chegar ao controlador, fora o tamanho do corpo |
| `format` | tamanho do corpo e demais `4xx` |
| `failure` | `5xx` ou exceção |

Todos os rótulos nascem com zero na partida. Uma chamada recusada pelo CORS, pela grafia do caminho ou pela trava não conta.

## OD-2. Total do dia

`waitlist_new_requests_today` mostra o total do dia UTC atual. Uma tarefa a cada 5 minutos lê a linha do dia e guarda o valor; a leitura da métrica só devolve o valor guardado. Um dia sem linha vale zero. Se a leitura falha, a métrica deixa de ter valor, em vez de repetir um número velho.

## OD-3. Limpeza

- `waitlist_purge_runs_total{result}`, com `success` e `failure`.
- `waitlist_purged_total`, com os pedidos apagados.
- `waitlist_purge_last_success_seconds`, o instante do último sucesso. Antes do primeiro, vale o instante da partida.

## OD-4. Log

Uma linha por chamada contada e uma por rodada de limpeza, no formato estruturado e com a correlação de hoje. A linha da rota traz modelo da rota, `outcome` e duração; a da limpeza, quantidade, lotes e duração. Aceito é `INFO`, recusa por limite é `WARN`, falha é `ERROR` só com o código do erro.

O site não manda métrica nem erro a servidor algum. Não há rastreamento distribuído novo: a requisição passa por um processo e pelo banco.

## OD-5. Alertas

Arquivo `infra/observability/waitlist-alerts.yml`:

| Alerta | Condição | Gravidade | O que fazer |
|---|---|---|---|
| `WaitlistIpLimitHigh` | mais de 100 `ip_limit` em 1 hora | média | ver se é abuso; se for, desligar a trava |
| `WaitlistNewRequestsHigh` | total do dia acima de 100 | média | conferir a lista; se for abuso, desligar a trava |
| `WaitlistPurgeStale` | mais de 3 horas desde o último sucesso, ou métrica ausente por 3 horas | média | ver o log da limpeza; o prazo de 90 dias corre |
| `WaitlistRouteFailing` | 5 ou mais `failure` em 1 hora | média | ver o banco e o log da rota |

O último responde à revisão dos requisitos: a rota tem pouco tráfego, e o alarme de 5xx da API inteira não a enxergaria. A queda da API inteira continua com os alarmes dela. Com mais de um processo, as contagens somam e os instantes usam o maior valor.

O `ci` confere só os arquivos de alerta de uma lista fixa. O texto pronto para o responsável acrescenta `waitlist-alerts` a ela. O teste de regras fica em `infra/observability/tests/` e roda à mão com `promtool test rules`, como os de hoje, com o resultado no resumo da Unit. Ele confere, para cada alerta, um caso que dispara e um logo abaixo do limiar. Os quatro vão por e-mail ao fundador, o único plantonista.

## OD-6. Indicadores

| Indicador | Conta | Meta |
|---|---|---|
| Rota disponível | 1 menos `failure` dividido por todos os resultados, em 30 dias corridos | 99,5% |
| Limpeza em dia | tempo sem o alerta `WaitlistPurgeStale`, em 30 dias corridos | 100%, fora de incidente |

O primeiro não vê a API fora do ar; esse tempo é contado pela disponibilidade da API. Com menos de 200 chamadas no período, uma única falha já passa da meta, e o número é lido como contagem.

## Fora desta Unit

Os alarmes equivalentes no CloudWatch são da U5. Não há painel novo.
