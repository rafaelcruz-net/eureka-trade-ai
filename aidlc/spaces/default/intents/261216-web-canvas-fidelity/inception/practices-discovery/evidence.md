# Evidências da descoberta de práticas — intent `261216-web-canvas-fidelity`

Escrito no Passo 2 em 2026-12-16 e integrado no Passo 5, depois da entrevista, pelo `aidlc-pipeline-deploy-agent`, numa execução só do líder (o escopo
`mvp` tem os colaboradores desligados, então não há contribuições de apoio). Projeto brownfield, nova execução: a
base afirmada são as cinco seções de `aidlc/spaces/default/memory/team.md`, mais as regras de
`aidlc/spaces/default/memory/project.md`. Nenhum teste, build ou programa do projeto foi executado; tudo vem de leitura
de arquivos e do histórico do git.

## O que foi inspecionado

### Base afirmada

- `aidlc/spaces/default/memory/team.md`: as cinco seções (Way of Working, Walking Skeleton, Testing Posture,
  Deployment, Code Style), copiadas por inteiro em `team-practices.md`. Conferido com `git diff --no-index`: o
  rascunho não removia nenhuma linha afirmada dessas seções. Na integração, por decisão do fundador (Q1), saíram só
  as frases das pendências da CI já aplicadas (o `timeout-minutes` de 90 para 180 do `captures` e a entrada do cenário
  `charts` e do spec no `load-test.yml` e no `verify.sh`), condensadas num item que guarda o que continua valendo.
- `aidlc/spaces/default/memory/project.md`: a regra de 2026-12-14 que deixou o `captures` só para o fim valeu para o
  intent `261213-canvas-fidelity`; a regra de 2026-12-13 (prova do ponto de controle = run verde do `ci`) continua; a
  regra de rodar os testes de lista fechada e de paridade antes do push alcança este intent (arquivos copiados entre
  os apps).
- `aidlc/spaces/default/memory/org.md`: só como referência; as práticas da equipe já substituem os padrões.

### Ideação do intent

- `ideation/intent-capture/intent-statement.md`: problema, as três causas de o intent anterior não entregar a
  fidelidade no app (sem comparação durante o intent, trabalho a partir de lista de diferenças, regras de base do
  `globals.css`) e a regra de comparar cada parte (Q9, Q10).
- `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md` (C-01 a C-17) e `raid-log.md` (R-01 a
  R-06, A-01, A-02, I-01, I-02, D-01 a D-03).
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md`: partes B1 a B4, critério de pronto de cada
  parte, a fonte 500 como arquivo (Q3) e o filtro do `captures` com texto pronto para o fundador (Q4).
- `ideation/rough-mockups/wireframes.md`: valores comuns do canvas (escala, raios, sombras, espaçamento, botões, link,
  campo, selo) e o mapa das 21 pranchetas.

### Engenharia reversa

- `inception/reverse-engineering/developer-scan.md` (commit `6d0ecfc`).
- `aidlc/spaces/default/codekb/eureka-trader-ai/code-structure.md` (seção "Atualização de 2026-12-16": onde o visual
  é decidido, padrões de código do visual e os arquivos que o intent toca primeiro).
- `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md` (seção de 2026-12-16: lista fechada de 17
  dependências de produção, Tailwind 4.3.5, tema e fontes de hoje; nenhuma dependência nova).
- `aidlc/spaces/default/codekb/eureka-trader-ai/dependencies.md` (seção de 2026-12-16: quem herda o quê dentro do app
  e a tabela de paridade entre web e admin conferida por teste).
- `aidlc/spaces/default/codekb/eureka-trader-ai/code-quality-assessment.md` (seção de 2026-12-16: diferenças entre o
  código e o canvas, testes de guarda alcançados, dívida e riscos).
- `aidlc/spaces/default/codekb/eureka-trader-ai/architecture.md` (seções de 2026-12-16: as cinco camadas do visual e a
  sequência do link com aparência de botão sublinhado).
- `aidlc/spaces/default/codekb/eureka-trader-ai/business-overview.md` (seção "Contexto do intent
  `261216-web-canvas-fidelity`").

### Repositório

- `git log --oneline -30` e `git rev-parse HEAD` (`6d0ecfce5eb4cc8148aed1ad6dfe6498a20ae377`, 2026-12-16): commits
  direto em `main`, mensagens em inglês com prefixo de tipo e o intent citado; o intent anterior fechou com o
  `ci-pipeline` aprovado (`b5bc8e3`); depois vieram as mudanças de CI do fundador (`e601f2e`) e quatro commits que
  tratam a falha 429 do Maven Central na CI e no build das imagens (`7a64d44` a `6d0ecfc`).
- `.github/workflows/ci.yml`: gatilhos (PR, push em `main`, manual), jobs `backend`, `frontend`, `contract`, `smoke`,
  `admin`, `txsigner` e `e2e` (só no push para `main`, depois dos seis). O `frontend` roda hoje também
  `node --test 'scripts/load/*.test.mjs'` e `pnpm build` + `check:bundle` (desde `e601f2e`), o que o texto afirmado da
  "Cobertura da CI" ainda não dizia.
- `.github/workflows/captures.yml`: manual, `timeout-minutes: 180` (a pendência "subir de 90 para 180" já foi
  aplicada), sem entrada de filtro, sem `CAPTURES_RECORD_DIR`; o passo "Collect the screenshots" só copia
  `aidlc/spaces/default/intents/261206-frontend-redesign/construction/*/code-generation/screenshots`.
- `.github/workflows/load-test.yml`: o cenário `charts` está nas opções, com limite de 180 minutos (desde `e601f2e`).
- `scripts/verify.sh`: roda 31 pastas de `apps/web/e2e/` (todas, menos `runner` e `support`), inclusive o
  `zz-admin-default-filter` desde `e601f2e`. Contagem indicativa por busca: 33 arquivos de spec e cerca de 112
  chamadas `test(`; a referência oficial sai de `playwright test --list`.
- `apps/web/e2e-captures/run-captures.sh`, `captures.spec.ts` e `README.md`: a suíte roda depois dos specs do
  `verify.sh` (precisa do estado que eles deixam), grava por padrão na pasta do intent `261206-frontend-redesign`
  (variável `CAPTURES_RECORD_DIR` para trocar), agrupa os casos pelas Units do intent antigo (U1 a U4) e não tem filtro
  por tela; o `README.md` ainda diz "até 90 minutos".
- `apps/web/src/app/font-guard.test.ts`: lista fechada de seis WOFF2, pasta do admin igual (nomes e bytes), `OFL.txt`
  listando cada arquivo e a origem da JetBrains Mono 500; `apps/admin/src/app/layout.tsx` carrega a Plus Jakarta Sans
  400, 600 e 700; 3 arquivos de produção do admin usam `font-medium`, então carregar o 500 no admin mudaria o visual
  dele.
- `apps/web/src/app/styles-guard.test.ts` (linhas 195 a 206): exige os seletores `h2`, `h3`, `a`, `fieldset` e
  `fieldset label` na camada `base`.

## O que foi inferido

| Tema | Inferência | Base |
|---|---|---|
| Branches | Trunk-based sem branch por Bolt continua; nada no histórico recente mostra branch ou PR | `git log`; `team.md` |
| CI | A cobertura afirmada precisa refletir o `frontend` de hoje (`node:test` e `check:bundle`) e as pendências já aplicadas pelo fundador | `ci.yml`, `captures.yml`, `load-test.yml`, `e601f2e` |
| Esqueleto | A primeira Unit é a base (B1); como ela alcança todas as telas, o run do `captures` dela é completo (web e admin), e os de B2 a B4 são filtrados | R-01, R-02; viabilidade (risco 1) |
| Prova | Run verde do `ci` + run do `captures` + comparação lado a lado aprovada pelo fundador; sem `verify.sh` local | `project.md` (2026-12-13); C-12, C-14 |
| Metodologia | Sem mudança: tudo é "demais camadas"; as guardas mudam por decisão registrada | Intents visuais anteriores; C-01 |
| Guardas | `styles-guard`, `theme.test` (paridade), `font-guard`, `layout.test` e `parity.test` mudam; sem isso a CI fica vermelha | codekb (qualidade, dependências); varredura |
| Admin | O visual do admin não pode mudar; arquivos do admin mudam só para manter a paridade (linha de tema, cópia da fonte, `OFL.txt`) | C-01, C-04, R-02 |
| Implantação | Nada implanta; sem portão de carga por este intent; a publicação precisa do `charts` no SHA final por causa da busca do intent anterior | `team.md` (Deployment); C-15 |
| Estilo | Base mínima no `globals.css`, links sem sublinhado nos botões, `text-link` nos links de texto, valores do canvas no tema, variantes só do app em arquivos só do web | I-01, C-03 a C-06; codekb |

## Decisões da entrevista

Entrevista em `practices-discovery-questions.md`: 13 perguntas, todas respondidas pelo fundador na opção A, e o resumo
consolidado confirmado ("Looks correct"). A pergunta 14 do rascunho (desvios do intent anterior) não foi repetida: já
estava decidida na Definição do escopo (Q2): os desvios aceitos no `261213-canvas-fidelity` deixam de valer; a
prancheta vale, exceto os desvios exigidos pela CSP, pelas regras do projeto ou pela estrutura lida pelos specs, cada um
revisto de novo pelo fundador (prática "A prancheta vale" em Code Style).

| Q | Decisão (opção A) | Onde entrou |
|---|---|---|
| Q1 | O texto da CI passa a dizer o que o repositório mostra (`frontend` com `node:test` e `check:bundle`; `captures` com 180 min; `charts` no `load-test.yml`; `zz-admin-default-filter` no `verify.sh`); as pendências já aplicadas saem; falta só o run do `charts` no SHA final | Way of Working |
| Q2 | Entrada `screens` no `workflow_dispatch` do `captures.yml`, repassada à suíte, gravando no registro deste intent; o fundador aplica a partir do texto pronto entregue na B1, antes do run da B2 | Way of Working; Testing Posture |
| Q3 | Run do `captures` da B1 completo (todas as telas do app e o `apps/admin`); da B2 em diante, só as telas da parte | Way of Working; Walking Skeleton; Testing Posture |
| Q4 | Prova no navegador: casos novos no spec só de leitura `canvas-fidelity-slice`, sem pasta nova e sem mudar o `verify.sh` | Walking Skeleton |
| Q5 | Comparação lado a lado: capturas do run e pranchetas abertas pelo fundador, com uma tabela por tela no resumo da Unit (captura, prancheta, desvios) | Walking Skeleton; Testing Posture |
| Q6 | A prancheta `Estilo` é a referência dos valores comuns, conferida pelas telas da B1, sem captura própria | Walking Skeleton |
| Q7 | Teto do `font-guard` sobe para 122.880 bytes (120 KiB); a Plus Jakarta Sans 500 entra também na pasta do admin e no `OFL.txt` dos dois apps; o admin não carrega o peso 500 | Testing Posture; Code Style |
| Q8 | Variáveis novas do canvas com a mesma linha no `theme.css` do admin; as 5 diferenças aceitas continuam; nenhuma variável usada pelo admin muda de valor; outro valor vira variável nova | Testing Posture; Code Style |
| Q9 | Variantes só do app em arquivos só do web em `src/components/ui`, numa lista fechada do teste de paridade do admin | Testing Posture; Code Style |
| Q10 | Larguras e alturas do canvas que se repetem entre telas viram variáveis do tema; um valor de uma tela só pode ficar na classe dela | Code Style |
| Q11 | Base do `globals.css` do app só com `html`, `body` e `:focus-visible`; o `h1` só se a prancheta não for atendida pelas classes das telas | Code Style |
| Q12 | As duas regras viram regras permanentes do projeto (ALWAYS da comparação por parte; NEVER de mudar o visual do admin por efeito do web) | `discovered-rules.md` |
| Q13 | Referência de casos medida de novo com `playwright test --list` no commit de partida da B1 e registrada no resumo da Unit; a diferença 110/125 vai ao fundador se continuar sem causa | Testing Posture |

## Incertezas que continuam

- Os valores exatos de cada prancheta (A-01) não foram conferidos nos arquivos `.dc.html`; vêm do mapa de telas.
- O tempo de um run completo do `captures` nos dois temas com o admin ainda não foi medido neste intent (estimativa de
  1,5 a 2 h da viabilidade); o tempo de um run filtrado também não.
- A contagem de casos do `verify.sh` acima é indicativa (busca por `test(`), não a da listagem do Playwright; o número
  oficial sai na B1 (Q13).
- A causa da diferença entre 110 e 125 casos (I-04 do intent `261213-canvas-fidelity`) continua sem apuração.
- O texto pronto da entrada `screens` do `captures.yml` ainda não existe; é entregue na B1 e aplicado pelo fundador
  antes do run da B2 (Q2). Até lá, a suíte só roda completa.
