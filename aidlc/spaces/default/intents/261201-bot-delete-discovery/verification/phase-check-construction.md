# Verificação da passagem Construction → Operation

**Veredito: PASS com uma pendência aceita.** Todas as Units estão construídas, testadas e aprovadas, e nenhum `GAP`, `ORPHAN` ou alvo inválido sobra nos registros. O portão de rastreabilidade entre Units só falha em `FR3.5` e `AC5.3.1`: a amostra gravada da CoinGecko depende da chave do fundador e está registrada como `Deferred`. O fundador aceitou essa pendência no Build and Test ("Accept failure", duas vezes, em 2026-12-06), e ela bloqueia os convites.

Base: `construction/build-and-test/cross-unit-traceability.md`, `build-and-test-summary.md` e `test-results.md`, os `traceability.json` da Code Generation das cinco Units e `construction/ci-pipeline/quality-gates.md`.

## Registros de rastreabilidade da Code Generation

| Unit | Linhas | OK | Deferred | N/A | GAP / ORPHAN / inválidos |
|---|---|---|---|---|---|
| `u1-discovery-paper` | 97 | 97 | 0 | 0 | 0 |
| `u2-bot-deletion` | 97 | 96 | 1 (`AC2.3.3` → U4, que entregou) | 0 | 0 (alvos de `NFR3.8` e `NFR5.7` corrigidos em 2026-12-06) |
| `u3-real-discovery` | 62 | 62 | 0 | 0 | 0 |
| `u4-real-close-delete` | 68 | 68 | 0 | 0 | 0 |
| `u5-admin-filter` | 89 | 80 | 2 (`AC5.3.1`, `BR5.1`: amostra da CoinGecko) | 7 (com motivo) | 0 |

## Conferências

| Conferência | Resultado |
|---|---|
| Todas as Units construídas e com ponto de controle aprovado | sim: U1 a U5; U2 e U5 verificadas de novo depois das correções (79 specs cada) |
| Registros sem achado aberto | sim; a linha `BR1.6` da U2 ainda cita o nome antigo `DeletionAuditExecutor.java` no texto, sem efeito na verificação (anotado) |
| Portão de rastreabilidade entre Units | FAIL só em `FR3.5` e `AC5.3.1` (Deferred, ação do fundador); 139 de 141 cobertos |
| Portões da CI cobrem os comandos do Build and Test | sim: `ci` (backend, frontend, admin, contract, txsigner, smoke, e2e) e `security` verdes no `182af9b`; o spec `zz-admin-default-filter` entra quando o responsável acrescentar a linha no `verify.sh` |
| Metas sem verificação | 29, todas com etapa dona posterior (`test-results.md`, seção 6); aceitas pelo fundador como falha registrada |

## O que a Operation herda

- **Antes de implantar:** runs verdes do `load-test` (`u5`, `pnl-by-mode`, `real`) do SHA a implantar; o `deploy.yml`.
- **Na implantação:** a flag de encerramento da U4 ligada numa implantação separada; o ensaio do rollback.
- **Antes dos convites:** a amostra da CoinGecko gravada pelo fundador, com o `CoinGeckoSampleFilterTest` verde.
- **Observabilidade:** a entrega do `DiscoveryBotStarved` e as métricas novas no CloudWatch.

- [ ] Aprovado pelo fundador
