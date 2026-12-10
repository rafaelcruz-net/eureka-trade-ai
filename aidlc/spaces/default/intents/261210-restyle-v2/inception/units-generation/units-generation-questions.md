# Geração de Units — Plano e perguntas

Base: `inception/domain-design/components.md` (9 componentes) e `decisions.md` (ADR-001 a ADR-004), `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` (US1.1 a US5.1), `ideation/scope-definition/intent-backlog.md` (B1 a B5) e a fatia do esqueleto deste intent em `team.md` (Walking Skeleton).

Esta etapa diz o que depende do quê. A ordem de entrega e o caminho crítico ficam para o planejamento de entrega.

## Q1. [Fronteira] Como dividir as Units?

A. Pelas partes do backlog: U1 base do tema e fatia (B1), U2 telas do PAPER (B2), U3 telas do REAL (B3), U4 `apps/admin` (B4) e U5 gráficos do canvas (B5) (Recomendada: casa com as histórias, com os componentes de tela do ADR-003 e com a revisão das capturas por parte)
B. Por componente do desenho do domínio (9 Units)
C. Uma Unit por app (2 Units)
X. Other (please specify)

[Answer]: A

## Q2. [Fronteira] A U1 (a fatia do esqueleto) leva o tema, o kit e o script para os dois apps ou só para o `apps/web`?

A. Só para o `apps/web`, como a fatia afirmada em `team.md`: tema, script, botão, fontes, selo, kit e moldura do web, mais entrar, painel e scanner; a U4 copia o tema, o kit e o script para o admin, com o teste de paridade (Recomendada: a fatia fica pequena e prova os dois riscos no app dos convidados; o admin vem depois, como no backlog)
B. Para os dois apps já na U1
X. Other (please specify)

[Answer]: A

## Q3. [Implantação] Como cada Unit é implantada?

A. Embutida no app existente: nenhuma Unit é um serviço novo; U1, U2, U3 e U5 mudam o `apps/web`, a U4 muda o `apps/admin`, e o tipo de todas é `ui` (Recomendada: é uma troca de visual sem implantação nova; o intent não implanta nada)
B. Outro modelo
X. Other (please specify)

[Answer]: A

## Q4. [Dependências] A U3 (telas do REAL) depende da U2 (telas do PAPER)?

A. Não na topologia: a U3 depende só da U1 (tema, kit e moldura); a ordem "REAL depois do PAPER" do backlog é uma escolha de entrega, que o planejamento de entrega registra (Recomendada: as telas do REAL não usam nada que a U2 crie; separar a dependência da ordem deixa o planejamento livre)
B. Sim: a U3 depende da U2
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: cinco Units pelas partes do backlog: `u1-theme-base` (B1), `u2-paper-screens` (B2), `u3-real-screens` (B3), `u4-admin` (B4) e `u5-canvas-charts` (B5).
- Q2: a U1 é a fatia do esqueleto só no `apps/web` (tema, script, botão, fontes, selo, kit, moldura, entrar, painel e scanner); a U4 copia o tema, o kit e o script para o admin.
- Q3: todas as Units são do tipo `ui` e ficam embutidas no app existente; nenhuma implantação nova.
- Q4: U2, U3, U4 e U5 dependem só da U1; a ordem "REAL depois do PAPER" fica para o planejamento de entrega.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
