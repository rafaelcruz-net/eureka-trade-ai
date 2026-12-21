# Perguntas do Design Funcional da U1 (u1-base)

Contexto: a comparação das pranchetas Entrar, Estilo, WebNav e WebTop com o código mostrou que a paleta, os raios e as larguras já batem quase todos. As diferenças estão nos botões, na borda de campos e botões, no aviso, na sombra da entrada, nas regras de base e no rótulo dos campos. Dois pontos esbarram em regras do projeto e precisam de decisão.

## Q1. [Design] Qual borda usam os campos e os botões secundários?

O canvas usa #D5D9E2 (claro) e #33363D (escuro) na borda de campos e botões. O tema usa hoje #868C9C e #666C7A em `--input`, escurecidos pelo fundador para a borda de campo atingir o contraste de 3:1 que a regra de acessibilidade exige; a cor do canvas não atinge esse contraste.

A. Os campos mantêm a borda de hoje (`--input`, contraste de 3:1), como desvio aprovado por acessibilidade; os botões secundários e o "Tema escuro" usam a borda do canvas (variável nova `--btn-border`), porque o texto do botão já identifica o controle
B. Campos e botões usam a borda do canvas, e a regra de contraste de 3:1 da borda de campo deixa de valer
X. Other (please specify)

[Answer]: B

## Q2. [Produto] Quando o item "Carteira do bot" aparece no menu?

O canvas mostra o item sempre. Hoje ele só aparece quando o REAL está disponível para a conta; o REAL fica desligado por padrão e, nesta fase, só o fundador o usa.

A. Continua só quando o REAL está disponível para a conta, como desvio aprovado; quando aparece, segue a prancheta (com o selo REAL à direita)
B. Sempre, como no canvas
X. Other (please specify)

[Answer]: B

## Consolidated Summary Confirmation

- Q1: campos e botões usam a borda do canvas (#D5D9E2 no claro, #33363D no escuro); a exigência de contraste de 3:1 da borda de campo deixa de valer por decisão do fundador, e o teste de contraste muda junto; o anel de foco continua com 3:1.
- Q2: o item "Carteira do bot" aparece sempre no menu, como no canvas, com o selo REAL; sem o REAL disponível, a tela do REAL mostra "O REAL ainda não está disponível", sem criar carteira nem abrir caminho de operação; os testes que esperam o item escondido mudam junto.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
