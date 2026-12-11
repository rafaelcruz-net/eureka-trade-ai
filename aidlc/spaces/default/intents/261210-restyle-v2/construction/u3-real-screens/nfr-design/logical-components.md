# Componentes lógicos — U3 `u3-real-screens`

Base: `construction/u3-real-screens/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md`; `construction/u3-real-screens/functional-design/functional-spec.md` e `frontend-components.md`; `inception/contract-design/contract-summary.md`; `performance-design.md` e `security-design.md`.

A U3 não cria serviço, fila, banco nem infraestrutura. Os componentes lógicos são partes do `apps/web` e rodam no mesmo processo Next.js de hoje.

| Componente lógico | Onde | Falha possível | Alcance da falha | Isolamento |
|---|---|---|---|---|
| Visão geral | `features/real/screens/OverviewScreen.tsx` (W15) | valor do REAL fora do `money.ts`; a marcação lida por spec muda | a área do REAL | `money.ts`; specs `real-ui` e `real-ops` sem mudança |
| P&L REAL | `features/real/components/RealPnlCard.tsx` | soma com o PAPER; cor como único sinal | o P&L REAL | só dados do REAL; sinal escrito; `signOfLamports` no `money.ts` |
| Ativação | `features/real/screens/ActivationScreen.tsx` (W16) | título de etapa duplicado ou mudado | a ativação | "Passo N de 3" e h2 de hoje; sem trilho |
| Depósito e saque | `features/real/screens/DepositWithdrawScreen.tsx` (W18) | saque escondido ou desabilitado | o dinheiro do usuário | condições dos botões intocadas; testes do kill switch |
| Modo | `features/real/screens/ModeScreen.tsx`, `ModeSelector.tsx` (W19) | rádio deixa de ser nativo | troca de modo | rádio nativo; `check()` do spec |
| Ordens | `features/real/screens/OrdersScreen.tsx` (W20) | papéis das abas ou estrutura da tabela mudam | a lista de ordens | papéis e tabela de hoje |
| `OrderStateBadge` | `features/real/components/OrderStateBadge.tsx` | estado sem variante; símbolo ou texto perdidos | o estado das ordens | mapa tipado; teste por estado |
| Classes do REAL | `features/real/components/real-classes.ts` | dependência das classes da U2 | fronteira da U3 | classes próprias, só de `screen-classes` da U1 e do kit |
| Selo do kit | `components/ui/badge.tsx` | uso restante de um sinônimo removido | qualquer tela do web | `tsc --noEmit`; guarda `badge-variants.test.ts` |

## Recursos compartilhados

- **Kit e tema:** o tema, o kit e a moldura da U1 são usados sem mudança. A exceção é o `badge.tsx`, que perde os sinônimos.
- **`money.ts`:** ganha `signOfLamports`, e o `lamportsSign` passa a usá-la.
- **Textos:** o catálogo de textos (`features/real/messages.ts`) não ganha texto novo.
- **Classes da U2:** `screen-classes.ts` não muda, e as constantes da U2 não são usadas.

## Fronteira com as Units seguintes

- A U4 leva ao admin o kit e o selo, inclusive a saída dos sinônimos no `badge.tsx` do admin.
- A U5 cuida dos gráficos do canvas.
- A seta do P&L (REAL e W2) e o trilho das etapas da ativação vão para a lista do fundador.

## Assumptions & Open Questions

None.
