# Componentes de tela — U3 `u3-token-price-chart`

Base:
- `rules.md` (BR5.1 a BR5.8, BR6.2);
- `inception/contract-design/contract-summary.md` (C4, C7);
- `inception/refined-mockups/` (M3, `LineChart` e `PeriodToggle` do `interaction-spec.md`, `accessibility-checklist.md`);
- o que já existe no `apps/web`: `AssessmentPanel` e `Change24hCell` em `features/scanner`, e `LineChart`, `PeriodToggle` e `chart-geometry` em `components/charts` (U1).

## Hierarquia

```
ScannerScreen (existe; passa ao painel a linha carregada do token escolhido)
└── AssessmentPanel (existe; role="dialog" não modal, Esc e "Fechar" como hoje)
    ├── header: título e "Fechar" (existe)
    ├── TokenPriceSummary (novo)            -- preço atual e variação de 24 h da linha carregada
    ├── TokenDetailPriceChart (novo)
    │   ├── PeriodToggle (ChartKit, existe)  -- grupo "Intervalo": 1h, 4h, 1D
    │   ├── legenda (dentro do componente)   -- selo neutro unknown + "histórico desde HH:mm" ou a legenda da lacuna
    │   ├── LineChart (ChartKit, existe)     -- SVG, altura do detalhe
    │   └── erro do gráfico                  -- selo de erro + "Tentar de novo", só no estado error
    └── conteúdo da avaliação (existe; carrega como hoje, sem esperar o gráfico)
```

`TokenPriceSummary`, `TokenDetailPriceChart`, o hook da série e a função de derivação ficam em `features/scanner`, junto do painel. O `ChartKit` continua em `src/components/charts`, fora de `src/components/ui`.

## AssessmentPanel (muda de forma aditiva)

- **Props novas (opcionais):** `row?: ScannerRow`, a linha do token na lista carregada. O `ScannerScreen` passa a linha atual a cada atualização de 15 s da lista, e passa `undefined` quando o token não está mais nela (BR5.2).
- **Ordem no painel:** título, topo (`TokenPriceSummary`), gráfico e avaliação. O gráfico não fica dentro da região `aria-live` da avaliação, para a releitura de 5 min não ser anunciada.
- **Sem mudança:** a leitura da avaliação, os estados dela, o Esc, o "Fechar" e a volta do foco para a linha. Os testes atuais do painel continuam verdes (BR5.8).
- **Troca de token:** o gráfico é montado com uma chave por `chain:mint`, então abrir o painel de outro token volta ao 1h e descarta o que estava em curso (BR5.1).

## TokenPriceSummary

- **Props:** `row?: ScannerRow`.
- **Saída:** com `row`, o preço com a mesma formatação da célula "Preço" de hoje e a variação com o `Change24hCell` da U2 (seta, sinal escrito e cor do tema). Sem `row`, o selo neutro do `unknown` no lugar dos dois (BR5.2).
- **Leitura:** nenhuma. O componente aparece com o painel, antes do gráfico e da avaliação.
- **Teste:** `data-testid` `token-price-summary`, com `data-status` `KNOWN` ou `UNKNOWN` no preço.

## TokenDetailPriceChart

- **Props:** `chain`, `mint`, `symbol`, `timeZone?` e `onUnauthenticated`.
- **Estado interno:**
  - `window`: `1h`, `4h` ou `1D`, começando em `1h` (BR5.1);
  - `view`: um dos seis estados de BR5.3, mais a série derivada.
- **Leituras:** o hook `useTokenPriceHistory(chain, mint, window)` chama o cliente gerado do OpenAPI (`getTokenPriceHistory`) (BR5.4):
  - na montagem;
  - na troca de janela;
  - no "Tentar de novo";
  - a cada 5 min, com um temporizador limpo na desmontagem.

  Cada pedido leva um identificador crescente, e a resposta de um pedido que não é o último é ignorada. A releitura de 5 min não volta ao carregamento.
- **Respostas:**
  - 200 vai para a derivação;
  - um `Problem` com `code` `TOKEN_NOT_FOUND` vai para `empty`, nunca para erro (BR5.3);
  - 401 chama `onUnauthenticated`, como o painel faz hoje;
  - qualquer outra falha vai para `error`, só no gráfico.
- **Derivação:** uma função pura, `price-chart-view.ts`, testada sozinha. Ela recebe a resposta e o símbolo e devolve:
  - o estado (BR5.3), pela ordem total, com `f` a posição do primeiro `KNOWN` e o primeiro caso que vale ganhando:
    1. `empty` quando não há ponto `KNOWN` (sem `firstPointAt`);
    2. `gap` quando há `UNKNOWN` depois de `f`, de qualquer motivo, ou `UNKNOWN` antes de `f` com motivo diferente de `BEFORE_HISTORY` (inclusive motivo desconhecido);
    3. `partial` quando há pontos antes de `f`, todos `BEFORE_HISTORY`, e só `KNOWN` depois de `f`;
    4. `ready` quando todos os pontos são `KNOWN`.

    Os estados `loading`, `error` e o `empty` do `TOKEN_NOT_FOUND` vêm antes, do hook, e não passam pela função. Um único `KNOWN` dá `partial` (se for o último ponto e os anteriores forem `BEFORE_HISTORY`) ou `gap`, e é desenhado como o ponto isolado do `LineChart`. Os casos da tabela de exemplos da `functional-spec.md` são os testes da função;
  - `historySince`, presente quando o primeiro ponto é `UNKNOWN(BEFORE_HISTORY)` e há `KNOWN`, mostrado no `partial` e também no `gap`;
  - a frase do `empty` da janela: a do 1h e do 4h ("até 10 minutos") ou a do 1D ("até 1 h 10 min");
  - os pontos do `LineChart`, com `{ status: 'KNOWN', amount: price }` ou `{ status: 'UNKNOWN' }`, decididos só pelo `status`. O `reason` é lido como texto, e um motivo desconhecido vira lacuna (BR5.7);
  - o texto de "histórico desde HH:mm", no fuso do usuário;
  - o nome acessível, com o símbolo, a janela, a direção da resposta e o acréscimo de lacuna (BR5.5).
- **Ligação com o `LineChart`:**
  - `zeroLine={false}`;
  - `tickFormat="hour"`;
  - o passo dos rótulos: 3 pontos no 1h, 12 no 4h e 4 no 1D;
  - 3 rótulos abaixo de 640 px;
  - a altura do detalhe;
  - `emptyText` com a frase de vazio ou com "Carregando o gráfico…";
  - `errorSlot` com o erro do gráfico (BR5.6).
- **Erro do gráfico:** o selo de erro do kit (variante de erro do `badge.tsx`), com "Não foi possível carregar o gráfico de preço." e um `Button` "Tentar de novo" que repete só o pedido da janela atual (BR5.3).
- **Textos** (catálogo do scanner em português do Brasil, nenhum dentro dos componentes):
  - "Intervalo";
  - os rótulos 1h, 4h e 1D;
  - "Carregando o gráfico…";
  - "Ainda não há histórico. O primeiro ponto aparece até 10 minutos depois da primeira cotação do token." (1h e 4h);
  - "Ainda não há histórico. O primeiro ponto aparece até 1 h 10 min depois da primeira cotação do token." (1D);
  - "histórico desde {hora}";
  - as legendas da lacuna;
  - "Não foi possível carregar o gráfico de preço.";
  - "Tentar de novo";
  - os nomes acessíveis por janela, com as quatro direções.
- **Teste:** `data-testid` `token-price-chart`, com `data-window` (`1h`, `4h` ou `1D`). O `LineChart` interno mantém `data-testid="line-chart"` e o `data-state` dele.

## LineChart (ChartKit, props novas só aditivas e opcionais, C7)

- `tickStep?: number`: troca o passo fixo do `tickFormat` (hoje 4 no `hour`). Sem a prop, o P&L continua igual.
- `narrowTicks?: number`: a quantidade de rótulos abaixo de 640 px. O padrão continua 4, e o detalhe usa 3: o primeiro, o do meio e o último.
- `size?: 'card' | 'detail'`: `card` (padrão) mantém `h-40` e `sm:h-56`. `detail` usa `h-36` em todas as larguras, também nos estados `loading` e `empty`.
- **Sem mudança:** a geometria pura, as lacunas pontilhadas em `--unknown`, o ponto isolado, `role="img"`, nada focável dentro do SVG, nenhum `style` e nenhum texto próprio. Os testes atuais do `LineChart` e do cartão do P&L continuam verdes.

## PeriodToggle (ChartKit, sem mudança)

`groupLabel="Intervalo"`, `options={['1h','4h','1D']}`, `value` e `onChange`. É um `role="group"` com `aria-label`, com botões nativos com `aria-pressed`, área de toque de 44×44 px e o anel `--ring` (BR5.1).

## Validação de formulário

Não há formulário: os botões só escolhem entre três valores fixos, e o painel não recebe texto da pessoa.

## Testes da camada

- **Jest:**
  - `price-chart-view`: cada linha da tabela de exemplos de estado da `functional-spec.md` (inclusive o ponto único, o `gap` com "histórico desde" e o trecho `UNKNOWN` no fim), a frase do vazio por janela, `TOKEN_NOT_FOUND` como vazio, motivo desconhecido como lacuna, o nome acessível com as quatro direções e com o acréscimo de lacuna, e o "histórico desde" no fuso;
  - `useTokenPriceHistory`: o descarte de resposta atrasada na troca de janela, a releitura de 5 min com relógio falso, a releitura sem voltar ao carregamento, o retry e o relógio parado ao desmontar;
  - `TokenDetailPriceChart`: abre no 1h, o `aria-pressed`, o erro só no gráfico com o topo e a avaliação na tela, e o vazio com os botões visíveis;
  - `TokenPriceSummary`: com e sem linha;
  - `AssessmentPanel`: o Esc com o foco num botão de intervalo, e o topo antes do gráfico;
  - `LineChart`: as props novas (passo, 3 rótulos, altura do detalhe), sem `style`;
  - o teste de termos proibidos nos textos novos.
- **Ajustes listados no resumo da Unit:**
  - o `fakeApi` dos testes do scanner ganha `getTokenPriceHistory`;
  - os testes do `AssessmentPanel` passam a montar o painel com a linha;
  - nenhum teste atual muda de comportamento.
- **Ponta a ponta:** o spec `u4-discovery` ganha as conferências de BR6.2, sem spec novo, sem seeder e sem linha nova no `verify.sh`.

## Assumptions & Open Questions

- [assumption] A altura do gráfico no detalhe é `h-36` (144 px) em todas as larguras, a classe do `interaction-spec.md`, no lugar dos 140 px de M3 em 360 px. Os 4 px a mais evitam um valor solto numa classe.
- [assumption] Os rótulos contam para trás a partir do último ponto, como no P&L (BR5.9 da U1). Isso dá 4 rótulos no 1h (a cada 15 min) e 4 no 4h (a cada 1 h), contra os 5 de M3, porque as janelas de 12 e 48 baldes cobrem 55 min e 3 h 55 min. A diferença vai para a lista do fundador.
- [assumption] A legenda e o acréscimo do nome acessível seguem M1.3 no 1D ("horas sem dado no período" e ", com horas sem dado"). No 1h e no 4h, eles dizem "intervalos de 5 min sem dado no período" e ", com intervalos sem dado", porque o balde ali é de 5 min. O texto novo vai para a lista do fundador.
- [assumption] O gráfico fica fora da região `aria-live` da avaliação, para a releitura de 5 min não ser anunciada pelo leitor de tela; o estado de erro do gráfico usa `role="alert"` como os erros de hoje.
