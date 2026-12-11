# Resumo do código — U3 `u3-real-screens`

Base: `code-generation-plan.md` (Steps 1 a 11, aprovado), `unit-test-instructions.md`, o desenho funcional e não funcional desta Unit e as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`.

A U3 passou ao visual do canvas as telas do REAL do convidado (W15, W16, W18, W19 e W20), nos dois temas. O estado das ordens foi para o selo de seis variantes, o P&L REAL ganhou a cor de alta e baixa ao lado do sinal escrito, e os sinônimos `state`, `simulated` e `unknown` saíram do selo do `apps/web`. Rotas, contratos, textos, regras do REAL e as condições do saque ficaram como estavam.

## Verificação

| Verificação | Resultado |
|---|---|
| Comando da Unit antes das mudanças (Step 1) | 20 suítes, 262 testes, todos verdes |
| `money.test.ts` com os casos novos, antes do código (Step 2) | vermelho como esperado: 5 casos falharam (`signOfLamports` não existia), 20 passaram |
| `money.test.ts` depois do código (Step 2) | verde, junto com `features/pnl/money-format.test.ts` (2 suítes, 42 testes) |
| Comando da Unit depois | 21 suítes, 284 testes, todos verdes |
| `jest --coverage`, suíte inteira do `apps/web` | 126 suítes, 1543 testes, todos verdes; linhas 94,73% (6854/7235), instruções 94,17% (7196/7641), ramos 87,58% (3943/4502), funções 90,94% (1817/1998) |
| `tsc --noEmit` | sem erro (nenhum uso restante de `state`, `simulated` ou `unknown` como variante em todo o `apps/web`) |
| `eslint .` | sem erro |
| `prettier --check src e2e` | limpo |

Os comandos rodaram pelos executáveis de `apps/web/node_modules/.bin/` (equivale a `pnpm exec`), com o Node 24.22.1. O `corepack pnpm` desta máquina recusa o `packageManager` fixado.

**Testes não executados nesta etapa:** os specs de ponta a ponta (`verify.sh`) precisam do Docker, que não está de pé aqui. A prova é o run do `ci` do commit no ponto de controle da U3, com a referência de 126 casos em 30 arquivos.

## Arquivos

**Criados**
- `apps/web/src/features/real/components/OrderStateBadge.test.tsx`

**Alterados, código**
- `apps/web/src/features/real/money.ts`: `signOfLamports(lamports)`, a única regra de sinal; `lamportsSign(texto)` passa por ela. A `solSign` de `features/pnl/money-format.ts` não mudou.
- `apps/web/src/features/real/components/OrderStateBadge.tsx`: o mapa `ORDER_STATE_VARIANTS: Record<OrderState, BadgeVariant>` e a função `orderStateVariant`.
- `apps/web/src/components/ui/badge.tsx`: saíram `state`, `simulated` e `unknown`; o `defaultVariants` continua `neutral`.
- `apps/web/src/features/real/components/real-classes.ts`: entraram `realValueClasses` (`font-mono tabular-nums`), `realInsetClasses` (a superfície `bg-muted` das partes de um cartão), `realOptionCardClasses` e `realOptionGroupClasses` (os modos), `realSegmentRailClasses` e `realSegmentTabClasses` (as abas). `realCardClasses` e `realTileClasses` mantêm `border-l-4 border-l-real`.
- `features/real/screens/`: `OverviewScreen` (W15), `ActivationScreen` (W16), `DepositWithdrawScreen` (W18), `OrdersScreen` (W20).
- `features/real/components/`: `RealPnlCard`, `ModeSelector` (W19), `ConditionalsTab`, `SolAmountInput`.

**Alterados, testes:** `money.test.ts`, `real-look.test.tsx`, `components/ui/badge-alert.test.tsx` e `features/badge-variants.test.ts`.

Nenhum arquivo removido. Sem mudança: `package.json`, lockfile, `jest.config.ts`, `eslint.config.mjs`, `Dockerfile`, `.github/`, `apps/web/e2e`, `scripts/verify.sh`, `src/app` (com `theme.css`, `layout.tsx` e `app/real/`), `middleware.ts`, `components/screen-classes.ts`, a moldura, o `real-lint.test.ts` e o `apps/admin`.

## Testes Jest ajustados

Cada ajuste confere o mesmo comportamento, porque a marcação que o teste lia mudou:

- `real-look.test.tsx`, caso "W19: the mode radios stay native inside the themed fieldset with its legend". Antes conferia a moldura do fieldset (`rounded-lg`, `border-border`), que saiu: agora cada modo é um cartão de opção. Agora confere que a legenda continua visível e dá nome ao grupo (`getByRole('group', { name })`). O resto do caso não mudou: o fieldset, os rádios nativos com `accent-primary` e o anel de foco, o cartão do formulário e os botões do tema.
- `real-look.test.tsx`, caso "W20: the own tabs keep their roles and arrows with the classes of the theme". Antes conferia o sublinhado da aba escolhida (`aria-selected:border-primary`). Agora confere a superfície e a borda do trilho segmentado (`aria-selected:bg-card`, `aria-selected:border-border`). Papéis, `aria-selected`, setas e `tabpanel` continuam conferidos como antes.
- `components/ui/badge-alert.test.tsx`: saiu o caso "the old variant %s still renders, as the %s pair (transitional)" (3 testes), porque as variantes não existem mais (BR1.4). Os demais casos ficaram.
- `features/badge-variants.test.ts`: a lista de pastas ganhou `real`. Nenhum caso existente mudou.

Os testes de `OverviewScreen`, `DashboardRealPnl`, `base`, `ActivationScreen`, `DepositWithdrawScreen`, `ModeScreen`, `ModeSelectorExits`, `OrdersScreen` e `ConditionalsTab` não precisaram de ajuste. Isso inclui o caso do saque com o kill switch acionado em `real-look.test.tsx`.

**Testes novos:**
- `money.test.ts`: 6 casos de `signOfLamports` e `lamportsSign`, escritos antes do código (ganho, perda, zero, além de 2^53, a mesma resposta das duas funções, recusa de texto não inteiro).
- `OrderStateBadge.test.tsx`: 12 casos. São um por estado (8), o estado fora do mapa em `neutral`, o valor reservado só no `AMBIGUOUS`, o `testId` repassado e as chaves do mapa iguais às de `realMessages.orderStates`.
- `real-look.test.tsx`: 7 casos.
  - A cor do P&L em três cenários: ganho, perda, e zero junto com `unknown`; nenhum deles tem seta.
  - O `font-mono` dos valores de W15 e W18.
  - O cartão de opção do modo, com o rádio nativo.
  - O trilho das abas, com o `font-mono` das quantias da ordem.

## Selos trocados

| Onde | Antes | Depois |
|---|---|---|
| `OrderStateBadge` (tabela e cartões de W20): `PROPOSED`, `QUOTED`, `SIGNED`, `SENT`, `AMBIGUOUS` | `state` (neutro) | `warning` |
| `OrderStateBadge`: `CONFIRMED` | `state` | `success` |
| `OrderStateBadge`: `FAILED` | `state` | `error` |
| `OrderStateBadge`: `CANCELLED` e estado fora do mapa | `state` | `neutral` |

O símbolo `aria-hidden`, o texto, o valor reservado do `AMBIGUOUS`, o `whitespace-normal` e o `testId` ficaram como antes. O `RealBadge` ("◆ REAL") não mudou. O `badge.tsx` do admin fica para a U4.

**Componentes sem mudança:** `RealBadge`, `RealArea`, `PauseBanner`, `ReleaseStatus`, `RealErrorNotice`, `ModalDialog`, `MoneyConfirmDialog`, `SigningBanner`, `SigningDialog`, `ConditionalDialog`, `FiscalExportPanel` (já era um cartão do REAL) e `ModeScreen` (o formulário já era um cartão do REAL; só o `ModeSelector` dentro dele mudou). Eles já usavam o kit da U1 e não tinham marcação a trocar.

## Desvios do plano

1. **Saldo total em W15.** O cartão do saldo mostra o `total` que a API já envia (`balance.totalLamports`), com o rótulo "Saldo total" do catálogo e o test id novo `real-overview-total`. O valor nunca é uma soma feita na tela. Antes, "Saldo total" era só o `aria-label` da seção. Nenhum texto novo entrou no catálogo.
2. **Atalhos de W15.** "Depósito e saque", "Ordens" e "Trocar modo" mantêm os textos, os `href` e os test ids. Saíram do parágrafo do fim da tela e foram para o cartão do saldo e o cartão do modo, como pílulas do kit. O modo ganhou um cartão próprio (`ModeCard`), com o "Modo: <nome>" de hoje (`real-overview-mode`) e a descrição do modo do catálogo.
3. **Valor reservado do selo `AMBIGUOUS`.** Saiu a classe `text-muted-foreground` do trecho "· Valor reservado: …". O texto fica na cor do próprio par do selo (`warning`, 4,5:1 conferido no `theme.test.ts` nas duas paletas). O cinza sobre o fundo amarelo não tem par conferido. O texto, o símbolo e o `whitespace-normal` não mudaram.
4. **Test id novo nos cartões de modo.** Cada cartão de W19 leva `real-mode-card-<MODO>`, que nenhum spec lê. Ele existe para o teste do cartão de opção. O rótulo do rádio continua só com o nome e o "(atual)", porque o spec `real-ui` acha o rádio por `getByLabel('Assinada', { exact: true })`.
5. **`SolAmountInput`** passou a usar `realValueClasses`, para o valor digitado ficar em JetBrains Mono como nos campos das pranchetas. Afeta o teto (W15), o teto inicial (W16) e o saque (W18).
6. **`signColorClasses`** de `components/screen-classes.ts` (U1 e anterior, BR2.8 do intent `261206`) foi reusada no `RealPnlCard` pela nova `realPnlColorClasses`. Ela não é uma das quatro constantes da U2 que o REAL não usa.
7. **W18:** o destino do saque (`real-withdraw-destination`) continua uma frase só, sem `font-mono` no endereço abreviado. Separar o endereço exigiria partir o texto `withdrawTo` do catálogo. A nota "O saque … fica disponível a qualquer momento" da prancheta não entrou, porque seria texto novo.

## Lista do fundador

- **Símbolos mantidos nos selos:** o `OrderStateBadge` continua com ○ ◔ ◑ ◕ ✔ ✖ ⟳ ⊘ antes do texto, porque testes Jest leem "✔ Confirmada", "⟳ Em conferência · Valor reservado …" e "✖ Falhou". O `RealBadge` mantém o "◆".
- **Seta do P&L:** a prancheta `WebReal` desenha ▲ e ▼ no P&L REAL. A U3 não pôs seta: a cor acompanha o sinal escrito (Q2). A seta e o sinal do painel (W2, `features/pnl`) também ficaram de fora e são decisão sua.
- **Trilho das etapas da ativação:** a prancheta `WebRealAtivacao` tem o trilho com os nomes das etapas, que não entrou (Q3). Fica o "Passo N de 3" de hoje em cada cartão.
- **Borda lateral do REAL:** os cartões do REAL mantêm `border-l-4 border-l-real` (BR2.2), que as pranchetas não desenham.
- **Conferência obrigatória do tema escuro:** nenhum spec mede W15 a W20 no tema escuro, nem a largura de 360 px nem a CSP. W16 em estado de ativação não é medida por spec em nenhum dos temas: o `u3-real-csp` só confere o redirecionamento com carteira ativa. A conferência é pelas capturas da parte B3.
- **Run do `captures` da parte B3:** depende de você subir o `timeout-minutes` do `captures.yml` de 90 para 180.
- **Ponto de controle da U3:** a prova é o `verify.sh` pelo run do `ci` do commit, com a referência de 126 casos em 30 arquivos.

## Assumptions & Open Questions

None.
