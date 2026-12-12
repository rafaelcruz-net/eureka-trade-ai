# Planejamento de entrega — Gráficos do canvas — Perguntas

Base:
- `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`;
- `inception/contract-design/contract-summary.md`;
- `inception/user-stories/stories.md` e `inception/refined-mockups/mockups.md`;
- `team-practices.md`;
- `aidlc-state.md`.

Neste plano, um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda.

Já decidido, e não perguntado de novo:
- a primeira parte é a fatia fina de ponta a ponta do gráfico do P&L, uma versão mínima que atravessa o caminho inteiro para provar que as peças se ligam (practices Q2);
- a cadeia de dependências é U1 → U2 → U3 (Units, Q2);
- a ordem dos itens do backlog é B1, B2 e B3 (escopo, Q2);
- trabalhamos sozinhos, com commits direto em `main`, sem branch por Bolt (`team.md`);
- a construção roda uma Unit de cada vez, em série, com ponto de controle verificado no fim de cada uma (`aidlc-state.md`).

## Q1. Como os Bolts se organizam?

Como a cadeia é linear, só existe uma ordem possível: U1, depois U2, depois U3.

A. Um Bolt por Unit, em série: o B1 é a U1 (a fatia, com o seu ponto de controle e o seu spec de ponta a ponta), o B2 é a U2 e o B3 é a U3. Sem modelo formal de pontuação, porque a ordem já sai da cadeia e da escolha "fatia primeiro, depois valor" (recomendada)
B. Dois Bolts: o B1 é a U1, e o B2 junta a U2 e a U3 numa passada só
X. Other (please specify)

[Answer]: A

## Q2. Como tratamos as ações que só o fundador faz?

Três coisas dependem de você e não do agente:
- acrescentar ao `verify.sh` a linha do spec novo da fatia, no fim da U1;
- colar o texto do cenário de carga no `load-test.yml` e rodar o `load-test`;
- subir o `timeout-minutes` do `captures.yml` de 90 para 180, pendência do intent anterior.

A. Cada ação entra no Bolt que precisa dela, com o texto pronto. O ponto de controle de um Bolt só fecha com a ação feita: a linha do `verify.sh` no B1, a carga verde de cada Bolt antes da publicação e o `captures` no fim do B3, para a revisão visual. Uma ação atrasada segura só o ponto de controle do Bolt dela (recomendada)
B. Todas as ações juntas no fim do B3
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: um Bolt por Unit, em série: o B1 é a U1 (a fatia, com o ponto de controle e o spec de ponta a ponta), o B2 é a U2 e o B3 é a U3. Não há modelo formal de pontuação.
- Q2: cada ação do fundador entra no Bolt que precisa dela, com o texto pronto, e o ponto de controle daquele Bolt só fecha com ela feita:
  - a linha do `verify.sh` no B1;
  - a carga verde de cada Bolt antes da publicação;
  - o `captures` no fim do B3.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
