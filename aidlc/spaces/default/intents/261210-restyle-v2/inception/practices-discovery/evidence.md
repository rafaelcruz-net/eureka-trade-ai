# Evidências da descoberta de práticas (intent 261210-restyle-v2)

Rodada: re-run, brownfield, só o líder (`aidlc-pipeline-deploy-agent`); sem
revisores de apoio (Collaborators: off no escopo `mvp`) e, portanto, sem arquivos
de contribuição. Commit de referência: `6dab7e7fc8ec68e8845215ce1d5f43dffa9ba0f4`.
Data: 2026-12-10. Integração final do líder (Step 5), com as decisões da
entrevista (`practices-discovery-questions.md`, Q1 a Q7) e o resumo consolidado
confirmado pelo fundador ("Looks correct").

## O que foi inspecionado

### Base afirmada (re-run)

- `aidlc/spaces/default/memory/team.md`: as cinco seções (`## Way of Working`,
  `## Walking Skeleton`, `## Testing Posture`, `## Deployment`, `## Code Style`)
  foram copiadas sem mudança para o `team-practices.md`, inclusive a linha
  aprendida com o marcador `cid:261121-paper-real-unico:functional-design:…` no
  fim de `## Code Style`. Os acréscimos deste intent levam a marca
  `261210-restyle-v2`; as únicas reescritas de texto afirmado são duas: a
  referência "79 specs" (Testing Posture, troca de visual), que passa a não ter
  número fixo (Q4), e a frase das fontes (Code Style, "Ícones e
  fontes"), em que a Inter dá lugar à Plus Jakarta Sans (decisão do canvas,
  C-06).
- `aidlc/spaces/default/memory/project.md` e `org.md`: nenhuma regra deles
  contradiz os acréscimos. O `project.md` já traz a CSP do `apps/web` só
  afrouxada com decisão registrada (Forbidden), o `TableScroll` em 360 px (Code
  Style), a ordem `zz-` dos specs que mudam a conta do smoke (Testing Posture) e
  a acessibilidade básica do beta (Corrections). Por isso o
  `discovered-rules.md` não repete essas regras.

### Artefatos do intent (upstream)

- `ideation/intent-capture/intent-statement.md`: tema claro padrão e escuro
  opcional; métricas de sucesso: capturas nos dois temas em 1280 e 360 px,
  contraste nos dois temas, "105 casos" de ponta a ponta sem mudar specs, CSP
  igual; limites do fundador (Q8, Q9).
- `ideation/feasibility/feasibility-questions.md` (Q1 a Q7, todas com a opção
  A): claro na primeira visita, escolha no `localStorage`, script próprio com o
  nonce e sem `next-themes`, admin com o mesmo comportamento e marca grafite,
  símbolos dos selos só saem onde nenhum teste lê, sem data fixa, um run do
  `captures` por parte (1,5 a 2 h cada).
- `ideation/feasibility/constraint-register.md` (C-01 a C-20) e `raid-log.md`
  (R-01 contraste, R-02 script e CSP, R-05 tempo do `captures`; A-02 o `x-nonce`
  serve ao script do tema).
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md`: B1 base
  e fatia (entrar, painel, scanner) no `apps/web`, B2 PAPER, B3 REAL, B4 admin,
  B5 gráficos (Should).
- `ideation/rough-mockups/wireframes.md` e `user-flow.md`: só confirmados como
  presentes; não trazem prática nova.
- `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`: as
  duas paletas, a marca grafite do admin, as seis variantes do selo sem ícone e
  a exigência de que todas as combinações passem no `theme.test.ts` dos dois
  apps nos dois temas.
- `inception/reverse-engineering/developer-scan.md`: o estado depois do
  redesenho anterior e as travas listadas abaixo.

### Base de código (codekb) e código

- `codekb/eureka-trader-ai/code-structure.md`: o tema único (escuro) em
  `src/app/theme.css`, igual nos dois apps; `TopBar.tsx` e `AdminLayout.tsx`
  como lugar do botão; `contrast.ts`; mock de fonte no `jest.setup.ts`.
- `codekb/eureka-trader-ai/technology-stack.md`: Tailwind CSS v4.3.5, um `:root`
  escuro com `color-scheme: dark`, sem variante `dark:`; Inter e JetBrains Mono
  por `next/font/google`. A linha 161 ("Sem `next/font`", pilha do sistema)
  contradiz a linha 212 e é resto da versão anterior; vale a 212, conferida no
  `layout.tsx`.
- `codekb/eureka-trader-ai/dependencies.md`: `get-nonce` como dependência de
  produção só do web; nenhum pacote de tema.
- `codekb/eureka-trader-ai/code-quality-assessment.md`,
  `architecture.md` e `business-overview.md`: lidos para confirmar que nada da
  API, do banco nem das regras de negócio entra na troca de visual (C-15); sem
  prática nova.
- Código conferido diretamente no commit de referência:
  - `apps/web/eslint.config.mjs` (linhas 154 a 242): `react/no-danger` como
    `error` em todo `src/**` e de novo por pasta; `localStorage` proibido no
    bloco do REAL (linha 101). O admin repete as regras.
  - `apps/web/src/middleware.ts` (linhas 12 a 19): `script-src` com nonce e
    `'strict-dynamic'`, `style-src 'self' 'nonce-…'`.
    `apps/admin/src/middleware.ts` (linha 20): `style-src 'self' 'unsafe-inline'`
    já hoje; o `script-src` também exige o nonce.
  - `apps/web/src/app/layout.tsx` (linha 41) lê `x-nonce`; o
    `apps/admin/src/app/layout.tsx` não lê.
  - `apps/web/src/lib/theme/contrast.ts`: `themeColors` lê só o primeiro bloco
    `:root`.
  - `apps/web/jest.setup.ts` (linha 17): o mock devolve só `Inter` e
    `JetBrains_Mono`; `apps/web/src/app/theme.test.ts` (linha 73) espera
    `--font-sans: var(--font-inter)`.
  - `apps/web/src/features/dashboard/lint-rules.test.ts` (linhas 157 a 199):
    lista fechada das `dependencies` e nada do Tailwind em produção.
  - `apps/web/Dockerfile` e `apps/admin/Dockerfile`: copiam só
    `.next/standalone` e `.next/static`; nenhum dos apps tem `public/`, então um
    arquivo de script estático exigiria mudar o Dockerfile, que é do
    responsável.
- Specs e CI:
  - `apps/web/e2e/`: 31 arquivos `*.spec.ts` em 29 pastas, 127 chamadas
    `test(`. O `scripts/verify.sh` (linhas 161 e 162) roda 27 pastas, 29
    arquivos e 125 chamadas `test(`; ficam fora `runner/` e
    `zz-admin-default-filter/` (deixado com o responsável no fim do intent
    `261206-frontend-redesign`, commit `39d02d4`). Nenhum dos três números bate
    com o "79" do `team.md` nem com o "105" do intent (resolvido na Q4).
  - `apps/web/e2e/csp-radix/csp.spec.ts`: o padrão de escuta de violações de CSP
    que o spec novo da fatia pode repetir.
  - `apps/web/e2e-captures/`: 1280 x 900 e 360 x 800, três motores, um worker,
    telas dos dois apps; hoje um só tema.
  - `.github/workflows/`: `ci.yml`, `security.yml`, `load-test.yml` e
    `captures.yml` (manual, `timeout-minutes: 90`). O `captures` ainda não
    aparece na Way of Working do `team.md`; o rascunho o acrescenta.
- Histórico do git (`git log`, 25 commits): commits direto em `main`,
  prefixos `feat:`/`fix:`/`test:`/`ci:`/`docs:` com Unit e intent no texto,
  correção da CI vermelha no commit seguinte (por exemplo `43aa917`,
  `cbb321e`, `36c5bb6`). Confirma a Way of Working afirmada; nada a mudar.

## O que foi inferido

- O jeito de trabalhar, a implantação e o estilo de código afirmados continuam;
  este intent só acrescenta o que duas paletas, o script do tema, a troca de
  fonte e o selo novo pedem.
- A metodologia continua `custom`, com o intent inteiro nas "demais camadas"
  (test-after), como no intent anterior de troca de visual.
- O intent não implanta nada (a fase de operação está fora do escopo `mvp`).

## Decisões da entrevista

Todas as perguntas foram respondidas com a opção A. O fundador escolheu
diretamente a Q2 e a Q5; a Q1, a Q3, a Q4, a Q6 e a Q7 seguiram a opção
recomendada, pela instrução permanente do fundador de aplicar a recomendação sem
perguntar. O resumo consolidado foi confirmado ("Looks correct").

- Q1 (A, recomendada): a fatia do esqueleto é a base do tema no `apps/web`
  mais entrar, painel e scanner; um spec de ponta a ponta novo, só de leitura,
  troca para o escuro, recarrega, confere o escuro na primeira pintura e falha
  em qualquer violação de CSP; o fundador o acrescenta ao `verify.sh`.
  Registrado em `## Walking Skeleton`.
- Q2 (A, escolha do fundador): script do tema embutido num único arquivo por
  app, texto fixo, com o nonce; exceção à `react/no-danger` só para esse
  arquivo nos dois apps; teste Jest de guarda. Registrado em `## Code Style` e
  `## Testing Posture`.
- Q3 (A, recomendada): o contraste confere as duas paletas com os pares e
  limites de hoje, os pares do selo de seis variantes, a cor grafite do admin e
  a igualdade das variáveis entre as paletas. Registrado em `## Testing Posture`.
- Q4 (A, recomendada): sem número fixo na prática; valem todos os specs que o
  `verify.sh` roda, sem mudança; a referência deste intent é de 125 casos em 29
  arquivos no commit `6dab7e7`; o `zz-admin-default-filter` continua com o
  fundador, fora do `verify.sh`. Registrado em `## Testing Posture`.
- Q5 (A, escolha do fundador): capturas nos dois temas num só run; o fundador
  sobe o `timeout-minutes` do `captures.yml` para 180, registrado como
  pendência da CI com o responsável em `## Way of Working`.
- Q6 (A, recomendada): uma mudança só de visual nos apps web não aciona o
  portão do `load-test`. Registrado em `## Testing Posture` (Desempenho) e
  `## Deployment`.
- Q7 (A, recomendada): nenhuma regra fixa nova; `discovered-rules.md` fica com
  `None.` nas duas seções e a candidata sobre o script do tema saiu.

## Incerteza que permanece

- A CSP do `apps/admin` já tem `style-src 'self' 'unsafe-inline'` hoje
  (`apps/admin/src/middleware.ts`, linha 20); a regra Forbidden da CSP vale só
  para o `apps/web`. O script do tema no admin continua dependendo do nonce no
  `script-src`, e o `layout.tsx` do admin ainda não lê o `x-nonce`; isso entra
  no design da parte B4, sem regra nova.
- A linha 161 do `codekb/eureka-trader-ai/technology-stack.md` ainda diz "sem
  `next/font`" e contradiz a linha 212 (Inter e JetBrains Mono por
  `next/font/google`, conferido no `layout.tsx`). Vale o código; o codekb deve
  ser corrigido na próxima atualização dele.
- A métrica de sucesso "105 casos" de ponta a ponta da
  `ideation/intent-capture/intent-statement.md` foi substituída pela referência
  da Q4 (125 casos em 29 arquivos no `verify.sh`, commit `6dab7e7`); a
  declaração do intent não foi reescrita, e os estágios seguintes usam a
  referência da Q4.
- O tempo real do `captures` nos dois temas só é conhecido no primeiro run; se
  passar de 180 minutos, o limite volta ao fundador.
- A mudança do `captures.yml` e a inclusão do spec novo no `verify.sh` dependem
  do fundador (arquivos dele); até lá, o ponto de controle do esqueleto não tem
  a prova completa.
