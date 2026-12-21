# Perguntas do Design de Contratos

Contexto: as Units (`inception/units-generation/unit-of-work.md`) só têm contratos novos em duas fronteiras com a API, ambas no `openapi-guest.yaml`: a última ordem na lista de bots (`GET /api/v1/bots`, `listBots`, esquema `BotSummary`; Unit U2) e a comparação com o período anterior na rota do P&L (`GET /api/v1/pnl`, `getPnl`, que já recebe `from` e `to` do app e devolve `PnlReport`; Unit U3). Entre as Units do app não há contrato de rede: elas compartilham o tema e o kit. A revisão do design de domínio deixou dois pontos para cá: a fonte do total comparado e a definição de "última ordem" nos dois modos.

## Q1. [Arquitetura] De onde vêm os dois totais da comparação?

O "Total do período" de hoje vem do ledger. O período anterior só pode vir dos retratos horários, porque o não realizado de uma hora passada não fica no ledger. Totais de fontes diferentes podem divergir por taxas e marcação.

A. A comparação usa só os retratos horários, para os dois períodos: com a caixa marcada, a tela mostra, abaixo do "Total do período", o total do período anterior e a diferença entre os dois, ambos calculados pelos retratos (P&L total no fim da janela menos no início); o "Total do período" principal continua vindo do ledger, como hoje
B. O período anterior vem dos retratos e é comparado direto com o "Total do período" do ledger
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Qual é o formato do pedido da comparação?

A rota do P&L já recebe a janela (`from` e `to`) calculada pelo app no fuso do usuário.

A. Dois parâmetros opcionais novos, `previousFrom` e `previousTo`, calculados pelo app no fuso do usuário (o mesmo trecho de ontem para Hoje; as 168 horas anteriores para 7 dias); com eles, a resposta ganha um bloco `comparison` com o total atual e o anterior pelos retratos; janela anterior maior que 7 dias, futura ou fora dos 31 dias de retratos é recusada com 400 (`ProblemDetail`)
B. Um parâmetro `compare=previous`, e o servidor calcula a janela anterior; para isso, o app manda o fuso do usuário
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O que é a "última ordem" nos dois modos, e como aparece um bot que nunca operou?

A revisão apontou que no PAPER a ordem é uma execução e no REAL pode estar pendente, ambígua ou falha, e que "nunca operou" não é dado ausente.

A. PAPER: a hora da última execução do bot; REAL: a hora da última ordem REAL confirmada (pendentes, ambíguas, falhas e canceladas não contam). O campo é uma união: "nenhuma ordem" (o bot nunca operou; a tela mostra "Nenhuma ordem"), "em" com a data e hora, ou "desconhecido" (a leitura falhou; a tela mostra "desconhecido")
B. A hora da última ordem criada em qualquer estado, e "desconhecido" também para o bot que nunca operou
X. Other (please specify)

[Answer]: A

## Q4. [Arquitetura] Como a lista de bots busca a última ordem?

A. Em lote: uma consulta por modo para todos os bots da página, pelas interfaces públicas do `ledger` (PAPER) e da execução REAL, sem uma consulta por bot; a leitura entra no cenário de carga do painel
B. Uma consulta por bot
X. Other (please specify)

[Answer]: A

## Q5. [Arquitetura] Qual é a regra de versão do contrato?

A. Só mudanças aditivas: campos e parâmetros novos opcionais, nada removido nem renomeado; o app ignora campos desconhecidos; os tipos do app são gerados de novo e o `check:api` e os testes de contrato passam; o `openapi-guest.yaml` é do backend
B. Uma versão nova da rota (`/api/v2/...`)
X. Other (please specify)

[Answer]: A

## Q6. [Arquitetura] Como ficam os erros?

A. Pedido inválido (janela anterior errada) responde 400 em `ProblemDetail`; recurso de outra conta, 403 ou 404, nunca o dado; uma falha ao ler a última ordem de um modo não derruba a lista: o campo vem "desconhecido" e o erro vai para o log; as demais falhas seguem o padrão de hoje (5xx/503, repetido só quando é idempotente)
B. Qualquer falha na leitura da última ordem derruba a lista com 503
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a comparação usa só os retratos horários para os dois períodos; abaixo do "Total do período" aparecem o total anterior e a diferença, ambos pelos retratos; o "Total do período" principal continua vindo do ledger.
- Q2: parâmetros opcionais `previousFrom` e `previousTo` na rota do P&L, calculados pelo app no fuso do usuário; a resposta ganha o bloco `comparison`; janela anterior maior que 7 dias, futura ou fora dos 31 dias responde 400.
- Q3: PAPER usa a última execução; REAL usa a última ordem confirmada; o campo é uma união: "Nenhuma ordem", a data e hora, ou "desconhecido".
- Q4: a última ordem é buscada em lote, uma consulta por modo para a página, e entra no cenário de carga do painel.
- Q5: só mudanças aditivas; tipos do app gerados de novo; `check:api` e testes de contrato passam.
- Q6: janela errada responde 400 em `ProblemDetail`; outra conta, 403 ou 404; falha na última ordem não derruba a lista (campo "desconhecido" e log).

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
