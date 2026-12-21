# Componentes lógicos da U2 (u2-painel-scanner)

Entradas: `construction/u2-painel-scanner/nfr-requirements/security-requirements.md`, `performance-requirements.md` e `tech-stack-decisions.md`; `construction/u2-painel-scanner/functional-design/functional-spec.md` e `frontend-components.md`.

| Componente | Onde | Fronteira de falha | Alcance de uma mudança errada | Isolamento |
|---|---|---|---|---|
| Lista de bots com `lastOrder` | `apps/api` módulo `bots` (`BotQueries`, `BotSummaryView`) | leitura em lote por modo com tempo-limite de 300 ms | a lista de bots (painel e `/bots`) | falha vira `UNKNOWN`; contador por modo; contrato com campo opcional |
| Última execução PAPER em lote | `apps/api` `ledger.api` e `ledger.infra` | consulta com tempo-limite | só `lastOrder` dos bots PAPER | interface pública; filtro de tenant e pessoa |
| Última ordem REAL confirmada em lote | `apps/api` `realexecution.api` e `realexecution.infra`; migração `0037` | consulta com tempo-limite | só `lastOrder` dos bots REAL | interface pública; índice parcial; nenhuma escrita nova |
| Patrimônio PAPER | `apps/api` módulo `pnl` (rota nova, leitura de `equity_peak`) e `ledger.api` (`activePaperAccounts`) | duas consultas com tempo-limite | o cartão "Simulado · PAPER" | só PAPER nas listas fechadas; `UNKNOWN` em falha |
| Painel | `apps/web/src/features/dashboard` | cada cartão carrega sozinho | a tela do painel | testes do painel; specs que leem os `data-testid` |
| Scanner | `apps/web/src/features/scanner` | renderização | a tela do scanner | testes do scanner; specs do scanner |
| Kit do canvas | `apps/web/src/components/ui/canvas/` (aviso de atenção, seletor segmentado, avatar, ponto de estado, tempo relativo) | build do app | telas que o usam | lista fechada na paridade do admin; Jest com piso de 80% |
| Moldura | `apps/web/src/components/shell/TopBar.tsx` (área de metadados) | renderização | todas as telas com login | testes da moldura |
| Cenário de carga | `scripts/load/load-test.mjs` (`u5`) | run manual | só a evidência de carga | teste `node:test` do cenário |

## Assumptions & Open Questions

None.
