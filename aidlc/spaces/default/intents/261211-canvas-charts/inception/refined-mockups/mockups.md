# Mockups refinados — Gráficos do canvas

Base:
- `ideation/rough-mockups/wireframes.md` (E1, E2, E3 e as regras comuns) e `user-flow.md`;
- `inception/user-stories/stories.md` (US1.1 a US3.2);
- `inception/requirements-analysis/requirements.md`;
- `refined-mockups-questions.md` (Q1 a Q3);
- as pranchetas `Main`, `PainelEscuro`, `Scanner` e `ScannerEscuro` (`docs/design/reestilizacao-v2/canvas/`).

Com dados, cada gráfico segue a prancheta: linha de 2,5 px na cor de destaque (`--primary`), grade fina em `--divider`, e as mesmas proporções:
- 640×220 no painel;
- 300×150 no detalhe;
- 96×28 na tendência.

Os estados abaixo completam o que a prancheta não desenha. Valem nos dois temas, porque as cores vêm só das variáveis do tema.

## M1 — Cartão do P&L PAPER no painel (US1.1 a US1.5)

### M1.1 Com dados, 1D (padrão)

```
+----------------------------------------------------------------+
| P&L PAPER                          Período [ 1D* ][ 7D ][ 30D ] |
|                                                                |
|  ..........................................................    |  <- grade --divider (decorativa)
|       .-.                                                      |
|    .-'   '-.        .--.                                       |  <- linha --primary 2,5 px
|  -'         '-....-'    '--.__                                 |
|  - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -   |  <- zero tracejado --muted-foreground (só se cruzar)
|     13h        17h        21h        01h        05h       09h  |
+----------------------------------------------------------------+
```

- O título "P&L PAPER" é h2. O grupo "Período" fica à direita do título e quebra para a linha de baixo abaixo de 480 px.
- O eixo X mostra rótulos no fuso do usuário, contados para trás a partir do último ponto:
  - **1D:** um a cada 4 h (6 rótulos), com o último na última hora fechada, e não "agora" (FR1.11);
  - **7D:** um por dia, com o dia da semana (7 rótulos);
  - **30D:** um a cada 5 dias, com `dd/mm` (6 rótulos).
- O número atual do P&L PAPER continua no cartão do modo PAPER do painel (`DashboardModeCards`), acima do cartão do gráfico. O cartão do gráfico não repete o número, e é ele que faz o papel da dica ausente (Q2).
- O eixo Y não tem rótulos. O valor atual está no número do painel ao lado (Q2).
- A linha do zero aparece só quando o período tem valores dos dois lados do zero ou encosta nele (Q3). Ela é tracejada, em `--muted-foreground`, com contraste de pelo menos 3:1. A grade, em `--divider`, é decorativa: não carrega informação e fica fora do critério de 3:1.

### M1.2 Histórico mais curto que o período (7D com 2 dias)

```
+----------------------------------------------------------------+
| P&L PAPER                          Período [ 1D ][ 7D* ][ 30D ] |
|                                                                |
|  [unknown] histórico desde 12/12                  .--.   .-'   |
|                                                 -'    '-'      |
|  seg     ter     qua     qui     sex     sáb     dom           |
+----------------------------------------------------------------+
```

- O trecho sem dado não tem linha. No canto esquerdo do trecho fica o selo neutro com o texto do `unknown` de hoje e, ao lado, "histórico desde dd/mm" no 7D e no 30D, ou "histórico desde HH:mm" no 1D.

### M1.3 Ponto `unknown` no meio

- A linha se interrompe naquela hora, ou naquele bloco de 4 h, e recomeça no ponto seguinte, sem tocar o zero. Um traço vertical pontilhado em `--unknown` marca a lacuna.
- Sempre que a janela tem um ponto `UNKNOWN` no meio, a linha de legenda acima do gráfico mostra o selo neutro com o texto do `unknown` de hoje e "horas sem dado no período". O nome acessível termina em ", com horas sem dado". Assim, a lacuna tem texto fora do SVG.
- Um ponto isolado entre duas lacunas vira um círculo de 3 px na cor da linha.

### M1.4 Sem nenhum retrato, mas com bot PAPER

```
+----------------------------------------------------------------+
| P&L PAPER                          Período [ 1D* ][ 7D ][ 30D ] |
|                                                                |
|      Ainda não há histórico. O primeiro ponto aparece em até   |
|      1 hora.                                                   |
+----------------------------------------------------------------+
```

### M1.5 Conta sem bot PAPER

- A mesma moldura, com "Crie um bot PAPER para ver a evolução do seu resultado." no lugar da frase acima. Ela aparece só quando a conta nunca teve bot PAPER.
- Uma conta que teve bots PAPER e excluiu todos continua com a série e com os estados de M1.1 a M1.3 (FR1.3).
- Não há link novo: a criação de bot continua no lugar de hoje (AC1.3.4).

### M1.6 Carregando e erro

- **Carregando:** "Carregando o gráfico…" em `--text-secondary`, centralizado na área do gráfico, que mantém a altura para a página não pular.
- **Erro:** o `CardError` de hoje do painel, dentro do cartão, com a ação de tentar de novo. Os outros cartões do painel continuam.

### M1.7 Em 360 px

- O gráfico ocupa a largura do cartão, com altura de 160 px. Os botões ficam numa linha abaixo do título, e o eixo X mostra 4 rótulos.
- A página não rola para o lado.

## M2 — Colunas "24h" e "Tendência" no scanner (US2.1 a US2.3)

```
+-----------+----------+-------------+-----+---------------------+
| Token     | Preço    | 24h         | ... | Tendência           |
+-----------+----------+-------------+-----+---------------------+
| TOKEN A   | 0,0110   | ▲ +10,00%   | ... |  __/\_/‾‾  (--gain) |
| TOKEN B   | 0,0200   | ▼ −3,10%    | ... |  ‾‾\_/\__  (--loss) |
| TOKEN C   | 0,0050   | ▲ +0,40%    | ... |  ~~~~~~~~ (--muted-fg)|
| TOKEN D   | unknown  | [unknown]   | ... |  [unknown]          |
+-----------+----------+-------------+-----+---------------------+
```

- **Coluna "24h":**
  - fica logo depois de "Preço", alinhada à direita, em JetBrains Mono;
  - leva o sinal escrito ("▲ +" ou "▼ −") e a cor `--gain` ou `--loss`;
  - zero exato fica em `--text-secondary`, sem seta;
  - o `unknown` aparece no selo neutro.
- **Coluna "Tendência":**
  - é a última coluna antes das ações, com 96×28;
  - a linha tem 1,8 px na cor da direção: `--gain` em alta, `--loss` em baixa e `--muted-foreground` estável, para não confundir com a cor do `unknown` (Q1);
  - uma hora sem amostra fica sem linha;
  - sem nenhum ponto, a célula mostra o selo neutro com o `unknown`.
- **Carregando a tendência:** "Carregando a tendência…" em `--text-secondary` na célula. As outras colunas já aparecem.
- **Falha da tendência:** "—" em cada célula da coluna, e acima da tabela o aviso "Não foi possível carregar a tendência.", com o botão "Tentar de novo", no padrão do `DataSourceNotice`.
- **Em 360 px:** as duas colunas entram na tabela que rola dentro do `TableScroll`, e a página não rola para o lado.

## M3 — Gráfico de preço no detalhe do token (US3.1, US3.2)

```
+----------------------------------------------+
| TOKEN A                         0,0110       |
|                                 ▲ +10,00%    |
|  Intervalo [ 1h* ][ 4h ][ 1D ]               |
|      .--.     .-'                            |  <- --primary 2,5 px, 300x150
|  .--'    '---'                               |
|  10:05        10:35         11:00            |
+----------------------------------------------+
| (avaliação do token, como hoje)              |
```

- O preço atual e a variação de 24 h aparecem antes do gráfico e não esperam por ele. O 5m sai.
- **Eixo X:** rótulos `HH:mm` no fuso do usuário:
  - **1h:** a cada 15 min (5 rótulos);
  - **4h:** a cada 1 h (5 rótulos);
  - **1D:** a cada 4 h (6 rótulos);
  - **em 360 px:** só 3 rótulos, o primeiro, o do meio e o último.
- **Janela sem dado:** a linha começa no primeiro ponto. O trecho anterior tem o selo neutro do `unknown` e "histórico desde HH:mm".
- **Lacuna no meio do 1h, do 4h ou do 1D:** um balde de 5 min ou uma hora `UNKNOWN` interrompe a linha, com o mesmo traço pontilhado e a mesma legenda de M1.3.
- **Sem nenhum ponto:** "Ainda não há histórico. O primeiro ponto aparece em até 5 minutos.", com os botões visíveis.
- **Carregando:** "Carregando o gráfico…" na área do gráfico.
- **Erro:** o selo de erro com "Não foi possível carregar o gráfico de preço." e o botão "Tentar de novo". A avaliação continua abaixo.
- **Em 360 px:** o detalhe já ocupa a largura da tela, e o gráfico acompanha, com 140 px de altura.

## Rastreio para as histórias

| Mockup | Histórias |
|---|---|
| M1.1, M1.6, M1.7 | US1.1, US1.3, US1.5 |
| M1.2, M1.3 | US1.2 |
| M1.4, M1.5 | US1.3 |
| M2 | US2.1, US2.2, US2.3 |
| M3 | US3.1, US3.2 |

## Diferenças em relação às pranchetas (lista do fundador)

1. O P&L abre no 1D, e o último rótulo é a última hora fechada.
2. O 5m sai do detalhe.
3. Os estados sem dado, parcial, `unknown`, carregando e erro seguem o guia de estilo.
4. A tendência sem amostras mostra o `unknown`, e não linha plana. A estável fica em `--muted-foreground`.
5. A linha do zero do P&L aparece quando cruza o zero, em `--muted-foreground`.
6. A frase da conta sem bot PAPER é nova.
7. A tendência tem 24 pontos por hora, vindos de uma leitura separada.
8. A legenda "horas sem dado no período" aparece quando há lacuna no meio.

## Assumptions & Open Questions

None.
