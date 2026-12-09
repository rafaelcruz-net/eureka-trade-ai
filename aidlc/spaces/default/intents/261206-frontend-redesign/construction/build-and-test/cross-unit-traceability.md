# Rastreabilidade entre Units — intent `261206-frontend-redesign`

Data: 2026-12-08. Commit de referência: `43aa917`. Gerado a partir da saída de `aidlc engine sensor-traceability --stage build-and-test`, executado da raiz do projeto nesta etapa (código de saída 0, saída JSON de uma linha), **depois da correção dos registros** descrita abaixo.

Fontes: a saída do sensor, que lê o `traceability.json` da Code Generation de cada Unit (`construction/<unit>/code-generation/traceability.json`) e os requisitos e critérios de aceite do intent (`inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`).

## Veredito

**Atualização de 2026-12-09 (`04b582f`, depois do `captures` 48359093598):** o sensor, rodado de novo da raiz, continua `"pass": false`, com **81 de 86** IDs cobertos. `AC5.2.1` passou a coberto (linhas `OK` nas quatro Units, alvo o `captures.json` das capturas do Chromium). Os 5 descobertos são `FR5.2`, `FR5.3`, `NFR8`, `AC5.1.8` e `AC5.2.3`: todos pedem a conferência à mão fora do Chromium. As linhas `Deferred` agora citam a evidência de motor do Firefox e do WebKit na CI e deixam com o fundador a conferência no Safari do computador e, no web, nos celulares. O texto abaixo é o de 2026-12-08.

**FAIL** (`"pass": false`), agora só por evidência que falta de verdade. IDs avaliados **86**, cobertos **80**, descobertos **6**: `FR5.2`, `FR5.3`, `NFR8`, `AC5.1.8`, `AC5.2.1`, `AC5.2.3`. O sensor não informa mais nenhum alvo inválido (a saída não tem o campo `reason`).

| Medida | Antes da correção | Depois da correção |
|---|---|---|
| IDs avaliados | 86 | 86 |
| Cobertos | 72 | 80 |
| Descobertos | 14 | 6 |
| Alvos inválidos no `reason` | 4 (`code-summary.md` relativo na U2 e na U4) | 0 |
| Sensor por Unit (`--stage code-generation --output-path ...`) | U1 passa; U2 com 15 achados; U3 com 8; U4 com 8 | as quatro passam, 0 achados |

Os 6 descobertos têm uma só causa: **evidência que falta de verdade** (capturas em 1280 e 360 px e conferência à mão fora do Chromium). As linhas ficam `Deferred` com o motivo "pendente da execução de capturas pelo fundador (`apps/web/e2e-captures`) e da conferência à mão nos navegadores (`construction/build-and-test/manual-check.md`)". São os mesmos alvos `Unverified` da matriz do `build-and-test-summary.md`.

## Correção dos registros (feita nesta etapa, a pedido do fundador)

Só registros; nenhum código de aplicação mudou.

| Unit | Mudança |
|---|---|
| as quatro | `AC5.1.1` de `Deferred` para `OK`, alvo `scripts/verify.sh`, nota com o run verde 47966412347 do `ci` no commit `43aa917` (os jobs `smoke` e `e2e` rodaram o `verify.sh` com todos os specs da linha de base sem mudança: 105 casos verdes) |
| `u3-web-real-screens` | `NFR1.1` de `Deferred` para `OK` pela mesma prova; as linhas `Deferred` e `N/A` que não tinham `target` ganharam o motivo no `target` (o sensor por Unit acusava 8 entradas inválidas) |
| `u1-web-foundation` | `AC1.5.3` de `Deferred` para `OK`, alvo o `code-summary.md` da U1 pelo caminho completo: a seção 6 pede o `e2e/csp-radix` no `verify.sh` (já está na linha do `playwright test`) e a seção 4 registra a linha de base real (27 arquivos e 81 casos antes; 28 e 86 depois); com isso `FR5.1` passa a coberto |
| `u2-web-paper-screens` | alvos de `NFR9.5`, `NFR9.6`, `AC5.2.2` e `BR2.21` com o caminho completo do `code-summary.md`; `BR2.12` passou a apontar para `apps/web/src/components/screen-classes.ts` (o `legacy.css` foi apagado na U3); os 10 IDs da U1 que os artefatos da U2 citam (`NFR3.1`, `NFR3.6`, `NFR4.1`, `NFR4.5`, `NFR8.1`, `NFR10.1`, `BR1.1`, `BR1.8`, `BR1.22`, `BR1.24`) entraram em `upstream_ids` com linha `N/A` própria: herdado da U1, coberto na linha própria de `u1-web-foundation` |
| `u4-admin` | alvos de `NFR9.8`, `NFR9.9` e `AC5.2.2` com o caminho completo; `AC1.1.1` (`apps/admin/src/app/theme.css`) e `AC1.1.2` (`apps/admin/src/app/layout.tsx`) como `OK`, porque o mapa de stories dá à U4 a parte do tema da US1.1; `AC1.1.3` como `N/A` (logotipo e ícone "M" são do `apps/web`; o admin mantém "MemeTrade Admin"); `NFR8.1` como `N/A` (a parte da U4 é a `NFR8.3`); `BR4.20` de `OK` para `Deferred`, igual a `BR1.24`, `BR2.19` e `BR3.15` |
| as quatro | as linhas `Deferred` de evidência (`AC5.1.8`, `AC5.2.1`, `AC5.2.3`, `NFR8.x`, `BR1.24`, `BR2.19`, `BR3.15`, `BR4.20`) com o motivo único da execução de capturas e da conferência à mão |

## Elementos descobertos

| ID | Unit(s) dona(s) | O que o sensor acusa | Diagnóstico | Quem fecha |
|---|---|---|---|---|
| `AC5.2.1` | as quatro | `Deferred` nas quatro | capturas com o Playwright em 1280 e 360 px não feitas: esta máquina não sobe o ambiente do `verify.sh` | fundador: `apps/web/e2e-captures` (roteiro no `README.md` da pasta) |
| `AC5.1.8` | as quatro | `Deferred` nas quatro | conferência à mão no Firefox, Safari, Chrome do Android e Safari do iPhone não feita | fundador: listas na seção 7 (U1) e na seção 9 (U2 a U4) de cada `code-summary.md`, resultado em `manual-check.md` |
| `AC5.2.3` | as quatro | `Deferred` nas quatro | resultado da conferência à mão ausente dos resumos | o mesmo |
| `FR5.2`, `FR5.3` | pelas ACs | `AC5.2.1` e `AC5.2.3` não construídos | consequência dos itens acima; `AC5.2.2` (tamanho do JavaScript) está construído | o mesmo |
| `NFR8` | as quatro | `u1 NFR8.1`, `u2 NFR8.2`, `u3 NFR8.4` e `u4 NFR8.3` em `Deferred` | navegadores fora do Chromium não conferidos; as citações do `NFR8.1` na U2 e na U4 agora têm `N/A` próprio | o mesmo |

Quando o fundador gravar as capturas em `construction/<unit>/code-generation/screenshots/` e o resultado em `manual-check.md`, as linhas `Deferred` acima passam a `OK` (alvo: o `manual-check.md` ou o `code-summary.md` de cada Unit, pelo caminho completo), e o sensor deve chegar a 86 de 86.

## Cobertura por ID

| ID | Coberto | Por meio de | Unit(s) dona(s) | Arquivo alvo ou motivo |
|---|---|---|---|---|
| `FR1.1` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3`, `AC4.1.1`, `AC4.1.2`, `AC4.1.3` | pelas ACs | — |
| `FR1.2` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR1.3` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5`, `AC4.1.1`, `AC4.1.2`, `AC4.1.3` | pelas ACs | — |
| `FR1.4` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3` | pelas ACs | — |
| `FR1.5` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3` | pelas ACs | — |
| `FR1.6` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR1.7` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR1.8` | sim | `AC4.3.1`, `AC4.3.2` | pelas ACs | — |
| `FR2.1` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC4.1.1`, `AC4.1.2`, `AC4.1.3` | pelas ACs | — |
| `FR2.2` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC4.1.1`, `AC4.1.2`, `AC4.1.3` | pelas ACs | — |
| `FR2.3` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC4.1.1`, `AC4.1.2`, `AC4.1.3` | pelas ACs | — |
| `FR2.4` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4` | pelas ACs | — |
| `FR2.5` | sim | `AC4.1.1`, `AC4.1.2`, `AC4.1.3` | pelas ACs | — |
| `FR3.1` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3`, `AC1.4.4`, `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.3.1`, `AC2.3.2`, `AC4.2.1`, `AC4.2.2` | pelas ACs | — |
| `FR3.2` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3`, `AC1.4.4`, `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.2.1`, `AC2.2.2`, `AC2.3.1`, `AC2.3.2`, `AC4.2.1`, `AC4.2.2` | pelas ACs | — |
| `FR3.3` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC3.1.1`, `AC3.1.2`, `AC3.1.3`, `AC3.1.4`, `AC4.3.1`, `AC4.3.2` | pelas ACs | — |
| `FR3.4` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3`, `AC1.4.4`, `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC4.2.1`, `AC4.2.2` | pelas ACs | — |
| `FR3.5` | sim | `AC3.1.1`, `AC3.1.2`, `AC3.1.3`, `AC3.1.4`, `AC4.3.1`, `AC4.3.2` | pelas ACs | — |
| `FR3.6` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3`, `AC1.4.4`, `AC2.2.1`, `AC2.2.2` | pelas ACs | — |
| `FR4.1` | sim | `AC3.2.1` | pelas ACs | — |
| `FR4.2` | sim | `AC4.4.1` | pelas ACs | — |
| `FR5.1` | sim | `AC1.5.1`, `AC1.5.2`, `AC1.5.3` | pelas ACs | — |
| `FR5.2` | **não** | `AC5.2.1`, `AC5.2.2`, `AC5.2.3` | pelas ACs | não construído: `AC5.2.1`, `AC5.2.3` |
| `FR5.3` | **não** | `AC5.2.1`, `AC5.2.2`, `AC5.2.3` | pelas ACs | não construído: `AC5.2.1`, `AC5.2.3` |
| `NFR1` | sim | `u3-web-real-screens: NFR1.1` | `u3-web-real-screens` | — |
| `NFR2` | sim | `u2-web-paper-screens: NFR2.1`, `u3-web-real-screens: NFR2.3`, `u4-admin: NFR2.2` | `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | — |
| `NFR3` | sim | `u1-web-foundation: NFR3.1`, `u1-web-foundation: NFR3.2`, `u1-web-foundation: NFR3.3`, `u1-web-foundation: NFR3.4`, `u1-web-foundation: NFR3.5`, `u1-web-foundation: NFR3.6`, `u2-web-paper-screens: NFR3.1`, `u2-web-paper-screens: NFR3.6`, `u2-web-paper-screens: NFR3.7`, `u2-web-paper-screens: NFR3.8`, `u3-web-real-screens: NFR3.11`, `u3-web-real-screens: NFR3.12`, `u4-admin: NFR3.9`, `u4-admin: NFR3.10` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `N/A` herdado: `u2-web-paper-screens: NFR3.1`, `u2-web-paper-screens: NFR3.6` |
| `NFR4` | sim | `u1-web-foundation: NFR4.1`, `u1-web-foundation: NFR4.2`, `u1-web-foundation: NFR4.3`, `u1-web-foundation: NFR4.4`, `u1-web-foundation: NFR4.5`, `u2-web-paper-screens: NFR4.1`, `u2-web-paper-screens: NFR4.5`, `u2-web-paper-screens: NFR4.6`, `u3-web-real-screens: NFR4.11`, `u4-admin: NFR4.7`, `u4-admin: NFR4.8`, `u4-admin: NFR4.9`, `u4-admin: NFR4.10` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `N/A` herdado: `u2-web-paper-screens: NFR4.1`, `u2-web-paper-screens: NFR4.5` |
| `NFR5` | sim | `u2-web-paper-screens: NFR5.1`, `u3-web-real-screens: NFR5.3`, `u4-admin: NFR5.2` | `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | — |
| `NFR6` | sim | `u1-web-foundation: NFR6.1`, `u2-web-paper-screens: NFR6.2`, `u3-web-real-screens: NFR6.4`, `u4-admin: NFR6.3` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | — |
| `NFR7` | sim | `u1-web-foundation: NFR7.1`, `u1-web-foundation: NFR7.2`, `u2-web-paper-screens: NFR7.3`, `u3-web-real-screens: NFR7.5`, `u4-admin: NFR7.4` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | — |
| `NFR8` | **não** | `u1-web-foundation: NFR8.1`, `u2-web-paper-screens: NFR8.2`, `u2-web-paper-screens: NFR8.1`, `u3-web-real-screens: NFR8.4`, `u4-admin: NFR8.3`, `u4-admin: NFR8.1` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | não construído: `u1-web-foundation: NFR8.1`, `u2-web-paper-screens: NFR8.2`, `u3-web-real-screens: NFR8.4`, `u4-admin: NFR8.3` |
| `NFR9` | sim | `u1-web-foundation: NFR9.1`, `u1-web-foundation: NFR9.2`, `u1-web-foundation: NFR9.3`, `u1-web-foundation: NFR9.4`, `u2-web-paper-screens: NFR9.5`, `u2-web-paper-screens: NFR9.6`, `u2-web-paper-screens: NFR9.7`, `u3-web-real-screens: NFR9.12`, `u3-web-real-screens: NFR9.13`, `u3-web-real-screens: NFR9.14`, `u3-web-real-screens: NFR9.15`, `u4-admin: NFR9.8`, `u4-admin: NFR9.9`, `u4-admin: NFR9.10`, `u4-admin: NFR9.11` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | — |
| `NFR10` | sim | `u1-web-foundation: NFR10.1`, `u2-web-paper-screens: NFR10.1`, `u2-web-paper-screens: NFR10.2`, `u2-web-paper-screens: NFR10.3`, `u3-web-real-screens: NFR10.5`, `u3-web-real-screens: NFR10.6`, `u4-admin: NFR10.4` | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `N/A` herdado: `u2-web-paper-screens: NFR10.1` |
| `AC5.1.1` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `scripts/verify.sh`<br>`scripts/verify.sh`<br>`scripts/verify.sh`<br>`scripts/verify.sh` |
| `AC5.1.2` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/jest.config.ts`<br>`apps/web/jest.config.ts`<br>`apps/web/jest.config.ts`<br>`apps/admin/jest.config.ts` |
| `AC5.1.3` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/src/middleware.test.ts`<br>`apps/web/e2e/zz-u2-screen-width/screen-width.spec.ts`<br>`apps/web/e2e/u3-real-csp/real-csp.spec.ts`<br>`apps/admin/eslint.config.mjs` |
| `AC5.1.4` | sim | — | `u1-web-foundation`, `u4-admin` | `apps/web/src/app/theme.test.ts`<br>`apps/admin/src/app/theme.test.ts` |
| `AC5.1.5` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/src/components/ui/button.tsx`<br>`apps/web/src/features/bots/DetailShortcuts.tsx`<br>`apps/web/src/features/real/real-look.test.tsx`<br>`apps/admin/src/app/styles.test.ts` |
| `AC5.1.6` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/e2e/csp-radix/csp.spec.ts`<br>`apps/web/e2e/zz-u2-screen-width/screen-width.spec.ts`<br>`apps/web/e2e/u3-real-csp/real-csp.spec.ts`<br>`apps/web/e2e/u4-admin-width/admin-width.spec.ts` |
| `AC5.1.7` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/src/app/theme.css`<br>`apps/web/src/app/durations.test.ts`<br>`apps/web/e2e/u3-real-csp/real-csp.spec.ts`<br>`apps/admin/src/app/durations.test.ts` |
| `AC5.1.8` | **não** | — | — | nenhuma Unit marca o ID como construído (linhas `Deferred`) |
| `AC5.1.9` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/eslint.config.mjs`<br>`apps/web/eslint.config.mjs`<br>`apps/web/eslint.config.mjs`<br>`apps/admin/package.json` |
| `AC5.2.1` | **não** | — | — | nenhuma Unit marca o ID como construído (linhas `Deferred`) |
| `AC5.2.2` | sim | — | `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens`, `u4-admin` | `apps/web/package.json`<br>`aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/code-generation/code-summary.md`<br>`aidlc/spaces/default/intents/261206-frontend-redesign/construction/u3-web-real-screens/code-generation/code-summary.md`<br>`aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/code-generation/code-summary.md` |
| `AC5.2.3` | **não** | — | — | nenhuma Unit marca o ID como construído (linhas `Deferred`) |
| `AC1.1.1` | sim | — | `u1-web-foundation`, `u4-admin` | `apps/web/src/app/theme.css`<br>`apps/admin/src/app/theme.css` |
| `AC1.1.2` | sim | — | `u1-web-foundation`, `u4-admin` | `apps/web/src/app/layout.tsx`<br>`apps/admin/src/app/layout.tsx` |
| `AC1.1.3` | sim | — | `u1-web-foundation` | `apps/web/src/components/shell/Logo.tsx` |
| `AC1.2.1` | sim | — | `u1-web-foundation` | `apps/web/postcss.config.mjs` |
| `AC1.2.2` | sim | — | `u1-web-foundation` | `apps/web/src/components/ui/button.tsx` |
| `AC1.2.3` | sim | — | `u1-web-foundation` | `apps/web/src/components/ui/native-controls.ts` |
| `AC1.2.4` | sim | — | `u1-web-foundation` | `apps/web/src/features/scanner/MarketValueCell.tsx` |
| `AC1.2.5` | sim | — | `u1-web-foundation` | `apps/web/src/features/real/real-lint.test.ts` |
| `AC1.3.1` | sim | — | `u1-web-foundation` | `apps/web/src/components/shell/AppShell.tsx` |
| `AC1.3.2` | sim | — | `u1-web-foundation` | `apps/web/src/components/shell/TopBar.tsx` |
| `AC1.3.3` | sim | — | `u1-web-foundation` | `apps/web/src/components/ui/sheet.tsx` |
| `AC1.3.4` | sim | — | `u1-web-foundation` | `apps/web/src/components/DesktopOnlyNotice.tsx` |
| `AC1.4.1` | sim | — | `u1-web-foundation` | `apps/web/src/features/auth/LoginScreen.tsx` |
| `AC1.4.2` | sim | — | `u1-web-foundation` | `apps/web/src/features/dashboard/DashboardModeCards.tsx` |
| `AC1.4.3` | sim | — | `u1-web-foundation` | `apps/web/src/features/scanner/ScannerTable.tsx` |
| `AC1.4.4` | sim | — | `u1-web-foundation` | `apps/web/src/features/scanner/ScannerScreen.tsx` |
| `AC1.5.1` | sim | — | `u1-web-foundation` | `apps/web/e2e/csp-radix/csp.spec.ts` |
| `AC1.5.2` | sim | — | `u1-web-foundation` | `apps/web/src/lib/csp/NonceProvider.tsx` |
| `AC1.5.3` | sim | — | `u1-web-foundation` | `aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/code-generation/code-summary.md` |
| `AC2.1.1` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/bots/BotList.tsx` |
| `AC2.1.2` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/bots/BotWizard.tsx` |
| `AC2.1.3` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/bots/DetailShortcuts.tsx` |
| `AC2.1.4` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/bots/DeleteBotDialog.tsx` |
| `AC2.2.1` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/pnl/PnlScreen.tsx` |
| `AC2.2.2` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/pnl/SignedValue.tsx` |
| `AC2.3.1` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/account/AccountScreen.tsx` |
| `AC2.3.2` | sim | — | `u2-web-paper-screens` | `apps/web/src/features/legal/LegalDocument.tsx` |
| `AC3.1.1` | sim | — | `u3-web-real-screens` | `apps/web/src/features/real/components/RealArea.tsx` |
| `AC3.1.2` | sim | — | `u3-web-real-screens` | `apps/web/src/features/real/components/MoneyConfirmDialog.tsx` |
| `AC3.1.3` | sim | — | `u3-web-real-screens` | `apps/web/src/features/real/components/PauseBanner.tsx` |
| `AC3.1.4` | sim | — | `u3-web-real-screens` | `apps/web/src/features/real/screens/DepositWithdrawScreen.tsx` |
| `AC3.2.1` | sim | — | `u3-web-real-screens` | `apps/web/src/app/styles-guard.test.ts` |
| `AC4.1.1` | sim | — | `u4-admin` | `apps/admin/src/app/theme.css` |
| `AC4.1.2` | sim | — | `u4-admin` | `apps/admin/src/features/layout/AdminLayout.tsx` |
| `AC4.1.3` | sim | — | `u4-admin` | `apps/admin/src/features/layout/AdminNav.tsx` |
| `AC4.2.1` | sim | — | `u4-admin` | `apps/admin/src/components/screen-classes.ts` |
| `AC4.2.2` | sim | — | `u4-admin` | `apps/admin/src/features/default-filter/DefaultFilterPage.tsx` |
| `AC4.3.1` | sim | — | `u4-admin` | `apps/admin/src/features/killswitch/KillSwitchPage.tsx` |
| `AC4.3.2` | sim | — | `u4-admin` | `apps/admin/src/features/status/SystemStatusPage.tsx` |
| `AC4.4.1` | sim | — | `u4-admin` | `apps/admin/src/app/globals.css` |
