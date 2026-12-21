# Componentes lógicos da U4 (u4-real)

A U4 não cria serviço, recurso de nuvem, tabela nem fila. O domínio de falha continua o do app web de hoje. A tabela abaixo mostra onde cada padrão do desenho se aplica.

| Componente | Onde | Muda na U4 | Padrões que se aplicam | Raio de impacto |
|---|---|---|---|---|
| Telas do REAL | `apps/web/src/features/real/screens/*` | classes e componentes de apresentação | lista fechada de leituras; regra do saque; textos no catálogo | só as cinco telas do REAL do `apps/web` |
| Componentes do REAL | `features/real/components/*` (`ModalDialog`, `ModeSelector`, `PauseBanner`, `ReleaseStatus`, `OrderStateBadge`, `ConditionalsTab`, `ActivationSteps`, `SolAmountInput`, `real-classes.ts`) | classes do canvas | um ponto de mudança para os diálogos; `alertdialog` e nonce; papéis e testids | as telas do REAL e o `SigningBanner` da moldura, que usa o `SigningDialog` |
| `RealArea` e `useQuietApi` | `features/real/components/RealArea.tsx` e `hooks` | não muda | saque sempre disponível | — |
| `money.ts` | `features/real/money.ts` | não muda | 9 casas, `bigint` só nele | — |
| Kit só do web | `components/ui/canvas/*`, `components/ui/canvas-dialog.tsx` | não muda (só é usado) | classes do canvas | — |
| Kit compartilhado | `components/ui/button.tsx`, `card.tsx`, `dialog.tsx`, `alert-dialog.tsx`, `input.tsx`, `label.tsx` | não muda | paridade com o admin | o `apps/admin`, se mudasse; por isso fica igual |
| Suíte do `captures` | `apps/web/e2e-captures/` | não muda; roda completa no fim do intent | comparação por tela | nenhum (só lê as telas) |
| API, TxSigner, banco | `apps/api`, `apps/txsigner` | não muda | — | — |

## Assumptions & Open Questions

None.
