# Resultados de Build and Test — intent `261206-frontend-redesign`

Data: 2026-12-08, atualizado em 2026-12-09 (seção 8). Commit de referência: `43aa917` até a seção 7; a seção 8 registra o fechamento no `04b582f` (HEAD de `main`, no remoto: `ci` 48339913209 com os sete jobs verdes, `security` 48339913284 verde e `captures` 48359093598 verde nos três motores). Units: `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin`. Scope `mvp`, Test Strategy `Standard`.

Fontes: os comandos rodados nesta etapa (seção 2); `gh run view 47966412347` (jobs e os logs do `smoke` e do `e2e`); `gh run view 47966412389`; `gh run view` dos runs dos pontos de controle; `code-summary.md` de cada Unit.

## 1. Situação do build

| Item | Resultado |
|---|---|
| Run `ci` | `47966412347`, push do `43aa917`, `success` (criado 2026-12-08T01:54Z, `e2e` concluído 03:06Z) |
| Jobs | `backend`, `txsigner`, `contract`, `smoke`, `admin`, `frontend`, `e2e`: todos `success`, tentativa 1 |
| Run `security` | `47966412389`, `success`: `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)`, `dependencies` |
| Build das imagens | dentro do `verify.sh` (`smoke` e `e2e`), com o `guest-bundle-test.mjs` do web verde |
| Lint, formatação, tipos e `check:api` locais | verdes nos dois apps (seção 2) |
| Árvore | sem mudança fora dos registros do AI-DLC deste intent (`aidlc-state.md`, o shard de auditoria e esta pasta) |
| Pontos de controle | U1 `36c5bb6` `ci` 47722627335 `success`; U2 `4278429` 47753054925 `success`; U4 `6fd45cd` 47863336629 `success`; U3 `43aa917` 47966412347 `success` |

## 2. Comandos rodados nesta etapa

Cada comando distinto das quatro `unit-test-instructions.md` rodou uma vez, um por vez (memória). Os comandos por pasta das Units estão contidos nos comandos do app inteiro abaixo, então não foram repetidos.

| # | Comando (na raiz, salvo indicação) | Saída | Resultado |
|---|---|---|---|
| 1 | `corepack pnpm@10.18.3 --dir apps/web exec jest --coverage --coverageReporters=text-summary` | 115 suítes, 1.311 testes passaram, 0 falharam; 139 s | verde |
| 2 | `corepack pnpm@10.18.3 --dir apps/admin exec jest --coverage --coverageReporters=text-summary` | 34 suítes, 363 testes passaram, 0 falharam; 92 s | verde |
| 3 | `corepack pnpm@10.18.3 --dir apps/web exec eslint .` | sem saída, código 0 | verde |
| 4 | `corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit` | código 0 | verde |
| 5 | `corepack pnpm@10.18.3 --dir apps/web exec prettier --check .` | acusa só `aidlc/.aidlc-sessions/ce4ac752-….binding.json`, código 1 | ver nota |
| 5a | `corepack pnpm@10.18.3 --dir apps/web exec prettier --check src e2e` | "All matched files use Prettier code style!" | verde |
| 5b | `corepack pnpm@10.18.3 --dir apps/web exec prettier --check . --ignore-path .prettierignore --ignore-path .gitignore --ignore-path ../../.gitignore` | "All matched files use Prettier code style!" | verde |
| 6 | `corepack pnpm@10.18.3 --dir apps/admin exec eslint .` | código 0 | verde |
| 7 | `corepack pnpm@10.18.3 --dir apps/admin exec tsc --noEmit` | código 0 | verde |
| 8 | `corepack pnpm@10.18.3 --dir apps/admin exec prettier --check . --ignore-path .prettierignore --ignore-path .gitignore --ignore-path ../../.gitignore` | "All matched files use Prettier code style!" | verde |
| 9 | `corepack pnpm@10.18.3 --dir apps/web run check:api` | "schema.d.ts matches openapi-guest.yaml" | verde |
| 10 | `corepack pnpm@10.18.3 --dir apps/admin run check:api` | "schema.d.ts matches openapi-admin.yaml" | verde |
| 11 | `apps/web/node_modules/.bin/playwright test --list "spec.ts"` (em `apps/web`) | "Total: 107 tests in 31 files" | verde |
| 12 | `aidlc engine sensor-traceability --stage build-and-test` | código 0, `"pass": false` | ver `cross-unit-traceability.md` |

**Nota do item 5:** o arquivo acusado é local do AI-DLC, ignorado pela regra `**/aidlc/.aidlc-sessions/` do `.gitignore` da raiz (`git check-ignore -v` confirma) e inexistente na CI; o Prettier rodado de dentro do `apps/web` não lê o `.gitignore` da raiz. Com essa regra (5b), e só nos arquivos versionados (5a), a formatação está verde. Não é falha do código; é o mesmo caso registrado no resumo da U1.

Não rodados, por pedido do despacho e por falta de memória: `scripts/verify.sh`, `scripts/verify-checkpoint.sh`, `docker compose`, Playwright contra o ambiente e `docker build`. A prova de ponta a ponta é o `ci` 47966412347 (seção 3).

## 3. Testes

| Parte | Onde | Total | Passou | Falhou | Pulado |
|---|---|---|---|---|---|
| `apps/web` (Jest) | local, comando 1 (e job `frontend`) | 1.311 (115 suítes) | 1.311 | 0 | 0 |
| `apps/admin` (Jest) | local, comando 2 (e job `admin`) | 363 (34 suítes) | 363 | 0 | 0 |
| Ponta a ponta, `smoke` | `bash scripts/verify.sh` no `ci` 47966412347 | 105 | 105 | 0 | 0 |
| Ponta a ponta, `e2e` | a mesma suíte, depois dos outros jobs | 105 | 105 | 0 | 0 |
| Backend, TxSigner e contrato | jobs `backend`, `txsigner`, `contract` do mesmo run | sem mudança neste intent | `success` | 0 | — |

Tempos: `smoke` "105 passed (22.0m)", `e2e` "105 passed (23.8m)", os dois seguidos de `[verify] walking skeleton verified`. Nenhum `flaky` nem `retry` nos logs.

### Casos de ponta a ponta

- Listados: 107 casos em 31 arquivos. O `verify.sh` roda 105: não estão na lista o `e2e/runner` (1 caso, apoio) e o `e2e/zz-admin-default-filter` (1 caso).
- Linha de base: 79 casos rodados pelo `verify.sh` antes do intent (81 listados). Specs novos: `csp-radix` 5, `zz-u2-screen-width` 9, `u4-admin-width` 6, `u3-real-csp` 6 = 26. 79 + 26 = 105.
- Nenhum spec de hoje mudou: `git diff --stat 182af9b HEAD -- apps/web/e2e` mostra só os quatro arquivos novos (794 linhas acrescentadas).

### Evolução do Jest ao longo das Units

| Momento | `apps/web` | `apps/admin` |
|---|---|---|
| Antes da U1 (U1, passo 2, comando da Unit) / antes da U4 | 46 suítes e 580 testes no comando da U1 | 22 suítes, 234 testes, 89,42% |
| Fim da U1 | 106 suítes, 1.244 testes + 1 `todo`, 94,27% | — |
| Fim da U2 | 112 suítes, 1.288 + 1 `todo`, 94,52% | — |
| Fim da U4 | `theme.test.ts` 42 testes, `todo` virou caso real | 34 suítes, 362 testes, 90,82% |
| Fim da U3 | 115 suítes, 1.310, 94,59% | — |
| Nesta etapa (`43aa917`) | 115 suítes, 1.311, 94,59% | 34 suítes, 363, 90,82% |

O teste a mais em cada app depois dos resumos é o caso "never removes the focus outline" do `button.test.tsx`, regressão do D-U3-1 (`cbb321e`).

## 4. Cobertura

| App | Linhas | Comandos | Ramos | Funções | Piso | Resultado |
|---|---|---|---|---|---|---|
| `apps/web` | 94,59% (6735/7120) | 94,03% (7067/7515) | 87,4% (3899/4461) | 90,73% (1793/1976) | 80% de linhas | atendido |
| `apps/admin` | 90,82% (1990/2191) | 90,2% (2071/2296) | 85,02% (1062/1249) | 81,25% (533/656) | 80% de linhas | atendido |

`src/components/ui` conta nos dois apps; nenhuma exclusão nova no `collectCoverageFrom` (resumos das quatro Units).

## 5. Conferências feitas nesta etapa

| Conferência | Resultado |
|---|---|
| `git diff 36c5bb6 HEAD -- apps/web/package.json apps/web/pnpm-lock.yaml` | vazio: nenhum pacote depois da U1 |
| `git diff 6fd45cd HEAD -- apps/admin/package.json apps/admin/pnpm-lock.yaml` | vazio |
| `diff apps/web/src/app/theme.css apps/admin/src/app/theme.css` | iguais |
| `cmp` dos 13 componentes de `src/components/ui` (web × admin) | iguais |
| `apps/web/src/app/legacy.css` | não existe |
| `'unsafe-inline'`/`'unsafe-eval'` no `apps/web/src/middleware.ts` | só `'unsafe-eval'` em desenvolvimento, como antes do intent |
| `scripts/verify.sh` | lista `csp-radix`, `u4-admin-width`, `u3-real-csp` e `zz-u2-screen-width` (último); não lista `zz-admin-default-filter` (nem antes do intent: `git show 182af9b:scripts/verify.sh`) |

## 6. Falhas e defeitos

### Falhas nesta etapa

Nenhum comando de build ou teste falhou. O código 1 do comando 5 é o arquivo local ignorado descrito na nota da seção 2.

### Defeitos corrigidos no intent (com teste de regressão)

| Defeito | Onde apareceu | Correção | Regressão |
|---|---|---|---|
| foco das células do scanner sem contorno | `ci` do `24066d2`, `smoke` (`u1-walking-skeleton/keyboard.spec.ts`) | `36c5bb6`: `MarketValueCell` e `RiskCell` mantêm o contorno global | `cells.test.tsx` e o spec de teclado |
| D-U2-1: `/conta` rolava 141 px em 360 px | `ci` do `293ea3b`, `smoke` (`zz-u2-screen-width`) | `4278429`: `relative` no `TableScroll` | `TableScroll.test.tsx` e o spec |
| D-U3-1: botão do saque sem contorno de foco | `ci` do `279c50b`, `smoke` (`real-ui`, caso 6) | `cbb321e`: `outline-none` fora do `buttonVariants`, nos dois apps | "never removes the focus outline" no `button.test.tsx` dos dois apps |
| D-U3-2: `u9-dashboard` parado no limite de login | `ci` do `cbb321e`, `smoke` | `43aa917`: o `afterAll` do `u3-real-csp` espera uma janela do limite | o `smoke` e o `e2e` do `43aa917` |

### Defeitos abertos (testes instáveis)

| Defeito | Caso | Ocorrência | Situação |
|---|---|---|---|
| D-U1-1 | `zz-paper-real-unico`, "at 360 px neither /pnl nor /bots scrolls sideways": `bots-list` não apareceu em 30 s | 1 falha no `e2e` do `ci` 47722627335 (`36c5bb6`); passou no `smoke` e na nova execução | aberto; hipótese: até ~31 s de repetições do cliente da API contra 30 s do spec, com pausa do GC da API; sem trace guardado |
| D-U2-2 | `legal-documents/smoke.spec.ts`, "Fazer um pedido…": dois `site-footer-terms-link` em `/privacidade` | 1 falha no `e2e` do `ci` 47753054925 (`4278429`); passou no `smoke`. Voltou no `smoke` do `ci` 48165645721 (`b503689`) e no `captures` 48165672425 | corrigido. Causa, pelo trace do `captures`: no evento `load` o conteúdo já tinha chegado em `<div hidden id="S:0">`, mas o React 19.2 revela os boundaries em lotes, um pouco depois; a hidratação achou o boundary ainda pendente com a página carregada, tratou como falha do servidor e renderizou no cliente, e a cópia do servidor ficou escondida ao lado da nova. Correção: `/termos` e `/privacidade` deixam de ter `loading.tsx` (as únicas rotas com streaming) e saem inteiras do servidor; sai também o `LegalLoading` e a mensagem "Carregando o documento…". Regressão: `src/app/streaming-guard.test.ts` falha se um `loading.tsx` voltar a `src/app` |
| D-BT-1 | `backend`, `LedgerLockTimeoutIT` e `RealLedgerNetworkOrderPlanIT`: "FATAL: remaining connection slots are reserved for roles with the SUPERUSER attribute" no PostgreSQL dos testes de integração | 2 erros no `backend` do `ci` 47989057745 (`4f95ea5`, que não muda o backend); a nova execução do job passou, e o `e2e` também | aberto; hipótese: os pools dos contextos Spring guardados em cache somam mais conexões que o `max_connections` do contêiner |
| D-BT-2 | `backend`: `maven-jar-plugin:3.4.2` não baixou, "429 Too Many Requests" do Maven Central | 1 falha no `backend` do `ci` 48165645721 (`b503689`). Voltou no `e2e` do `ci` 48339913209 (`04b582f`), no build da imagem da API (`apache-maven-3.9.11-bin.zip`); os outros seis jobs passaram e só o `e2e` rodou de novo | falha de infraestrutura; o código não muda, e o próximo push roda o job de novo |
| D-U2-3 | `e2e-captures`, firefox, "U1: a button of the scanner reached by the keyboard…": dois `scanner-filters` em `/scanner`, o primeiro em `<div hidden id="S:0">` | 1 falha no `captures` 48189022439 (`0b94fa4`); chromium e os specs do `verify.sh` passaram | corrigido. Mesma corrida do D-U2-2, agora pelo `<Suspense>` que seis páginas (`/scanner`, `/bots`, `/bots/new`, `/bots/new/[botId]`, `/pnl`, `/entrar`) punham em volta da tela por causa do `useSearchParams`: nada suspende, mas o React manda sozinho um boundary grande num pedaço separado, e a revelação em lotes deixou a cópia do servidor escondida. Como toda rota é dinâmica (`force-dynamic` no layout raiz), o `useSearchParams` não precisa do boundary, e as seis páginas saem sem ele. Regressão: `src/app/streaming-guard.test.ts` falha também se um `Suspense` voltar a qualquer arquivo de `src` fora dos testes |
| D-BT-3 | `e2e-captures`, webkit: as 6 capturas falharam, cada tela voltou para "Entrar" depois da primeira carga | 6 falhas no `captures` 48189022439 (`0b94fa4`) | corrigido na suíte de capturas. Causa: os cookies de renovação dos dois apps (`RefreshCookie`, `AdminRefreshCookie`) são `Secure`; o Chromium e o Firefox tratam `http://localhost` como origem segura e guardam o cookie, o WebKit no Linux não, e a sessão acaba na próxima carga. Em produção (HTTPS) os três guardam. O cookie continua `Secure`: só no webkit, `e2e-captures/auth-cookies.ts` busca a resposta das rotas de autenticação e grava o cookie no navegador de teste sem o `Secure` antes de a página recebê-la. A API e os specs de ponta a ponta não mudam. Regressão: a própria suíte de capturas, que exige o `data-testid` de pronto de cada tela no webkit |

Nenhum dos dois apareceu no `ci` 47966412347. Proposta das Units, sem mudança de código: subir a pasta `test-results` do Playwright como artefato do job `e2e` (mudança de workflow, só o responsável) e registrar as pausas do GC da API no mesmo intervalo, se o caso voltar.

## 7. Matriz final e predicado de falha

A matriz completa (97 alvos) está em `build-and-test-summary.md`, seção `## Target Verification Matrix`. Contagem final: **82 Met, 0 Not Met, 11 Unverified, 4 N/A** (permitidos: obrigação de CI antes do merge, com a `ci-pipeline` ainda à frente).

**Predicado de falha do Step 9: atendido.** Nenhum comando falhou, mas 11 alvos aplicáveis estão `Unverified`:

| Alvo | Por que não foi verificado |
|---|---|
| `AC5.1.8`, `AC5.2.3`, `U1-NFR8.1`, `U2-NFR8.2`, `U3-NFR8.4`, `U4-NFR8.3` | exigem abrir as telas à mão no Firefox e no Safari (e, para o web, no Chrome do Android e no Safari do iPhone) e registrar o resultado; nenhuma pessoa nem esses navegadores nesta etapa |
| `AC5.2.1` | capturas com o Playwright em 1280 e 360 px exigem o ambiente do `verify.sh` de pé, que esta máquina não sobe (e o despacho proibiu) |
| `BR1.24`, `BR2.19`, `BR3.15`, `BR4.20` | juntam os dois itens acima por Unit (a parte do tamanho do JavaScript está feita) |

Nenhuma etapa posterior do plano é dona desses alvos: as etapas de Operation estão `SKIP` (inclusive `performance-validation`) e a `ci-pipeline` não faz conferência em navegador nem captura.

### Diagnóstico e caminhos (com impacto estimado)

A causa não está no código gerado nem numa escolha da Code Generation: é evidência que exige uma pessoa, navegadores reais e um ambiente de pé. Um loop-back para a `code-generation` não produz essa evidência. Caminhos:

| # | Caminho | O que fecha | Esforço | Custo | Risco |
|---|---|---|---|---|---|
| 1 | O fundador sobe o ambiente numa máquina com memória (ou usa o ambiente local quando houver memória livre) e roda um script de capturas do Playwright em 1280 e 360 px para W1 a W20 e A1 a A17, gravando em `construction/<unit>/code-generation/screenshots/` | `AC5.2.1` e a parte de capturas das 4 BRs | ~1 h para escrever o script de capturas (só código de teste, fora da lista do `verify.sh`) + ~25 min de execução | nenhum | baixo; não muda código de produção nem specs de hoje |
| 1b | Alternativa ao 1: um job manual (`workflow_dispatch`) que roda o `verify.sh` e um passo de capturas, subindo as imagens como artefato | o mesmo | ~1 h (mudança em `.github/workflows/`, só o responsável) | ~45 min de minutos do Actions por execução | baixo; exige editar workflow |
| 2 | O fundador faz a conferência à mão com as listas prontas dos quatro resumos (Firefox e Safari no computador; Chrome do Android e Safari do iPhone) e o resultado é registrado em cada `code-summary.md` | `AC5.1.8`, `AC5.2.3`, `NFR8.1` a `NFR8.4` e a parte de conferência das 4 BRs | ~1,5 a 2 h do fundador (37 telas, 4 navegadores) | nenhum (o Safari exige um Mac ou iPhone; o Firefox e o Chrome do Android não custam) | baixo; se achar diferença, vira defeito e loop-back para a Unit dona |
| 3 | O fundador aceita formalmente os 11 alvos como pendência registrada até a implantação na mainnet (decisão dele; nesta etapa não é aceito) | nenhum alvo; registra o risco | minutos | nenhum | médio: a troca de visual vai aos convidados sem prova fora do Chromium; o Safari é onde o Radix e o `next/font` mais costumam divergir |

Os caminhos 1 e 2 juntos fecham os 11 alvos sem tocar código de produção. Esta etapa não executa nenhum deles nem o loop-back: a decisão é do orquestrador e do fundador.

## 8. Fechamento em 2026-12-09 (`04b582f`)

O fundador escolheu o caminho 1b: o workflow manual `captures` (`.github/workflows/captures.yml`, `b503689`) roda o ambiente do `verify.sh` e a suíte `apps/web/e2e-captures` no Chromium, no Firefox e no WebKit (o motor do Safari). Os dois primeiros runs acharam defeitos, corrigidos com regressão antes do run que vale:

| Run `captures` | Commit | Resultado |
|---|---|---|
| 48165672425 | `b503689` | falhou: D-U2-2 voltou (cópia escondida em `/privacidade`) |
| 48189022439 | `0b94fa4` | falhou: D-U2-3 (Firefox, `/scanner` duplicado) e D-BT-3 (WebKit perdia a sessão) |
| 48359093598 | `04b582f` | **verde**: 18 testes, 6 por motor; 88 capturas por motor (276 no total, com os `captures.json`); só W06 sem captura (a conta do smoke não tem rascunho) |

O `ci` 48339913209 do `04b582f` passou nos sete jobs; a primeira tentativa do `e2e` caiu no 429 do Maven Central (D-BT-2) e a nova execução só desse job passou. O `security` 48339913284 passou.

As capturas foram baixadas para `construction/<unit>/code-generation/screenshots/{chromium,firefox,webkit}/`, com o `captures.json` de cada motor, e olhadas em 1280 e 360 px; as colunas Firefox (CI) e Safari — WebKit (CI) do `manual-check.md` estão preenchidas.

**Contagem atualizada: 83 Met, 0 Not Met, 10 Unverified, 4 N/A.** `AC5.2.1` passa a `Met`. Os 10 restantes (`AC5.1.8`, `AC5.2.3`, `BR1.24`, `BR2.19`, `BR3.15`, `BR4.20`, `U1-NFR8.1`, `U2-NFR8.2`, `U3-NFR8.4`, `U4-NFR8.3`) pedem a tela aberta à mão, e a evidência de motor na CI não é isso: não é o Safari do macOS nem um aparelho. Eles têm agora evidência parcial (Firefox e WebKit verdes, sem diferença visível para o Chromium) e continuam `Unverified`. O caminho 2 (conferência à mão do fundador, no Safari do computador e, para o web, no Chrome do Android e no Safari do iPhone) ou o caminho 3 (aceite formal da pendência até a publicação na mainnet) fica com o fundador no portão desta etapa; o risco do caminho 3 caiu de médio para baixo com a evidência de motor.

**Decisão do fundador (2026-12-09), na pergunta de falha do Build and Test: `Accept failure`.** Os 10 alvos `Unverified` ficam registrados como falha aceita desta etapa e pendência até a publicação na AWS (mainnet): a conferência à mão no Safari do computador e, no web, no Chrome do Android e no Safari do iPhone, registrada nas colunas em branco do `manual-check.md`. Nenhum alvo foi enfraquecido nem marcado `Met` por causa da decisão. Loop-backs usados: 0 de 3.
