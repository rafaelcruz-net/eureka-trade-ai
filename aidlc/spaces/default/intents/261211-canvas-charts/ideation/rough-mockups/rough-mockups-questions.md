# Esboços — Gráficos do canvas — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1 a B3), as pranchetas `Main`, `PainelEscuro`, `Scanner` e `ScannerEscuro` em `docs/design/reestilizacao-v2/canvas/` e o guia de estilo `Estilo.dc.html`.

Já decidido e não perguntado de novo:
- o sistema de design: o canvas e o guia de estilo da reestilização, nos dois temas, com as larguras de 1280 px e 360 px e nada rolando para o lado;
- a acessibilidade básica do beta (`project.md`): teclado, foco visível, rótulos visíveis e cor sempre com texto;
- o trecho sem dado aparece como `unknown`, com "histórico desde <data>" [viabilidade, Q5];
- as janelas do detalhe do token: 1h, 4h e 1D [viabilidade, Q4];
- as colunas "24h" e "Tendência" na tabela do scanner [escopo, Q3].

## Q1. [Design] Qual período o gráfico do P&L PAPER mostra ao abrir o painel?

A prancheta `Main` abre com o 7D escolhido, num grupo de botões 1D, 7D e 30D.

A. 7D, como na prancheta; o grupo de botões mostra o escolhido com `aria-pressed`, e a escolha não é guardada entre visitas
B. 1D, porque nos primeiros dias depois da implantação só esse período terá dado
C. 7D, e a escolha fica guardada no navegador entre visitas
X. Other (please specify)

[Answer]: B

## Q2. [Design] Como um leitor de tela entende o gráfico?

A prancheta dá ao gráfico um nome acessível que resume a tendência, por exemplo "Gráfico do P&L PAPER nos últimos 7 dias, em alta".

A. O nome acessível resume o período e a direção ("em alta", "em baixa", "estável" ou "sem dados suficientes"), e o primeiro e o último valor aparecem em texto ao lado do gráfico, com a data do início do histórico
B. Só o nome acessível com o resumo, sem texto ao lado
C. O nome acessível e, escondida para a tela mas lida pelo leitor, uma tabela com todos os pontos
X. Other (please specify)

[Answer]: B

## Q3. [Produto] O que o gráfico mostra antes do primeiro retrato?

Na primeira hora depois da implantação, ou numa conta nova, não há nenhum ponto ainda.

A. O cartão do gráfico mostra o texto "Ainda não há histórico. O primeiro ponto aparece em até 1 hora.", sem linha e sem eixo, e os botões de período continuam visíveis
B. O cartão do gráfico fica escondido até existir o primeiro ponto
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o gráfico do P&L PAPER abre no 1D, porque nos primeiros dias depois da implantação só esse período terá dado; o 7D e o 30D ficam nos botões ao lado. Isso muda o 7D escolhido da prancheta e entra na lista de diferenças do fundador.
- Q2: o leitor de tela recebe só o nome acessível do gráfico, com o período e a direção ("em alta", "em baixa", "estável" ou "sem dados suficientes"), sem texto de apoio ao lado.
- Q3: antes do primeiro retrato, o cartão mostra "Ainda não há histórico. O primeiro ponto aparece em até 1 hora.", sem linha nem eixo, e os botões de período continuam visíveis.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
