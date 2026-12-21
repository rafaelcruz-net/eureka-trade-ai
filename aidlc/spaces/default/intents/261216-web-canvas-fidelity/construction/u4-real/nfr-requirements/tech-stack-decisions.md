# Decisões de tecnologia da U4 (u4-real)

Entradas:
- `construction/u4-real/functional-design/functional-spec.md` e `frontend-components.md`;
- `inception/requirements-analysis/requirements.md`;
- a base de conhecimento do código (`codekb/eureka-trader-ai/technology-stack.md`);
- as práticas de Code Style do `team.md`.

A U4 não usa nenhuma tecnologia nova nem pacote novo de produção. A lista fechada do `real-lint.test.ts` não muda.

| Item | Escolha | Motivo |
|---|---|---|
| Botões | `canvasButtonVariants` de `components/ui/canvas/button.tsx`, com classes extras por `className` para 48 px e os paddings da prancheta | já usado pelas U1 a U3; o kit compartilhado com o admin fica igual |
| Cartões | `CanvasCard` e `canvasCardTitleClasses` nos cartões de 24 px; `realPanelClasses` nos de 28 px | valores da prancheta; `data-slot="card"` lido pelos testes |
| Campos | `canvasInputClasses` e `canvasLabelClasses` dentro do `SolAmountInput` de hoje | o componente do REAL continua dono do `id`, do erro e do `testid` |
| Avisos | `CanvasNotice`, com `role="status"` e o testid passados pela tela, e ícones do `lucide-react` (`Shield`, alerta) | `lucide-react` já é dependência dos dois apps |
| Cartão de opção | só a constante `optionCardClasses`, com a grade de hoje | o componente `OptionCard` muda o nome acessível |
| Abas | `segmentedGroupClasses` no trilho; as abas continuam `role="tab"` | o `SegmentedControl` usa `aria-pressed` |
| Diálogos | classes de `canvas-dialog.tsx` sobre o `AlertDialogContent` do Radix de hoje | mantém `alertdialog` e o `<style>` com o nonce |
| Dinheiro | `features/real/money.ts`, sem mudança | única porta para `bigint` e para a formatação do REAL |
| Testes | Jest com Testing Library e Playwright (`playwright test --list` para a contagem) | ferramentas do time |
| Capturas | suíte `apps/web/e2e-captures/` com o filtro de telas da U1, run completo pelo `captures.yml` do fundador | prática do time |

## Assumptions & Open Questions

None.
