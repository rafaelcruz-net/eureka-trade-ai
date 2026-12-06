# Delivery Planning — Perguntas

Base: `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`, `inception/user-stories/stories.md`, `inception/contract-design/contract-summary.md`, `inception/practices-discovery/team-practices.md` e o `aidlc/spaces/default/memory/team.md`.

Já estão decididos:

- **A fatia fina primeiro:** um esqueleto que anda é uma versão mínima que roda de ponta a ponta, feita primeiro para provar que as peças se conectam. Aqui é a U1, com o spec da CSP (Practices Discovery, Q8).
- **A ordem das partes** (Scope Definition, Q3).
- **O trabalho sem prazo fixo** (Feasibility, Q5).

Aqui, um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda.

## Q1. [Entrega] Em que ordem construir as quatro Units?

A. Um Bolt por Unit, na ordem do backlog: U1 (fatia fina e prova da CSP), U2 (telas dos convidados no PAPER), U3 (telas do REAL e fim do CSS antigo do web) e U4 (admin). A ordem é primeiro o risco (CSP na U1) e depois o valor para os convidados (U2 antes do REAL e do admin). Sem pontuação formal, porque o valor só aparece com o trabalho inteiro pronto, antes da AWS (Recommended)
B. U1, depois U4 (admin), depois U2 e U3
C. Pontuar as Units com WSJF (valor e urgência divididos pelo tamanho)
X. Other (please specify)

[Answer]: A

## Q2. [Entrega] Os Bolts podem andar em paralelo?

A. Não: um de cada vez, com o ponto de controle de cada Unit (`verify.sh` verde e capturas aprovadas) antes da próxima. O trabalho é de uma pessoa só, e os commits vão direto em `main` (Recommended)
B. U2 e U4 em paralelo depois da U1
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
