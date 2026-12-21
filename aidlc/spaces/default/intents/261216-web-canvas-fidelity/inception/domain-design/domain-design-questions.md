# Perguntas do Design de Domínio

Contexto: o intent muda o visual do `apps/web` em camadas (tema, kit, moldura, telas) e acrescenta duas leituras da API: a última ordem de cada bot (história US2.2) e a comparação com o período anterior no P&L (história US3.5). O backend é um monólito modular, com módulos que só falam entre si pela interface pública (`bots`, `ledger`, `pnl`, `realexecution` e outros). A lista de bots vem da rota `listBots` do módulo `bots`; o P&L vem da rota `getPnl` do módulo `pnl`; os retratos horários do P&L PAPER ficam no módulo `pnl`.

## Q1. [Arquitetura] Onde entra a "última ordem" de cada bot?

A. Um campo novo na resposta da lista de bots (`listBots`, módulo `bots`), preenchido pela interface pública do dono de cada modo: o `ledger` para as ordens PAPER e a execução REAL (`realexecution`) para as ordens REAL; cada bot só consulta o próprio modo; sem ordem, o campo vem `unknown`
B. Uma rota nova no módulo `ledger` que devolve a última ordem de cada bot da conta
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Quais números do P&L ganham a comparação com o período anterior?

Os retratos horários guardam o P&L PAPER total de cada hora; o realizado, o não realizado e as taxas por hora não ficam guardados.

A. Só o "Total do período", que os retratos horários permitem calcular; os outros três números não mostram comparação
B. Os quatro números, guardando também realizado, não realizado e taxas nos retratos
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Onde a comparação com o período anterior é calculada?

A. No servidor, no módulo `pnl`, a partir dos retratos horários: a rota do P&L (`getPnl`) aceita um parâmetro opcional para o período anterior e devolve o total do período anterior ou `unknown`, em decimal exato, só PAPER, com o tenant do contexto de autenticação
B. No app, a partir da série horária que a rota de histórico já entrega
X. Other (please specify)

[Answer]: A

## Q4. [Arquitetura] Como se organiza o lado do app?

A. Em camadas, cada uma dependendo só das de baixo: o tema (`theme.css`, as duas paletas e as medidas), o kit (`src/components/ui`, com as variantes só do app), a moldura (menu e topo) e as telas por área (entrada, painel, scanner, bots, P&L, conta, convite e termos, REAL); a suíte do `captures` é um componente à parte, que só lê as telas
B. Por tela, cada uma com o seu próprio estilo, sem camada de kit
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a última ordem é um campo novo na resposta da lista de bots (módulo `bots`), preenchido pela interface pública do `ledger` (PAPER) e da execução REAL; cada bot só no próprio modo; sem ordem, `unknown`.
- Q2: só o "Total do período" ganha a comparação; os outros três números não.
- Q3: a comparação é calculada no servidor, no módulo `pnl`, a partir dos retratos horários; a rota do P&L aceita um parâmetro opcional e devolve o total do período anterior ou `unknown`, em decimal exato, só PAPER, com o tenant do contexto.
- Q4: o app em camadas: tema, kit (com variantes só do app), moldura e telas por área; a suíte do `captures` é um componente à parte que só lê as telas.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
