# Requisitos não funcionais — U3 `u3-token-price-chart` — Perguntas

Base:
- `construction/u3-token-price-chart/functional-design/` (functional-spec, rules, entities, frontend-components), inclusive as duas pendências de `rules.md` (`## Assumptions & Open Questions`): o tamanho da transação de uma hora e o alarme da falha da passada;
- `inception/requirements-analysis/requirements.md` (NFR1 a NFR13);
- `inception/contract-design/contract-summary.md` (C4, C5 e C6);
- `construction/u1-pnl-chart/nfr-requirements/` (o padrão da passada: ShedLock, pools, métricas `charts_pass_*`, idempotência, limpeza em lotes);
- `construction/u2-scanner-trend/nfr-requirements/` (o padrão da leitura: `statement_timeout`, limite do scanner, métricas de leitura, `EXPLAIN`);
- o código de hoje: a tabela `observation_sample` com os índices `observation_sample_lookup_idx` (`chain, mint, field, observed_at`) e `observation_sample_observed_idx` (`observed_at`), a limpeza de 24 h e o limite de 5 000 tokens por coleta.

Já decidido: p95 ≤ 1 s na rota de preço nas três janelas com 20 pessoas e cada contêiner abaixo de 900 MB no cenário de carga das séries, com as pausas do GC, o heap e a duração da passada do preço horário (inclusive uma recuperação de 23 horas) no relatório, sem portão (NFR1, BR6.3); decimal exato do banco ao contrato, nunca ponto flutuante (NFR2, BR3.7); nenhuma chamada nova à CoinGecko, a passada só lê as amostras do banco (NFR6, BR1.7); 7 dias de retenção, no máximo 168 pontos por token e 840 000 linhas com 5 000 tokens, sem recurso AWS novo, fora do catálogo de dados pessoais (NFR5, NFR13, BR2.1 a BR2.3); a rota é GLOBAL, sem dado de conta, exige sessão e termos e conta no mesmo limite do scanner (`ScannerRateLimitFilter`, 60 por minuto por pessoa) com `429 RATE_LIMITED` (NFR4, BR4.3); o prazo da consulta da série é o mesmo `statement_timeout` de 2 s da leitura da tendência da U2, na propriedade já validada pela `RuntimeSettingsGuard`, com `503 SERVICE_UNAVAILABLE` sem repetir (BR4.4; U2 NFR1.12); a leitura da série é barata no índice de hoje (no 1h e no 4h, até 48 baldes de amostras de um token só; no 1D, 24 linhas da tabela nova pela chave única token e hora), conferida por um teste com `EXPLAIN` no Testcontainers, como o NFR1.4 da U1; a passada é a segunda `SeriesPass` do `ChartSeriesScheduler`, com o próprio ShedLock (`lockAtMostFor` de 4 min 30 s, como a U1), sem mudar o agendador, sem thread nova e sem mexer nos pools (32 e 40) (C5, BR6.4); a gravação de um par token e hora que já existe não faz nada (`ON CONFLICT DO NOTHING`), e a passada nunca lança exceção para o agendador (BR1.6, BR1.8); a limpeza apaga em lotes, uma transação por lote, depois da gravação (BR2.1); as métricas da passada seguem o padrão `charts_pass_*` da U1 com `pass="price"` (execuções por resultado, duração, pontos `KNOWN` e `UNKNOWN`, linhas apagadas), e a leitura ganha o contador por resultado no padrão de `scanner_trend_reads_total`, só com enums nos rótulos, nunca o token nem a conta (NFR8, BR6.1); o log da falha leva o nome da passada e a classe da exceção, sem dado pessoal (BR6.1); sem pacote novo de produção nos dois lados, sem `style`, sem violação de CSP, contraste nos dois temas e 360 px (NFR9 a NFR11, BR5.6, BR5.8); o teste antes do código no ponto horário, na série por janela e na limpeza (NFR12). Ficaram as duas pendências que o desenho funcional deixou para este estágio.

## Q1. Como a hora inteira (até cerca de 5 000 tokens) é gravada sem uma transação longa demais?

A regra BR1.5 exige que uma hora entre na tabela inteira ou não entre, numa só transação, e uma recuperação de 23 horas faz até 23 dessas transações seguidas. Com 5 000 tokens e uma amostra a cada 5 min por fonte, uma hora tem de 60 000 (uma fonte, mainnet) a 120 000 (duas fontes simuladas, ambiente local) amostras, e o índice `observation_sample_observed_idx` acha as amostras da hora sem varrer a tabela. Gravar token por token, com 5 000 instruções por hora, deixaria a transação longa e a recuperação perto do limite de 5 min do C5. A escolha da última amostra de cada token pode ser feita no próprio banco. Se uma recuperação passar do tempo da trava, uma segunda instância poderia começar no meio; a chave única impede duplicata, mas a ordem das horas ficaria disputada.

A. Uma única instrução `INSERT … SELECT` por hora, com a escolha da última amostra válida de cada token feita no banco (empate pela menor fonte) e `ON CONFLICT DO NOTHING`, a hora inteira numa transação curta com `lock_timeout` de 1 s, como a gravação da U1; mais um orçamento de tempo da passada de 4 min: ao passar dele, a passada não começa hora nova e deixa as seguintes para a próxima passada, na mesma ordem, sem marcar falha. Um teste de integração com `EXPLAIN` confere o uso do índice, e a duração de uma hora e de uma recuperação de 23 horas com 5 000 tokens entra no relatório do cenário de carga (recomendada: mantém "a hora entra inteira" com uma transação curta, nunca deixa a passada passar da trava e não precisa de tabela nem de estado novos)
B. A hora inteira numa só transação, mas gravada em lotes de 500 tokens (várias instruções dentro da mesma transação), sem orçamento de tempo; a duração vai ao relatório
C. Várias transações por hora (uma por lote de tokens), com uma tabela de controle que marca a hora como completa só no fim; a leitura do 1D passa a considerar só as horas marcadas completas
X. Other (please specify)

[Answer]: A

## Q2. Que alarme avisa que a passada do preço horário está falhando ou parada?

Pela regra BR1.8, uma hora que falha sempre trava as seguintes até sair da faixa de 23 horas, e nesse tempo o 1D fica parado na última hora gravada, sem erro na tela (as horas faltantes aparecem como lacuna). A métrica de falha sozinha mostra uma passada com problema, mas não mostra uma passada que nem roda nem quanto o 1D ficou para trás. A regra do projeto lê as métricas a cada 120 s; um alarme que dispara com dado ausente usa janela de 240 s (duas leituras), e os demais pelo menos 180 s. Os alarmes dos jobs novos entram nas regras de `infra/observability/` e no CloudWatch nos estágios de operação deste intent (`team.md`, Deployment).

A. Três alarmes, no padrão da U1: (1) falha repetida: `charts_pass_runs_total{pass="price",result="failed"}` subiu em duas passadas seguidas (10 min); (2) passada sem execução: nenhum `result="ok"` do `pass="price"` em 15 min; (3) 1D atrasado: um medidor novo com a idade da hora mais recente gravada (`agora − (L + 1 h)`), alarme acima de 2 h por 240 s. O medidor pega a hora que falha sempre e a passada parada, mesmo quando as passadas não contam falha (recomendada: cobre os três jeitos de o gráfico do 1D ficar velho sem a tela dizer, com um rótulo só e as janelas da regra do projeto)
B. Só o alarme de falha repetida, sobre o contador que já existe
C. Só o medidor de atraso do 1D, com o alarme acima de 2 h por 240 s
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: cada hora é gravada por uma única instrução `INSERT … SELECT`, com a escolha da última amostra válida de cada token feita no banco (empate pela menor fonte) e `ON CONFLICT DO NOTHING`, numa transação curta com `lock_timeout` de 1 s; a passada tem orçamento de 4 min e, passado esse tempo, não começa hora nova e deixa as seguintes para a próxima passada, na mesma ordem, sem marcar falha; um teste de integração com `EXPLAIN` confere o uso do índice, e a duração de uma hora e de uma recuperação de 23 horas com 5 000 tokens entra no relatório do cenário de carga.
- Q2: três alarmes no padrão da U1: falha em duas passadas seguidas (10 min); nenhuma passada `ok` do preço em 15 min; e um medidor novo com a idade da hora mais recente gravada, com alarme acima de 2 h por 240 s; as regras entram em `infra/observability/` e no CloudWatch nos estágios de operação deste intent.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
