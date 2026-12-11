# Componentes de interface — U3 `u3-real-screens`

Base: `rules.md` e `functional-spec.md` desta Unit, `inception/domain-design/components.md` (WebRealScreens), as pranchetas do REAL e o código de hoje em `apps/web/src/features/real` e `apps/web/src/app/real`.

Todos os componentes ficam em `features/real`. Eles usam o kit (`components/ui`) e as classes da U1 (`components/screen-classes.ts`), mas não usam as constantes que a U2 acrescentou (`optionCardClasses`, `pillRadioClasses`, `pillRailClasses`, `unknownBadgeClasses`). As classes próprias do REAL ficam em `features/real/components/real-classes.ts`.

## Hierarquia

```text
app/real/page.tsx ─────────────── OverviewScreen (W15)
  RealArea ─ PauseBanner, ReleaseStatus, RealErrorNotice
  CardSection (saldo, com a grade das partes) · CardSection (modo) · CardSection (teto, SolAmountInput)
  RealPnlCard ─ realizado, não realizado, taxas, posições
  MoneyConfirmDialog, ConditionalDialog
app/real/ativacao/page.tsx ────── ActivationScreen (W16)
  RealBadge · "Passo N de 3" · CardSection por etapa · SolAmountInput · MoneyConfirmDialog
app/real/carteira/page.tsx ────── redirect('/real') (W17, sem mudança)
app/real/deposito-saque/page.tsx ─ DepositWithdrawScreen (W18)
  RealArea · CardSection Depositar (endereço, Copiar) · CardSection Sacar (SolAmountInput, botões) · MoneyConfirmDialog
app/real/modo/page.tsx ────────── ModeScreen (W19)
  RealArea · ModeSelector (cartões de opção com rádio nativo) · MoneyConfirmDialog
app/real/ordens/page.tsx ──────── OrdersScreen (W20)
  RealArea · OrdersTabs (trilho segmentado) ─ tabela e cartões com OrderStateBadge · ConditionalsTab · FiscalExportPanel
```

## O que muda por componente

| Componente | Mudança | Regras |
|---|---|---|
| `OrderStateBadge` | sai `variant="state"`; entra o mapa `Record<string, BadgeVariant>` de BR1.1; símbolo, texto, valor reservado e `testId` como hoje | BR1.1, BR1.2 |
| `RealBadge` | sem mudança de marcação (o par violeta veio da U1) | BR1.3 |
| `components/ui/badge.tsx` e `badge-alert.test.tsx` | saem as variantes `state`, `simulated` e `unknown` e o caso de sinônimos; os demais casos ficam | BR1.4 |
| `features/badge-variants.test.ts` | a varredura passa a incluir `features/real`; entra no mesmo commit da troca do `OrderStateBadge`, da saída das variantes e do ajuste do `badge-alert.test.tsx` | BR1.4 |
| `real-classes.ts` | `realCardClasses` mantém a borda lateral; entram as classes do cartão de opção do modo, do trilho das abas e do valor em JetBrains Mono, todas próprias do REAL | BR2.1, BR2.2, BR2.4, BR2.5 |
| `OverviewScreen` | cartões do canvas; grade das quatro partes do saldo; valores com `font-mono` | BR2.1, BR3.1 |
| `RealPnlCard` | valores realizado e não realizado com a cor de `--gain` ou `--loss` pelo sinal; `font-mono`; sem seta | BR3.2 |
| `money.ts` | entra uma função que devolve `gain`, `loss` ou `zero` para um `bigint` (a de hoje, `lamportsSign`, recebe texto e passa a chamar a nova depois de converter, para haver uma só regra de sinal), com testes em `money.test.ts` | BR3.1, BR3.2 |
| `ActivationScreen` | cada etapa num cartão; "Passo N de 3" de hoje | BR2.3 |
| `DepositWithdrawScreen` | cartões Depositar e Sacar; endereço e valores com `font-mono`; condição dos botões sem mudança | BR2.1, BR4.1 |
| `ModeScreen`, `ModeSelector` | cartões de opção com o rádio nativo, borda e fundo de destaque no escolhido | BR2.4 |
| `OrdersScreen` (`OrdersTabs`, `OrderCells`) | abas em trilho segmentado; papéis, tabela e cartões de hoje | BR2.5 |
| `ConditionalsTab`, `FiscalExportPanel`, `ConditionalDialog`, `SigningBanner`, `SigningDialog`, `MoneyConfirmDialog`, `ModalDialog`, `PauseBanner`, `ReleaseStatus`, `RealErrorNotice`, `SolAmountInput`, `RealArea` | só o que o visual dos cartões pedir; os que já usam o kit da U1 podem ficar sem mudança, e o resumo da Unit lista quais ficaram | BR2.1 |

## Estado e dados

Nenhum estado novo. As telas continuam com os hooks de hoje (`useLoad`, `useMoneyAction`, `useSigningSession`, `useTracking`) e com a sessão do REAL em memória (`session-real.ts`). Nada vai para `localStorage` (BR4.2).

## Validação de formulário

Sem mudança. O teto, o valor do saque e o teto inicial continuam validados pelo `parseSol` do `money.ts` e pelas mensagens de hoje, e o `SolAmountInput` só muda de visual.

## Testes Jest que a U3 deve ajustar ou criar

- **Criar:** `OrderStateBadge.test.tsx`, com um caso por estado (variante e texto com o símbolo), o estado fora do mapa em `neutral`, o valor reservado só no `AMBIGUOUS` e o `testId` repassado.
- **Criar** em `money.test.ts`: os casos da função de sinal para `bigint` (positivo, negativo, zero).
- **Criar** casos em `real-look.test.tsx`:
  - a cor de alta e baixa no `RealPnlCard`;
  - o `font-mono` dos valores;
  - o cartão de opção do modo escolhido;
  - o trilho das abas.
- **Ajustar** `badge-alert.test.tsx`: sai o caso dos sinônimos (as variantes não existem mais); os demais casos ficam.
- **Ajustar** `real-look.test.tsx` só se a troca do `OrderStateBadge` mudar a classe que ele lê no caso do "⟳"; o texto e o símbolo conferidos ficam os mesmos.
- Nenhum spec de ponta a ponta muda.

## Assumptions & Open Questions

None.
