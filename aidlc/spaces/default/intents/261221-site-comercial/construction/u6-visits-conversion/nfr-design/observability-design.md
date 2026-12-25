# Desenho de observabilidade: U6 `u6-visits-conversion`

Fontes: `observability-requirements.md`, `reliability-requirements.md` NFR8.1, `functional-spec.md` F2, `security-design.md`, `contract-summary.md` C2 e `nfr-design-questions.md`.

## OD-1. Resultados da rota

`site_visits_total{outcome}` conta cada chamada uma vez, no filtro de SD-1, depois que o resto da cadeia termina.

| `outcome` | Quando |
|---|---|
| `counted` | `204`, visita somada |
| `robot` | `204`, robô declarado |
| `ip_limit` | `429` |
| `body` | `400` por corpo |
| `mode` | `403` por modo no endereço |
| `key` | `400` da chave de repetição |
| `failure` | `5xx`, exceção ou resposta que a rota não prevê |

O controlador diz ao filtro se somou ou se era robô. Todos os rótulos nascem com zero na partida. Uma chamada recusada pelo CORS ou pela grafia do caminho não conta.

## OD-2. Log

Uma linha por chamada contada em OD-1, no formato de hoje: modelo da rota, `outcome`, duração e correlação. Limite é `WARN`, falha é `ERROR` só com o código de estado do banco, o resto é `INFO`.

## OD-3. Alertas

Arquivo novo `infra/observability/site-visits-alerts.yml`:

| Alerta | Condição | Gravidade | O que fazer |
|---|---|---|---|
| `SiteVisitsIpLimitHigh` | mais de 100 `ip_limit` em 1 hora | média | ver se é abuso; os números do período ficam suspeitos |
| `SiteVisitsRouteFailing` | 5 ou mais `failure` em 1 hora | média | ver o banco e o log da rota; as visitas desse tempo se perderam |

O teste das regras roda à mão com `promtool test rules`: para cada alerta, um caso que dispara e um logo abaixo do limiar. O `ci` confere só uma lista fixa de arquivos de alerta, então o texto pronto para o responsável acrescenta o novo.

No CloudWatch, a métrica entra na lista permitida com o rótulo `outcome`, e dois alarmes usam os mesmos limiares e janelas, com dado ausente sem disparar. Um teste de paridade compara os dois arquivos. O runbook do site ganha os dois alertas.

## OD-4. Indicador

| Indicador | Conta | Meta |
|---|---|---|
| Rota da contagem disponível | 1 menos `failure` dividido por todos os resultados, em 30 dias corridos | 99,5% |

É uma consulta à mão. Ele não vê a API fora do ar, tempo que a disponibilidade da API já conta.
