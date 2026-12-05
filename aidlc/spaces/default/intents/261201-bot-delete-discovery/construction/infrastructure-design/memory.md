<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-04T12:43:35Z — [unit u3-real-discovery] depois da revisão: BLOCKLIST_UNAVAILABLE é gravado como LISTING_UNAVAILABLE com a coluna unavailable_detail = BLOCKLIST, sem ampliar a restrição de estado, porque a imagem anterior lê o registro com SelectionStatus.valueOf e quebraria no rolling e no rollback.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-04T19:55:00Z — [unit u4-real-close-delete] uma variável só para a flag do encerramento nos dois contêineres (Q1), porque estão na mesma tarefa; no rollback, o kill switch não para venda de encerramento já criada, então desligar a flag e o REAL vem primeiro.
- 2026-12-04T22:40:00Z — [unit u4-real-close-delete] a revisão mostrou que o pico de conexões no rolling (200%) já passava do limite do db.t4g.micro antes da U4; o fundador escolheu subir o RDS app para db.t4g.small (cerca de US$ 12 a mais por mês), em vez de tirar a sobreposição do worker ou fixar max_connections.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-03T17:47:00Z — [unit u2-bot-deletion] três Minor da revisão ficaram para depois: o portão de implantação pede duas execuções do load-test (pnl-by-mode e u5) do mesmo SHA; as métricas da exclusão só chegam ao CloudWatch pelo Observability Setup; a consulta do runbook (bot marcado fora de DRAFT/VALIDATED/STOPPED ou com posição) entra no smoke pós-rollforward.
- 2026-12-05T19:43:00Z — [unit u5-admin-filter] quatro Minor da revisão (READY) para o plano de código: o alerta DiscoveryBotStarved é só regra Prometheus sem equivalente no CloudWatch da mainnet (conferir na janela pré-convites); o deploy.yml ainda não existe (pendência do responsável); scripts/record-coingecko-sample.sh e CoinGeckoSampleFilterTest são entregas da Geração de Código desta Unit; a garantia da NFR3.12 é o script, com o Gitleaks como controle complementar.
