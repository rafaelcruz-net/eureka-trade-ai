# Resumo do Build and Test — Reestilização v2

Base: os `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`, piso de 80%), `unit-test-instructions.md` e `code-summary.md` das cinco Units; os `nfr-requirements/` e `nfr-design/` das Units U1 a U4 (a U5 pulou essas etapas, porque não muda código); e `test-results.md` desta pasta.

## Estado do build

O build e a verificação estática passaram nos dois apps. O commit testado é `c4b3d80`, com o código de aplicação do `903311f`. Os pré-requisitos estão em `build-instructions.md`.

## Tipos de teste gerados

- **Unidade:** Jest, por Unit, nos `unit-test-instructions.md`, rodado como uma suíte completa por app.
- **Integração:** `integration-test-instructions.md`, com a paridade entre os apps, o contrato C4 e a fatia de ponta a ponta do `verify.sh`.
- **Desempenho:** `performance-test-instructions.md`. Não há portão de carga, porque a mudança é só de visual. Ficam as metas de primeira pintura, de 360 px e do tempo das capturas.
- **Segurança:** `security-test-instructions.md`, com a CSP, a guarda do script, a lista fechada de dependências e o workflow `security`.

## Cobertura por Unit

| Unit | App | Piso | Medido |
|---|---|---|---|
| U1, U2, U3 e U5 | `apps/web` | 80% de linhas | 94,73% |
| U1 (tema do admin) e U4 | `apps/admin` | 80% de linhas | 91,28% |

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-COV-WEB | `code-generation-plan.md`, Testing Contract (scope floor) | ≥ 80% de linhas no Jest do `apps/web` | 94,73% | `test-results.md`, suíte do web com `--coverage` | build-and-test | Met |
| TC-COV-ADMIN | `code-generation-plan.md`, Testing Contract (scope floor) | ≥ 80% de linhas no Jest do `apps/admin` | 91,28% | `test-results.md`, suíte do admin com `--coverage` | build-and-test | Met |
| TC-CI | `code-generation-plan.md`, Testing Contract ("Run the selected tests in CI before merge.") | os testes rodam na CI antes do merge | — | `aidlc-state.md`: `ci-pipeline` em `[ ]` | ci-pipeline | N/A: CI Pipeline, later in this plan, sets up CI to run these tests before merge |
| U1-NFR3.1 | `u1-theme-base/nfr-requirements` | CSP do web sem `'unsafe-inline'` | sem mudança | specs `csp-radix` e `theme-first-paint` verdes no `verify.sh` e no `ci` 48801887765 | build-and-test | Met |
| U1-NFR3.2 | `u1-theme-base/nfr-requirements` | script do tema com o nonce | conferido | `ThemeScript.test.tsx` verde; `theme-first-paint` verde | build-and-test | Met |
| U1-NFR3.3 | `u1-theme-base/nfr-requirements` | script só lê `memetrade.theme` e só mexe na classe `dark` | conferido | `theme-script-guard.test.ts` verde | build-and-test | Met |
| U1-NFR4.1 | `u1-theme-base/nfr-requirements` | primeira pintura no escuro escolhido, sem piscar | conferido no navegador | `theme-first-paint` verde no `verify.sh` e no `ci` | build-and-test | Met |
| U1-NFR4.2 | `u1-theme-base/nfr-requirements` | script de até 1 KB, sem rede | conferido | `ThemeScript.test.tsx` e `theme-script-guard.test.ts` verdes | build-and-test | Met |
| U1-NFR4.3 | `u1-theme-base/nfr-requirements` | troca imediata, sem transição | conferido | testes do `useTheme` e do `ThemeToggle` verdes | build-and-test | Met |
| U1-NFR6.1 | `u1-theme-base/nfr-requirements` | ≥ 80% no web, com o runtime coberto | 94,73% | suíte do web | build-and-test | Met |
| U1-NFR7.1 | `u1-theme-base/nfr-requirements` | nada rola para o lado em 320 e 360 px em W1 a W3, nos dois temas | claro conferido; escuro sem run | specs de largura verdes no claro; capturas do escuro sem run desde a U1 | build-and-test | Unverified |
| U1-NFR9.1 | `u1-theme-base/nfr-requirements` | nenhum pacote novo | nenhum | `real-lint.test.ts` dos dois apps verde | build-and-test | Met |
| U1-NFR10.1 | `u1-theme-base/nfr-requirements` | nenhum `style=` nem `<style>` sem nonce | conferido | `eslint .` dos dois apps; specs de CSP verdes | build-and-test | Met |
| U1-NFR11.1 | `u1-theme-base/nfr-requirements` | testes de segurança que leem o código verdes | verdes | `real-lint`, `lint-rules`, `prohibited-terms` pelo `pnpm exec`; `guest-bundle-test.mjs` no job `frontend` | build-and-test | Met |
| U1-NFR11.2 | `u1-theme-base/nfr-requirements` | exceção da `react/no-danger` só para o `ThemeScript.tsx` | conferido | guarda e ESLint dos dois apps | build-and-test | Met |
| U1-NFR12.1 | `u1-theme-base/nfr-requirements` | `captures` nos dois temas em até 180 min | sem run nos dois temas depois das partes B2 a B4 | `captures.yml` ainda com `timeout-minutes: 90` | build-and-test | Unverified |
| U1-NFR12.2 | `u1-theme-base/nfr-requirements` | fontes servidas pelo próprio app | conferido | `font-guard.test.ts` dos dois apps | build-and-test | Met |
| U2-NFR3.1 | `u2-paper-screens/nfr-requirements` | CSP do web igual; W4 a W14 sem violação | conferido no claro | `zz-u2-screen-width` e specs de CSP verdes | build-and-test | Met |
| U2-NFR5.1 | `u2-paper-screens/nfr-requirements` | todos os specs do `verify.sh` verdes sem mudança | verdes | `verify.sh` local e `ci` 48801887765 | build-and-test | Met |
| U2-NFR5.2 | `u2-paper-screens/nfr-requirements` | textos e marcadores lidos pelos specs iguais | iguais | specs verdes sem mudança | build-and-test | Met |
| U2-NFR6.1 | `u2-paper-screens/nfr-requirements` | ≥ 80% no web | 94,73% | suíte do web | build-and-test | Met |
| U2-NFR7.1 | `u2-paper-screens/nfr-requirements` | W4 a W14 sem rolar para o lado em 360 px, nos dois temas | claro conferido; escuro sem run | `zz-u2-screen-width` verde; capturas do escuro sem run | build-and-test | Unverified |
| U2-NFR7.2 | `u2-paper-screens/nfr-requirements` | selo `unknown` com `whitespace-normal` | conferido | testes Jest do selo verdes | build-and-test | Met |
| U2-NFR8.1 | `u2-paper-screens/nfr-requirements` | selo com texto; foco visível | conferido | testes Jest das telas e do kit | build-and-test | Met |
| U2-NFR9.1 | `u2-paper-screens/nfr-requirements` | nenhum pacote novo | nenhum | `real-lint.test.ts` | build-and-test | Met |
| U2-NFR10.1 | `u2-paper-screens/nfr-requirements` | nenhum `style=` nem cor fora do tema | conferido | `eslint .`; guarda de cor | build-and-test | Met |
| U2-NFR11.1 | `u2-paper-screens/nfr-requirements` | testes de segurança verdes | verdes | suíte do web pelo `pnpm exec` | build-and-test | Met |
| U2-NFR12.1 | `u2-paper-screens/nfr-requirements` | `captures` da parte B2 nos dois temas | sem run | último run verde antes da U2 | build-and-test | Unverified |
| U3-NFR3.1 | `u3-real-screens/nfr-requirements` | CSP igual; W15 a W20 sem violação | conferido no claro | `u3-real-csp` verde no `verify.sh` e na repetição do `ci` | build-and-test | Met |
| U3-NFR5.1 | `u3-real-screens/nfr-requirements` | specs do `verify.sh` verdes sem mudança | verdes | `verify.sh` local e `ci` | build-and-test | Met |
| U3-NFR5.2 | `u3-real-screens/nfr-requirements` | marcadores do REAL iguais | iguais | specs do REAL verdes | build-and-test | Met |
| U3-NFR6.1 | `u3-real-screens/nfr-requirements` | ≥ 80% no web | 94,73% | suíte do web | build-and-test | Met |
| U3-NFR7.1 | `u3-real-screens/nfr-requirements` | W15 a W20 sem rolar para o lado em 360 px, nos dois temas | claro conferido; escuro sem run | `real-ui` e `u3-real-csp` verdes; capturas do escuro sem run | build-and-test | Unverified |
| U3-NFR7.2 | `u3-real-screens/nfr-requirements` | selo da ordem com `whitespace-normal` | conferido | `OrderStateBadge.test.tsx` | build-and-test | Met |
| U3-NFR8.1 | `u3-real-screens/nfr-requirements` | selos com texto; cor do P&L com o sinal | conferido | `real-look.test.tsx` | build-and-test | Met |
| U3-NFR8.2 | `u3-real-screens/nfr-requirements` | saque disponível com o kill switch acionado ou o REAL desligado | conferido | `DepositWithdrawScreen.test.tsx`, `real-look.test.tsx` e `real-bot-wallet` verdes | build-and-test | Met |
| U3-NFR9.1 | `u3-real-screens/nfr-requirements` | nenhum pacote novo | nenhum | `real-lint.test.ts` | build-and-test | Met |
| U3-NFR10.1 | `u3-real-screens/nfr-requirements` | sem `style=`; sinônimos fora do selo | conferido | `tsc --noEmit`, `eslint .` e a guarda de variantes | build-and-test | Met |
| U3-NFR11.1 | `u3-real-screens/nfr-requirements` | testes de segurança verdes | verdes | suíte do web pelo `pnpm exec` | build-and-test | Met |
| U3-NFR12.1 | `u3-real-screens/nfr-requirements` | `captures` da parte B3 nos dois temas | sem run | nenhum run depois da U3 | build-and-test | Unverified |
| U4-NFR1.1 | `u4-admin/nfr-requirements` | contraste do admin nas duas paletas, com o grafite | todos os pares passam; menor folga 5,29:1 | `apps/admin/src/app/theme.test.ts` | build-and-test | Met |
| U4-NFR2.1 | `u4-admin/nfr-requirements` | mesmas variáveis; só as linhas `admin_*` diferem do web | conferido | `theme.test.ts` dos dois apps | build-and-test | Met |
| U4-NFR3.1 | `u4-admin/nfr-requirements` | CSP do admin sem diretiva nova; script com o nonce | conferido | `middleware.test.ts`, `ThemeScript.test.tsx` e `layout.test.tsx` do admin | build-and-test | Met |
| U4-NFR3.2 | `u4-admin/nfr-requirements` | `'unsafe-inline'` do `style-src` na lista do fundador | listado | `u4-admin/code-generation/code-summary.md` | build-and-test | Met |
| U4-NFR4.1 | `u4-admin/nfr-requirements` | primeira pintura do admin no escuro escolhido | Jest conferido; navegador sem prova | testes do script e do layout verdes; capturas do escuro sem run | build-and-test | Unverified |
| U4-NFR5.1 | `u4-admin/nfr-requirements` | specs do `verify.sh` verdes, inclusive os do admin | verdes | `u4-admin-width`, `u8-admin-feedback`, `real-ui` e `legal-documents` no `verify.sh` e no `ci` | build-and-test | Met |
| U4-NFR5.2 | `u4-admin/nfr-requirements` | marcadores do admin iguais | iguais | specs e testes Jest do admin verdes | build-and-test | Met |
| U4-NFR6.1 | `u4-admin/nfr-requirements` | ≥ 80% no admin | 91,28% | suíte do admin | build-and-test | Met |
| U4-NFR7.1 | `u4-admin/nfr-requirements` | admin sem rolar para o lado em 360 px, nos dois temas | claro conferido; escuro sem run | `u4-admin-width` verde; capturas do escuro sem run | build-and-test | Unverified |
| U4-NFR8.1 | `u4-admin/nfr-requirements` | selos com texto; foco grafite 3:1; botão com `aria-pressed` | conferido | testes do selo, do mapa, do `ThemeToggle` e de contraste | build-and-test | Met |
| U4-NFR9.1 | `u4-admin/nfr-requirements` | nenhum pacote novo no admin | nenhum | `real-lint.test.ts` do admin | build-and-test | Met |
| U4-NFR10.1 | `u4-admin/nfr-requirements` | sem `style=` nem cor fora do tema; `bg-overlay` | conferido | `eslint .`, guarda de cor e `overlays.test.tsx` | build-and-test | Met |
| U4-NFR11.1 | `u4-admin/nfr-requirements` | testes de segurança verdes; exceção só do script | conferido | suítes dos dois apps e guarda do script | build-and-test | Met |
| U4-NFR12.1 | `u4-admin/nfr-requirements` | `captures` da parte B4 nos dois temas | sem run | nenhum run depois da U4 | build-and-test | Unverified |
| U4-NFR13.1 | `u4-admin/nfr-requirements` | runtime, botão, selo e kit iguais aos do web | conferido | `parity.test.ts` do admin | build-and-test | Met |
| SEC-CI | `team.md`, "Segurança na CI" | workflow `security` verde no SHA | verde | `security` run 48801887631 | build-and-test | Met |

## Prontidão

- **Build:** pronto.
- **Testes:** prontos. Todas as suítes Jest, os specs de ponta a ponta e a CI do commit estão verdes.
- **Implantação:** fora deste intent, que não implanta nada (C-17). A publicação na AWS espera o fim da reestilização e o fluxo de `team.md`.

O estágio **não passa**. Nove metas ficam `Unverified`, todas pela mesma causa: falta o run do workflow `captures` nos dois temas.
- **As quatro do tempo das capturas:** `U1-NFR12.1`, `U2-NFR12.1`, `U3-NFR12.1` e `U4-NFR12.1`.
- **A primeira pintura do admin no escuro, no navegador:** `U4-NFR4.1`.
- **A largura de 360 px no tema escuro:** `U1-NFR7.1`, `U2-NFR7.1`, `U3-NFR7.1` e `U4-NFR7.1`.

## Limitações e pendências

- **O run do `captures` nos dois temas pede, antes, que o fundador suba o `timeout-minutes` do `captures.yml` de 90 para 180.** Essa é uma pendência dele em `team.md`, porque só ele altera `.github/workflows/`.
- **O caso `u3-real-csp` a 360 px ficou instável numa vez.** Está registrado como defeito.
- **O 429 do Maven Central atrasou o `ci` e o `security`.** A proteção do download segue nas pendências da CI.
- **Gráficos do canvas:** ficam para um intent futuro (U5).

## Assumptions & Open Questions

None.
