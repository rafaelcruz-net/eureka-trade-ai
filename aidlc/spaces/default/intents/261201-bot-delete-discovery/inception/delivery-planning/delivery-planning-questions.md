# Delivery Planning — Perguntas

Esta etapa escolhe a ordem de construção. Um **Bolt** é uma passada de construção sobre um pedaço do trabalho, que termina em algo que roda. O grafo das Units já diz o que depende do quê: U2, U3 e U5 dependem da U1; U4 e U5 dependem da U2.

## Q1. [Entrega] O que construímos primeiro?

A. A fatia fina de ponta a ponta (U1, descoberta no PAPER) primeiro, como pede a prática do esqueleto; depois valor: U2 (exclusão); depois U3 (descoberta REAL) e U5 (administração), e por último U4 (encerrar e excluir REAL)
B. Risco primeiro: depois da U1, as partes do REAL (U3 e U4) antes da exclusão PAPER
X. Other (please specify)

[Answer]: A

## Q2. [Entrega] Usamos uma pontuação formal para ordenar?

A. Sim, só para desempatar dentro de uma mesma fase: WSJF (valor mais urgência mais redução de risco, dividido pelo tamanho), com pesos iguais, respeitando o grafo
B. Não: a ordem da Q1 basta
X. Other (please specify)

[Answer]: A

## Q3. [Entrega] Qual o tamanho de um Bolt?

A. Um Bolt por Unit: cinco Bolts
B. Juntar Units pequenas num mesmo Bolt (por exemplo, U3 e U5)
X. Other (please specify)

[Answer]: A

## Q4. [Entrega] Os Bolts podem ser construídos ao mesmo tempo?

A. Não: um por vez, na ordem escolhida, com o ponto de controle de cada Unit antes da seguinte (desenvolvedor solo, trunk-based)
B. Sim: Units independentes em paralelo quando o grafo deixar
X. Other (please specify)

[Answer]: A

## Q5. [Entrega] Alguma dependência externa pode atrasar?

A. Só a amostra gravada da fonte real (CoinGecko) para a verificação de cobertura da U5, que o fundador grava; o REAL roda só no validador local neste trabalho, e as etapas do REAL na mainnet seguem o rollout já afirmado, fora deste plano
B. Há outras dependências externas
X. Other (please specify)

[Answer]: A

## Q6. [Entrega] O que mais preocupa e deve ser atacado cedo?

A. A seleção que decide sozinha o que comprar e a integridade do histórico na exclusão: as duas têm testes antes do código e entram nos dois primeiros Bolts (U1 e U2)
B. O encerramento de posições REAL (U4)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Ordem: U1 (esqueleto, descoberta PAPER) → U2 (exclusão) → U3 e U5 → U4 por último (Q1)
- WSJF com pesos iguais só para desempatar dentro de uma fase, respeitando o grafo (Q2)
- Um Bolt por Unit: cinco Bolts (Q3)
- Um Bolt por vez, com o ponto de controle de cada Unit antes da seguinte (Q4)
- Única dependência externa: a amostra gravada do CoinGecko para a U5; o REAL roda só no validador local neste trabalho (Q5)
- Seleção automática e integridade do histórico na exclusão atacadas cedo, com testes antes do código, nos Bolts da U1 e da U2 (Q6)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
