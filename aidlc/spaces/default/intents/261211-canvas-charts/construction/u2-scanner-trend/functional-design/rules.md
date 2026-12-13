# Regras de negócio — U2 `u2-scanner-trend`

Base:
- `inception/requirements-analysis/requirements.md` (FR2.1 a FR2.8, FR4.1, FR5.1, NFR1, NFR2, NFR9, NFR10);
- `inception/user-stories/stories.md` (US2.1 a US2.3 e US4.3);
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e C7);
- `inception/refined-mockups/` (M2 e a `Sparkline` do `interaction-spec.md`);
- `functional-design-questions.md` (Q1, Q2).

```yaml
rules:
  # Grupo 1 — variação de 24 h (teste antes do código)
  - id: BR1.1
    statement: Uma amostra válida é uma amostra do campo PRICE com status KNOWN, gravada pela coleta de hoje (que só grava o que passou pelo ObservationValidator), de uma fonte habilitada na configuração no instante da leitura. O estado de falha de agora de uma fonte não apaga as amostras KNOWN que ela gravou antes, porque cada uma foi aceita na hora da coleta.
    category: validation
    applies_to: ObservationSample
    trigger: toda leitura da variação de 24 h e da tendência
    logic: SE a amostra é PRICE E KNOWN E a fonte está habilitada agora ENTÃO a amostra é válida; SENÃO é ignorada (o estado de falha de agora não conta para amostras passadas)
    violation: uma amostra UNKNOWN, ou de fonte desabilitada, usada como referência ou como ponto reprova o teste
    source: FR2.2
  - id: BR1.2
    statement: O preço atual é o preço resolvido que a própria linha da lista mostra (o mesmo FieldResolver de hoje, com valor, fonte e frescor de 5 minutos); o scanner o entrega ao marketdata junto com o token, e o marketdata não o recalcula. Sem preço resolvido ou com ele velho, a variação é UNKNOWN com motivo NO_CURRENT_PRICE.
    category: calculation
    applies_to: PriceChange
    trigger: cada linha da lista do scanner
    logic: SE a linha tem preço resolvido conhecido E não velho ENTÃO ele (valor e fonte) é o preço atual; SENÃO a variação é UNKNOWN(NO_CURRENT_PRICE)
    violation: uma variação calculada com preço velho ou ausente reprova o teste
    source: FR2.3, AC2.1.3
  - id: BR1.3
    statement: A referência é a amostra válida da MESMA fonte do preço atual, a mais antiga com idade entre 23 h 50 min e 24 h, as duas pontas incluídas, medida do instante da leitura pelo relógio injetável; sem nenhuma dessa fonte, a variação é UNKNOWN com motivo NO_REFERENCE. Assim a variação nunca mistura duas fontes.
    category: calculation
    applies_to: PriceChange.referenceObservedAt
    trigger: cada linha da lista do scanner com preço atual conhecido
    logic: SE existe amostra válida da fonte do preço atual com observedAt entre agora − 24 h e agora − 23 h 50 min ENTÃO a referência é a de menor observedAt; SENÃO UNKNOWN(NO_REFERENCE)
    violation: uma referência fora da janela ou de outra fonte, ou uma variação conhecida sem referência, reprova o teste (inclusive o caso de duas fontes divergentes)
    source: FR2.3, AC2.1.3
  - id: BR1.4
    statement: Com a referência igual a zero (não positiva), a variação é UNKNOWN com motivo NON_POSITIVE_REFERENCE, nunca uma divisão.
    category: validation
    applies_to: PriceChange
    trigger: referência encontrada
    logic: SE a referência é menor ou igual a zero ENTÃO UNKNOWN(NON_POSITIVE_REFERENCE)
    violation: uma divisão por zero, ou um valor infinito ou zero no lugar do UNKNOWN, reprova o teste
    source: FR2.3, AC2.1.3
  - id: BR1.5
    statement: A variação conhecida é (atual − referência) / referência em decimal, com 8 casas e arredondamento meio para o par; o "exato" do contrato C2 vale como essas 8 casas; nunca ponto flutuante. Os motivos de UNKNOWN são avaliados nesta ordem — NO_CURRENT_PRICE, NO_REFERENCE, NON_POSITIVE_REFERENCE — e vale o primeiro.
    category: calculation
    applies_to: PriceChange.ratio
    trigger: preço atual conhecido e referência positiva
    logic: SE preço atual e referência positiva existem ENTÃO ratio = (atual − referência) / referência, 8 casas, meio para o par
    violation: atual 0,0110 e referência 0,0100 com resultado diferente de 0.10000000 reprova o teste
    source: FR2.3, AC2.1.2, NFR2
  - id: BR1.6
    statement: A célula "24h" mostra a razão de 8 casas como percentual com duas casas (um só arredondamento a mais, meio para o par, feito na tela) e o sinal escrito além da cor — "▲ +" com --gain, "▼ −" com --loss. A seta e a cor seguem o sinal da razão de 8 casas; só a razão igual a zero fica sem seta, em --text-secondary, e uma razão diferente de zero que vira 0,00% na tela mantém a seta e a cor do seu sinal. O UNKNOWN vai no selo neutro.
    category: policy
    applies_to: coluna "24h"
    trigger: renderização da linha
    logic: SE KNOWN E ratio > 0 ENTÃO "▲ +x,xx%" em --gain; SE ratio < 0 ENTÃO "▼ −x,xx%" em --loss; SE ratio = 0 ENTÃO "0,00%" sem seta; SE UNKNOWN ENTÃO selo neutro
    violation: uma variação só com cor, sem sinal escrito, ou um UNKNOWN mostrado como 0,00% reprova o teste
    source: FR2.3, AC2.1.1, AC2.1.2, AC2.1.3
  - id: BR1.7
    statement: Toda linha da lista do scanner traz a variação de 24 h (campo obrigatório change24h). "24h" e "Tendência" são só de leitura e não entram nas opções de ordem; a lista e a sua consulta de ordem não mudam.
    category: constraint
    applies_to: lista do scanner
    trigger: cada leitura da lista
    logic: SE a lista é lida ENTÃO cada linha leva change24h; as ordens aceitas continuam AGE, LIQUIDITY, VOLUME_24H, HOLDERS e RISK_SCORE
    violation: uma linha sem change24h, ou uma ordem nova aceita, reprova o teste de contrato
    source: FR2.6, Q1

  # Grupo 2 — tendência e direção (teste antes do código)
  - id: BR2.1
    statement: A tendência tem até 24 pontos, as 23 horas UTC fechadas mais recentes e a hora corrente; cada ponto é a última amostra válida da hora até o instante da leitura, entre todas as fontes válidas (no empate de instante, a fonte de menor identificador, como o FieldResolver); uma hora sem amostra válida fica sem ponto.
    category: calculation
    applies_to: TokenTrend.points
    trigger: cada token da leitura da tendência
    logic: PARA cada hora H de hora corrente − 23 até a hora corrente, SE há amostra válida com observedAt na hora H e até agora ENTÃO o ponto é a de maior observedAt; SENÃO não há ponto
    violation: um ponto inventado para hora sem amostra, um zero, ou mais de 24 pontos reprova o teste
    source: FR2.4, AC2.2.1
  - id: BR2.2
    statement: A direção compara o primeiro e o último ponto sem divisão — sem dados suficientes com menos de dois pontos ou com o primeiro preço não positivo; estável quando |último − primeiro| × 100 < primeiro; em alta ou em baixa a partir de 1% exato.
    category: calculation
    applies_to: TokenTrend.direction
    trigger: pontos da tendência montados
    logic: SE pontos < 2 OU primeiro ≤ 0 ENTÃO INSUFFICIENT; SENÃO SE |último − primeiro| × 100 < primeiro ENTÃO FLAT; SENÃO SE último > primeiro ENTÃO UP; SENÃO DOWN
    violation: diferença de 0,99% fora de FLAT, ou de 1,00% fora de UP, reprova o teste
    source: FR2.5, AC2.2.2
  - id: BR2.3
    statement: A regra de direção vive numa só função do marketdata e é a mesma que a série de preço do detalhe vai usar na U3.
    category: constraint
    applies_to: MarketPriceHistory
    trigger: desenho e revisão
    logic: SE outra leitura precisa de direção ENTÃO usa a mesma função da regra BR2.2
    violation: uma segunda cópia da regra reprova a revisão
    source: FR2.5, C6
  - id: BR2.4
    statement: Um token sem nenhum ponto mostra o UNKNOWN no selo neutro, nunca uma linha plana.
    category: policy
    applies_to: coluna "Tendência"
    trigger: renderização da linha com a tendência pronta
    logic: SE points está vazio ENTÃO selo neutro com o unknown
    violation: uma linha plana ou célula vazia para token sem amostra reprova o teste
    source: FR2.4, FR4.1, AC2.2.4

  # Grupo 3 — leitura da tendência (GET /api/v1/scanner/trends)
  - id: BR3.1
    statement: A leitura recebe de 1 a 100 tokens distintos no formato chain:mint; repetidos são respondidos uma vez, na ordem da primeira ocorrência; lista vazia, acima de 100 distintos ou item mal formado dá 400 VALIDATION_FAILED, sem ecoar o valor recebido.
    category: validation
    applies_to: parâmetro tokens
    trigger: cada pedido da leitura
    logic: SE 1 ≤ distintos ≤ 100 E cada item é chain:mint válido ENTÃO responde um item por distinto; SENÃO 400 VALIDATION_FAILED
    violation: 101 tokens aceitos, ou o valor mal formado devolvido na resposta, reprova o teste
    source: FR2.6, AC2.2.5, C3
  - id: BR3.2
    statement: Um token desconhecido vem com points vazio e direção INSUFFICIENT, nunca com erro.
    category: policy
    applies_to: TokenTrend
    trigger: token sem registro
    logic: SE o token não existe ENTÃO item com points [] e INSUFFICIENT
    violation: um 404 ou 400 por token desconhecido reprova o teste
    source: C3
  - id: BR3.3
    statement: A leitura é dado de mercado comum a todos (escopo GLOBAL no registro de rotas, como a lista), exige sessão e o aceite vigente dos termos, conta no mesmo limite de leitura do scanner por pessoa e devolve asOf com o instante da leitura.
    category: authorization
    applies_to: GET /api/v1/scanner/trends
    trigger: cada pedido
    logic: SE sem sessão ENTÃO 401; SE termos pendentes ENTÃO 403 TERMS_REACCEPTANCE_REQUIRED; SE acima do limite do scanner ENTÃO 429 RATE_LIMITED; SENÃO 200 com asOf
    violation: a rota sem a entrada no registro de rotas, ou fora do limite do scanner, reprova o teste
    source: C3, FR2.6
  - id: BR3.4
    statement: O scanner lê a variação e a tendência só pela interface pública do marketdata, nunca pelas tabelas de amostras.
    category: constraint
    applies_to: ScannerApi
    trigger: desenho e ArchUnit
    logic: SE o scanner precisa de preço histórico ENTÃO usa a interface pública do marketdata
    violation: o ArchUnit de hoje (fronteira do scanner e leitura das tabelas do marketdata) reprova
    source: C6

  # Grupo 4 — tela
  - id: BR4.1
    statement: A coluna "24h" fica logo depois de "Preço" e a "Tendência" é a última antes das ações; nenhuma das duas recebe foco, então a ordem do Tab da linha não muda.
    category: constraint
    applies_to: ScannerTable
    trigger: renderização da tabela
    logic: SE a tabela é desenhada ENTÃO as colunas novas entram nessas posições, sem elemento focável
    violation: o Tab depois da seleção da linha sair do preço reprova o teste de hoje
    source: FR2.1, AC2.1.1, AC2.1.4
  - id: BR4.2
    statement: A tendência é lida depois da lista, para os tokens da página visível, e relida na troca de página, de filtro e de ordem e a cada 5 minutos; a atualização de 15 s da lista não relê a tendência; uma resposta que chega depois de outro pedido é descartada. Se a conferência do cenário de carga (BR5.2) mostrar que a URL de 100 tokens é cortada no caminho, a tela pede em dois lotes de 50, e cada lote atrasado também é descartado.
    category: policy
    applies_to: ScannerChartColumns
    trigger: lista carregada, troca de página, filtro ou ordem, relógio de 5 min
    logic: SE a página visível muda ou passam 5 min ENTÃO pede a tendência dos tokens da página; SE chega resposta de pedido anterior ENTÃO descarta
    violation: a lista esperar a tendência, ou uma tendência de página antiga na tela, reprova o teste
    source: FR2.6, AC2.2.5, AC2.3.3
  - id: BR4.3
    statement: Carregando a tendência, a célula mostra a frase de carregamento do catálogo; na falha, cada célula mostra "—" e o aviso "Não foi possível carregar a tendência." aparece com "Tentar de novo", que repete só a tendência; a falha nunca vira UNKNOWN e o resto do scanner continua funcionando.
    category: policy
    applies_to: ScannerChartColumns
    trigger: estado da leitura da tendência
    logic: SE carregando ENTÃO texto de carregamento; SE falhou ENTÃO "—" e aviso com retry; SE deu certo ENTÃO Sparkline
    violation: a falha mostrada como unknown, ou a lista derrubada, reprova o teste
    source: FR2.7, AC2.3.1, AC2.3.2, AC2.3.3
  - id: BR4.4
    statement: O desenho da tendência tem aria-hidden, e a célula leva só para leitor de tela a direção — "em alta", "em baixa", "estável" ou "sem dados suficientes" — do catálogo; a coluna nunca é lida como vazia.
    category: policy
    applies_to: Sparkline
    trigger: renderização da célula pronta
    logic: SE a tendência está pronta ENTÃO SVG aria-hidden mais texto sr-only da direção
    violation: um SVG lido pelo leitor de tela, ou célula sem texto, reprova o teste
    source: FR2.5, AC2.2.3, NFR9
  - id: BR4.5
    statement: A linha da tendência fica em --gain em alta, --loss em baixa e --muted-foreground estável ou sem dados suficientes, 96×28, sem atributo style e sem texto próprio no componente; uma hora sem ponto fica sem linha; um ponto isolado (o único ponto, ou um ponto entre duas lacunas) é desenhado como um círculo pequeno na mesma cor, e a célula conta como pronta (não vazia).
    category: constraint
    applies_to: Sparkline
    trigger: renderização
    logic: SE direção UP ENTÃO classe de --gain; DOWN ENTÃO --loss; FLAT ou INSUFFICIENT com pontos ENTÃO --muted-foreground; lacuna entre horas ENTÃO segmento interrompido
    violation: um atributo style, um texto escrito no componente, ou uma linha ligando a lacuna reprova o teste
    source: FR2.4, C7
  - id: BR4.6
    statement: Em 360 px, as duas colunas novas rolam dentro do TableScroll, e a página não rola para o lado.
    category: constraint
    applies_to: ScannerTable
    trigger: tela estreita
    logic: SE a largura é 360 px ENTÃO a tabela rola na própria região
    violation: a página com rolagem lateral reprova o spec de largura de hoje
    source: NFR10, AC2.2.6

  # Grupo 5 — testes e carga
  - id: BR5.1
    statement: O spec do scanner que já roda no verify.sh (u1-walking-skeleton) ganha as conferências dos cabeçalhos "24h" e "Tendência", da variação unknown no selo neutro e da célula da tendência nunca vazia, com o texto só para leitor de tela; os testes Jest e os specs que dependem das colunas ou da ordem do Tab são ajustados para o mesmo comportamento e listados no resumo da Unit; as linhas do verify.sh não mudam.
    category: policy
    applies_to: testes da Unit
    trigger: geração de código
    logic: SE um teste lê a tabela do scanner ENTÃO confere o mesmo comportamento com as colunas novas
    violation: uma linha nova no verify.sh, ou um ajuste não listado, reprova a revisão
    source: FR2.8, AC2.1.4, Q2
  - id: BR5.2
    statement: O cenário de carga das séries ganha a lista do scanner e a leitura da tendência de 100 tokens (conferindo que a URL de 100 tokens, cerca de 5 KB, passa pelo proxy do Next.js e pelo servidor), com 20 pessoas, p95 ≤ 1 s por rota e cada contêiner abaixo de 900 MB, e o relatório registra as pausas do GC e o heap, sem portão; o texto do load-test.yml sai atualizado para o fundador colar.
    category: policy
    applies_to: ChartsLoadScenario
    trigger: geração de código
    logic: SE o cenário roda ENTÃO mede as duas rotas da U2 junto com a da U1
    violation: rota da U2 fora do cenário reprova a revisão
    source: FR5.1, NFR1, AC4.3.1, AC4.3.2, AC4.3.3
  - id: BR5.3
    statement: As fixtures e os testes de contrato que montam linhas do scanner à mão ganham o change24h obrigatório e são listados no resumo da Unit.
    category: constraint
    applies_to: testes de contrato
    trigger: geração de código
    logic: SE um teste monta ScannerRow ENTÃO inclui change24h
    violation: o contrato com additionalProperties false quebrar sem ajuste listado reprova a revisão
    source: C2
```

## Resumo

| Grupo | Regras | Ponto central |
|---|---|---|
| Variação de 24 h | BR1.1 a BR1.7 | amostra válida, preço atual da própria linha, referência da mesma fonte de 23 h 50 min a 24 h, motivos de `unknown` em ordem, 8 casas, seta pelo sinal da razão, sem ordem nova |
| Tendência | BR2.1 a BR2.4 | 24 horas UTC, última amostra da hora, direção de 1% sem divisão, uma só regra para U2 e U3, `unknown` sem linha plana |
| Leitura da tendência | BR3.1 a BR3.4 | 1 a 100 tokens, token desconhecido sem erro, escopo GLOBAL, limite do scanner, só pela interface do `marketdata` |
| Tela | BR4.1 a BR4.6 | posições sem foco, releitura, carregamento e falha, acessibilidade, cores do tema, 360 px |
| Testes e carga | BR5.1 a BR5.3 | spec atual ampliado, cenário de carga, fixtures de contrato |
