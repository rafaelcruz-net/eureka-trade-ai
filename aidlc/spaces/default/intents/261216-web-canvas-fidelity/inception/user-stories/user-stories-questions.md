# Plano das Histórias de Usuário

## Plano

- **Personas**: quem usa o app e quem revisa o visual.
- **Formato**: "Como [persona], quero [objetivo], para [benefício]", com critérios de aceite no formato Dado/Quando/Então e compatíveis com INVEST.
- **Prioridade**: MoSCoW por história, a partir dos requisitos; a fronteira final vem no planejamento da entrega.
- **Divisão**: as perguntas abaixo decidem a divisão e fecham três pontos que a revisão dos requisitos deixou em aberto (a lista das leituras novas da API, a comparação com o período anterior no P&L e a base do tema escuro).

## Q1. [Produto] Quem são as personas?

A. Duas: o convidado do beta, que usa as telas do PAPER, e o fundador, que revisa o visual, aprova as partes e é o único que usa as telas do REAL nesta fase
B. Três: o convidado, o fundador como usuário do REAL e o fundador como revisor do visual, separados
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Como dividir as histórias?

A. Um épico por parte (B1 base, B2 painel e scanner, B3 resto do PAPER, B4 REAL), com uma história por tela ou componente e uma para a comparação de cada parte
B. Uma história por requisito funcional
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Como fica a lista das leituras novas da API (requisito FR9)?

A revisão apontou que a mudança na API está sem limite. Os dois exemplos já citados são a "Última ordem" em "Seus bots" e "Comparar com o período anterior" no P&L.

A. Fica fechada agora em duas leituras: a data e hora da última ordem de cada bot (para "Seus bots" no painel) e a comparação com o período anterior no P&L (Q4); qualquer outro elemento de prancheta sem dado que apareça depois vira desvio e vai ao fundador, sem nova leitura neste intent
B. Fica aberta: cada leitura nova vira uma história depois que o design listar e o fundador aprovar
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Como funciona "Comparar com o período anterior" no P&L?

Os retratos horários do P&L PAPER ficam 31 dias. Comparar 30 dias com os 30 anteriores pediria cerca de 60 dias de dado.

A. A caixa vale para Hoje e 7 dias, cujo período anterior cabe nos 31 dias; em 30 dias e Tudo ela fica desligada, com uma explicação; quando falta dado do período anterior, a comparação mostra "desconhecido", nunca zero; é só PAPER e nunca soma modos; o cálculo segue a ordem de testes antes do código do núcleo financeiro
B. Tirar a comparação do intent e registrá-la como desvio aprovado
C. Aumentar a retenção dos retratos para 62 dias e comparar em todos os períodos
X. Other (please specify)

[Answer]: A

## Q5. [Design] Contra o que o tema escuro das telas sem prancheta escura separada é conferido?

Cada prancheta do canvas traz as duas paletas e pode ser aberta no modo escuro, mas só o painel e o scanner têm uma prancheta escura separada.

A. Cada prancheta é aberta no modo escuro do próprio canvas, e a captura escura da tela é comparada com ela; no painel e no scanner, vale a prancheta escura separada
B. Pelos papéis de cor da prancheta clara, trocados pela paleta escura do tema, sem abrir o modo escuro do canvas
X. Other (please specify)

[Answer]: A

## Q6. [Qualidade] O que se confere abaixo de 1280 px, onde não há prancheta?

A. Em 1280 px a tela é comparada com a prancheta; abaixo disso não há prancheta, e se confere que em 360 px a página não rola para o lado, que as regiões ficam na mesma ordem da prancheta e que o menu vira painel lateral, como hoje
B. Desenhar pranchetas para 360 px antes do código
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: duas personas, o convidado do beta (telas do PAPER) e o fundador (revisa o visual, aprova as partes e é o único no REAL nesta fase).
- Q2: um épico por parte (B1 a B4), uma história por tela ou componente e uma para a comparação de cada parte.
- Q3: as leituras novas da API ficam fechadas em duas: a data e hora da última ordem de cada bot (painel) e a comparação com o período anterior no P&L; outro elemento sem dado vira desvio.
- Q4: a comparação vale para Hoje e 7 dias; em 30 dias e Tudo a caixa fica desligada com explicação; sem dado anterior mostra "desconhecido", nunca zero; só PAPER; testes antes do código.
- Q5: o tema escuro é conferido abrindo cada prancheta no modo escuro do canvas; no painel e no scanner vale a prancheta escura separada.
- Q6: em 1280 px compara com a prancheta; abaixo, em 360 px sem rolagem lateral, regiões na mesma ordem e menu em painel lateral.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
