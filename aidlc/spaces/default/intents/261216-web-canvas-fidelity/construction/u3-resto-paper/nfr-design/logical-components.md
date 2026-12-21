# Componentes lógicos da U3 (u3-resto-paper)

Entradas:
- `construction/u3-resto-paper/nfr-requirements/security-requirements.md`, `performance-requirements.md` e `tech-stack-decisions.md`;
- `construction/u3-resto-paper/functional-design/functional-spec.md`.

| Componente | Onde | Fronteira de falha | Alcance de uma mudança errada | Isolamento |
|---|---|---|---|---|
| Comparação com o período anterior | `apps/api` módulo `pnl` (`PaperPeriodComparison`, `PeriodTotals`, `JdbcPnlSnapshotStore.pointsAt`, `PnlWindows`) | `GuardedRead` de 300 ms | só `comparison` em `GET /api/v1/pnl` | só PAPER nas listas fechadas; `UNKNOWN` em falha; janela validada antes do banco |
| Contagem de ordens PAPER | `apps/api` `ledger.api` (`LedgerReadModel.paperExecutionCount`) e o bloco PAPER de `by-mode` | `GuardedRead` de 300 ms | o cartão "Ordens PAPER" | interface pública; filtro de tenant e pessoa |
| Símbolo no ledger | `apps/api` módulo `ledger` (rota do ledger) e `marketdata.api` (`symbolsOf`) | `GuardedRead` de 300 ms | o texto "o que" do ledger | leitura em lote por página; `UNKNOWN` em falha |
| Data de criação da conta | `apps/api` módulo `identity` (`AccountController`) | a leitura da conta de hoje | a caixa "Conta criada em" | só a própria pessoa |
| Telas do PAPER | `apps/web/src/features/bots`, `pnl`, `account`, `data-requests` | renderização e leituras por cartão | cada tela | testes Jest e specs que leem os `data-testid` |
| Telas sem login | `apps/web/src/features/auth`, `reacceptance`, `legal` e `app/not-found.tsx` | renderização | convite, novo aceite, documentos e página não encontrada | specs do convite, do novo aceite e dos documentos legais |
| Kit do canvas | `apps/web/src/components/ui/canvas/` (cartão de opção, pílulas de etapa, rádios segmentados, cartão de número, chip de regra, cabeçalho simples) e `src/components/ui/canvas-dialog.tsx` | build do app | telas que o usam | lista fechada na paridade do admin; Jest com piso de 80% |
| Tema | `apps/web/src/app/theme.css` e `apps/admin/src/app/theme.css` (`--shadow-dialog`) | build | o diálogo do app | `theme.test.ts` (mesma linha nos dois) |
| Cenário de carga | `scripts/load/u5-dashboard.mjs` | run manual | só a evidência de carga | teste `node:test` do cenário |

## Assumptions & Open Questions

None.
