# Desenho de segurança — U2 `u2-paper-screens`

Base: `construction/u2-paper-screens/nfr-requirements/security-requirements.md` (NFR3.1, NFR5.1, NFR5.2, NFR8.1, NFR9.1, NFR10.1, NFR11.1), `construction/u2-paper-screens/functional-design/rules.md` (BR1.1 a BR1.4, BR3.1 a BR3.3, BR5.2, BR6.3, BR6.4), `inception/contract-design/contract-summary.md` (C1 a C3) e as regras do projeto (`project.md`).

## CSP e estilo (NFR3.1, NFR10.1)

- Só classes do Tailwind e variáveis do tema. Nenhum `style=` e nenhum `<style>`; as regras `react/forbid-dom-props` e `react/forbid-component-props` do ESLint de hoje barram no lint.
- O `middleware.ts`, o `layout.tsx`, o `ThemeScript` e o `eslint.config.mjs` não mudam na U2; a revisão do código confere o diff.
- Os diálogos (`DeleteBotDialog`, `RealCloseDialog`, `EditSelectionDialog`, `RealConfirmDialog`) continuam com o `<style>` do Radix com o nonce, provado no claro pelo `zz-u2-screen-width`.

## Sinônimos do selo (NFR10.1)

- Um teste Jest novo, `src/features/badge-variants.test.ts`, lê como texto os arquivos `.tsx` (fora os testes) de `features/bots`, `features/pnl`, `features/account`, `features/data-requests`, `features/legal`, `features/reacceptance` e `features/auth`. Ele falha se aparecer uma das variantes antigas (`state`, `simulated` ou `unknown`):
  - em `variant=` com aspas duplas ou simples;
  - dentro de uma expressão `variant={…}`;
  - em `badgeVariants({ variant: … })`.
- Os sinônimos continuam no `badge.tsx` para o `OrderStateBadge` do REAL, que é da U3. Eles saem na última Unit que os usa.

## Separação dos modos e valores do REAL (BR3.1, BR3.2)

- O `PnlModeBlock` continua um componente por modo: a U2 só envolve cada bloco no próprio `Card`. Nenhum componente novo recebe os dois modos ao mesmo tempo, então não existe lugar onde uma soma possa entrar.
- Os valores do REAL continuam vindo do `features/real/money.ts`; os selos novos não formatam valor.

## Textos e marcadores lidos pelos specs (NFR5.1, NFR5.2, NFR8.1)

- `BotStateBadge` e `DataRequestStatusBadge` recebem o `data-testid` por prop e o põem no `Badge`. O filho é só o texto do catálogo (`stateText` e o texto do pedido), sem prefixo, ícone ou motivo.
- Os quatro `unknown` de hoje passam para o selo neutro assim. Cada caso tem teste Jest.
  - `BotList`, `PnlModeBlock` e `SignedValue`: o `<span data-testid=… data-status="UNKNOWN">` vira o `Badge` neutro. O `Badge` leva o mesmo `data-testid`, o mesmo `data-status="UNKNOWN"` e o mesmo texto, com o motivo.
  - `LastCycleTokens`: o texto continua "? unknown", com o "?", porque é o texto de hoje que a tela mostra. A regra "sem prefixo" vale só para os selos de estado. O `data-testid` continua na célula, e nenhum `data-status` é criado.
- No W7, "Estado:", o `bot-header` e o `bot-reasons` ficam onde estão; só o `<strong data-testid="bot-state">` vira o selo com o mesmo `data-testid`.
- Os selos sempre mostram texto; a cor nunca é o único sinal.
- O texto legal de W12 a W14 vem do catálogo de hoje e não é tocado.
- Prova: o `verify.sh` inteiro no ponto de controle da U2, com a referência de 126 casos em 30 arquivos.

## Pacotes e testes de segurança (NFR9.1, NFR11.1)

- Nenhum pacote novo. `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` ficam sem mudança e verdes.

## Assumptions & Open Questions

None.
