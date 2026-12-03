# Functional Design U1 (u1-discovery-paper) — Perguntas

Estas perguntas fecham os pontos que a revisão dos contratos deixou para esta etapa, conferidos no código atual: a criação do bot recebe só modelo, nome e mercado; a seleção entra no passo 2 do `PUT /api/v1/bots/{botId}/draft` (`DraftRequest.tokenSelection`); o conjunto de pesos de risco ativo (versão 1) tem o limite da faixa MÉDIA em 69.

## Q1. [Desenvolvimento] Onde o assistente grava a escolha "Descoberta automática"?

A. No passo 2 do `PUT /draft`: a seleção ganha um campo `kind` (`DISCOVERY`, `CUSTOM_RULES` ou `TOKENS`); `DISCOVERY` vai sem tokens nem regras; a criação (`POST /bots`) continua igual
B. Na criação (`POST /bots`), com um campo novo de seleção
X. Other (please specify)

[Answer]: A

## Q2. [Desenvolvimento] Como se edita a seleção de um bot que já saiu do rascunho?

A. Uma rota nova (`PUT /bots/{botId}/selection`) só para bots `VALIDATED`, `PAUSED` e `STOPPED`, que troca a seleção sem mudar o estado nem os limites; em `DRAFT` continua o `PUT /draft`; em `ACTIVE` a edição é recusada com o motivo "pause o bot"
B. Só pelo `PUT /draft`, voltando o bot para rascunho
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Qual é o limite de risco gravado na versão 1 do filtro padrão?

A. 69, o limite da faixa MÉDIA do conjunto de pesos ativo (versão 1), gravado como número junto com a versão dos pesos
B. Outro valor
X. Other (please specify)

[Answer]: A

## Q4. [Produto] O que acontece com os bots que já existem com tokens ou regras?

A. Continuam como estão: o `kind` deles é derivado (`TOKENS` se têm tokens, `CUSTOM_RULES` se têm só regras); só os bots novos vêm com "Descoberta automática" marcada
B. Passam todos para a descoberta automática
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Um dado que o scanner considera velho (fora do frescor) conta como `unknown` na descoberta?

A. Sim: na descoberta, dado fora do frescor conta como `unknown` e tira o token do ciclo, como o scanner já faz
B. Não: só dado ausente conta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- A escolha "Descoberta automática" é gravada no passo 2 do `PUT /draft`, com `kind` na seleção; a criação continua igual (Q1)
- Rota própria `PUT /selection` para bots `VALIDATED`, `PAUSED` e `STOPPED`, sem mudar estado nem limites; `DRAFT` continua pelo `/draft`; `ACTIVE` é recusado com "pause o bot" (Q2)
- O limite de risco da versão 1 é 69 (faixa MÉDIA do conjunto de pesos ativo), gravado com a versão dos pesos (Q3)
- Bots existentes ficam como estão, com `kind` derivado; só os novos vêm com a descoberta marcada (Q4)
- Na descoberta, dado fora do frescor conta como `unknown` e tira o token do ciclo (Q5)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
