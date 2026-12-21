# Perguntas do Planejamento da Entrega

Contexto: as quatro Units (`inception/units-generation/unit-of-work.md`) formam um grafo em que U2, U3 e U4 dependem só da U1. Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. As práticas pedem a fatia fina primeiro (uma primeira versão mínima que atravessa o sistema de ponta a ponta) e fecham cada parte só com o `ci` verde e a comparação lado a lado aprovada pelo fundador.

## Q1. [Entrega] Em que ordem os Bolts andam?

A. Fatia fina primeiro e depois pelo que o convidado vê primeiro: U1 (base), U2 (painel e scanner, com a leitura da última ordem), U3 (resto do PAPER, com a comparação do P&L, a maior) e U4 (REAL, que só o fundador usa nesta fase)
B. Fatia fina primeiro e depois pelo risco: U1, U3 (núcleo financeiro), U2, U4
C. Ordenar por uma pontuação formal (valor e urgência contra tamanho)
X. Other (please specify)

[Answer]: A

## Q2. [Entrega] Qual é o tamanho de um Bolt?

A. Um Bolt por Unit (quatro Bolts)
B. Juntar U2 e U4 num Bolt só
X. Other (please specify)

[Answer]: A

## Q3. [Entrega] Os Bolts podem andar ao mesmo tempo?

A. Não: um por vez, Unit por Unit, cada um fechado com o `ci` verde e a comparação aprovada antes do próximo
B. Sim: depois da U1, U2, U3 e U4 ao mesmo tempo
X. Other (please specify)

[Answer]: A

## Q4. [Entrega] O que de fora pode segurar o trabalho?

A. Três itens do fundador: aplicar o campo `screens` ao `captures.yml` a partir do texto pronto da U1, antes do run da U2; os minutos do Actions dos runs do `captures`; e a aprovação da comparação no fim de cada parte. Se o campo `screens` atrasar, a U2 roda o `captures` completo
B. Nada de fora
X. Other (please specify)

[Answer]: A

## Q5. [Entrega] O que mais preocupa, para atacar cedo?

A. Tirar as regras de base do `globals.css` e mexer no kit compartilhado mudarem telas ou o admin sem ninguém notar; a U1 ataca isso com o run completo do `captures` (app e admin) e a comparação de todas as telas
B. O cálculo da comparação do P&L
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: fatia fina primeiro e depois o que o convidado vê primeiro: U1, U2, U3, U4.
- Q2: um Bolt por Unit (quatro Bolts).
- Q3: um Bolt por vez, cada um fechado com o `ci` verde e a comparação aprovada antes do próximo.
- Q4: três itens do fundador: o campo `screens` no `captures.yml` antes do run da U2 (se atrasar, a U2 roda o `captures` completo), os minutos do Actions e a aprovação de cada parte.
- Q5: o maior risco é a base e o kit mudarem telas ou o admin sem ninguém notar; a U1 ataca com o run completo e a comparação de todas as telas.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
