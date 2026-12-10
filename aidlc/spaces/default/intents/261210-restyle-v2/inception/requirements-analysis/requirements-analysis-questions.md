# Análise de requisitos — Perguntas

Base: a descrição inicial do intent, `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/constraint-register.md` e `raid-log.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md`, `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/`).

Quase tudo já foi decidido nas etapas anteriores: as duas paletas, o tema claro na primeira visita, o script do tema com o nonce, a Plus Jakarta Sans, o selo de seis variantes, as capturas nos dois temas e o que não muda. Estas perguntas tratam só do que ainda falta.

## Q1. [Escopo] Os gráficos do canvas (o gráfico do P&L no painel e a tendência de preço no scanner) estão como "desejável" no escopo, só se não mudarem dados nem os textos que os specs leem. Como tratá-los?

A. Ficam no intent como desejáveis: entram só onde a API de hoje já entrega a série de dados que o gráfico precisa, sem rota nem contrato novo; onde não entrega, o gráfico fica fora e entra numa lista para um intent futuro (Recomendada: segue a regra do escopo e não arrisca o contrato)
B. Ficam fora deste intent; vão inteiros para um intent futuro
C. Entram mesmo que precisem de um campo novo na API
X. Other (please specify)

[Answer]: A

## Q2. [Comportamento] A pessoa troca o tema numa aba e tem outra aba do mesmo app aberta. O que acontece na outra aba?

A. A outra aba segue a escolha na próxima vez que carregar a página; nada muda nela na hora (Recomendada: mais simples, sem código que escuta o armazenamento, e o tema certo aparece na próxima navegação)
B. A outra aba troca de tema na hora, ouvindo a mudança no armazenamento do navegador
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] O levantamento do código mostrou que a CSP do `apps/admin` já aceita `style-src 'unsafe-inline'` hoje (a regra fixa sobre a CSP cobre só o `apps/web`). Esta reestilização mexe nisso?

A. Não: a CSP do admin fica como está; o requisito é só não afrouxá-la mais, e o ponto vai para a lista de pendências do fundador (Recomendada: endurecer a CSP do admin é uma mudança de segurança fora do escopo visual)
B. Sim: este intent tira o `'unsafe-inline'` do `style-src` do admin, como no web
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: os gráficos do canvas entram só onde a API de hoje já entrega a série de dados, sem rota nem contrato novo; os demais vão para uma lista de um intent futuro.
- Q2: outra aba aberta segue o tema escolhido na próxima vez que carregar a página.
- Q3: a CSP do `apps/admin` fica como está (não é afrouxada mais), e o `'unsafe-inline'` dela entra na lista de pendências do fundador.

Does this all look correct before I generate the requirements artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
