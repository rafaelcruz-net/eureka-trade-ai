# Histórias de usuário — Plano e perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15 e a tabela das 41 pranchetas), `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1 a B5), `ideation/rough-mockups/wireframes.md` e `user-flow.md` e `inception/practices-discovery/team-practices.md`, no commit de partida `0367a99`. O modelo de formato é a etapa de histórias do intent `261210-restyle-v2`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`), "Qn do escopo" (`ideation/scope-definition/scope-definition-questions.md`), "Qn dos esboços" (`ideation/rough-mockups/rough-mockups-questions.md`), "Qn das práticas" (`inception/practices-discovery/practices-discovery-questions.md`) e "Qn dos requisitos" (`inception/requirements-analysis/requirements-analysis-questions.md`), todas respondidas e com o resumo confirmado. Restrições e riscos (C-xx, R-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`; desvios nº 1 a nº 20: `ideation/feasibility/feasibility-assessment.md`.

## Assumptions & Open Questions

None.

## Avaliação

As histórias são necessárias: o intent muda o que duas pessoas veem e fazem em 41 telas dos dois apps e traz duas funções novas para o convidado (a busca de token e o botão "Criar bot PAPER com este token"), com casos de borda que pedem critérios Given/When/Then próprios (FR7 a FR9) [desc].

## Plano

- **Personas:** duas pessoas reais usam os apps: o convidado do beta, no `apps/web` (B1 a B4), e o fundador, no `apps/admin` (B5), que também aprova a comparação lado a lado e o run do `captures` no fim de cada parte (`intent-statement.md`; Q2 do escopo).
- **Formato:** "Como [persona], quero [objetivo], para [benefício]", com critérios Given/When/Then, IDs `US{grupo}.{seq}` e `AC{grupo}.{seq}.{n}`, e notas de INVEST.
- **Prioridade:** MoSCoW, herdada do backlog: B1 a B5 são todas Must (`intent-backlog.md`). Nenhuma história Should ou Could, porque a publicação e os convites esperam o intent inteiro (Q1 da captura).
- **Rastreabilidade:** cada FR e NFR do `requirements.md` é coberto por pelo menos uma história, ou marcado `Deferred` ou `N/A` com o motivo, no `traceability.json`.

## Já decidido

Estas decisões vêm das etapas anteriores e não voltam a ser perguntadas:

- **Régua:** cada tela fica igual à sua prancheta; uma diferença só fica se estiver na lista fechada de 20 desvios, e a comparação lado a lado confere os cinco itens do FR1.1 (textos, elementos e ordem, papel de cor, fonte e ±4 px) em 1280 px nos dois temas, e em 360 px só os três primeiros e a ausência de rolagem lateral (FR1; Q1 dos requisitos) [desc].
- **Partes e ordem:** B1 base comum (esqueleto), B2 scanner e painel com a busca e o botão, B3 o resto do PAPER, B4 as cinco telas do REAL do web, B5 o `apps/admin`, nesta ordem (Q1 e Q4 do escopo).
- **Testes:** os textos que specs e testes Jest leem mudam junto com os testes, sem apagar caso nem baixar a cobertura; `data-testid`, atributos `data-*`, `id`, papéis e estrutura continuam iguais (NFR1; Q1 das práticas).
- **Funções novas:** o comportamento da busca (FR7, FR8) e do botão (FR9) já tem critérios fechados nos requisitos (Q2 e Q3 dos requisitos; Q3 e Q5 dos esboços).

As perguntas abaixo tratam só de como organizar as histórias.

## Q1. [Divisão] Como dividir as histórias?

A. Por parte do backlog: um grupo por parte (US1 para a B1, US2 para a B2, US3 para a B3, US4 para a B4 e US5 para a B5), com histórias pequenas por capacidade em cada grupo (Recomendada: casa com a ordem de entrega, com a revisão do fundador por parte e com as Units que virão, e repete o formato aprovado no intent `261210-restyle-v2`)
B. Por persona: um grupo para o convidado (B1 a B4) e um para o fundador (B5)
C. Por capacidade transversal (tipografia, moldura, textos, busca, telas), sem seguir as partes
X. Other (please specify)

[Answer]: A

## Q2. [Granularidade] Qual o tamanho de cada história?

A. Uma história por grupo de telas com o mesmo objetivo (por exemplo, "acompanhar meus bots PAPER" cobre lista, assistente e detalhe), com um critério por prancheta; a busca de token e o botão "Criar bot PAPER com este token" ficam em histórias próprias, porque têm comportamento novo e casos de borda; a base da B1 tem uma história por capacidade (tipografia, moldura, "desconhecido", entrada) (Recomendada: telas sem regra nova não pedem uma história cada, as funções novas ficam testáveis sozinhas e a contagem fica perto de 15 a 20 histórias)
B. Uma história por prancheta (cerca de 41 histórias)
C. Uma história por parte (5 histórias grandes)
X. Other (please specify)

[Answer]: A

## Q3. [Critérios] Como escrever os critérios das histórias de tela?

A. Cada critério de tela confere o que muda e o que fica: a tela igual à prancheta pelos cinco itens do FR1.1 nos dois temas (ou só com desvio da lista), nada rolando para o lado em 360 px e os specs e testes Jest da tela verdes, com os ajustes de texto listados no resumo da Unit e sem caso apagado; os NFRs comuns (cobertura, contraste, CSP, teclado, termos proibidos) ficam numa história transversal de qualidade, conferida no fim de cada parte, sem repetir em cada tela (Recomendada: amarra cada história às provas que já existem, a comparação lado a lado, o `captures` e o `verify.sh`, sem repetir as mesmas regras 41 vezes)
B. Cada critério repete todos os NFRs comuns em cada história de tela
C. Só o visual nos dois temas, deixando testes e NFRs como requisitos gerais fora das histórias
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Divisão:** um grupo por parte do backlog (US1 a US5 para B1 a B5), com histórias pequenas por capacidade dentro de cada grupo.
- **Granularidade:** uma história por grupo de telas com o mesmo objetivo, com um critério por prancheta. A busca de token e o botão "Criar bot PAPER com este token" ficam em histórias próprias, e a base da B1 tem uma história por capacidade. São cerca de 15 a 20 histórias.
- **Critérios:**
  - cada critério de tela confere a tela igual à prancheta pelos cinco itens do FR1.1, nos dois temas ou só com desvio da lista;
  - nada rola para o lado em 360 px;
  - os specs e os testes Jest da tela ficam verdes, com os ajustes listados e sem caso apagado;
  - os NFRs comuns ficam numa história transversal de qualidade, conferida no fim de cada parte.
- **Personas, formato e prioridade:** as personas são o convidado do beta (web) e o fundador (admin). O formato é Como/quero/para, com Given/When/Then. A prioridade é MoSCoW, com todas as partes Must. Cada FR e NFR fica coberto no `traceability.json`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
