# Especificação funcional — U3 `u3-token-price-chart`

Base:
- `entities.md` e `rules.md` desta pasta (fonte da verdade do dado e das regras);
- `inception/user-stories/stories.md`: US3.1, US3.2 e US4.5, e as partes da U3 em US4.2 (métricas da passada de preço) e US4.3 (rota de preço no cenário de carga);
- `inception/contract-design/contract-summary.md` (C4, C5, C6 e C7);
- `inception/refined-mockups/` (M3, `LineChart` e `PeriodToggle` do `interaction-spec.md`);
- `functional-design-questions.md` ("Já decidido", Q1 a Q4).

A Unit grava o preço de fechamento de cada hora dos tokens da lista do scanner, numa tabela horária própria do `marketdata`, a partir das amostras de 5 min que já existem. Também entrega a série de preço de um token em 1h, 4h e 1D e mostra essa série no painel de detalhe do scanner. A passada nova (`HourlyPricePass`) é a segunda `SeriesPass` do `ChartSeriesScheduler` da U1: ela entra sem mudar o agendador, sem thread nova e sem mexer nos pools (32 e 40). A série é montada no `marketdata` (`PriceHistoryQuery.series`, acréscimo aditivo ao C6), e o `scanner` a serve pela rota nova do C4.

## Fluxos

### F1 — Passada do preço horário (worker, a cada 5 min)

1. O `ChartSeriesScheduler` chama as passadas registradas em ordem fixa: primeiro a do P&L (U1), depois a do preço horário (BR6.4, C5).
2. A passada pega o próprio ShedLock. Se outra instância tem o lock, devolve logo sem gravar nada.
3. Com o `agora` do relógio injetável, calcula a hora corrente `C` e lê `L`, a hora mais recente da tabela horária.
4. Calcula as horas graváveis: de `max(L + 1 h, C − 23 h)` até a última hora `H` com `H + 1 h 5 min ≤ agora`. Com a tabela vazia, a faixa começa em `C − 23 h` (BR1.5). Sem hora gravável, vai para o passo 7.
5. Lê os tokens da lista do scanner no instante da passada, pelo critério de pertença da lista, sem os filtros da pessoa (BR1.4).
6. Para cada hora gravável, da mais antiga para a mais nova, numa só transação por hora:
   1. para cada token, toma a última amostra válida da hora `[H, H + 1 h)`, entre todas as fontes válidas, com o empate de instante para a fonte de menor identificador (BR1.1, BR1.2);
   2. grava `KNOWN` com o preço da amostra, ou `UNKNOWN` sem preço quando a hora não tem amostra válida (BR1.3);
   3. a gravação de um par (token, hora) que já existe não faz nada (BR1.6);
   4. se a transação da hora falha, ela é desfeita, as horas seguintes ficam para a próxima passada e a passada marca `failed=true` (BR1.8).
7. Roda a limpeza: apaga em lotes, uma transação por lote, os pontos com `hourStart < agora − 7 dias` (BR2.1). Ela roda mesmo depois de uma falha no passo 6.
8. Devolve o `PassOutcome` com a duração, os pontos `KNOWN` e `UNKNOWN` gravados, as linhas apagadas e `failed`. A passada publica as métricas e, em caso de falha, registra no log o nome da passada e o motivo, sem dado pessoal (BR6.1). Ela nunca lança exceção para o agendador, então a passada do P&L não é afetada (BR1.8).

### F2 — Série de preço de um token (`PriceHistoryQuery.series`)

1. Recebe o token, a janela e o `agora` do relógio injetável.
2. Se o token não tem registro, devolve vazio, o que leva ao `404 TOKEN_NOT_FOUND` na rota (BR4.2).
3. **1h e 4h** (BR3.1 a BR3.3):
   1. o último balde é `piso5(agora) − 5 min`, e a série volta 12 baldes no 1h ou 48 no 4h (BR3.2);
   2. cada balde vale a última amostra válida dele, entre as fontes válidas, com o empate para a fonte de menor identificador;
   3. um balde sem amostra válida é `UNKNOWN(NO_SAMPLE)`;
   4. os baldes anteriores à amostra válida mais antiga do token ainda no banco são `UNKNOWN(BEFORE_HISTORY)`.
4. **1D** (BR3.4):
   1. as 24 horas terminam em `L`, a hora mais recente da tabela;
   2. uma hora com ponto `KNOWN` vale o preço gravado;
   3. uma hora com ponto `UNKNOWN` é `UNKNOWN(NO_SAMPLE)`;
   4. uma hora sem ponto antes do primeiro ponto do token é `UNKNOWN(BEFORE_HISTORY)`;
   5. uma hora sem ponto a partir do primeiro ponto do token é `UNKNOWN(NOT_RECORDED)`.
5. `firstPointAt` é o `at` do primeiro ponto `KNOWN` da janela, ausente sem ponto `KNOWN` (BR3.5).
6. A direção vem da `TrendDirections` da U2, aplicada ao primeiro e ao último ponto `KNOWN` (BR3.6).
7. Os preços saem em decimal exato, e cada ponto ausente é o tipo selado `Unknown` com motivo (BR3.7).

### F3 — Rota `GET /api/v1/tokens/{chain}/{mint}/price-history?window=`

1. Confere a sessão, o aceite dos termos e o limite de leitura do scanner. As respostas são 401, 403 `TERMS_REACCEPTANCE_REQUIRED` e 429 `RATE_LIMITED`, e a rota tem escopo `GLOBAL` no registro de rotas (BR4.3).
2. Valida `window` (só 1h, 4h e 1D), `chain` e `mint`. Fora disso, 400 `VALIDATION_FAILED` sem ecoar o valor (BR4.1).
3. Chama `PriceHistoryQuery.series` (BR4.5):
   - vazio dá 404 `TOKEN_NOT_FOUND` (BR4.2);
   - uma série, inclusive a de um token fora da lista, dá 200 com `window`, `bucket`, `firstPointAt` quando existe, `direction` e `points` (C4);
   - uma falha de banco ou o prazo da consulta dá 503 `SERVICE_UNAVAILABLE`, nunca uma série `UNKNOWN` (BR4.4).

### F4 — Gráfico no painel de detalhe (`apps/web`)

1. A pessoa escolhe uma linha do scanner, e o painel de detalhe abre como hoje.
2. O topo mostra o preço atual e a variação de 24 h da linha já carregada, sem leitura nova (BR5.2). A avaliação começa a carregar como hoje e não espera o gráfico.
3. O gráfico abre no 1h, em "Carregando o gráfico…", e pede a série (BR5.1, BR5.3).
4. Na resposta, mostra `ready`, `partial`, `gap` ou `empty`, pela ordem total de BR5.3 (ver "Estados do gráfico do detalhe"). O `TOKEN_NOT_FOUND` também dá `empty`, nunca erro (BR5.3). O nome acessível traz o token, a janela e a direção (BR5.5).
5. Ao escolher outro botão do grupo "Intervalo", o gráfico volta ao carregamento, pede a nova janela e descarta a resposta da anterior (BR5.4).
6. A cada 5 min com o painel aberto, relê a janela escolhida e mantém o gráfico na tela até a resposta. Uma resposta atrasada é descartada (BR5.4).
7. Na falha, mostra o selo de erro com "Não foi possível carregar o gráfico de preço." e "Tentar de novo". O botão repete só o gráfico. O topo e a avaliação continuam na tela (BR5.3).
8. O Esc e o "Fechar" fecham o painel como hoje, e fechar cancela o relógio de 5 min (BR5.4, BR5.8).

## Ciclo de vida de uma hora na tabela horária

```mermaid
stateDiagram-v2
  [*] --> aberta: hora H começa
  aberta --> fechada: H + 1 h
  fechada --> gravavel: H + 1 h 5 min e H maior que L
  gravavel --> gravada_known: passada com amostra válida
  gravavel --> gravada_unknown: passada sem amostra válida
  gravavel --> perdida: H fica antes de C menos 23 h sem ser gravada
  gravada_known --> apagada: hourStart antes de agora menos 7 dias
  gravada_unknown --> apagada: hourStart antes de agora menos 7 dias
  perdida --> [*]
  apagada --> [*]
```

Texto alternativo: a hora começa aberta e fecha uma hora depois. A partir de `H + 1 h 5 min`, se ainda não houver hora mais recente gravada, ela fica gravável. A primeira passada que roda a grava, para todos os tokens da lista, como `KNOWN` ou `UNKNOWN`, numa só transação. Se ela sair da faixa das últimas 23 horas sem ser gravada, fica perdida e é lida no 1D como `NOT_RECORDED` para sempre. Um ponto gravado nunca muda e é apagado pela limpeza quando passa de 7 dias.

## Estados do gráfico do detalhe

```mermaid
stateDiagram-v2
  [*] --> loading: painel aberto no 1h
  loading --> error: 2 falha da leitura
  loading --> empty: 3 e 4 TOKEN_NOT_FOUND ou nenhum KNOWN
  loading --> gap: 5 UNKNOWN depois do primeiro KNOWN ou inicial sem BEFORE_HISTORY
  loading --> partial: 6 inicial só BEFORE_HISTORY e depois só KNOWN
  loading --> ready: 7 todos os pontos KNOWN
  error --> loading: Tentar de novo
  ready --> loading: troca de janela
  partial --> loading: troca de janela
  gap --> loading: troca de janela
  empty --> loading: troca de janela
  ready --> ready: releitura de 5 min
  partial --> partial: releitura de 5 min
  gap --> gap: releitura de 5 min
  empty --> empty: releitura de 5 min
  ready --> error: releitura falhou
  partial --> error: releitura falhou
  gap --> error: releitura falhou
  empty --> error: releitura falhou
```

Texto alternativo: o gráfico começa em carregamento quando o painel abre. Com a resposta, vai para erro, sem histórico, com lacuna, parcial ou pronto, nessa ordem de precedência (os números 2 a 7 dos rótulos são os casos de BR5.3; o caso 1 é o próprio carregamento). A troca de janela e o "Tentar de novo" voltam ao carregamento. A releitura de 5 min não passa pelo carregamento: o estado é recalculado com a resposta nova, que pode levar a qualquer estado de resposta, inclusive ao erro. O diagrama mostra só a volta ao mesmo estado e a ida ao erro, para não ficar ilegível.

| Estado | Área do gráfico | Leitor de tela |
|---|---|---|
| `loading` | "Carregando o gráfico…", com a altura fixa do detalhe | a mesma frase |
| `ready` | linha `--primary`, grade e rótulos HH:mm | nome com o token, a janela e a direção |
| `partial` | selo neutro do `unknown` e "histórico desde HH:mm", com a linha a partir do primeiro ponto (um só ponto `KNOWN` no fim vira o ponto isolado do `LineChart`) | o nome, o selo e o "histórico desde" |
| `gap` | linha interrompida, traço pontilhado `--unknown` entre dois pontos `KNOWN` (nas pontas não há traço, a linha só não chega à borda) e a legenda com o selo neutro; com trecho inicial `BEFORE_HISTORY`, também "histórico desde HH:mm" | o nome com o acréscimo de lacuna e a legenda |
| `empty` | no 1h e no 4h, "Ainda não há histórico. O primeiro ponto aparece até 10 minutos depois da primeira cotação do token."; no 1D, "Ainda não há histórico. O primeiro ponto aparece até 1 h 10 min depois da primeira cotação do token."; com os botões visíveis | a mesma frase |
| `error` | selo de erro, "Não foi possível carregar o gráfico de preço." e "Tentar de novo" | a frase e o botão |

Ordem de decisão (BR5.3), com `f` a posição do primeiro ponto `KNOWN`; o primeiro caso que vale ganha:

| # | Condição | Estado |
|---|---|---|
| 1 | pedido da abertura, da troca de janela ou do "Tentar de novo" sem resposta | `loading` |
| 2 | falha que não é 401 nem `TOKEN_NOT_FOUND`, inclusive na releitura de 5 min | `error` |
| 3 | resposta `TOKEN_NOT_FOUND` | `empty` |
| 4 | nenhum ponto `KNOWN` (sem `firstPointAt`) | `empty` |
| 5 | algum `UNKNOWN` depois de `f`, de qualquer motivo, ou algum `UNKNOWN` antes de `f` com motivo diferente de `BEFORE_HISTORY` | `gap` |
| 6 | pelo menos um ponto antes de `f`, todos `BEFORE_HISTORY`, e só `KNOWN` depois de `f` | `partial` |
| 7 | todos os pontos `KNOWN` | `ready` |

Exemplos para o teste da função `price-chart-view` (série de 12 pontos do 1h, salvo o 1D; `K` = `KNOWN`, `B` = `UNKNOWN(BEFORE_HISTORY)`, `N` = `UNKNOWN(NO_SAMPLE)`, `R` = `UNKNOWN(NOT_RECORDED)`, `X` = `UNKNOWN` com um motivo que a tela não conhece; `historySince` é o `at` do primeiro `K`):

| Série | Estado | Detalhes |
|---|---|---|
| 12 `K` | `ready` | sem `historySince`; direção da resposta |
| 4 `B`, 8 `K` | `partial` | `historySince` = 5º ponto |
| 11 `B`, 1 `K` (o último) | `partial` | ponto isolado, sem linha; `INSUFFICIENT`, "sem dados suficientes"; `historySince` = 12º ponto |
| 5 `K`, 2 `N`, 5 `K` | `gap` | traço pontilhado entre o 5º e o 8º ponto |
| 3 `B`, 4 `K`, 1 `N`, 4 `K` | `gap` | traço pontilhado; legenda com "histórico desde" (4º ponto) e a da lacuna |
| 10 `K`, 2 `N` (no fim) | `gap` | sem traço pontilhado; a linha termina no 10º ponto; acréscimo de lacuna no nome |
| 10 `B`, 1 `K`, 1 `N` | `gap` | ponto isolado; `INSUFFICIENT`; `historySince` = 11º ponto |
| 1 `K`, 11 `N` | `gap` | ponto isolado no 1º ponto; `INSUFFICIENT`; sem `historySince` |
| 2 `N`, 10 `K` | `gap` | trecho inicial sem `BEFORE_HISTORY`; sem traço; sem `historySince` |
| 1 `X`, 11 `K` | `gap` | motivo desconhecido vira lacuna (BR5.7) |
| 12 `B` | `empty` | frase do 1h e do 4h |
| 1D: 21 `B`, 3 `K` | `partial` | `historySince` = 22º ponto (AC3.2.1) |
| 1D: 18 `B`, 2 `K`, 1 `R`, 3 `K` | `gap` | traço pontilhado na hora `NOT_RECORDED`; "histórico desde" na legenda |
| 1D: 20 `B`, 4 `N` | `empty` | frase do 1D ("até 1 h 10 min") |
| resposta `TOKEN_NOT_FOUND` no 1D | `empty` | frase do 1D |
| resposta 503 | `error` | o topo e a avaliação continuam na tela |
| releitura de 5 min com 503, vindo de `ready` | `error` | sem passar por `loading` |

## Exemplos de cálculo (para os testes antes do código)

| Caso | Entrada | Saída |
|---|---|---|
| Fechamento da hora | amostras de 0,0100 às 10:05 e de 0,0104 às 10:55 | ponto das 10:00 = 0,0104 (AC3.1.3) |
| Empate de instante | às 10:55, fonte 1 com 0,0104 e fonte 2 com 0,0105 | ponto das 10:00 = 0,0104 |
| Fonte desabilitada | a única amostra da hora vem de fonte desabilitada no instante da passada | ponto das 10:00 `UNKNOWN` |
| Fonte desabilitada depois | ponto das 10:00 gravado `KNOWN` às 11:05 com amostra da fonte 2; às 11:20 a fonte 2 é desabilitada; leituras do 1D e do 4h às 11:22:00 | o 1D continua com 10:00 `KNOWN` (ponto imutável, BR1.6); no 4h, os baldes de 10:00 a 10:55 que só tinham amostra da fonte 2 são `NO_SAMPLE` (BR1.1, divergência aceita) |
| Hora sem amostra | nenhuma amostra entre 10:00 e 10:59:59 | ponto `UNKNOWN`, lido como `NO_SAMPLE` |
| Antes de `hh+1:05` | `L` = 09:00, passada às 11:03 | não grava nada; às 11:05 grava 10:00 |
| Recuperação curta | worker parado das 10:00 às 14:20, `L` = 08:00 | a passada das 14:20 grava 09:00, 10:00, 11:00, 12:00 e 13:00, nessa ordem, uma transação por hora; o 1D passa a terminar em 13:00 |
| Recuperação longa | worker parado por 30 h; a primeira passada roda às 14:20 (`C` = 14:00) | a passada grava de 15:00 da véspera (`C − 23 h`) até 13:00 (`C − 1 h`, gravável porque 13:00 + 1 h 5 min = 14:05 ≤ 14:20), uma transação por hora; as horas sem amostra gravam `UNKNOWN`; as horas anteriores a 15:00 da véspera são lidas como `NOT_RECORDED` |
| Recuperação longa, passada cedo | o mesmo, mas a primeira passada roda às 14:03 | a passada grava de 15:00 da véspera até 12:00 (`C − 2 h`), porque 13:00 só é gravável a partir de 14:05 (BR1.5); a passada das 14:05 grava 13:00 |
| Repetição | segunda passada ou segunda instância na mesma hora | nenhum ponto novo, nenhum trocado |
| Falha no meio | a transação das 11:00 falha numa recuperação de 09:00 a 13:00 | 09:00 e 10:00 ficam gravadas; 11:00 a 13:00 esperam a próxima passada; `failed=true`; a limpeza roda |
| Limpeza | pontos de 7 d 1 h, 7 d exatos e 6 d 23 h | apaga só o de 7 d 1 h (AC4.5.2) |
| Volume | 7 dias de passadas para um token | no máximo 168 linhas (AC4.5.3) |
| 1h | leitura às 11:07:30 | 12 baldes, de 10:05 a 11:00; o balde de 11:05 não aparece |
| 4h | leitura às 11:07:30 | 48 baldes, de 07:05 a 11:00 |
| Balde com duas amostras | fonte 1 às 10:31 e fonte 2 às 10:33 no balde de 10:30 | o balde vale a amostra das 10:33 |
| Início de histórico no 1h | primeira amostra válida do token às 10:41, leitura às 11:07:30 | 10:05 a 10:35 `BEFORE_HISTORY`; `firstPointAt` = 10:40 se o balde for `KNOWN` |
| 1D com 3 horas | pontos `KNOWN` só em 11:00, 12:00 e 13:00, `L` = 13:00 | 21 horas `BEFORE_HISTORY` e 3 `KNOWN`; `firstPointAt` = 11:00 (AC3.2.1) |
| Hora perdida no 1D | primeiro ponto do token às 08:00, sem ponto às 12:00 | 12:00 `NOT_RECORDED` |
| Direção estável | primeiro `KNOWN` 1,0000, último `KNOWN` 1,0099 | `FLAT`, "estável" |
| Direção no limite | primeiro `KNOWN` 1,0000, último `KNOWN` 1,0100 | `UP`, "em alta" |
| Um ponto | um só ponto `KNOWN` na janela | `INSUFFICIENT`, "sem dados suficientes" |
| Token sem registro | nenhuma coleta trouxe o token | 404 `TOKEN_NOT_FOUND`; a tela mostra o vazio |
| Token fora da lista | token conhecido sem ponto nas últimas horas | 200 com os pontos existentes e o resto `UNKNOWN` |
| Janela inválida | `window=5m` | 400 `VALIDATION_FAILED`, sem o valor na resposta |

## Relação entre as entidades

```mermaid
erDiagram
  Token ||--o{ ObservationSample : "tem amostras de 5 min"
  Token ||--o{ HourlyTokenPrice : "tem até 168 pontos horários"
  Token ||--o| PriceSeriesView : "série montada na leitura"
  PriceSeriesView ||--|{ PriceSeriesPoint : "12, 48 ou 24 pontos"
```

Texto alternativo: um token tem várias amostras de 5 min e até 168 pontos horários. A cada leitura, um token com registro tem uma série de preço da janela pedida, com 12, 48 ou 24 pontos. Só as amostras e os pontos horários são gravados.

## Resumo das regras

Derivado de `rules.md`, que é a fonte da verdade:
- **Ponto horário e passada (BR1.1 a BR1.8):** amostra válida da U2, última amostra da hora com empate pela menor fonte, `UNKNOWN` sem zero, tokens da lista no momento, recuperação de até 23 horas em ordem com uma transação por hora, chave única, sem fornecedor, falha sem derrubar o P&L.
- **Limpeza e volume (BR2.1 a BR2.3):** 7 dias em lotes, 168 pontos por token, dado de mercado fora do catálogo de dados pessoais.
- **Série por janela (BR3.1 a BR3.7):** 12, 48 ou 24 pontos, fim no último balde fechado e na hora mais recente da tabela, os três motivos de `UNKNOWN`, `firstPointAt` do primeiro `KNOWN`, direção pela `TrendDirections`, decimal exato.
- **Rota (BR4.1 a BR4.5):** 400 sem eco, 404 `TOKEN_NOT_FOUND`, 200 com lacunas, GLOBAL e limite do scanner, 503 na falha, só pela interface do `marketdata`.
- **Gráfico no detalhe (BR5.1 a BR5.8):** abre no 1h com "Intervalo", topo da linha carregada, seis estados, releitura de 5 min com descarte, nome acessível, `LineChart` reaproveitado, motivo lido como texto, Esc, foco, 360 px e CSP.
- **Métricas, testes e carga (BR6.1 a BR6.4):** métricas da passada, spec `u4-discovery` ampliado, cenário de carga e listas fechadas.

## Ações do fundador nesta Unit

- Colar no `load-test.yml` o texto atualizado do cenário de carga com a rota de preço (BR6.3).
- Nenhuma linha nova no `verify.sh`: o spec `u4-discovery`, que já roda nele, ganha as conferências (BR6.2).

## Assumptions & Open Questions

- [assumption] Na recuperação, o conjunto de tokens de cada hora é a lista do scanner no instante da passada, não a lista daquela hora, que não fica guardada (BR1.4). Um token que saiu da lista antes da passada fica sem ponto naquela hora e é lido como `NOT_RECORDED`, se já tinha ponto antes.
- [assumption] Se a gravação de uma hora falhar sempre, as horas seguintes esperam por ela (BR1.8) até ela sair da faixa das 23 horas. Nesse tempo, o 1D fica parado na última hora gravada, e a métrica de falha e o log mostram o problema. Assim a ordem e a regra "hora lida não muda" ficam garantidas.
- [assumption] A duração da passada do preço horário, inclusive numa recuperação de 23 horas com até 5 000 tokens, entra no relatório do cenário de carga sem portão (BR6.3). A meta de 5 min do NFR7 é escrita para a passada dos retratos, e o limite de 5 min do C5 continua sendo a referência.
- Pendências para o desenho não funcional da U3, não decididas aqui e descritas em `rules.md` (Assumptions & Open Questions): o tamanho da transação de uma hora (até cerca de 5 000 tokens; lotes dentro da hora ou não, sem quebrar a regra de que a hora entra inteira) e o alarme sobre a métrica de falha da passada, com janela de pelo menos duas leituras.
- [assumption] "Fonte habilitada" vale no instante da passada para o 1D e no instante da leitura para o 1h e o 4h (BR1.1); depois de uma mudança de fontes as janelas podem divergir na mesma hora, como no exemplo "Fonte desabilitada depois", e isso é aceito.
- [assumption] A largura de 360 px do painel com o gráfico é conferida pelo spec de largura de hoje e pelo run do `captures`, sem spec novo (BR5.8, Q4). O gráfico entra num painel que já existe, não numa tela nova.
