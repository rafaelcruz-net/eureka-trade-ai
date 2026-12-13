# Regras de negócio — U3 `u3-token-price-chart`

Base:
- `inception/requirements-analysis/requirements.md` (FR3.1 a FR3.5, FR4.1 a FR4.4, FR5.1, NFR1, NFR2, NFR4 a NFR12);
- `inception/user-stories/stories.md` (US3.1, US3.2, US4.5 e as partes da U3 em US4.2 e US4.3);
- `inception/domain-design/decisions.md` (ADR-002, ADR-003, ADR-005);
- `inception/contract-design/contract-summary.md` (C4, C5, C6 e C7);
- `inception/refined-mockups/` (M3, `LineChart` e `PeriodToggle` do `interaction-spec.md`);
- `functional-design-questions.md` ("Já decidido", Q1 a Q4);
- o desenho da U2 (BR1.1, BR2.2, BR2.3, BR3.3, BR3.4) e o da U1 (BR3.4, BR3.5, BR5.2, BR5.5 a BR5.9).

```yaml
rules:
  # Grupo 1 — ponto horário e passada (teste antes do código)
  - id: BR1.1
    statement: Uma amostra válida é a mesma da regra BR1.1 da U2, uma amostra do campo PRICE com status KNOWN, gravada pela coleta de hoje, de uma fonte habilitada na configuração; o estado de falha de agora de uma fonte não apaga as amostras KNOWN que ela gravou antes. A regra é reaproveitada do marketdata, nunca copiada. O "habilitada" é avaliado em dois instantes diferentes, e isso é aceito. Para o ponto horário gravado (1D), conta a configuração no instante da passada que grava a hora, e o ponto não muda depois, mesmo que a fonte seja desabilitada ou habilitada mais tarde (BR1.6). Para os baldes de 5 min (1h e 4h), lidos das amostras a cada pedido, conta a configuração no instante da leitura. Depois de uma mudança de fontes, a mesma hora pode ter valor diferente no 1D e no 1h ou no 4h, e a direção do mesmo token pode mudar entre as janelas, até as amostras antigas saírem pela limpeza de 24 h.
    category: validation
    applies_to: ObservationSample
    trigger: cada hora gravada pela passada e cada balde de 5 min lido no 1h e no 4h
    logic: SE a amostra é PRICE E KNOWN E a fonte está habilitada (no instante da passada, para a hora gravada; no instante da leitura, para o balde de 5 min) ENTÃO é válida; SENÃO é ignorada
    violation: uma amostra UNKNOWN, ou de fonte desabilitada, usada como ponto reprova o teste
    source: FR3.1, AC3.1.3
  - id: BR1.2
    statement: O ponto horário da hora H é a última amostra válida com observedAt dentro de [H, H + 1 h), entre todas as fontes válidas; no empate de instante vale a fonte de menor identificador, como na tendência da U2. O preço gravado é o valor da amostra, sem arredondar.
    category: calculation
    applies_to: HourlyTokenPrice.price
    trigger: cada token de cada hora gravada pela passada
    logic: SE há amostra válida do token com observedAt em [H, H + 1 h) ENTÃO grava KNOWN com o valor da de maior observedAt (empate, menor sourceId)
    violation: amostras de 0,0100 às 10:05 e de 0,0104 às 10:55 com ponto das 10:00 diferente de 0,0104 reprova o teste
    source: FR3.1, AC3.1.3, AC4.5.1
  - id: BR1.3
    statement: Uma hora sem amostra válida do token grava o ponto UNKNOWN, lido com o motivo NO_SAMPLE; nunca zero, nunca o preço da hora anterior.
    category: calculation
    applies_to: HourlyTokenPrice.status
    trigger: cada token de cada hora gravada pela passada
    logic: SE não há amostra válida do token em [H, H + 1 h) ENTÃO grava UNKNOWN sem preço
    violation: um zero, ou o preço da hora anterior repetido, reprova o teste
    source: FR3.2, AC3.1.3
  - id: BR1.4
    statement: A passada grava só os tokens que estão na lista do scanner no instante da passada (A-02), pelo mesmo critério de pertença da lista de hoje, sem os filtros da pessoa; o mesmo conjunto vale para todas as horas que a passada grava, inclusive as recuperadas.
    category: policy
    applies_to: HourlyPricePass
    trigger: início da passada
    logic: SE um token está na lista do scanner agora ENTÃO ganha um ponto em cada hora que a passada grava; SENÃO não ganha
    violation: ponto de token fora da lista, ou token da lista sem ponto numa hora gravada, reprova o teste
    source: FR3.1, AC4.5.1
  - id: BR1.5
    statement: Seja C a hora UTC corrente e L a hora mais recente da tabela horária. Uma hora H é gravável quando já passou de H + 1 h 5 min, quando H ≥ C − 23 h (as amostras dela ainda estão todas no banco) e quando H > L (ou a tabela está vazia). A passada grava todas as horas graváveis, da mais antiga para a mais nova, cada hora inteira (todos os tokens) numa só transação. Uma hora que saiu da faixa sem ser gravada nunca é gravada depois.
    category: policy
    applies_to: HourlyPricePass
    trigger: cada passada, a cada 5 min
    logic: PARA H de max(L + 1 h, C − 23 h) até a última hora com H + 1 h 5 min ≤ agora, em ordem crescente, grava a hora H numa transação; SE nenhuma hora é gravável ENTÃO não grava nada
    violation: uma hora gravada antes de H + 1 h 5 min, fora de ordem, em duas transações, ou uma hora anterior a C − 23 h gravada reprova o teste
    source: FR3.1, NFR7, AC4.5.1, Q1
  - id: BR1.6
    statement: Há um ponto só por token e hora; repetir a passada, reiniciar o worker ou rodar em duas instâncias nunca grava um segundo nem troca o gravado. O ponto é imutável.
    category: constraint
    applies_to: HourlyTokenPrice
    trigger: gravação
    logic: SE já existe ponto para (token, hora) ENTÃO a gravação daquele par não faz nada e não é erro
    violation: a chave única recusa a duplicata; um ponto trocado reprova o teste
    source: FR3.1, NFR7, AC4.5.1
  - id: BR1.7
    statement: A passada lê só as amostras de 5 min já gravadas e o registro de tokens; nenhuma chamada nova à CoinGecko nem a outro fornecedor, e o orçamento de chamadas não muda.
    category: constraint
    applies_to: HourlyPricePass
    trigger: sempre
    logic: SE a passada precisa de preço ENTÃO lê as amostras do banco; nunca um adaptador de fonte
    violation: o ArchUnit (a passada sem dependência de MarketSourceAdapter) e o teste sem rede reprovam
    source: NFR6, AC4.5.1
  - id: BR1.8
    statement: A falha na gravação de uma hora desfaz só aquela hora e interrompe a gravação das horas seguintes nesta passada, que esperam a próxima passada para manter a ordem; a passada não lança exceção para o agendador, devolve failed=true, registra a falha no log e na métrica e a passada do P&L roda mesmo assim. A limpeza roda depois da gravação mesmo quando a gravação falhou.
    category: policy
    applies_to: HourlyPricePass
    trigger: falha de banco na gravação ou na limpeza
    logic: SE a transação da hora H falha ENTÃO desfaz H, não tenta H + 1 h nesta passada, roda a limpeza e devolve failed=true
    violation: uma hora gravada pela metade, uma hora posterior gravada antes de uma anterior, ou a passada do P&L impedida reprova o teste
    source: NFR7, NFR8, C5, AC4.2.2

  # Grupo 2 — limpeza e volume (teste antes do código na limpeza)
  - id: BR2.1
    statement: A limpeza apaga, em lotes, os pontos horários com hourStart anterior a agora − 7 dias (comparação estrita), uma transação por lote, dentro da passada e depois da gravação.
    category: policy
    applies_to: HourlyTokenPrice
    trigger: cada passada
    logic: apaga hourStart < agora − 7 dias, em lotes, até não sobrar nenhum
    violation: ponto de 7 dias e 1 hora presente, ou de 6 dias e 23 horas apagado, reprova o teste
    source: FR3.3, NFR5, AC4.5.2
  - id: BR2.2
    statement: O volume fica em no máximo 168 pontos por token (7 dias × 24 horas) e cabe no banco de hoje, sem recurso AWS novo.
    category: constraint
    applies_to: HourlyTokenPrice
    trigger: sempre
    logic: garantido pela limpeza de BR2.1 e pela chave única de BR1.6
    violation: mais de 168 linhas de um token depois de 7 dias de passadas reprova o teste de volume
    source: NFR5, AC4.5.3
  - id: BR2.3
    statement: O ponto horário é dado de mercado, sem conta nem dado pessoal; a limpeza de 7 dias não entra no catálogo de retenção de dados pessoais (como a limpeza de 24 h das amostras de hoje), a política de privacidade não muda e a lista fechada do RetentionEnforcerDeclarationTest não ganha entrada.
    category: constraint
    applies_to: HourlyTokenPrice
    trigger: desenho e build
    logic: SE a tabela tem só token, hora, status, preço e instante de gravação ENTÃO não há dado pessoal a declarar
    violation: uma coluna de conta ou de dado pessoal na tabela reprova o teste de colunas
    source: NFR13, Já decidido

  # Grupo 3 — série por janela (teste antes do código)
  - id: BR3.1
    statement: "A janela define os baldes: 1h tem 12 baldes de 5 min, 4h tem 48 baldes de 5 min, os dois das amostras (bucket PT5M), e 1D tem 24 horas da tabela horária (bucket PT1H). A série sempre tem esse número de pontos, sem buraco entre baldes."
    category: calculation
    applies_to: PriceSeriesView
    trigger: cada leitura
    logic: SE janela 1h ENTÃO 12 pontos PT5M; SE 4h ENTÃO 48 pontos PT5M; SE 1D ENTÃO 24 pontos PT1H
    violation: uma série com outro número de pontos reprova o teste
    source: FR3.4, AC3.1.2
  - id: BR3.2
    statement: O 1h e o 4h terminam no último balde de 5 min já fechado, o que começa em piso de 5 min do agora − 5 min; o balde corrente nunca aparece, e um balde mostrado não muda. O `at` de cada ponto é o início do balde.
    category: calculation
    applies_to: PriceSeriesView (1h, 4h)
    trigger: cada leitura do 1h ou do 4h
    logic: último = piso5(agora) − 5 min; primeiro = último − 55 min (1h) ou − 235 min (4h)
    violation: às 11:07:30, um 1h que não vá de 10:05 a 11:00, ou que traga o balde de 11:05, reprova o teste
    source: FR3.4, AC3.1.2, Q2
  - id: BR3.3
    statement: Cada balde de 5 min vale a última amostra válida (BR1.1) com observedAt dentro dele, entre todas as fontes válidas, com o empate de instante para a fonte de menor identificador; sem amostra válida o ponto é UNKNOWN com motivo NO_SAMPLE; os baldes anteriores à amostra válida mais antiga do token ainda no banco são UNKNOWN com motivo BEFORE_HISTORY.
    category: calculation
    applies_to: PriceSeriesPoint (1h, 4h)
    trigger: cada balde do 1h e do 4h
    logic: SE balde < balde da primeira amostra válida do token ENTÃO UNKNOWN(BEFORE_HISTORY); SENÃO SE há amostra válida no balde ENTÃO KNOWN(preço da de maior observedAt); SENÃO UNKNOWN(NO_SAMPLE)
    violation: um balde sem amostra desenhado, um zero, ou uma lacuna com o motivo trocado reprova o teste
    source: FR3.4, FR4.1, AC3.1.2, AC3.2.1
  - id: BR3.4
    statement: O 1D tem as 24 horas que terminam em L, a hora mais recente da tabela horária (de todos os tokens); uma hora com ponto KNOWN vale o preço gravado, uma hora com ponto UNKNOWN é UNKNOWN(NO_SAMPLE), uma hora sem ponto anterior ao primeiro ponto do token é UNKNOWN(BEFORE_HISTORY) e uma hora sem ponto a partir do primeiro ponto do token é UNKNOWN(NOT_RECORDED). Como uma hora só entra na tabela inteira (BR1.5), uma hora lida nunca muda depois. Com a tabela vazia, as 24 horas terminam na última hora já gravável e todas são BEFORE_HISTORY.
    category: calculation
    applies_to: PriceSeriesPoint (1D)
    trigger: cada leitura do 1D
    logic: PARA H de L − 23 h até L, SE há ponto do token ENTÃO KNOWN(preço) ou UNKNOWN(NO_SAMPLE); SENÃO SE H < primeiro ponto do token (ou o token não tem ponto) ENTÃO UNKNOWN(BEFORE_HISTORY); SENÃO UNKNOWN(NOT_RECORDED)
    violation: uma hora vista UNKNOWN e depois KNOWN, uma hora preenchida ou interpolada, ou o 1D terminando depois de L reprova o teste
    source: FR3.4, FR4.1, NFR7, AC3.1.2, AC3.2.1, Q1
  - id: BR3.5
    statement: firstPointAt é o `at` do primeiro ponto KNOWN da janela e só vem quando a janela tem ponto KNOWN; sem nenhum, a resposta não traz firstPointAt e a tela mostra o estado sem histórico.
    category: calculation
    applies_to: PriceSeriesView.firstPointAt
    trigger: cada leitura
    logic: SE existe ponto KNOWN ENTÃO firstPointAt = at do primeiro; SENÃO ausente
    violation: firstPointAt presente sem ponto KNOWN, ou diferente do primeiro KNOWN, reprova o teste
    source: FR3.4, FR4.2, FR4.3, AC3.2.1, AC3.2.2
  - id: BR3.6
    statement: A direção usa a mesma função TrendDirections da U2 (regra BR2.2 e BR2.3 dela) sobre o primeiro e o último ponto KNOWN da janela; com menos de dois pontos KNOWN é INSUFFICIENT. Nenhuma segunda cópia da regra.
    category: calculation
    applies_to: PriceSeriesView.direction
    trigger: série montada
    logic: SE pontos KNOWN < 2 ENTÃO INSUFFICIENT; SENÃO TrendDirections(primeiro KNOWN, último KNOWN)
    violation: primeiro 1,0000 e último 1,0099 fora de FLAT, ou 1,0100 fora de UP, ou uma cópia da regra reprova o teste e a revisão
    source: FR2.5, AC3.1.5, C6
  - id: BR3.7
    statement: Os preços trafegam como decimal exato em texto, do banco ao contrato, sem arredondar e sem ponto flutuante; o ponto ausente é o tipo selado Unknown com motivo, nunca null nem zero.
    category: constraint
    applies_to: C4, C6
    trigger: sempre
    logic: o preço da amostra ou do ponto horário é devolvido sem conversão
    violation: o ArchUnit sem double e float e o teste de contrato (pattern decimal) reprovam
    source: NFR2

  # Grupo 4 — rota GET /api/v1/tokens/{chain}/{mint}/price-history
  - id: BR4.1
    statement: A janela é obrigatória e só aceita 1h, 4h e 1D; chain e mint seguem a validação da rota de avaliação de hoje; fora disso a resposta é 400 VALIDATION_FAILED com o campo violado, sem ecoar o valor recebido.
    category: validation
    applies_to: parâmetros window, chain e mint
    trigger: cada pedido
    logic: SE window não é 1h, 4h ou 1D, OU chain ou mint mal formado ENTÃO 400 VALIDATION_FAILED
    violation: 5m aceito, ou o valor recebido devolvido na resposta, reprova o teste
    source: FR3.4, AC3.1.4
  - id: BR4.2
    statement: Um token sem registro (nenhuma coleta o trouxe) é 404 com o código novo TOKEN_NOT_FOUND, distinto do NOT_FOUND de recurso de conta; um token conhecido que está ou já esteve fora da lista é 200 com os pontos que existirem e o resto UNKNOWN.
    category: validation
    applies_to: PriceHistoryQuery.series, rota da série
    trigger: cada pedido válido
    logic: SE series devolve vazio ENTÃO 404 TOKEN_NOT_FOUND; SENÃO 200 com a série
    violation: 404 para token conhecido fora da lista, ou NOT_FOUND no lugar de TOKEN_NOT_FOUND, reprova o teste
    source: FR3.4, AC3.1.4, C4
  - id: BR4.3
    statement: A rota é dado de mercado comum a todos, escopo GLOBAL no registro de rotas (como a avaliação e a tendência), exige sessão e o aceite vigente dos termos, conta no mesmo limite de leitura do scanner por pessoa e não traz dado de conta.
    category: authorization
    applies_to: GET /api/v1/tokens/{chain}/{mint}/price-history
    trigger: cada pedido
    logic: SE sem sessão ENTÃO 401; SE termos pendentes ENTÃO 403 TERMS_REACCEPTANCE_REQUIRED; SE acima do limite do scanner ENTÃO 429 RATE_LIMITED; SENÃO segue para BR4.1
    violation: a rota sem a entrada no registro de rotas, fora do limite do scanner, ou com campo de conta reprova o teste
    source: NFR4, C4
  - id: BR4.4
    statement: Uma falha de banco ou o prazo da consulta (o mesmo da leitura da tendência) vira 503 SERVICE_UNAVAILABLE em ProblemDetail, nunca uma série UNKNOWN no lugar; a rota não repete a consulta.
    category: policy
    applies_to: rota da série
    trigger: falha técnica
    logic: SE a consulta falha ou estoura o prazo ENTÃO 503
    violation: uma série com pontos UNKNOWN devolvida depois de uma falha de banco reprova o teste
    source: C4, NFR1
  - id: BR4.5
    statement: O scanner monta a rota só pelo método series do PriceHistoryQuery, acrescentado de forma aditiva; nunca lê a tabela horária nem as amostras.
    category: constraint
    applies_to: ScannerApi
    trigger: desenho e ArchUnit
    logic: SE o scanner precisa da série ENTÃO chama PriceHistoryQuery.series
    violation: o ArchUnit de hoje (fronteira do scanner e leitura das tabelas do marketdata) reprova
    source: C6, ADR-002

  # Grupo 5 — gráfico no painel de detalhe
  - id: BR5.1
    statement: O gráfico fica no painel de detalhe de hoje, abaixo do topo e acima da avaliação, e abre no 1h; os botões 1h, 4h e 1D (sem o 5m) ficam no grupo "Intervalo", com aria-pressed, alcançáveis por Tab e acionáveis por Enter e Espaço, com área de toque de pelo menos 44×44 px. Abrir o painel de outro token volta ao 1h.
    category: policy
    applies_to: TokenDetailPriceChart, PeriodToggle
    trigger: abertura do painel e clique nos botões
    logic: SE o painel abre ENTÃO janela 1h; SE um botão é escolhido ENTÃO aria-pressed verdadeiro só nele
    violation: um botão 5m, ou um grupo sem o rótulo "Intervalo", reprova o teste Jest e o spec
    source: FR3.5, NFR9, AC3.1.1
  - id: BR5.2
    statement: O topo do painel mostra o preço atual e a variação de 24 h da linha do scanner já carregada, com a mesma formatação das células de hoje, sem leitura nova e antes do gráfico; acompanha a atualização de 15 s da lista; se o token não está mais na lista carregada, o topo mostra o selo neutro do unknown, nunca um valor velho como atual. A avaliação continua abaixo e não espera o gráfico.
    category: policy
    applies_to: AssessmentPanel
    trigger: abertura do painel e cada atualização da lista
    logic: SE a linha do token está na lista carregada ENTÃO mostra preço e variação dela; SENÃO selo neutro unknown
    violation: o topo esperando o gráfico, uma leitura nova para o preço, ou a avaliação esperando o gráfico reprova o teste
    source: FR3.5, AC3.2.3
  - id: BR5.3
    statement: >-
      O gráfico mostra um estado só, decidido pela ordem abaixo; o primeiro caso que vale ganha, e a ordem cobre toda resposta possível.
      Seja f a posição do primeiro ponto KNOWN da série; "antes de f" é o trecho inicial e "depois de f" é o resto, no meio ou no fim.
      (1) loading ("Carregando o gráfico…") enquanto o pedido da abertura, da troca de janela ou do "Tentar de novo" não respondeu; a releitura de 5 min não passa por aqui (BR5.4).
      (2) error para qualquer falha que não seja 401 nem TOKEN_NOT_FOUND, inclusive a falha de uma releitura de 5 min: o selo de erro com "Não foi possível carregar o gráfico de preço." e "Tentar de novo", que repete só o gráfico. O 401 chama a saída da sessão, como o painel faz hoje, e não é estado do gráfico.
      (3) empty quando a resposta é TOKEN_NOT_FOUND.
      (4) empty quando a série não tem nenhum ponto KNOWN (sem firstPointAt), qualquer que seja o motivo dos pontos UNKNOWN.
      (5) gap quando existe um ponto UNKNOWN depois de f, de qualquer motivo, ou um ponto UNKNOWN antes de f cujo motivo não é BEFORE_HISTORY (NO_SAMPLE, NOT_RECORDED ou um motivo que a tela não conhece, BR5.7).
      (6) partial quando todos os pontos antes de f são UNKNOWN(BEFORE_HISTORY), há pelo menos um, e todos os pontos depois de f são KNOWN: o selo neutro do unknown e "histórico desde HH:mm".
      (7) ready nos demais casos, ou seja, quando todos os pontos da série são KNOWN; como a série tem 12, 48 ou 24 pontos (BR3.1), ready tem sempre dois ou mais pontos KNOWN.
      A derivação devolve também historySince sempre que o primeiro ponto da série é UNKNOWN(BEFORE_HISTORY) e há ponto KNOWN; ele aparece no partial e também no gap, onde a legenda mostra "histórico desde HH:mm" ao lado da legenda da lacuna.
      Um único ponto KNOWN é desenhado como o ponto isolado do LineChart da U1 (sem linha, porque não há trecho de dois pontos), a direção é INSUFFICIENT e o nome acessível termina em "sem dados suficientes"; o estado é partial quando esse ponto é o último da série e todos os anteriores são BEFORE_HISTORY, e gap nos demais casos.
      No gap, o traço pontilhado do LineChart aparece só entre dois pontos KNOWN; um trecho UNKNOWN no fim, ou antes de f com motivo diferente de BEFORE_HISTORY, não ganha traço (a geometria da U1 não desenha lacuna nas pontas), a linha simplesmente não chega à borda, e a legenda da lacuna e o acréscimo do nome acessível dizem que há intervalos sem dado.
      A frase do empty muda por janela, porque o primeiro ponto demora tempos diferentes: no 1h e no 4h, "Ainda não há histórico. O primeiro ponto aparece até 10 minutos depois da primeira cotação do token." (até 5 min para a coleta gravar a amostra e até 5 min para o balde fechar, BR3.2); no 1D, "Ainda não há histórico. O primeiro ponto aparece até 1 h 10 min depois da primeira cotação do token." (a hora H só é gravável em H + 1 h 5 min, BR1.5, e a passada roda a cada 5 min). O TOKEN_NOT_FOUND usa a frase da janela escolhida. Os botões continuam visíveis no empty.
      O erro fica dentro do gráfico e nunca derruba o painel.
    category: policy
    applies_to: TokenDetailPriceChart, price-chart-view
    trigger: cada resposta
    logic: SE pedido em curso sem releitura ENTÃO loading; SENÃO SE falha que não é 401 nem TOKEN_NOT_FOUND ENTÃO error; SENÃO SE TOKEN_NOT_FOUND ENTÃO empty; SENÃO SE nenhum KNOWN ENTÃO empty; SENÃO SE existe UNKNOWN depois de f OU UNKNOWN antes de f com motivo diferente de BEFORE_HISTORY ENTÃO gap; SENÃO SE existe ponto antes de f ENTÃO partial; SENÃO ready
    violation: TOKEN_NOT_FOUND mostrado como erro, o painel derrubado por uma falha do gráfico, um caso da tabela de exemplos da especificação com outro estado, ou a frase do empty do 1D prometendo 10 minutos reprova o teste Jest
    source: FR3.5, FR4.1, FR4.3, AC3.2.1, AC3.2.2, AC3.2.3
  - id: BR5.4
    statement: O gráfico lê a série na abertura do painel, na troca de janela, no "Tentar de novo" e a cada 5 min enquanto o painel está aberto; só a resposta do último pedido conta e uma resposta atrasada é descartada; a releitura de 5 min mantém o gráfico na tela até a resposta (sem voltar ao carregamento) e, se falhar, mostra o erro só no gráfico; fechar o painel cancela o relógio.
    category: policy
    applies_to: TokenDetailPriceChart
    trigger: abertura, troca de janela, retry, relógio de 5 min
    logic: cada pedido leva um identificador; SE a resposta não é do último pedido ENTÃO descarta
    violation: uma série de janela antiga na tela, uma leitura a cada 15 s, ou o relógio vivo depois de fechar reprova o teste Jest com relógio falso
    source: FR3.5, Q3
  - id: BR5.5
    statement: O nome acessível do gráfico traz o token, a janela e a direção vinda do campo direction da resposta, nunca recalculada na tela ("em alta", "em baixa", "estável" ou "sem dados suficientes"), com o acréscimo de lacuna quando o estado é gap (BR5.3); todos os textos vêm do catálogo.
    category: calculation
    applies_to: LineChart do detalhe
    trigger: cada resposta
    logic: label = texto do catálogo com símbolo, janela e direção; SE gap ENTÃO acréscimo de lacuna
    violation: um nome sem o token, a janela ou a direção reprova o teste Jest
    source: NFR9, AC3.1.5
  - id: BR5.6
    statement: O desenho reaproveita o LineChart, a geometria pura e o PeriodToggle da U1, com props novas só aditivas e opcionais (passo dos rótulos, quantidade de rótulos em tela estreita e altura do detalhe); linha --primary, lacuna pontilhada --unknown, sem linha do zero, sem atributo style, sem pacote novo e sem texto próprio; altura h-36; rótulos HH:mm no fuso do usuário contados para trás a partir do último ponto, a cada 15 min no 1h, a cada 1 h no 4h e a cada 4 h no 1D, e só 3 (primeiro, meio e último) abaixo de 640 px; "histórico desde HH:mm" sai do firstPointAt no fuso do usuário.
    category: constraint
    applies_to: ChartKit, TokenDetailPriceChart
    trigger: sempre
    logic: o valor decimal vira número só para a posição no desenho; o texto mostrado nunca sai dessa conversão
    violation: o ESLint (style), o real-lint (pacote novo), o teste de contraste ou o teste Jest dos rótulos reprova
    source: FR4.1, FR4.2, FR4.4, NFR11, AC3.1.2, AC3.2.1, C7
  - id: BR5.7
    statement: A tela lê o reason como texto; só o status decide KNOWN ou UNKNOWN, e um motivo que a tela não conhece vira UNKNOWN genérico (lacuna), nunca quebra a leitura.
    category: constraint
    applies_to: derivação do gráfico do detalhe
    trigger: cada resposta
    logic: SE status UNKNOWN ENTÃO lacuna, qualquer que seja o reason; o reason só importa antes do primeiro KNOWN, onde só o BEFORE_HISTORY leva ao partial e qualquer outro, conhecido ou não, leva ao gap (BR5.3)
    violation: uma resposta com motivo novo derrubando o gráfico reprova o teste Jest
    source: C4, contract ownership rules
  - id: BR5.8
    statement: O Esc e o foco do painel continuam como hoje; nada dentro do SVG é focável; em 360 px o gráfico ocupa a largura do painel e a página não rola para o lado; com o painel aberto não há violação de CSP.
    category: constraint
    applies_to: AssessmentPanel, TokenDetailPriceChart
    trigger: sempre
    logic: o PeriodToggle entra na ordem do Tab depois do botão "Fechar"; o Esc fecha o painel mesmo com o foco num botão de intervalo
    violation: os testes atuais do painel, o spec u4-discovery ou o spec de largura de hoje reprovam
    source: NFR9, NFR10, NFR11, AC3.1.5

  # Grupo 6 — métricas, testes e carga
  - id: BR6.1
    statement: A passada do preço horário publica, no padrão da U1, as execuções por resultado, a duração, os pontos gravados por KNOWN e UNKNOWN e as linhas apagadas, a partir do PassOutcome, e registra cada falha no log estruturado com o nome da passada e o motivo (classe da exceção), sem dado pessoal; os nomes finais ficam para o desenho não funcional.
    category: policy
    applies_to: HourlyPricePass
    trigger: fim de cada passada
    logic: os números saem do PassOutcome; failed=true conta como falha
    violation: uma passada sem métrica, ou um log com dado pessoal, reprova o teste
    source: NFR8, AC4.2.1, AC4.2.2
  - id: BR6.2
    statement: O spec u4-discovery, que já abre o painel de detalhe e roda no verify.sh, ganha as conferências do grupo "Intervalo" com 1h, 4h e 1D e o aria-pressed, do topo com o preço e a variação antes do gráfico, do gráfico no 1h e no 1D nunca em erro (linha ou "Ainda não há histórico"), do nome acessível com o token e a janela e de nenhuma violação de CSP com o painel aberto; os valores conhecidos, as lacunas e os motivos ficam nos testes antes do código e no Jest; sem spec novo, sem seeder e sem linha nova no verify.sh.
    category: policy
    applies_to: testes da Unit
    trigger: geração de código
    logic: SE o spec abre o painel ENTÃO confere o gráfico sem depender de um valor de preço
    violation: um spec novo, um seeder, ou uma linha nova no verify.sh reprova a revisão
    source: Q4, AC3.1.1, AC3.1.5
  - id: BR6.3
    statement: O cenário de carga das séries ganha a rota de preço nas três janelas, com 20 pessoas, p95 ≤ 1 s por rota e cada contêiner abaixo de 900 MB; o relatório registra as pausas do GC, o heap usado e a duração da passada do preço horário (inclusive uma recuperação de 23 horas), sem portão; o texto do load-test.yml sai atualizado para o fundador colar.
    category: policy
    applies_to: ChartsLoadScenario
    trigger: run manual do load-test
    logic: as metas viram asserções do cenário; a duração da passada só entra no relatório
    violation: a rota de preço fora do cenário reprova a revisão; acima das metas, o cenário falha
    source: FR5.1, NFR1, AC4.3.1, AC4.3.2, AC4.3.3
  - id: BR6.4
    statement: Antes do push, a Unit roda e ajusta os testes de lista fechada que a mudança alcança e os lista no resumo da Unit, a lista de rotas (U7ContractsTest, RouteRegistryTest), o catálogo de códigos de erro do convidado com o TOKEN_NOT_FOUND, as contagens de changesets dos Migration00xxIT, os testes de contrato do OpenAPI e o check:api do apps/web; a passada entra no ChartSeriesScheduler sem mudar o agendador nem os pools (32 e 40).
    category: constraint
    applies_to: testes da Unit
    trigger: geração de código
    logic: SE a mudança cria rota, código de erro, migração ou passada ENTÃO os testes de lista fechada são ajustados no mesmo commit
    violation: a CI vermelha por lista fechada não ajustada reprova a revisão
    source: project.md (Testing Posture), C5
```

## Resumo

| Grupo | Regras | Ponto central |
|---|---|---|
| Ponto horário e passada | BR1.1 a BR1.8 | amostra válida da U2, última amostra da hora com empate pela menor fonte, `UNKNOWN` sem zero, tokens da lista no momento, recuperação em ordem de até 23 horas com uma transação por hora, chave única, sem fornecedor, falha sem derrubar o P&L |
| Limpeza e volume | BR2.1 a BR2.3 | 7 dias em lotes dentro da passada, 168 pontos por token, dado de mercado fora do catálogo de dados pessoais |
| Série por janela | BR3.1 a BR3.7 | 12, 48 ou 24 pontos, fim no último balde fechado e na hora mais recente da tabela, motivos `NO_SAMPLE`, `NOT_RECORDED` e `BEFORE_HISTORY`, `firstPointAt` do primeiro `KNOWN`, direção pela `TrendDirections`, decimal exato |
| Rota | BR4.1 a BR4.5 | 400 sem eco, 404 `TOKEN_NOT_FOUND`, 200 com lacunas, GLOBAL e limite do scanner, 503 na falha, só pela interface do `marketdata` |
| Gráfico no detalhe | BR5.1 a BR5.8 | abre no 1h com "Intervalo", topo da linha carregada, seis estados numa ordem total (gap antes de partial, ponto único isolado), frase do vazio por janela, releitura de 5 min com descarte, nome acessível, `LineChart` reaproveitado, motivo como texto, Esc, foco, 360 px e CSP |
| Métricas, testes e carga | BR6.1 a BR6.4 | métricas da passada, spec `u4-discovery` ampliado, cenário de carga, listas fechadas |

O teste vem antes do código em BR1.1 a BR1.6, BR1.8, BR2.1, BR2.2 e BR3.1 a BR3.6 (ponto horário, série por janela e limpeza; practices Q1). As demais regras têm teste logo depois da camada.

## Assumptions & Open Questions

- [assumption] A limpeza roda depois da gravação mesmo quando a gravação de uma hora falhou (BR1.8), porque as duas não dependem uma da outra; a falha de qualquer uma devolve `failed=true`.
- [assumption] Com a tabela horária vazia (primeira subida), o 1D termina na última hora já gravável (`piso da hora de agora − 5 min − 1 h`) e todas as horas são `BEFORE_HISTORY` (BR3.4); a primeira passada já recupera até 23 horas.
- [assumption] Nos baldes de 5 min, `BEFORE_HISTORY` parte da amostra válida mais antiga do token ainda no banco (até 24 h); no 1D, parte do primeiro ponto horário do token, de qualquer status, porque um ponto `UNKNOWN` gravado mostra que o token estava na lista e não teve amostra.
- [assumption] O prazo da consulta da série é o mesmo `memetrade.marketdata.trend-read-timeout` da leitura da tendência da U2 (BR4.4); o valor final fica para o desenho não funcional.
- [assumption] "Fonte habilitada" (BR1.1) é avaliada no instante da passada para o ponto horário gravado e no instante da leitura para os baldes de 5 min. Isso é aceito: o ponto horário é imutável (BR1.6) e a regra "hora lida não muda" do 1D (BR3.4) vale mais que a concordância com o 1h e o 4h. Reavaliar as fontes na leitura do 1D exigiria guardar a fonte de cada ponto e trocaria o valor de uma hora já mostrada. Fazer o 1h e o 4h usarem as fontes do instante da passada não tem uma passada de referência para os baldes de 5 min. Desabilitar uma fonte é raro e feito pelo fundador, e a divergência some sozinha quando as amostras antigas saem pela limpeza de 24 h (no 1h e no 4h) e os pontos horários pela de 7 dias (no 1D).
- [assumption] As frases do empty por janela (BR5.3) trocam a frase única de M3 ("em até 5 minutos"), que estaria errada no 1D por mais de uma hora. As duas frases novas vão para a lista do fundador, como os outros textos novos do catálogo.
- [assumption] A ordem dos estados de BR5.3 põe o gap antes do partial: uma série com trecho inicial `BEFORE_HISTORY` e uma lacuna depois é gap, com "histórico desde HH:mm" na legenda. Assim, a lacuna, que é dado faltando no meio do histórico, nunca fica escondida atrás do partial.
- Pendência para o desenho não funcional (NFR Requirements e NFR Design da U3), não decidida aqui: o tamanho da transação de uma hora. BR1.5 grava a hora inteira, até cerca de 5 000 tokens, numa só transação, e numa recuperação de 23 horas a passada faz até 23 dessas transações seguidas. Fica para o NFR decidir se a hora é gravada em lotes dentro da mesma transação, em várias transações com a hora marcada como completa só no fim, ou como está, com o tamanho e a duração medidos no cenário de carga (BR6.3). Qualquer opção precisa manter a regra funcional: uma hora entra na tabela inteira ou não entra (BR1.5, BR3.4).
- Pendência para o desenho não funcional da U3, não decidida aqui: o alarme da falha da passada. BR6.1 só publica a métrica de falha e o log; uma hora que falha sempre trava as seguintes até sair da faixa de 23 horas (BR1.8). O NFR define o alarme sobre a métrica de falha da passada, com uma janela de pelo menos duas leituras (240 s com a leitura de 120 s do CloudWatch Agent, pela correção de observabilidade do `project.md`), e a regra de alerta em `infra/observability/` e no CloudWatch.
- [assumption] A releitura de 5 min mantém o gráfico na tela até a resposta, sem passar por "Carregando o gráfico…" (BR5.4), para o gráfico não piscar a cada 5 min; o carregamento aparece só na abertura, na troca de janela e no "Tentar de novo".
