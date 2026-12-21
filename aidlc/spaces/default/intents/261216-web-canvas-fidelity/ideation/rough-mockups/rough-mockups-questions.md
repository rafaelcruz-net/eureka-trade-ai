# Perguntas dos Esboços de Tela

Contexto: o canvas aprovado já tem as 21 pranchetas do app, desenhadas a 1440 px (`docs/design/reestilizacao-v2/canvas/`). O escopo (`ideation/scope-definition/scope-document.md`) diz que cada tela segue a sua prancheta nos dois temas.

## Q1. [Design] Qual é o papel dos esboços neste intent?

A. As pranchetas do canvas são os esboços: esta etapa registra, por tela, a rota do app, a prancheta e a estrutura dela (regiões, cartões, links e botões, tipografia e cores), sem desenhar nada novo
B. Desenhar esboços novos a partir do app de hoje
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q2. [Design] O que fazer com as telas e os estados que não têm prancheta própria?

Por exemplo, os estados de carregando, vazio e erro, a página não encontrada e as telas do REAL sem prancheta separada (carteira e depósito e saque dividem pranchetas).

A. Seguem a prancheta mais próxima e os componentes do canvas (cartões, botões, selos, tipografia), e entram no mapa de telas com a prancheta que seguem
B. Ficam como estão hoje
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Design] Como as telas ficam abaixo da largura das pranchetas?

As pranchetas têm 1440 px; o `captures` fotografa em 1280 px e 360 px.

A. A partir de 1280 px a tela segue a prancheta; abaixo disso o layout se adapta (menu em painel lateral, colunas e cartões empilhados) mantendo os mesmos cartões, tipografia e cores; em 360 px a página nunca rola para o lado
B. Só a largura de 1280 px segue a prancheta; o celular fica como está hoje
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Design] Que critérios de acessibilidade valem?

A. Os critérios básicos do beta: navegação por teclado, foco visível, rótulos visíveis, contraste de texto de 4,5:1 e de borda de campo e anel de foco de 3:1 nos dois temas, um h1 por tela, e cor nunca como único sinal
B. WCAG 2.1 AA completo já neste intent
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
