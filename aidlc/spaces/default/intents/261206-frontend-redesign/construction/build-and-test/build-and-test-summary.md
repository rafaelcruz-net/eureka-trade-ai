# Resumo de Build and Test — intent `261206-frontend-redesign`

Data: 2026-12-08, atualizado em 2026-12-09. Commit de referência: `04b582f` (HEAD de `main`, no remoto; a árvore só tem mudanças nos registros do AI-DLC deste intent). A matriz foi feita no `43aa917`; as linhas que mudaram com as capturas e as correções até o `04b582f` estão atualizadas e marcadas com [CAP] (detalhes na seção 8 do `test-results.md`). Units: `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens` e `u4-admin`. Scope `mvp`, Test Strategy `Standard`, Testing Contract `custom` (o intent inteiro fica nas "demais camadas": implementar a camada e, em seguida, escrever e executar os testes dela).

Fontes: `code-generation-plan.md` (com o `## Testing Contract`), `code-summary.md`, `unit-test-instructions.md` e `traceability.json` de cada Unit em `construction/<unit>/code-generation/`; todos os arquivos de `construction/<unit>/nfr-requirements/` e `construction/<unit>/nfr-design/`; `inception/user-stories/stories.md` (AC5.1.x, AC5.2.x, AC1.5.3); `team.md` e `project.md`; o run `ci` 47966412347 e o run `security` 47966412389 do `43aa917`; os comandos rodados nesta etapa (`test-results.md`).

## Situação geral

- **Build: verde.** `ci` 47966412347 no `43aa917`: os 7 jobs (`backend`, `txsigner`, `contract`, `smoke`, `admin`, `frontend`, `e2e`) em `success`. `security` 47966412389 no mesmo commit: `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)` e `dependencies` em `success`. Local: lint, formatação, tipos e `check:api` verdes nos dois apps. No `04b582f`: `ci` 48339913209 com os 7 jobs em `success` (o `e2e` na segunda tentativa, depois do 429 do Maven Central, D-BT-2) e `security` 48339913284 em `success`.
- **Capturas: verdes nos três motores.** `captures` 48359093598 no `04b582f`: 18 testes (6 por motor) em Chromium, Firefox e WebKit; 88 capturas por motor em 1280 e 360 px, olhadas; só W06 sem captura (a conta do smoke não tem rascunho).
- **Testes: 0 falhas.** `apps/web` 1.311 testes em 115 suítes; `apps/admin` 363 em 34 suítes; ponta a ponta 105 casos no `smoke` e 105 no `e2e` (inclusive os 26 dos quatro specs novos).
- **Cobertura: pisos cumpridos.** `apps/web` 94,59% de linhas; `apps/admin` 90,82%. Nenhuma exclusão nova no `collectCoverageFrom`.
- **Metas: a etapa ainda não fecha com sucesso pelo predicado do Step 9.** 0 alvos `Not Met`; **10 `Unverified`** (eram 11: as capturas, AC5.2.1, viraram `Met`). Os 10 pedem a tela aberta à mão fora do Chromium (AC5.1.8, AC5.2.3, NFR8.1 a NFR8.4) e as quatro regras de ponto de controle que a incluem (BR1.24, BR2.19, BR3.15, BR4.20). Todos têm agora evidência de motor: Firefox e WebKit verdes na CI, sem diferença visível nas capturas. Falta a conferência à mão no Safari do computador e, no web, no Chrome do Android e no Safari do iPhone, ou o aceite formal da pendência pelo fundador. Nenhuma etapa posterior do plano é dona delas.
- **Rastreabilidade entre Units: FAIL** (`cross-unit-traceability.md`): 81 de 86 IDs cobertos no `04b582f` (eram 72 antes da correção dos registros e 80 depois). Os 5 descobertos (`FR5.2`, `FR5.3`, `NFR8`, `AC5.1.8`, `AC5.2.3`) são a mesma conferência à mão.

## Pré-requisitos e execução

Os comandos estão em `build-instructions.md`. Nesta máquina o `scripts/verify.sh` não sobe (memória), então a prova de ponta a ponta é o `ci` verde do mesmo commit (`team.md`, "Verificação dos pontos de controle"). O despacho desta etapa também pediu para não rodar `verify.sh`, `verify-checkpoint.sh`, `docker compose` nem Playwright contra o ambiente. Rodaram aqui, um por vez: Jest com cobertura dos dois apps, ESLint, `tsc`, Prettier e `check:api` dos dois apps e a listagem do Playwright.

Rodaram depois, na CI: as capturas com o Playwright em 1280 e 360 px, em Chromium, Firefox e WebKit (workflow manual `captures`, run 48359093598). Não rodaram em lugar nenhum: a conferência à mão no Safari do computador, no Chrome do Android e no Safari do iPhone, e o spec `e2e/zz-admin-default-filter` (fora da lista do `verify.sh` desde o intent `261201-bot-delete-discovery`).

## Tipos de teste gerados

| Arquivo | Conteúdo |
|---|---|
| `build-instructions.md` | pré-requisitos, pacotes novos, ambiente, comandos, verificação e problemas comuns |
| `integration-test-instructions.md` | fronteiras da troca de visual: CSP no navegador, nonce, specs de hoje, admin, 360 px, paridade web/admin, contrato (obrigatório na `Standard`) |
| `performance-test-instructions.md` | tamanho do JavaScript por rota, CSS, fontes, movimento, largura e navegadores (há NFRs de desempenho nas quatro Units) |
| `security-test-instructions.md` | CSP, nonce, ESLint sem `style` e sem HTML cru, lista fechada de dependências, segredos, controles do REAL na tela, workflow `security` (há NFRs de segurança nas quatro Units) |
| `test-results.md` | resultados, cobertura, defeitos e a matriz final |
| `cross-unit-traceability.md` | saída do `aidlc engine sensor-traceability --stage build-and-test` |

Contrato e ponta a ponta já fazem parte da CI (`contract`, `smoke`, `e2e`) e estão nas instruções de integração; acessibilidade não tem portão automático na CI (`team.md`), e os testes de contraste, foco e teclado estão no Jest e nos specs de hoje.

## Cobertura esperada por Unit

| Unit | App | Piso (Jest, linhas) | Medido no fim da Unit | Medido nesta etapa | Testes novos da Unit |
|---|---|---|---|---|---|
| `u1-web-foundation` | `apps/web` | 80% | 94,27% | 94,59% (o app inteiro) | `NonceProvider` 6, tema 9, `buildCsp` 6, UI kit 47, moldura 9, células 6; `e2e/csp-radix` 5 |
| `u2-web-paper-screens` | `apps/web` | 80% | 94,52% | 94,59% | `DetailShortcuts` 12, assistente 7, lista em tabela 8, `SignedValue` 5, termos 8, durações 4; `e2e/zz-u2-screen-width` 9 |
| `u3-web-real-screens` | `apps/web` | 80% | 94,59% | 94,59% | `styles-guard` 7, `real-look` 9, `TableScroll` +1, painel +2; `e2e/u3-real-csp` 6 |
| `u4-admin` | `apps/admin` | 80% | 90,82% | 90,82% | UI kit copiado (5 arquivos), diálogos 11, moldura 10, `TableScroll` 4, `screen-classes` 9, tema, durações 4, estilos 4, layout 3, `real-lint` +8; `e2e/u4-admin-width` 6 |

O piso é medido por app, não por Unit (`team.md`).

## Inventário de alvos (Step 1)

- **64 IDs `NFRx.y`** nos `nfr-requirements` das quatro Units (U1 20, U2 13, U3 15, U4 16). Os `nfr-design` não criam ID novo: só citam os mesmos IDs.
- **13 critérios de aceite medíveis do intent** que se fecham no fim da Construction: `AC5.1.1` a `AC5.1.9`, `AC5.2.1` a `AC5.2.3` e `AC1.5.3`.
- **4 regras de ponto de controle** que juntam capturas, tamanho do JavaScript e conferência à mão: `BR1.24`, `BR2.19`, `BR3.15`, `BR4.20`.
- **16 alvos derivados** (`TGT-*`): pisos de cobertura por app, a obrigação "Run the selected tests in CI before merge." do `## Testing Contract` de cada Unit, o volume da `Standard`, as fronteiras de integração, os specs de hoje sem mudança, os ajustes de Jest listados, o workflow `security`, os testes de segurança que leem o código, os testes de regressão dos defeitos corrigidos, os testes instáveis registrados, os pontos de controle com CI verde e a lista do `verify.sh`.
- Os demais critérios das Units (AC1.x a AC4.x, BR de comportamento) são verificados pelos testes Jest e pelos specs e aparecem por ID no `cross-unit-traceability.md`; não repetimos cada um aqui como alvo numérico.
- Os IDs que a U2 e a U4 só citam como "da U1, continuam valendo" (NFR3.1 a 3.6, NFR4.1 a 4.5, NFR8.1, NFR10.1) são os mesmos alvos da U1 e entram uma vez na matriz, com a linha da U1.

## Target Verification Matrix

Legenda da evidência: **[CI]** run `ci` 47966412347 do `43aa917` (jobs todos `success`; `smoke` e `e2e` com "105 passed" e `walking skeleton verified`); **[SEC]** run `security` 47966412389 do `43aa917`; **[JW]** `corepack pnpm@10.18.3 --dir apps/web exec jest --coverage --coverageReporters=text-summary`, nesta etapa; **[JA]** o mesmo no `apps/admin`; **[LINT]** ESLint, `tsc --noEmit`, Prettier e `check:api` dos dois apps, nesta etapa; **[CS-Ux]** `construction/<unit>/code-generation/code-summary.md`; **[GIT]** conferências de `git diff`, `diff` e `cmp` nesta etapa (`test-results.md`, seção 5); **[CAP]** run `captures` 48359093598 e `ci` 48339913209 do `04b582f`, capturas em `construction/<unit>/code-generation/screenshots/` e colunas de CI do `manual-check.md` (`test-results.md`, seção 8).

### Alvos derivados

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TGT-COV-WEB | `team.md` Testing Posture (piso); `## Testing Contract` U1 a U3 (`scope_floor`) | linhas ≥ 80% no Jest do `apps/web`, contando `src/components/ui`, sem exclusão nova | 94,59% (6735/7120); comandos 94,03%, ramos 87,4%, funções 90,73% | [JW]; job `frontend` de [CI] | build-and-test | Met |
| TGT-COV-ADMIN | `team.md` Testing Posture; `## Testing Contract` U4 | linhas ≥ 80% no Jest do `apps/admin`, contando `src/components/ui`, sem exclusão nova | 90,82% (1990/2191); comandos 90,2%, ramos 85,02%, funções 81,25% | [JA]; job `admin` de [CI] | build-and-test | Met |
| TGT-CI-U1 | `## Testing Contract` U1, `scope_floor` "Run the selected tests in CI before merge." | testes selecionados rodando na CI antes do merge | N/A: CI Pipeline, later in this plan, sets up CI to run these tests before merge | `aidlc-state.md`: `ci-pipeline` `EXECUTE` com `[ ]` | ci-pipeline | N/A |
| TGT-CI-U2 | `## Testing Contract` U2, a mesma linha | o mesmo | N/A: CI Pipeline, later in this plan, sets up CI to run these tests before merge | o mesmo | ci-pipeline | N/A |
| TGT-CI-U3 | `## Testing Contract` U3, a mesma linha | o mesmo | N/A: CI Pipeline, later in this plan, sets up CI to run these tests before merge | o mesmo | ci-pipeline | N/A |
| TGT-CI-U4 | `## Testing Contract` U4, a mesma linha | o mesmo | N/A: CI Pipeline, later in this plan, sets up CI to run these tests before merge | o mesmo | ci-pipeline | N/A |
| TGT-VOL | `## Testing Contract` (`strategy_volume`: "Five to eight tests per component.") | 5 a 8 testes por componente novo ou reescrito | todos os componentes listados nas `unit-test-instructions.md` têm testes; alguns passam de 8 (`DetailShortcuts` 12, diálogos do admin 11), registrado como desvio da U2 e da U4 | [CS-U1] a [CS-U4], seção "Testes novos por componente" | build-and-test | Met |
| TGT-INT | `## Testing Contract` ("Unit tests plus integration tests for key boundaries."); `integration-test-instructions.md` | cada fronteira da seção 1 com teste que roda em toda mudança | specs `csp-radix` 5, `zz-u2-screen-width` 9, `u4-admin-width` 6, `u3-real-csp` 6 e os 79 de hoje: 105 verdes no `smoke` e no `e2e`; `contract` verde | [CI] | build-and-test | Met |
| TGT-SPECS-UNCHANGED | `team.md` "Troca de visual nos apps web: o que não muda"; AC5.1.1 | nenhum spec de ponta a ponta de hoje alterado | `git diff 182af9b HEAD -- apps/web/e2e`: só 4 arquivos novos, 794 linhas acrescentadas, nenhuma alterada | [GIT] | build-and-test | Met |
| TGT-JEST-ADJ | `team.md` "Testes Jest numa troca de visual"; AC5.1.2 | todo teste Jest ajustado confere o mesmo comportamento e está listado no resumo da Unit | 7 ajustes na U1, 1 na U2, 3 na U3, 3 na U4, todos listados com o motivo | [CS-U1] a [CS-U4], seção 3 | build-and-test | Met |
| TGT-SEC-CI | `team.md` Segurança na CI | workflow `security` verde (Crítico ou Alto bloqueia) | `success` nos 4 jobs | [SEC] | build-and-test | Met |
| TGT-SEC-CODE-TESTS | `team.md` "Troca de visual…": `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`, `guest-bundle-test.mjs` verdes | os quatro verdes, sem mudança fora das decisões registradas | `real-lint` (lista fechada com os pacotes decididos em Q1), `lint-rules`, `prohibited-terms` verdes no Jest; `guest-bundle-test` verde no build da imagem do `smoke` e do `e2e` | [JW], [JA], [CI] | build-and-test | Met |
| TGT-DEF-REG | `team.md` "Defeitos" | todo defeito corrigido tem teste de regressão | `24066d2`→`36c5bb6`: `cells.test.tsx`; D-U2-1: `TableScroll.test.tsx`; D-U3-1: `button.test.tsx` nos dois apps; D-U3-2: o próprio `smoke` com o `u3-real-csp`; [CAP] D-U2-2 e D-U2-3: `src/app/streaming-guard.test.ts`; D-BT-3: a suíte de capturas no WebKit | [CS-U1] seção 3, [CS-U2] seção 8, [CS-U3] seção 7; [JW], [JA], [CI]; [CAP] | build-and-test | Met |
| TGT-FLAKY | `team.md` "Testes instáveis" | teste instável tratado como defeito, nunca ignorado em silêncio | D-U1-1 e D-BT-1 abertos, com hipótese; D-U2-2 voltou e foi corrigido (com D-U2-3, da mesma causa); D-BT-2 é infraestrutura (429 do Maven Central), registrado e rodado de novo; nenhum foi ignorado | `test-results.md` seção 6; [CI]; [CAP] | build-and-test | Met |
| TGT-CKPT-CI | `project.md` Mandated ("só um commit com a CI verde" nos pontos de controle) | cada ponto de controle com `ci` verde no commit | U1 `36c5bb6` 47722627335, U2 `4278429` 47753054925, U4 `6fd45cd` 47863336629, U3 `43aa917` 47966412347: todos `success` | `gh run view` nesta etapa | build-and-test | Met |
| TGT-VERIFY-LIST | pedidos ao responsável (U1 seção 6, U2 seção 6, U3 seção 6, U4 seção 6); AC1.5.3 | os quatro specs novos na lista do `verify.sh` | `csp-radix`, `u4-admin-width`, `u3-real-csp` e `zz-u2-screen-width` (último) na linha do `playwright test` | `scripts/verify.sh` linha 161 e seguinte; [CI] | build-and-test | Met |

### Critérios de aceite do intent

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| AC5.1.1 | `stories.md` US5.1 | `bash scripts/verify.sh` com todos os specs da linha de base passando sem mudança | 105 passed no `smoke` e no `e2e`; nenhum spec de hoje mudou | [CI]; TGT-SPECS-UNCHANGED | build-and-test | Met |
| AC5.1.2 | US5.1 | Jest de cada app ≥ 80% de linhas, contando `src/components/ui`; ajustes listados | 94,59% e 90,82%; ajustes listados | [JW], [JA]; TGT-JEST-ADJ | build-and-test | Met |
| AC5.1.3 | US5.1 | CSP do web sem `'unsafe-inline'`, nenhuma violação no navegador; ESLint recusa `style` | `middleware.test.ts` verde; `csp-radix` e `u3-real-csp` verdes; ESLint verde com as regras em erro e as amostras do `real-lint` | [JW], [LINT], [CI] | build-and-test | Met |
| AC5.1.4 | US5.1 | texto ≥ 4,5:1; borda de campo e anel ≥ 3:1 | `theme.test.ts` verde nos dois apps (pares por fundo) | [JW], [JA] | build-and-test | Met |
| AC5.1.5 | US5.1 | anel de foco visível pelo teclado; toda ação alcançável pelo teclado | testes de foco do UI kit, `DetailShortcuts`, `real-look`, `styles.test.ts` do admin; specs de teclado de hoje (`u1-walking-skeleton` keyboard, `real-ui`) verdes | [JW], [JA], [CI] | build-and-test | Met |
| AC5.1.6 | US5.1 | tela migrada em 360 px sem rolagem lateral; tabelas no `TableScroll` | `csp-radix`, `zz-u2-screen-width`, `u3-real-csp`, `u4-admin-width` e os specs de largura de hoje verdes | [CI] | build-and-test | Met |
| AC5.1.7 | US5.1 | sem animação com `prefers-reduced-motion: reduce`; até 200 ms sem ela | `theme.test.ts`, `durations.test.ts` dos dois apps; casos de movimento do `csp-radix` e do `u3-real-csp` | [JW], [JA], [CI] | build-and-test | Met |
| AC5.1.8 | US5.1 | telas migradas abertas à mão no Firefox e no Safari funcionam como no Chromium | evidência de motor: Firefox e WebKit verdes na CI, capturas sem diferença para o Chromium; a abertura à mão no Safari do computador (e nos celulares, no web) não foi feita | [CAP]; `manual-check.md` | nenhuma etapa posterior do plano (conferência do fundador) | Unverified |
| AC5.1.9 | US5.1 | lint, formatação e tipos verdes nos dois apps | verdes | [LINT]; jobs `frontend` e `admin` de [CI] | build-and-test | Met |
| AC5.2.1 | `stories.md` US5.2 | capturas de cada tela migrada em 1280 e 360 px, feitas com o Playwright | capturas de W1 a W20 e A1 a A17 em 1280 e 360 px, em Chromium, Firefox e WebKit, com o `captures.json` de cada motor; só W06 sem captura, com o motivo registrado | [CAP] | build-and-test | Met |
| AC5.2.2 | US5.2 | tamanho do JS por rota antes e depois, com explicação de aumento acima de 20% | tabelas nas quatro Units; só o admin passou de 20% (A1 a A15, +23,1% a +24,2%), com explicação | [CS-U1] seção 5, [CS-U2] seção 4, [CS-U3] seção 4, [CS-U4] seção 4 | build-and-test | Met |
| AC5.2.3 | US5.2 | resumo da parte com o resultado da conferência à mão (AC5.1.8) | `manual-check.md` com as colunas de CI preenchidas; as colunas da conferência à mão em branco | o mesmo de AC5.1.8 | nenhuma etapa posterior do plano | Unverified |
| AC1.5.3 | `stories.md` US1.5 | resumo da U1 pede o spec novo no `verify.sh` e registra a contagem real como linha de base | pedido na seção 6 da U1 e atendido (`e2e/csp-radix` na lista); contagem 27 arquivos e 81 casos antes, 28 e 86 depois | [CS-U1] seções 4 e 6; `scripts/verify.sh` | build-and-test | Met |

### Regras de ponto de controle

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| BR1.24 | U1 `functional-design/rules.md` | capturas de W1 a W3 e de erro, vazio e `unknown` em 1280 e 360 px; tamanho do JS; conferência à mão; contagem de specs | tamanho e contagem registrados; capturas feitas [CAP]; conferência à mão ausente | [CS-U1] seções 5 e 7; [CAP] | nenhuma etapa posterior do plano | Unverified |
| BR2.19 | U2 `rules.md` | capturas de W4 a W14, tamanho do JS e conferência à mão | tamanho registrado; capturas feitas [CAP] (W06 sem captura); conferência à mão ausente | [CS-U2] seções 4 e 9; [CAP] | nenhuma etapa posterior do plano | Unverified |
| BR3.15 | U3 `rules.md` | capturas de W15 a W20 e das telas tocadas, tamanho do JS e do CSS e conferência à mão | tamanhos registrados; capturas feitas [CAP]; conferência à mão ausente | [CS-U3] seções 4 e 9; [CAP] | nenhuma etapa posterior do plano | Unverified |
| BR4.20 | U4 `rules.md` | capturas de A1 a A17 em 1280 e 360 px, tamanho do JS com explicação acima de 20% e conferência no Firefox e no Safari | tamanho e explicação registrados; capturas feitas [CAP]; conferência à mão no Safari ausente (Firefox e WebKit verdes na CI) | [CS-U4] seções 4 e 9; [CAP] | nenhuma etapa posterior do plano | Unverified |

### NFRs — U1 `u1-web-foundation`

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U1-NFR3.1 | `security-requirements.md` | CSP do web sem `'unsafe-inline'` nem `'unsafe-eval'` (fora de desenvolvimento), sem mudança | política fixada no `middleware.test.ts`, verde; `'unsafe-eval'` só com `development`, como antes | [JW]; `apps/web/src/middleware.ts` | build-and-test | Met |
| U1-NFR3.2 | idem | todo Radix que injeta `<style>` recebe o nonce | `NonceProvider.test.tsx` verde; `csp-radix` abre `Sheet`, diálogo e dica sem violação | [JW], [CI] | build-and-test | Met |
| U1-NFR3.3 | idem | `NonceProvider` registra uma vez, ignora nonce ausente, nunca lança | 6 testes verdes | [JW] | build-and-test | Met |
| U1-NFR3.4 | idem | nenhuma propriedade `style` nos dois apps (regras em erro) | ESLint verde nos dois apps; amostras do `real-lint` provam as regras | [LINT], [JW], [JA] | build-and-test | Met |
| U1-NFR3.5 | idem | nenhum `dangerouslySetInnerHTML` em código novo (`react/no-danger`) | ESLint verde; busca em `src` sem ocorrência fora de testes | [LINT], [GIT] | build-and-test | Met |
| U1-NFR3.6 | idem | spec da CSP escuta `securitypolicyviolation` e o console e falha em qualquer um | `csp-radix` 5 casos verdes | [CI] | build-and-test | Met |
| U1-NFR4.1 | idem | lista fechada = dependências de hoje + pacotes de interface + `get-nonce` | `real-lint.test.ts` verde | [JW] | build-and-test | Met |
| U1-NFR4.2 | idem | SDK Solana e biblioteca de transação recusados | `real-lint.test.ts` verde | [JW] | build-and-test | Met |
| U1-NFR4.3 | idem | Tailwind, `@tailwindcss/postcss` e PostCSS em `devDependencies`, exatos, `postcss` do override | 4.3.5 exatos; `postcss` 8.5.28 pelo override; `--frozen-lockfile` na CI | [CS-U1] seção 1; [CI] | build-and-test | Met |
| U1-NFR4.4 | idem | toda versão nova publicada há mais de 5 dias | instalação com `minimum-release-age=7200`, todas publicadas até 2026-11-30 | [CS-U1] seção 1 | build-and-test | Met |
| U1-NFR4.5 | idem | nenhum segredo em `NEXT_PUBLIC_*` nem no cliente | Gitleaks verde; nenhum `NEXT_PUBLIC_*` novo | [SEC] | build-and-test | Met |
| U1-NFR6.1 | `performance-requirements.md` | W1 a W3 sem rolagem lateral em 360 px | `csp-radix` e specs de largura verdes | [CI] | build-and-test | Met |
| U1-NFR7.1 | idem | transições ≤ 200 ms | `csp-radix` com `reducedMotion: 'no-preference'` verde | [CI] | build-and-test | Met |
| U1-NFR7.2 | idem | duração 0 com `prefers-reduced-motion: reduce` | `csp-radix` com `reduce` e `theme.test.ts` verdes | [CI], [JW] | build-and-test | Met |
| U1-NFR8.1 | idem | as duas versões recentes de Chrome, Edge, Firefox e Safari; Chrome e Safari no celular | Chromium (specs); Firefox e WebKit na CI [CAP]; Safari do computador e celulares não conferidos à mão | [CI]; [CAP]; [CS-U1] seção 7 | nenhuma etapa posterior do plano | Unverified |
| U1-NFR9.1 | idem | tabela "antes" das 20 rotas | 22 rotas (20 + `/_not-found` + `/api/health`) do `182af9b` | [CS-U1] seção 5 | build-and-test | Met |
| U1-NFR9.2 | idem | tabela "depois" e explicação acima de 20% | nenhuma rota acima de 20% (`/scanner` +20,0%, no limite), explicação registrada | [CS-U1] seção 5 | build-and-test | Met |
| U1-NFR9.3 | idem | só componentes usados; `lucide-react` por ícone | 13 componentes, todos usados; ícones importados um a um | [CS-U1] seções 1 e 5 | build-and-test | Met |
| U1-NFR9.4 | idem | Inter 400/500/600 e JetBrains Mono 400 por `next/font`, `display: swap` | `layout.tsx` com os pesos; mock no `jest.setup.ts` | [CS-U1] seção 1; [JW] | build-and-test | Met |
| U1-NFR10.1 | `security-requirements.md` | `strict`, ESLint, Prettier, tipos e `check:api` verdes | verdes | [LINT]; jobs `frontend` e `contract` de [CI] | build-and-test | Met |

### NFRs — U2 `u2-web-paper-screens`

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U2-NFR9.5 | `performance-requirements.md` | "antes" das 11 rotas = "depois" da U1 | registrado (`36c5bb6`) | [CS-U2] seção 4 | build-and-test | Met |
| U2-NFR9.6 | idem | "depois" e explicação acima de 20% | maior aumento +11,6% (`/novo-aceite`), explicado | [CS-U2] seção 4 | build-and-test | Met |
| U2-NFR9.7 | idem | nenhum pacote de produção novo | `package.json` e lockfile iguais desde `36c5bb6`; `real-lint` verde | [GIT], [JW] | build-and-test | Met |
| U2-NFR7.3 | idem | nenhuma animação própria além dos diálogos (≤ 200 ms) e transições de 150 ms; zero com movimento reduzido, inclusive a rolagem dos atalhos | `theme.test.ts`, `durations.test.ts`, `DetailShortcuts.test.tsx` (`smooth`/`auto`) verdes | [JW] | build-and-test | Met |
| U2-NFR6.2 | idem | W4 a W14 sem rolagem lateral em 360 px (320 px nos termos) | `zz-u2-screen-width` 9, `zz-paper-real-unico`, `zz-bot-deletion`, `zz-discovery-paper`, `legal-documents` verdes | [CI] | build-and-test | Met |
| U2-NFR8.2 | idem | navegadores como NFR8.1, para W4 a W14 | Chromium (specs); Firefox e WebKit na CI [CAP]; Safari do computador e celulares não conferidos à mão | [CI]; [CAP]; [CS-U2] seção 9 | nenhuma etapa posterior do plano | Unverified |
| U2-NFR3.7 | `security-requirements.md` | nenhum `style`, `dangerouslySetInnerHTML` ou `<style>`; nenhuma violação de CSP nas telas da U2 | ESLint verde; specs da U2 sob a CSP estrita verdes; `zz-u2-screen-width` confere o HTML sem `style` | [LINT], [CI] | build-and-test | Met |
| U2-NFR3.8 | idem | CSP do web sem mudança | `middleware.test.ts` verde | [JW] | build-and-test | Met |
| U2-NFR4.6 | idem | nenhum pacote novo | igual a U2-NFR9.7 | [GIT], [JW] | build-and-test | Met |
| U2-NFR10.2 | idem | Simulado e Real separados, sem total; REAL só por `money.ts`; `src/components/ui` não formata valores | testes do P&L e `zz-paper-real-unico` (20) verdes | [JW], [CI] | build-and-test | Met |
| U2-NFR2.1 | idem | código da U2 no piso de 80%, sem exclusão nova | 94,59% no app | [JW] | build-and-test | Met |
| U2-NFR5.1 | idem | só cores do tema; foco visível; atalho leva o foco ao h2 | contraste da U1, `DetailShortcuts.test.tsx` e spec de teclado verdes | [JW], [CI] | build-and-test | Met |
| U2-NFR10.3 | idem | `strict`, ESLint, Prettier e `check:api` verdes | verdes | [LINT], [CI] | build-and-test | Met |

### NFRs — U3 `u3-web-real-screens`

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U3-NFR9.12 | `performance-requirements.md` | "antes" das rotas do REAL e de `/`, `/scanner`, `/bots`, `/conta` | registrado no `6fd45cd` | [CS-U3] seção 4 | build-and-test | Met |
| U3-NFR9.13 | idem | "depois" e explicação acima de 20% | maior aumento +2,3%; CSS +2,9% (−1,5% com gzip) | [CS-U3] seção 4 | build-and-test | Met |
| U3-NFR9.14 | idem | nenhum pacote novo (ver NFR4.11) | igual | [GIT], [JW] | build-and-test | Met |
| U3-NFR9.15 | idem | sem `legacy.css`; CSS só do Tailwind, tema e base | arquivo inexistente; `styles-guard.test.ts` (7) verde | [GIT], [JW] | build-and-test | Met |
| U3-NFR7.5 | idem | ≤ 200 ms; nenhuma animação com movimento reduzido | `theme.test.ts`, `durations.test.ts` e o caso de movimento do `u3-real-csp` verdes | [JW], [CI] | build-and-test | Met |
| U3-NFR6.4 | idem | W15 a W20 e `/`, `/scanner`, `/bots`, `/conta` sem rolagem lateral; só tabela ou só cartões nas ordens | `u3-real-csp` 6 e `real-ui` verdes | [CI] | build-and-test | Met |
| U3-NFR8.4 | idem | navegadores como NFR8 para as telas da U3 | Chrome e Edge pelo Chromium; Firefox e WebKit na CI [CAP]; Safari do computador e celulares não conferidos à mão | [CI]; [CAP]; [CS-U3] seção 9 | nenhuma etapa posterior do plano | Unverified |
| U3-NFR1.1 | idem | `verify.sh` verde com os specs de hoje sem mudança, mais o spec novo | 105 passed no `smoke` e no `e2e` | [CI]; TGT-SPECS-UNCHANGED | build-and-test | Met |
| U3-NFR3.11 | `security-requirements.md` | nenhum `style`, `dangerouslySetInnerHTML` ou `<style>` sem nonce; nenhuma violação nas telas da U3 | ESLint verde; `u3-real-csp` verde | [LINT], [CI] | build-and-test | Met |
| U3-NFR3.12 | idem | CSP do web sem mudança | `middleware.test.ts` verde | [JW] | build-and-test | Met |
| U3-NFR4.11 | idem | nenhum pacote novo | igual | [GIT], [JW] | build-and-test | Met |
| U3-NFR10.5 | idem | REAL só por `money.ts`; saque visível e habilitado com kill switch; PAPER e REAL nunca somados | `real-look.test.tsx`, `real-lint`, `real-ops`, `zz-paper-real-unico` verdes | [JW], [CI] | build-and-test | Met |
| U3-NFR5.3 | idem | avisos e estados do REAL com ícone e texto; foco visível depois do `legacy.css` | `real-look.test.tsx`; `real-ui` (foco, D-U3-1 corrigido) verde | [JW], [CI] | build-and-test | Met |
| U3-NFR2.3 | idem | código da U3 no piso de 80%, sem exclusão nova | 94,59% | [JW] | build-and-test | Met |
| U3-NFR10.6 | idem | `strict`, ESLint, Prettier e `check:api` verdes | verdes | [LINT], [CI] | build-and-test | Met |

### NFRs — U4 `u4-admin`

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U4-NFR9.8 | `performance-requirements.md` | "antes" de todas as rotas do admin | registrado no `4278429` | [CS-U4] seção 4 | build-and-test | Met |
| U4-NFR9.9 | idem | "depois" e explicação por rota acima de 20% | A1 a A15 entre +23,1% e +24,2%, com explicação (moldura de 28 a 30 kB, base menor que a do web); registro sem portão | [CS-U4] seção 4 | build-and-test | Met |
| U4-NFR9.10 | idem | só componentes e ícones usados | 13 componentes, todos usados; ícone `Menu` importado sozinho | [CS-U4] seções 1 e 4 | build-and-test | Met |
| U4-NFR9.11 | idem | fontes do admin por `next/font`, servidas pelo app, `display: swap` | `layout.tsx`; `layout.test.tsx` (3) verde; 13 `woff2` do próprio app | [JA]; [CS-U4] seção 4 | build-and-test | Met |
| U4-NFR7.4 | idem | diálogos e `Sheet` ≤ 200 ms; nenhuma animação com movimento reduzido | `theme.test.ts` e `durations.test.ts` do admin verdes | [JA] | build-and-test | Met |
| U4-NFR6.3 | idem | A1 a A17 sem rolagem lateral em 360 px | `u4-admin-width` 6 verdes | [CI] | build-and-test | Met |
| U4-NFR8.3 | idem | navegadores como NFR8.1 para A1 a A17 | Chromium (specs); Firefox e WebKit na CI [CAP]; Safari do computador não conferido à mão | [CI]; [CAP]; [CS-U4] seção 9 | nenhuma etapa posterior do plano | Unverified |
| U4-NFR4.7 | `security-requirements.md` | lista fechada do admin = de hoje + os 9 pacotes, nas versões do web; sem `get-nonce` direto | `real-lint.test.ts` do admin verde | [JA] | build-and-test | Met |
| U4-NFR4.8 | idem | SDK Solana e biblioteca de transação recusados | idem | [JA] | build-and-test | Met |
| U4-NFR4.9 | idem | Tailwind, plugin e PostCSS em `devDependencies`, exatos, `postcss` do override | 4.3.5 exatos; `--frozen-lockfile` na CI | [CS-U4] seção 1; [CI] | build-and-test | Met |
| U4-NFR4.10 | idem | nenhum segredo em `NEXT_PUBLIC_*`; nenhuma variável nova | Gitleaks verde; nenhuma variável nova | [SEC]; [CS-U4] | build-and-test | Met |
| U4-NFR3.9 | idem | nenhum `style` nem `dangerouslySetInnerHTML` no admin, com amostras | ESLint verde; amostras do `real-lint` do admin verdes | [LINT], [JA] | build-and-test | Met |
| U4-NFR3.10 | idem | CSP do admin sem mudança | `src/middleware.ts` do admin não mudou; teste do `buildCsp` verde | [JA]; [CS-U4] seção 1 | build-and-test | Met |
| U4-NFR5.2 | idem | contraste 4,5:1 e 3:1; teclado; foco; rótulos; `data-state` conferido | `theme.test.ts`, `AdminFrame.test.tsx`, `Dialog.test.tsx`, `SystemStatusPage.test.tsx` verdes | [JA] | build-and-test | Met |
| U4-NFR2.2 | idem | Jest do admin ≥ 80%, contando `src/components/ui`, sem exclusão nova | 90,82% | [JA] | build-and-test | Met |
| U4-NFR10.4 | idem | `strict`, ESLint, Prettier e `check:api` do admin verdes | verdes | [LINT]; job `admin` de [CI] | build-and-test | Met |

### Contagem

| Veredito | Alvos |
|---|---|
| Met | 83 |
| Not Met | 0 |
| Unverified | 10 (`AC5.1.8`, `AC5.2.3`, `BR1.24`, `BR2.19`, `BR3.15`, `BR4.20`, `U1-NFR8.1`, `U2-NFR8.2`, `U3-NFR8.4`, `U4-NFR8.3`) |
| N/A (permitido: CI Pipeline ainda à frente) | 4 (`TGT-CI-U1` a `TGT-CI-U4`) |
| **Total** | **97** |

## Avaliação de prontidão

- **Pronto para build:** sim. Instalação pelos lockfiles, lint, formatação, tipos, `check:api` e build das imagens verdes.
- **Pronto para teste:** sim. Jest dos dois apps verde com o piso, 105 casos de ponta a ponta verdes duas vezes no mesmo commit, `security` verde.
- **Pronto para implantar:** não pela regra desta etapa, enquanto os 10 alvos de conferência à mão estiverem `Unverified` sem o aceite do fundador. As capturas estão feitas e o Firefox e o WebKit passaram na CI; o código não mostrou nenhum `Not Met`.

## Limitações e pendências

1. **Conferência à mão (10 `Unverified`).** As capturas já estão feitas e o Firefox e o WebKit passaram na CI. Falta abrir as telas à mão no Safari do computador e, no web, no Chrome do Android e no Safari do iPhone, ou o fundador aceitar formalmente a pendência até a publicação na mainnet (caminhos 2 e 3, `test-results.md` seções 7 e 8).
2. **Defeitos abertos:** D-U1-1 (`zz-paper-real-unico`, `bots-list` em 360 px, uma falha no `e2e` do `36c5bb6`) e D-BT-1 (testes de integração do backend sem conexão livre no PostgreSQL, uma vez). D-U2-2 voltou e foi corrigido no `0b94fa4`; D-U2-3 e D-BT-3, achados pelas capturas, foram corrigidos no `04b582f`; D-BT-2 é infraestrutura (429 do Maven Central).
3. **`e2e/zz-admin-default-filter` fora do `verify.sh`.** O spec existe desde o intent `261201-bot-delete-discovery`, nunca esteve na lista e não roda na CI. A U4 manteve a navegação em linha abaixo de 1280 px justamente para não quebrá-lo. Decisão do responsável (acrescentar no fim da lista ou deixar de fora de propósito), já pedida na seção 6 do resumo da U3.
4. **Registros de rastreabilidade:** corrigidos no `4f95ea5`; no `04b582f` o sensor cobre 81 de 86 IDs, e os 5 descobertos são a conferência à mão do item 1.
5. **Tamanhos por rota:** vêm das medidas das Units; o `docker build --target build` não foi repetido nesta etapa (memória). Depois das medidas só mudou uma classe do `buttonVariants` (`cbb321e`) e um spec (`43aa917`).
6. **Pendências da CI do responsável** (`team.md`) continuam: Node 24 nas ações, CodeQL v4, Terraform e Checkov na CI. Nenhuma é deste intent.
