# Perguntas da Geração de Units

Contexto: o catálogo (`inception/domain-design/components.md`) tem as camadas do app (tema, kit, moldura, telas por área, suíte do `captures`) e quatro módulos da API com as duas leituras novas. O escopo divide o trabalho em quatro partes (B1 base, B2 painel e scanner, B3 resto do PAPER, B4 REAL), e as práticas pedem que a primeira Unit seja a fatia fina que funciona de ponta a ponta (a B1).

## Q1. [Arquitetura] Como dividir em Units?

A. Uma Unit por parte, com as leituras da API dentro da parte que as usa: U1 `u1-base` (B1: tema, kit, fonte 500, moldura, entrada, guia Estilo e o filtro do `captures`), U2 `u2-painel-scanner` (B2, com a última ordem na lista de bots), U3 `u3-resto-paper` (B3, com a comparação com o período anterior no P&L) e U4 `u4-real` (B4 e o run final do `captures`)
B. As quatro partes só de app, mais uma Unit própria para as duas leituras da API, antes da B2
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Em que ordem as Units podem andar?

A. A U1 primeiro (é a fatia fina e muda a base de todas as telas); depois a U2, a U3 e a U4 dependem só da U1, e a ordem entre elas fica para o planejamento da entrega; uma parte só fecha com a comparação aprovada
B. Estritamente em sequência: U1, U2, U3, U4
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Que tipo é cada Unit, para escolher os documentos de design de cada uma?

A. As quatro como `ui` (superfície do app); as Units com leitura nova da API (U2 e U3) carregam também o desenho da leitura no backend dentro do próprio design funcional
B. U1 e U4 como `ui`; U2 e U3 como `service`, por terem leitura nova da API
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: uma Unit por parte, com as leituras da API na parte que as usa: U1 `u1-base`, U2 `u2-painel-scanner` (com a última ordem), U3 `u3-resto-paper` (com a comparação do P&L) e U4 `u4-real` (com o run final do `captures`).
- Q2: a U1 primeiro, como fatia fina; U2, U3 e U4 dependem só da U1; a ordem entre elas fica para o planejamento da entrega.
- Q3: as quatro Units como `ui`; U2 e U3 carregam o desenho da leitura no backend no próprio design funcional.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
