# Evidências — descoberta de práticas, 261213-canvas-fidelity

Nova execução, projeto brownfield, escopo `mvp`, commit
`6c27b4d8ff246f8e21bc70146bb6d7869901180b` (commit de partida do intent:
`0367a99`), 2026-12-13. Rascunho e integração pelo líder
(`aidlc-pipeline-deploy-agent`). Os colaboradores estão desligados neste
escopo: nenhuma revisão de apoio rodou e nenhum arquivo de contribuição existe.
A entrevista (`practices-discovery-questions.md`) resolveu o rascunho, com as
seis perguntas na opção A, e o responsável confirmou o resumo consolidado
("Looks correct"). Só leitura: nenhum build, teste ou programa do projeto foi
executado. O rascunho de trabalho da descoberta está em `discovery-notes.md`,
nesta pasta.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: `practices-discovery-questions.md`, nesta pasta, todas com a
  opção A e o resumo confirmado ("Looks correct").
- Base afirmada: `aidlc/spaces/default/memory/team.md` (as cinco seções) e
  `aidlc/spaces/default/memory/project.md` (Mandated, Forbidden, Corrections e
  as regras aprendidas de Walking Skeleton, Testing Posture e Code Style).
- Artefatos da engenharia reversa em `aidlc/spaces/default/codekb/eureka-trader-ai/`:
  `code-structure.md`, `technology-stack.md`, `dependencies.md`,
  `code-quality-assessment.md` (seção "Área dos frontends e da lista do
  scanner (2026-12-13)"), `architecture.md` e `business-overview.md`; passagem
  da varredura em `inception/reverse-engineering/developer-scan.md`.
- Ideação deste intent: `ideation/intent-capture/intent-statement.md`,
  `ideation/feasibility/feasibility-assessment.md` (com a lista fechada de 20
  desvios), `constraint-register.md` (C-01 a C-24), `raid-log.md` (R-01 a R-08,
  A-01 a A-04, I-01 a I-04), `ideation/scope-definition/scope-document.md` e
  `intent-backlog.md` (B1 a B5), `ideation/rough-mockups/rough-mockups-questions.md`.
- Código e CI, só leitura: `apps/web/src/app/font-guard.test.ts`,
  `apps/web/src/app/layout.tsx`, `apps/web/src/app/layout.test.tsx`,
  `apps/{web,admin}/src/app/fonts/`, `apps/{web,admin}/jest.setup.ts`,
  `apps/web/src/content/prohibited-terms.test.ts`,
  `apps/web/e2e-captures/captures.spec.ts`, `.github/workflows/captures.yml`,
  uso de `lucide-react` em `apps/web/src`; histórico recente do git
  (`git log --oneline`, de `0367a99` a `6c27b4d`).
- Estado do intent: `aidlc-state.md` (escopo `mvp`, Test Strategy `Standard`,
  colaboradores desligados, fase de operação fora do plano).

## O que foi inspecionado e inferido

| Área | Evidência | Inferência |
|---|---|---|
| Branches e commits | commits seguidos direto em `main`, com prefixo e citando o intent (`docs: canvas-fidelity <estágio> - ...`) | Tronco único e regras de commit do `team.md` iguais; nada a perguntar |
| CI | `ci.yml`, `security.yml`, `load-test.yml` sem mudança; `captures.yml` com `timeout-minutes: 90` | Nenhum workflow muda pelo AI-DLC; o limite de 180 continua pendência do responsável antes do fim da B1 (C-18, I-03) |
| Prova dos pontos de controle | `project.md` (Walking Skeleton, 2026-12-13): só o run verde do `ci`; o `team.md` ainda manda rodar o `verify.sh` local primeiro | Texto do `team.md` corrigido para a regra do `project.md`, sem pergunta |
| Textos lidos pelos testes | decisão do responsável (Q1, Q2 e Q8 da captura; C-06) contra "Troca de visual nos apps web: o que não muda" e "Testes Jest numa troca de visual" | A redação da prática foi à entrevista (Q1) |
| Esqueleto | B1 do backlog (C-17): tipografia, moldura do web, "desconhecido", marca e login; `keyboard.spec.ts` e `LoginScreen.test.tsx` medem caminhos de teclado que mudam | A forma da fatia e do spec foi à entrevista (Q2) |
| Busca de token | `developer-scan.md`: lista fechada `ScannerQueryParser.ACCEPTED`, CTE `cand` em `JdbcMarketListingQuery`, termo no `ScannerQuery.filtersDigest`; sem regra financeira nem dado de cliente | Filtro de leitura; a ordem dos testes e os testes por risco foram à entrevista (Q3) |
| Referência de casos | 110 casos em 31 arquivos (29 pastas) no `0367a99`; o `team.md` registra 125 em 29 arquivos no `6dab7e7` (I-04) | Já decidido na Q5 do escopo: vale 110, e a causa sai na B1 |
| Termos proibidos | `prohibited-terms.test.ts` só no web, lendo `messages` e três catálogos; sete catálogos do web e o admin fora; dois `aria-label` fora do catálogo | Mudar o teste pede decisão registrada do responsável (`team.md`); foi à entrevista (Q4) |
| Fontes | `next/font/local` com WOFF2 e `OFL.txt` nos dois apps; `font-guard.test.ts` (lista fechada de 5 arquivos, paridade do admin, licença); `layout.test.tsx` com a Mono em 400 e 600; `jest.setup.ts` simula `next/font/local` | O texto "Fontes nos testes" do `team.md` (mock de `next/font/google`) estava desatualizado: corrigido; a Mono 500 muda as duas listas (C-05), sem pergunta |
| Capturas | `captures.spec.ts`: W01 a W20 nos dois temas, A01 a A17 do admin só no claro; sem detalhe do token nem entrada do admin | Admin nos dois temas pela régua da Q8 da captura; o tempo do run foi à entrevista (Q5) |
| Ícones e CSP | `lucide-react` já usado no web (`TopBar`, `ThemeToggle`, `LoginScreen` etc.) e no admin; CSP estrita | Ícones no menu do web sem pacote novo; CSP sem mudança (C-02, C-03), sem pergunta |
| Implantação | `team.md` (Deployment); C-20, R-01, I-01; Q1 da viabilidade | A busca aciona o portão do `load-test` na publicação; o intent não implanta; sem pergunta |

## Práticas candidatas e origem

| Prática proposta | Seção | Origem | Situação |
|---|---|---|---|
| Regra geral: troca de visual que segue um canvas aprovado muda os textos que os testes leem, com as salvaguardas; `data-testid`, `data-*`, `id`, papéis e estrutura iguais | Testing Posture | C-06, C-14, R-04 | Decidido [Q1], opção A |
| Fatia da B1 com spec novo só de leitura, sem `zz-`, nos dois temas, falhando em violação de CSP; prova pelo `ci`, `captures` e comparação lado a lado | Walking Skeleton | C-05, C-17, C-21, C-23 | Decidido [Q2], opção A |
| Busca de token na ordem das demais camadas, com testes obrigatórios por risco | Testing Posture | C-08, R-06 | Decidido [Q3], opção A |
| Varredura de termos proibidos em todos os catálogos do web e no admin; rótulos soltos no catálogo | Testing Posture; Code Style | C-07, C-12 | Decidido [Q4], opção A |
| Admin nos dois temas, capturas do detalhe do token e da entrada do admin, num só run desde a B1; tempo registrado | Way of Working; Testing Posture | C-17, C-22, R-08, I-03 | Decidido [Q5], opção A |
| Nenhuma regra fixa nova no `project.md` | — | — | Decidido [Q6], opção A |
| Prova dos pontos de controle só pelo `ci` no texto do `team.md` | Walking Skeleton | `project.md` (2026-12-13); C-21 | Correção de fato, já decidida |
| Fontes por `next/font/local`, Mono 500 como arquivo OFL, listas do `font-guard.test.ts` e do `layout.test.tsx` mudando junto | Testing Posture; Code Style | C-05; D-U1-1 do `261210-restyle-v2` | Correção de fato e decisão da viabilidade |
| Ícones do `lucide-react` no menu do web; CSP sem mudança | Code Style | C-01, C-02, C-03 | Já decidido na ideação |
| "desconhecido" só no texto da tela, tipo `unknown` no código | Code Style | C-04; Q5 da captura | Já decidido na ideação |
| Referência de 110 casos no `0367a99`, causa da diferença apurada na B1 | Testing Posture | C-06, I-04; Q5 do escopo | Já decidido na ideação |
| Portão do `load-test` do scanner na publicação; intent sem implantação | Testing Posture; Deployment | C-19, C-20, R-01; Q1 da viabilidade | Já decidido na ideação |
| Pendências do responsável: limite de 180 do `captures`, linha do spec no `verify.sh`, cenário do scanner no `load-test.yml` | Way of Working | C-18, C-19, I-01, I-03; Q5 do escopo | Já decidido na ideação |

## Restrições rígidas candidatas (não promovidas)

O responsável escolheu não gravar regra fixa nova [Q6], então
`discovered-rules.md` fica com `None.` nas duas seções. A candidata recusada
já está coberta pela regra afirmada "ALWAYS representar dado de mercado
ausente como `unknown`" do `project.md` e pela prática de Code Style
"`unknown` como tipo explícito":

- ALWAYS mostrar na tela o dado ausente como "desconhecido", mantendo no código
  o tipo `unknown` explícito.

## Decisões da entrevista

| Pergunta | Resposta | Efeito em `team-practices.md` |
|---|---|---|
| Q1. Como fica escrita a regra de que os testes mudam junto com o texto? | A | Item novo "Troca de visual que segue um canvas aprovado"; "o que não muda" e "Testes Jest numa troca de visual" passam a valer para a troca sem canvas aprovado; referência de 110 casos no `0367a99` |
| Q2. Construir primeiro uma fatia fina de ponta a ponta? | A | "Fatia do intent `261213-canvas-fidelity`": B1, spec novo só de leitura sem `zz-`, acrescentado pelo responsável ao `verify.sh`; prova pelo `ci`, `captures` nos dois temas e comparação das 4 pranchetas |
| Q3. A busca de token ganha o teste escrito antes do código? | A | `Ordering` cita a busca entre as demais camadas; item "Busca de token: testes obrigatórios por risco"; nota em `Methodology evidence` |
| Q4. O teste de termos proibidos passa a ler todos os textos? | A | Item "Termos proibidos nos dois apps" (decisão registrada para mudar o teste); item de Code Style "Textos só no catálogo" |
| Q5. Como as capturas fotografam o admin nos dois temas? | A | "Workflow `captures`" e "Capturas nos dois temas": admin nos dois temas, detalhe do token e entrada do admin num só run desde a B1; tempo registrado e volta ao responsável se passar de 180 min |
| Q6. Alguma regra fixa nova entra no `project.md`? | A | Nenhuma; `discovered-rules.md` com `None.` |

## Assumptions & Open Questions

None.
