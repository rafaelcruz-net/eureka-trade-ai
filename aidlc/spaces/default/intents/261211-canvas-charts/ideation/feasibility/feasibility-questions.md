# Viabilidade — Gráficos do canvas — Perguntas

Base:
- `ideation/intent-capture/intent-statement.md`;
- as regras de `team.md` e `project.md`;
- o levantamento do código de hoje:
  - `EquityMarkingJob` e a tabela `equity_peak`, que guardam só o último valor e o pico, sem série;
  - `observation_sample`, com uma amostra a cada 5 min, apagada depois de 24 h pelo `MarketHistoryCleanup`;
  - o adaptador CoinGecko, que não chama nenhuma rota de histórico e tem orçamento de 450 mil chamadas por mês;
  - o cenário `pnl-by-mode` do `load-test`, que exige p95 ≤ 1 s e contêiner abaixo de 900 MB;
  - o RDS `db.t4g.small` com 20 GB e o teto de US$ 400 por mês da conta AWS.

Já decidido e não perguntado de novo:
- os sistemas, a stack e o time: a API Spring Boot, o worker, o PostgreSQL, os dois apps Next.js e o fundador sozinho (`team.md`);
- sem regra regulatória nova: os gráficos não tratam dado pessoal novo;
- a conta AWS única `mainnet`, sem devnet;
- o portão do `load-test` para leitura pesada (`project.md`): as duas rotas novas de série entram nele;
- sem pacote novo de produção e sem estilo inline nos gráficos (regras da reestilização).

## Q1. [Arquitetura] Com que frequência o resultado PAPER é guardado, e por quanto tempo?

O gráfico do painel mostra o P&L PAPER em 1D, 7D e 30D. Hoje nada guarda o resultado ao longo do tempo. A marcação roda a cada 30 a 60 s, mas só atualiza o último valor.

A. Um retrato por hora, por conta, guardado por 31 dias (744 pontos por conta no máximo); o 1D mostra 24 pontos, o 7D 168, e o 30D agrupa em pontos de 4 h (180 pontos)
B. Um retrato a cada 5 min nas últimas 24 h, mais um por hora por 31 dias (mais detalhe no 1D, duas tabelas e duas purgas)
C. Um retrato por hora guardado para sempre, sem purga (cresce sem limite)
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O retrato é da conta inteira ou de cada bot?

A prancheta do painel desenha o P&L PAPER da conta. O detalhe do bot (W7) não tem gráfico no canvas.

A. Só da conta (a soma dos bots PAPER da conta); por bot fica para depois
B. De cada bot, e a conta é a soma dos bots na leitura
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Por quanto tempo guardar o preço de cada token?

Hoje só há 24 h de preço, em amostras de 5 min. A tendência e a variação de 24h cabem nisso, mas o gráfico de preço com 4 h e 1D de vários dias não cabe. Estender as amostras brutas para 30 dias multiplica a tabela por 30 num banco de 20 GB.

A. Manter as amostras de 5 min por 24 h, como hoje, e criar uma tabela só de preço, com um ponto por hora, guardada por 7 dias e só para os tokens que aparecem no scanner
B. A mesma tabela horária de A, guardada por 30 dias
C. Buscar o histórico no CoinGecko quando o convidado abre o gráfico, sem guardar (gasta o orçamento de 450 mil chamadas por mês, e não serve para a fonte simulada local)
X. Other (please specify)

[Answer]: A

## Q4. [Design] Quais janelas o gráfico de preço do detalhe do token oferece?

A prancheta mostra os botões 5m, 1h, 4h e 1D, com 1h escolhido. Com amostras de 5 min, a janela de 5m teria um só ponto.

A. 1h, 4h, 1D e 7D: troca o 5m pelo 7D e avisa o fundador na lista de diferenças da prancheta (o 7D só existe se a Q3 guardar 7 dias ou mais)
B. 1h, 4h e 1D: tira o 5m sem pôr outro no lugar
C. 5m, 1h, 4h e 1D, como na prancheta: o 5m usa amostras novas a cada 30 s, guardadas por 1 h
X. Other (please specify)

[Answer]: B

## Q5. [Produto] Como o gráfico mostra o período de antes da implantação?

Não dá para reconstruir o passado: não há preço histórico guardado. Os gráficos começam vazios no dia da implantação e se completam com o tempo.

A. Mostrar só o trecho que existe; o período sem dado aparece como `unknown`, com um texto do tipo "histórico desde <data>"; sem preencher o passado
B. Preencher o P&L PAPER passado só com o realizado do `pnl_daily`, que existe desde o início, marcando que o não realizado é desconhecido nesse trecho
C. Esconder o gráfico até ter 7 dias de dado
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Há uma data-alvo para os convites, que os gráficos precisam respeitar?

Os gráficos entram antes dos convites, e a publicação na AWS espera este intent [Q4 da captura]. Os gráficos precisam de dias rodando na mainnet para ter histórico para mostrar.

A. Sem data fixa: os convites saem quando este intent estiver pronto e os gráficos tiverem alguns dias de dado na mainnet
B. Há uma data (diga qual), e o escopo se ajusta a ela
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: um retrato do resultado PAPER por hora, por conta, guardado por 31 dias; o 1D mostra 24 pontos, o 7D 168, e o 30D agrupa em pontos de 4 h.
- Q2: o retrato é da conta inteira (a soma dos bots PAPER); o retrato por bot fica para depois.
- Q3: as amostras de 5 min continuam por 24 h, e uma tabela nova só de preço guarda um ponto por hora por 7 dias, só dos tokens do scanner.
- Q4: o gráfico de preço do detalhe oferece 1h, 4h e 1D; o 5m da prancheta sai e entra na lista de diferenças do fundador.
- Q5: o gráfico mostra só o trecho que existe; o período sem dado aparece como `unknown`, com um texto "histórico desde <data>", sem preencher o passado.
- Q6: sem data fixa; os convites saem quando o intent estiver pronto e os gráficos tiverem alguns dias de dado na mainnet.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
