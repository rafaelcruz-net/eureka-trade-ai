# Mapa de dependências externas — Fidelidade ao canvas

Um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda. Aqui ficam as coisas fora do agente que um Bolt precisa. Respostas Q1 a Q3 com A [Q2].

Base: `delivery-planning-questions.md` e `bolt-plan.md` desta pasta e `team.md` (pendências da CI do intent `261213-canvas-fidelity`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q2]: a pergunta das ações do fundador de `delivery-planning-questions.md`, nesta pasta.

## Dependências

Nenhuma API, dado ou time externo. As dependências são ações que só o fundador faz, porque só ele altera `.github/workflows/` e as linhas de spec do `verify.sh` [Q2].

| Item | Dono | Prazo | Bolt que segura | Se atrasar |
|---|---|---|---|---|
| `timeout-minutes` do `captures.yml` de 90 para 180 | fundador | minutos | B1 (ponto de controle) | o run do `captures` nos dois temas pode estourar 90 min; o ponto de controle do B1 espera |
| linha do spec da fatia no `verify.sh` | fundador | minutos, com o texto pronto da U1 | B1 (ponto de controle) | o spec não roda no `ci`; o ponto de controle do B1 espera |
| cenário do scanner com a busca no `load-test.yml` e run verde no SHA final | fundador | minutos + o run | publicação, fora deste intent | não segura nenhum Bolt; segura só a publicação |
| `deploy.yml` | fundador | antes da primeira publicação | publicação, fora deste intent | não segura nenhum Bolt |
| revisão visual do `captures` no fim de cada Bolt | fundador | a revisão | o ponto de controle de cada Bolt | o Bolt seguinte não começa (Q4 do escopo) |

Uma ação atrasada segura só o ponto de controle do Bolt dela [Q2].

## Assumptions & Open Questions

None.
