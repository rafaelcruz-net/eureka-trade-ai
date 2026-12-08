# Functional Design (U3 `u3-web-real-screens`) — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U3), `unit-of-work-story-map.md` (US3.1, US3.2, US5.1, US5.2), `inception/user-stories/stories.md`, `inception/refined-mockups/mockups.md` (W15 a W20), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, o `team.md` e o código de hoje do `apps/web`:

- telas: `features/real/screens` (`OverviewScreen`, `ActivationScreen`, `DepositWithdrawScreen`, `ModeScreen`, `OrdersScreen`);
- componentes: `features/real/components`;
- estilo antigo: `src/app/legacy.css`, que ainda tem 260 linhas.

Já está decidido:

- os valores do REAL continuam formatados só por `features/real/money.ts`;
- o saque continua sempre disponível;
- os diálogos de dinheiro mantêm texto, comportamento e `data-testid`;
- o CSS antigo do `apps/web` sai nesta Unit.

Estas perguntas fecham três pontos que a leitura do código abriu.

## Q1. [Arquitetura] Como ficam as abas da tela de ordens (W20)?

A `OrdersScreen` já tem abas próprias (`role="tablist"` e `role="tab"` com `aria-selected`), e o spec `real-v2-exits` clica na aba "Condicionais".

A. As abas próprias continuam, com os papéis, o `aria-selected`, os textos e os `data-testid` de hoje, só com o visual novo (classes do tema); o `@radix-ui/react-tabs` não entra (Recommended)
B. Trocar pelas abas do Radix (exige pacote novo e decisão registrada do responsável)
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Como sai o `legacy.css` sem quebrar telas que ainda dependem dele?

O `legacy.css` de hoje tem regras por elemento (`h1` a `h3`, `p`, `button`, `button.secondary`, `fieldset` e campos) e classes que telas da U1 e do REAL ainda usam (`notice`, `muted`, `field-error`, `visually-hidden`, `value-unknown`, `tag`, `pnl-modes` e `real-*`).

A. Cada uso de classe antiga em `src` vira classes do Tailwind ou um componente de `src/components/ui`. As regras por elemento que continuam necessárias ficam na camada `@layer base` do `globals.css`, só com `@apply` de classes do tema, como no admin. O `legacy.css` é apagado. Um teste Jest novo falha se o `legacy.css` voltar a existir ou se uma das classes antigas aparecer de novo em `src` (Recommended)
B. Apagar o `legacy.css` sem camada base, deixando os elementos sem classe com o estilo padrão do navegador
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Como provar a CSP e a largura nas telas do REAL?

O spec `real-ui` de hoje já mede 320 px nas telas do REAL, mas nenhum spec escuta as violações de CSP nelas.

A. Um spec novo, `e2e/u3-real-csp`, só lê. Ele abre W15 a W20 com a conta do smoke, já liberada no REAL pelos specs `real-*`. Escuta o evento `securitypolicyviolation` e os erros de CSP do console, abre o diálogo de confirmação de valor sem confirmar e confere o nonce da trava de rolagem. Também mede 360 px. Como só lê, a pasta não leva `zz-`; a ordem alfabética o põe depois dos `real-*`, e o cabeçalho do spec registra essa dependência. O responsável o acrescenta ao `verify.sh` (Recommended)
B. Só os specs de hoje (`real-ui` e os demais `real-*`)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
