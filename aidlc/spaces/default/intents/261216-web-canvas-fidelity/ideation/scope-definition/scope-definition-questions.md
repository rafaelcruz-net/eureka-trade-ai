# Perguntas da Definição do Escopo

Contexto: a declaração do intent e a viabilidade já decidiram que entram as 21 pranchetas do app, cada tela nos dois temas, que as regras de base do `globals.css` saem e que cada parte fecha com a comparação lado a lado aprovada pelo fundador. Falta decidir como dividir o trabalho em partes e três pontos que mudam o tamanho das partes.

## Q1. [Produto] Como dividir o trabalho em partes, e em que ordem?

Todas as 21 pranchetas são obrigatórias. A ordem decide o que você vê primeiro na comparação.

A. Base primeiro, depois por área: B1 a base (tirar as regras de base do `globals.css`, sombras, raios, pesos e cor de link no tema, ajustes do kit, a moldura das pranchetas WebNav e WebTop, a entrada da prancheta Entrar e o guia Estilo); B2 o painel (Main e PainelEscuro) e o scanner (Scanner e ScannerEscuro); B3 o resto do PAPER (WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite e WebTermos); B4 as telas do REAL (WebReal, WebRealAtivacao, WebRealModo, WebRealOrdens e WebRealSaque)
B. Uma parte por tela, na ordem do menu
C. Tudo numa parte só, com uma comparação no fim
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O que fazer com os desvios do app aceitos no intent anterior?

O intent anterior aceitou desvios em que o app manteve partes "de hoje" em vez da prancheta (por exemplo, "Seus bots fica como a lista de hoje" e "detalhe do bot com as partes de hoje").

A. Todos os desvios do app do intent anterior deixam de valer e vale a prancheta; só ficam os desvios que a CSP, as regras do projeto ou a estrutura lida pelos specs exigem, cada um revisto de novo pelo fundador
B. Manter os desvios já aceitos e mudar só o resto
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O que fazer onde a prancheta usa peso 500 num texto (fora dos números)?

O app só tem a Plus Jakarta Sans em 400, 600 e 700; os números usam a JetBrains Mono, que já tem 500. Algumas pranchetas (Estilo, Scanner e WebPnl) usam peso 500.

A. Acrescentar o arquivo WOFF2 da Plus Jakarta Sans 500 ao app, como arquivo de fonte (não pacote), e mudar junto a lista fechada do teste de fontes
B. Usar o peso 600 onde a prancheta pede 500
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] Como rodar o `captures` só com as telas de uma parte?

Hoje o workflow `captures` roda a suíte inteira. Só o fundador muda os arquivos de `.github/workflows/`.

A. A suíte passa a aceitar a lista de telas da parte (um filtro por nome); o fundador acrescenta o campo ao `captures.yml` a partir de um texto pronto que a geração de código entrega
B. Rodar a suíte inteira em cada parte, sem mudar o workflow
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
