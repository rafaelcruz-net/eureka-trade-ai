# Verificação da passagem Construction → Operation

**Veredito: PASS com a pendência registrada.** As três Units estão construídas, testadas e com o ponto de controle aprovado, e nenhum `GAP`, `ORPHAN` ou alvo inválido sobra nos registros de rastreabilidade. O portão entre as Units cobre 31 de 31 FRs, 61 de 61 ACs e 12 de 13 NFRs. O único ID descoberto, o `NFR8` (alarmes e SLOs da observabilidade), é pendência com dono, a Observability Setup deste plano, por decisão do fundador (Q2 A da CI Pipeline), e não bloqueia a passagem. O fundador também aceitou, no Build and Test ("Accept failure", 2026-12-13), os 33 alvos `Unverified`, cada um com etapa dona.

Base: `construction/build-and-test/cross-unit-traceability.md`, `build-and-test-summary.md` e `test-results.md`; os `traceability.json` da Code Generation de `u1-pnl-chart`, `u2-scanner-trend` e `u3-token-price-chart`; os `reviews/review-01.md` das três Units, com as disposições registradas no fechamento da Code Generation; `construction/ci-pipeline/ci-config.md` e `quality-gates.md`. Evidência: `ci` 49163904407 e `security` 49163904496 verdes no `b08d6de`; registros no `3153605`.

## Registros de rastreabilidade da Code Generation

| Unit | Linhas de `coverage` | OK | Deferred | N/A | GAP / ORPHAN / inválidos | `reverse` |
|---|---|---|---|---|---|---|
| `u1-pnl-chart` | 131 | 131 | 0 | 0 | 0 | vazio |
| `u2-scanner-trend` | 90 | 87 | 0 | 3 (`NFR1.7` ordem de correção condicional; `NFR8.7` alarme candidato; `NFR8.8` SLI e SLO candidatos, todos com motivo) | 0 | vazio |
| `u3-token-price-chart` | 116 | 114 | 2 (`NFR8.10` alarmes; `NFR8.11` SLI e SLO: estágios de operação) | 0 | 0 | vazio |

## Conferências

| Conferência | Resultado |
|---|---|
| Todas as Units construídas e testadas | sim. U1 verificada pelo `verify-checkpoint.sh` depois do `08bda54` (código 0, 2026-12-13 02:46 UTC) e aprovada pelo fundador; U2 depois do `9e166fc` (código 0, 16:42 UTC) e U3 depois do `b08d6de` (código 0, 22:08 UTC), aprovadas no modo `autonomous` que o fundador escolheu depois do esqueleto. O `ci` 49163904407 roda as suítes das três Units juntas: backend 2 976 + 2 068, web 1 665, admin 609, TxSigner 261, Playwright 110 + 110, 0 falhas; cobertura de linhas de 92,70% no backend, 94,92% no web e 91,28% no admin |
| Revisões sem achado em aberto | sim. As três revisões dão `READY`, com 10 achados, todos Minor. Cada um tem disposição registrada no fechamento da Code Generation (`Accepted risk`). Vários foram resolvidos depois: a prova da CI (U1 R-01 e R-03, U2 R-02) veio com os runs verdes; o `verify-checkpoint.sh` foi para um commit separado, o `17b261d` (U2 R-03); a corrida do `u4-discovery` (U3 R-02) e o teste de tempo instável (U3 R-03) foram corrigidos no `b08d6de`; o comportamento de BR1.4 foi confirmado (U3 R-04). Ficam como risco aceito, sem mudança: o pacote do `PaperPnlHistoryPassTest` (U1 R-02), o estado `loading` em toda releitura das tendências (U2 R-01) e o rótulo `outcome` nos documentos de desenho (U3 R-01, abaixo) |
| Portão FR/NFR/AC entre as Units | 31/31 FRs, 61/61 ACs, 12/13 NFRs. A conferência dá `"pass": false` só pelo `NFR8`, que vira pendência da Observability Setup (Q2 A) e não bloqueia. Nenhum ID foi acrescentado à mão |
| Portões da CI rodam os comandos do Build and Test | sim. Os comandos do `build-instructions.md` são os passos dos jobs `backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke` e `e2e` do `ci`. Os números do `test-results.md` saem desses jobs no `ci` 49163904407, e o `security` cobre segredos, SAST e dependências (`quality-gates.md`). Fora da CI fica só o `node --test` do cenário de carga, por decisão (Q1 A) |
| Metas sem verificação | 33 `Unverified`, 0 `Not Met`, aceitas pelo fundador como falha registrada, cada uma com etapa dona (`test-results.md`, seção 6) |

## Pendências registradas e seus donos

| Pendência | Alvos | Etapa dona |
|---|---|---|
| `NFR8`: alarmes das passadas e das leituras, SLI e SLO, publicação no CloudWatch | U3-NFR8.10, U3-NFR8.11 (descobertos); U2-NFR8.7, U2-NFR8.8 (`N/A` candidatos); `TGT-OBS-RULES`, `TGT-OBS-CLOUD`, U1-NFR8.10 | observability-setup |
| Medidas do cenário `charts` | 22 alvos (AC4.1.5, AC4.3.1, AC4.3.2 e partes de NFR1, NFR5 e NFR7) | performance-validation, depois da ação 1 do responsável no `load-test.yml` |
| Testes da IaC com os pools novos | `TGT-IAC` | environment-provisioning |
| `deploy.yml` com o portão de implantação | `TGT-DEPLOY-YML` | deployment-pipeline |
| Runbook e ensaio do rollback com `pnl_snapshot` e a tabela horária | `TGT-ROLLBACK` | deployment-execution |
| Capturas, inclusive o painel do detalhe em 360 px | `TGT-CAPTURES`, U3-NFR10.1 | ação manual do fundador antes da publicação (ação 2 do responsável no `captures.yml`) |

## Insumo da Observability Setup: rótulo `result` × `outcome`

As métricas publicam rótulos diferentes, e os documentos de desenho da U2 e da U3 (`nfr-design/observability-design.md` e, na U3, `infrastructure-design/monitoring-design.md`) ainda dizem `outcome` onde o código usa `result`. Um alarme ou SLO escrito a partir desses documentos não casa com nenhuma série e fica mudo. As regras de `infra/observability/` e os alarmes do CloudWatch usam o rótulo que cada métrica publica de fato (no código e nos registros do Build and Test; o `MetricsLabelsIT` confere o `result` de `charts_price_reads_total`):

| Métrica | Rótulo | Unit |
|---|---|---|
| `charts_series_reads_total` | `outcome` | U1 |
| `charts_pass_runs_total` | `result` (`ok`, `failed`, `skipped_locked`) | U1 (agendador comum) |
| `scanner_trend_reads_total` | `result` | U2 |
| `charts_price_reads_total` | `result` | U3 |

O responsável acrescenta o arquivo novo de regras ao laço do `promtool` do job `backend` (`ci-config.md`, ação 3).

## O que a Operation herda

- **Antes de implantar:** o trecho do `load-test.yml` colado e um run verde do cenário `charts` no SHA a implantar; o `deploy.yml`; `ci` e `security` verdes no SHA e a aprovação do fundador.
- **Na implantação:** migrações só aditivas (expand-contract); o rollback volta só as imagens, e as tabelas novas ficam.
- **Observabilidade:** o `NFR8`, com os rótulos acima, e as métricas e alarmes dos jobs novos (retratos, preço horário e purgas) no CloudWatch.
- **Antes da publicação:** o run do `captures` nos dois temas, com o limite de 180 minutos.

- [ ] Aprovado pelo fundador

## Assumptions & Open Questions

- O run do `captures` não prova sozinho o painel do detalhe do token em 360 px (U3-NFR10.1): a suíte `apps/web/e2e-captures/captures.spec.ts` fotografa o painel e o scanner, mas não abre o detalhe. Fechar esse alvo exige acrescentar a captura do detalhe à suíte ou aceitar outra prova. A decisão é do fundador, e o alvo já está entre os 33 `Unverified` aceitos, então isso não muda o veredito.
- O U2 R-01 (estado `loading` em toda releitura das tendências; o BR4.3 só pede carregamento na primeira leitura da página) ficou como risco aceito e não mudou no código (`useScannerTrends.ts`). Ele é candidato natural à Feedback Optimization; não bloqueia a passagem.
