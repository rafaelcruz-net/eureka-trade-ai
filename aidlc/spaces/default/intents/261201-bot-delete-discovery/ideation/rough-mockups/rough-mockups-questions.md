# Esboços de Tela — Perguntas

Já valem para todas as telas, pelas regras do projeto: tema escuro, textos em português do Brasil, teclado e foco visível, rótulos visíveis, cor sempre acompanhada de texto ou ícone, e a largura de 360 px sem rolagem lateral. As telas afetadas são `/bots/new` (assistente), `/bots`, `/bots/[botId]` no app do usuário e uma tela nova no admin.

## Q1. [Design] Onde fica a ação de excluir um bot?

A. Na tela do bot (`/bots/[botId]`), junto de pausar e parar
B. Na lista de bots (`/bots`), num menu em cada linha
C. Nos dois lugares
D. Not yet defined
X. Other (please specify)

[Answer]: C

## Q2. [Design] Excluir pede confirmação?

O "Desfazer" aparece por alguns segundos depois de excluir; o rascunho que nunca operou é apagado de verdade, sem desfazer.

A. Bots com desfazer não pedem confirmação, só mostram o aviso "Desfazer"; o rascunho apagado de verdade pede confirmação
B. Todo bot pede confirmação e, depois, ainda mostra o aviso "Desfazer"
C. Not yet defined
X. Other (please specify)

[Answer]: B

## Q3. [Design] Como a descoberta automática aparece na etapa 2 do assistente de criação?

A. Uma opção "Descoberta automática" marcada por padrão, que mostra os filtros em uso, com um botão "Usar meus filtros" e o campo de mint como alternativa
B. A seleção pode ficar vazia sem destaque; os filtros em uso aparecem só depois, na tela do bot
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Design] O que a tela de um bot em descoberta automática mostra?

A. O selo "Descoberta automática", os filtros em uso e os tokens escolhidos no último ciclo, com fonte e horário
B. Só o selo e os filtros em uso
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Design] Onde o administrador ajusta o filtro padrão?

A. Uma tela nova no admin, com os campos do filtro e o histórico das mudanças
B. Uma seção dentro de uma tela que já existe no admin
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Excluir: na tela do bot (junto de pausar e parar) e na lista de bots, num menu em cada linha (Q1)
- Confirmação: todo bot pede confirmação antes de excluir; depois, os bots marcados ainda mostram o aviso "Desfazer" por alguns segundos (Q2)
- Assistente, etapa 2: "Descoberta automática" marcada por padrão, mostrando os filtros em uso, com "Usar meus filtros" e o mint como alternativa (Q3)
- Tela do bot em descoberta: selo "Descoberta automática", filtros em uso e tokens escolhidos no último ciclo, com fonte e horário (Q4)
- Admin: tela nova para o filtro padrão, com os campos e o histórico das mudanças (Q5)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
