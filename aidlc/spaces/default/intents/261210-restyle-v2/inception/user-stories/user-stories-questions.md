# Histórias de usuário — Plano e perguntas

Base: `inception/requirements-analysis/requirements.md` (FR1 a FR11, NFR1 a NFR13), `ideation/scope-definition/intent-backlog.md` (B1 a B5), `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`business-overview.md`, `component-inventory.md`).

## Plano

- **Personas:** duas pessoas reais usam os apps: o convidado do beta, no `apps/web`, e o fundador, no `apps/admin` (`intent-statement.md`, Q2). O fundador também revisa as capturas de cada parte.
- **Formato:** "Como [persona], quero [objetivo], para [benefício]", com critérios Given/When/Then, IDs `US{grupo}.{seq}` e `AC{grupo}.{seq}.{n}`, e INVEST.
- **Prioridade:** MoSCoW, herdada do backlog (B1 a B4 Must, B5 Should).
- **Divisão:** por parte do backlog, que já é uma fatia vertical de valor.

## Q1. [Divisão] Como dividir as histórias?

A. Por parte do backlog: um grupo para a base do tema e a fatia (B1), um para as telas do PAPER (B2), um para as do REAL (B3), um para o admin (B4) e um para os gráficos (B5); cada grupo tem histórias pequenas por capacidade (Recomendada: casa com a ordem de entrega e com as Units que virão)
B. Por persona: um grupo para o convidado e um para o fundador
C. Por capacidade transversal (tema, selo, telas), sem seguir as partes
X. Other (please specify)

[Answer]: A

## Q2. [Granularidade] Qual o tamanho de cada história de tela?

A. Uma história por grupo de telas com o mesmo objetivo (por exemplo, "acompanhar meus bots PAPER" cobre lista, criação, assistente e detalhe), com critérios por tela onde o visual muda; a base do tema fica em histórias próprias, uma por capacidade (Recomendada: telas sem regra nova não pedem uma história cada, e os critérios continuam testáveis)
B. Uma história por tela (cerca de 37 histórias)
C. Uma história por parte (5 histórias grandes)
X. Other (please specify)

[Answer]: A

## Q3. [Critérios] Como escrever os critérios das telas, se elas não mudam de comportamento?

A. Cada critério de tela confere o que muda e o que não muda: o visual do canvas (ou do guia de estilo) nos dois temas, sem rolar para o lado em 360 px, e os specs da tela continuando verdes sem mudança (Recomendada: amarra cada história às provas que já existem, a captura e o `verify.sh`)
B. Só o visual nos dois temas, deixando "os specs não mudam" como requisito geral
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Personas: o convidado do beta (`apps/web`) e o fundador (`apps/admin` e a revisão das capturas).
- Q1: as histórias se dividem por parte do backlog (B1 base do tema e fatia, B2 PAPER, B3 REAL, B4 admin, B5 gráficos), com histórias pequenas por capacidade em cada grupo.
- Q2: uma história por grupo de telas com o mesmo objetivo, com critérios por tela; a base do tema tem uma história por capacidade.
- Q3: cada critério de tela confere o visual do canvas ou do guia de estilo nos dois temas, nada rolando para o lado em 360 px e os specs da tela verdes sem mudança.
- Prioridade MoSCoW herdada do backlog: B1 a B4 Must, B5 Should.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
