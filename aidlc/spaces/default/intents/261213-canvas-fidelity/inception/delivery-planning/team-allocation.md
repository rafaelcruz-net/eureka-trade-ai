# Alocação dos Bolts — Fidelidade ao canvas

Um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda; um mob é o grupo que executa um Bolt. Respostas Q1 a Q3 com A [Q1].

Base: `bolt-plan.md` e `delivery-planning-questions.md` desta pasta e `team.md` (Way of Working) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1]: a pergunta de sequência de `delivery-planning-questions.md`, nesta pasta.

## Alocação

O escopo `mvp` não tem a etapa de formação de times, e o fundador trabalha sozinho (`team.md`). Todos os Bolts são executados pelo `aidlc-developer-agent` (IA), um de cada vez; o fundador revisa e aprova cada ponto de controle e faz as ações que só ele pode fazer.

| Bolt | Unit | Executa | Revisa e aprova | Ações do fundador |
|---|---|---|---|---|
| B1 | U1 `u1-base-comum` | aidlc-developer-agent | fundador | `timeout-minutes: 180` no `captures.yml`; linha do spec da fatia no `verify.sh` |
| B2 | U2 `u2-scanner-painel` | aidlc-developer-agent | fundador | receber o texto do `load-test.yml` (o run fica para a publicação) |
| B3 | U3 `u3-resto-paper` | aidlc-developer-agent | fundador | — |
| B4 | U4 `u4-real-web` | aidlc-developer-agent | fundador | — |
| B5 | U5 `u5-admin` | aidlc-developer-agent | fundador | — |

Com um só executor e os Bolts em série, não há quadro de programa entre times.

## Assumptions & Open Questions

None.
