# Instruções dos testes de segurança — Fidelidade ao canvas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- O `security-requirements.md` e o `security-design.md` de cada Unit, e os `code-summary.md` das cinco Units.
- `inception/requirements-analysis/requirements.md` (NFR8, NFR12 a NFR15).
- `team.md`: "Segurança na CI", "Integridade da CI", "Busca de token: testes obrigatórios por risco", "Termos proibidos nos dois apps", "Lista fechada de dependências" e "Testes obrigatórios por risco".
- `project.md`: Forbidden (a CSP, os segredos e o REAL) e Mandated (REAL desligado por padrão, saque sempre disponível, PAPER e REAL nunca somados).

## Verificações automáticas

| Verificação | Units | Onde roda | Comando ou teste |
|---|---|---|---|
| CSP estrita do web sem mudança; nenhuma violação no navegador, nos dois temas | U1 a U4 | Jest e `verify.sh` | `src/middleware.test.ts` do web (CSP inteira); specs `canvas-fidelity-slice`, `csp-radix`, `u3-real-csp` e `theme-first-paint` |
| CSP do admin sem mudança (com o `'unsafe-inline'` de hoje, já na lista do fundador) | U1, U5 | Jest do admin | `src/middleware.test.ts` do admin ("keeps the whole CSP") |
| Nenhum `style=`; nenhum `<style>` sem nonce; só o script do tema usa `dangerouslySetInnerHTML` | todas | ESLint e Jest | `eslint .` (`react/forbid-dom-props`, `react/forbid-component-props`, `react/no-danger`); `theme-script-guard.test.ts`; `querySelectorAll('[style]')` vazio nos testes dos componentes novos |
| Lista fechada de dependências; nenhum SDK Solana; nenhum pacote novo | todas | Jest | `src/features/real/real-lint.test.ts` dos dois apps; enforcer do Maven no job `backend` |
| Termos proibidos em todos os catálogos dos dois apps, com termo plantado | U1 (e as demais mantêm) | Jest | `prohibited-terms.test.ts` do web e do admin; `prohibited-terms-scan.test.ts` do admin |
| Guardas que leem o código | todas | Jest | `real-lint.test.ts`, `lint-rules.test.ts`, `styles-guard.test.ts`, `h1-guard.test.ts`, `font-guard.test.ts` |
| Bundle de convidado sem rota administrativa | U1 a U4 | **fora da CI** | `pnpm --dir apps/web build && pnpm --dir apps/web check:bundle` (`guest-bundle-test.mjs`) |
| Busca: parâmetro na lista fechada, 400 no `ProblemDetail` com mensagem fixa, parâmetro ligado sem `LIKE`, termo no `filtersDigest`, isolamento entre contas, `unknown` nunca vira achado, termo fora do endereço e de log | U2 | Maven e Jest | `ScannerQueryParserTest`, `ScannerCursorTest`, `JdbcMarketListingQueryBuildTest`, `ScannerSearchIT`, `GuestOpenApiContractTest`, `RouteRegistryTest`, `U7ContractsTest`; `filters.test.ts` e `ScannerScreen.test.tsx` |
| Retorno do login só para `/bots/new` exato, com `chain` e `mint` codificados | U2 | Jest | `origin.test.ts` (aceitos e recusados), `bot-create-origin.test.tsx` |
| `selectionKind` só leitura, opcional, tratado como dado não confiável; tenant do contexto | U3 | Maven e Jest | `GuestOpenApiContractTest`, `BotRoutesIT`, `RouteRegistryTest`; `BotListTable.test.tsx` (sem campo e com valor fora da lista) |
| REAL desligado por padrão; saque sempre à vista; ativação, teto e modo pelos caminhos de hoje; valores só por `money.ts`; PAPER e REAL nunca somados | U3, U4, U5 | Jest e `verify.sh` | `AppShell.test.tsx`, `DepositWithdrawScreen.test.tsx`, `ActivationScreen.test.tsx`, `real-look.test.tsx`, `money.test.ts`, `PnlModeBlock.test.tsx`; specs `real-bot-wallet`, `real-ui`, `zz-paper-real-unico` |
| Admin só com sessão ADMIN; kill switch com confirmação, motivo e auditoria de hoje; quarentena de 24 h; controles de LGPD de hoje alcançáveis; filtro padrão auditado | U5 | Jest e `verify.sh` | `auth.test.tsx`, `KillSwitchPage.test.tsx`, `real-admin.test.tsx` (motivo na tela, Q10), `lgpd-controls.test.tsx` (52 combinações, caracterizadas sobre o `2eb035a`), `DefaultFilterPage.test.tsx`; caso 5 do spec `real-ui` |
| Segredos, SAST e dependências | todas | workflow `security` | Gitleaks (histórico e árvore), CodeQL (Java e TypeScript), OWASP Dependency-Check, `pnpm audit` nos dois apps |

Rode o Jest sempre pelo `pnpm exec` ou pelo binário de `node_modules/.bin`, a partir da pasta do app. Pelo caminho direto, o ESLint dos testes de lint não acha o plugin `react-hooks`.

## O `check:bundle` fora da CI

O `team.md` ("Cobertura da CI" e "Troca de visual nos apps web: o que não muda") diz que o `guest-bundle-test.mjs` roda no job `frontend`. O `ci.yml` de hoje não o roda:
- o job `frontend` do `ci` 49656009821 tem só `install`, `lint`, `format:check`, `typecheck` e `jest --coverage`;
- nenhuma linha do log menciona o bundle.

Neste intent, o último run verde é local, na U4: "926 files of the guest build, no administrative route", sobre uma árvore que já tinha as U1 a U3. Depois disso, a U5 só mudou `page-heading.tsx` no web, com uma propriedade nova e nenhuma rota.

Para provar no SHA final, há dois caminhos:
- rodar o comando acima numa máquina Linux;
- pôr o passo no job `frontend` do `ci.yml`. Só o fundador altera `.github/workflows/`.

## Portão

Um achado Crítico ou Alto do `security` bloqueia, e um Médio gera aviso. As exceções ficam em `security/exceptions.yml`. Este intent não acrescentou pacote nem exceção. O que vale para a publicação é o `security` verde no SHA final.

## Assumptions & Open Questions

None.
