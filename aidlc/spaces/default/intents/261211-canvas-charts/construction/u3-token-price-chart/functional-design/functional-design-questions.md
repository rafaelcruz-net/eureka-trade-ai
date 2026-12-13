# Desenho funcional — U3 `u3-token-price-chart` — Perguntas

Base:
- `inception/units-generation/unit-of-work.md` (U3) e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US3.1, US3.2, US4.5 e as partes da U3 em US4.2 e US4.3);
- `inception/requirements-analysis/requirements.md` (FR3.1 a FR3.5, FR4.1 a FR4.4, FR5.1, NFR1, NFR2, NFR5 a NFR12);
- `inception/domain-design/components.md` (`MarketPriceHistory`, `ChartSeriesScheduler`, `ScannerApi`, `TokenDetailPriceChart`, `ChartKit`, `ChartsLoadScenario`) e `decisions.md` (ADR-002, ADR-003, ADR-005);
- `inception/contract-design/contract-summary.md` (C4, C5, C6 e C7);
- `inception/refined-mockups/` (M3 e o `LineChart` e o `PeriodToggle` do `interaction-spec.md`);
- o que a U1 já entregou (`SeriesPass`, `PassOutcome` e `ChartSeriesScheduler` em `shared.scheduling`, o padrão da passada com métricas e limpeza em lotes, o `LineChart`, o `PeriodToggle` e a geometria pura do gráfico) e o que a U2 já entregou (`PriceHistoryQuery` em `marketdata.api`, a regra da amostra válida BR1.1, a única regra de direção em `TrendDirections`, `JdbcPriceHistoryQuery`);
- no código, o painel de detalhe de hoje (`AssessmentPanel` em `apps/web/src/features/scanner`), a limpeza de 24 h das amostras (`MarketHistoryCleanup`, às `hh:07`) e o spec `e2e/u4-discovery`, que já abre o painel e roda no `verify.sh`.

Já decidido: o ponto horário é a última amostra válida da hora UTC (regra BR1.1 da U2, entre todas as fontes válidas, com o empate de instante para a fonte de menor identificador, como na tendência), e a hora sem amostra válida grava `UNKNOWN`; a passada grava só os tokens da lista do scanner no momento (A-02), com a chave única por token e hora, na primeira passada a partir de `hh+1:05` UTC; ela é uma `SeriesPass` própria do `marketdata` (`HourlyPricePass`), registrada no `ChartSeriesScheduler` sem mudar o agendador, com o próprio ShedLock, sem thread nova e sem mexer nos pools que a U1 já subiu (32 e 40); a falha vira `failed=true` com log e métrica, sem derrubar a passada do P&L; a limpeza de 7 dias roda em lotes dentro da passada; as métricas seguem o padrão da U1 (execuções por resultado, duração, pontos `KNOWN` e `UNKNOWN`, linhas apagadas), com os nomes finais no desenho não funcional; nenhuma chamada nova à CoinGecko; as janelas são 1h (12 baldes de 5 min) e 4h (48 baldes de 5 min), das amostras, e 1D (24 horas), da tabela horária; os motivos do `UNKNOWN` são `NO_SAMPLE`, `NOT_RECORDED` e `BEFORE_HISTORY`, e `firstPointAt` só vem quando há ponto; a direção usa a mesma função `TrendDirections` da U2 sobre o primeiro e o último ponto `KNOWN` da janela; a rota é `GET /api/v1/tokens/{chain}/{mint}/price-history?window=1h|4h|1D`, com `404 TOKEN_NOT_FOUND` para token sem registro (o `series` vazio do C6), `200` com lacunas para token conhecido fora da lista e `400 VALIDATION_FAILED` sem ecoar o valor, escopo `GLOBAL` no registro de rotas, aceite dos termos e o mesmo limite de leitura do scanner; o `series` entra de forma aditiva no `PriceHistoryQuery`; o preço trafega em decimal exato como texto; o preço horário é dado de mercado, sem conta nem dado pessoal, então a política de privacidade não muda; no `apps/web`, o gráfico entra no painel de detalhe de hoje, abaixo do topo, abre no 1h com os botões 1h, 4h e 1D (sem o 5m) no grupo "Intervalo" com `aria-pressed`, reaproveita o `LineChart` com os estados de M3 (com dado, parcial, lacuna, sem nenhum ponto com "Ainda não há histórico. O primeiro ponto aparece em até 5 minutos.", "Carregando o gráfico…" e o erro com "Tentar de novo", que repete só o gráfico), a altura do detalhe, os rótulos do eixo X de M3 e o nome acessível com o token, a janela e a direção; o `TOKEN_NOT_FOUND` mostra o texto de vazio, nunca um erro; trocar a janela descarta a resposta anterior; o preço atual e a variação de 24 h do topo vêm da linha do scanner já carregada (o C4 não traz preço), sem leitura nova, e a avaliação continua abaixo sem esperar o gráfico; o Esc e o foco do painel continuam como hoje; o cenário de carga ganha a rota de preço; os testes vêm antes do código no ponto horário, na série por janela e na limpeza. As perguntas abaixo são só o que falta para o comportamento.

## Q1. Se o worker ficar parado algumas horas, a passada grava as horas perdidas e onde termina o 1D?

As amostras de 5 min ficam 24 h no banco, então uma hora perdida ainda pode ser calculada com o mesmo valor que teria na hora certa. O NFR7 pede que uma hora já lida nunca mude, e o FR3.4 diz que o 1D termina "na última hora gravada".

A. A passada grava, da mais antiga para a mais nova, toda hora fechada depois da última hora gravada que ainda tem amostras (no máximo as 23 horas anteriores), cada hora inteira numa só transação; o 1D termina na hora mais recente da tabela. Uma hora só aparece no 1D depois de gravada para todos os tokens, então nunca é lida como lacuna e preenchida depois; a hora que ficou sem amostras no banco fica `NOT_RECORDED` para sempre (recomendada: o 1D fica sem buracos depois de uma parada curta, com o mesmo valor que teria na hora certa, e sem regra de relógio para ler a hora)
B. Como o P&L da U1: a passada tenta a hora `hh` só de `hh+1:05` a `hh+1:15`, em lotes; a hora fica legível a partir de `hh+1:20`, e o que faltou fica `NOT_RECORDED` para sempre, mesmo com amostras no banco
X. Other (please specify)

[Answer]: A

## Q2. Onde terminam as janelas 1h e 4h?

O balde de 5 min em que a pessoa está ainda pode não ter a amostra da coleta. Se ele entrar na janela, o fim da linha aparece muitas vezes como `unknown` e vira preço minutos depois.

A. No último balde de 5 min já fechado: os 12 (ou 48) baldes fechados mais recentes; o balde corrente nunca aparece, e um balde mostrado não muda; o último ponto fica até 5 min atrás do instante da leitura (recomendada: sem falso `unknown` no fim da linha e com a mesma ideia de "ponto lido não muda" do 1D)
B. No balde corrente, como a tendência termina no instante da leitura: ele aparece se a amostra já chegou e, sem amostra ainda, fica de fora (11 ou 47 pontos), nunca como `unknown`
X. Other (please specify)

[Answer]: A

## Q3. O gráfico do detalhe se atualiza sozinho enquanto o painel está aberto?

A lista do scanner se atualiza a cada 15 s, e a tendência é relida a cada 5 min (U2). No 1h e no 4h, um ponto novo nasce a cada 5 min; no 1D, a cada hora.

A. Sim: o gráfico relê a janela escolhida a cada 5 min enquanto o painel está aberto, além da abertura e da troca de janela; a releitura que falha mostra o erro só no gráfico, e uma resposta atrasada é descartada (recomendada: acompanha a cadência das amostras, a mesma da tendência, sem carga a cada 15 s)
B. Não: o gráfico só lê na abertura do painel e na troca de janela
C. Junto com a atualização de 15 s da lista do scanner
X. Other (please specify)

[Answer]: A

## Q4. Como o ponta a ponta confere o gráfico de preço, já que as linhas do `verify.sh` são do fundador?

No `verify.sh`, o banco nasce vazio: o 1h e o 4h ganham pontos conforme a coleta simulada roda, e o 1D quase sempre está sem ponto, a não ser que a execução atravesse um `hh+1:05`.

A. O spec `e2e/u4-discovery`, que já abre o painel de detalhe e roda no `verify.sh`, ganha as conferências: o grupo "Intervalo" com 1h, 4h e 1D e o `aria-pressed`, o topo com o preço e a variação antes do gráfico, o gráfico no 1h e no 1D nunca em erro (linha ou "Ainda não há histórico"), o nome acessível com o token e a janela e nenhuma violação de CSP com o painel aberto. Os valores conhecidos, as lacunas e os motivos ficam nos testes antes do código e no Jest (recomendada: prova a fatia no navegador sem spec novo, sem seeder e sem mudar o `verify.sh`; a lacuna no navegador já foi provada pelo `zz-pnl-chart` com o mesmo `LineChart`)
B. Como a U1: um seeder só do perfil de teste grava, na subida, as últimas 24 horas fechadas de preço de um token simulado, com uma hora `UNKNOWN` no meio, e um spec novo confere a linha e a lacuna no 1D; o fundador acrescenta o spec ao `verify.sh`
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a passada grava, da mais antiga para a mais nova, toda hora fechada depois da última hora gravada que ainda tem amostras (no máximo as 23 horas anteriores), cada hora inteira numa só transação; o 1D termina na hora mais recente da tabela, então uma hora nunca é lida como lacuna e preenchida depois; a hora que ficou sem amostras no banco fica `NOT_RECORDED` para sempre.
- Q2: as janelas 1h e 4h terminam no último balde de 5 min já fechado (os 12 ou 48 baldes fechados mais recentes); o balde corrente nunca aparece e um balde mostrado não muda.
- Q3: o gráfico relê a janela escolhida a cada 5 min enquanto o painel está aberto, além da abertura e da troca de janela; a releitura que falha mostra o erro só no gráfico, e uma resposta atrasada é descartada.
- Q4: o spec `e2e/u4-discovery`, que já abre o painel de detalhe e roda no `verify.sh`, ganha as conferências do grupo "Intervalo" com o `aria-pressed`, do preço e da variação antes do gráfico, do gráfico no 1h e no 1D nunca em erro, do nome acessível e de nenhuma violação de CSP; os valores conhecidos, as lacunas e os motivos ficam nos testes antes do código e no Jest; sem spec novo, sem seeder e sem mudar o `verify.sh`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
