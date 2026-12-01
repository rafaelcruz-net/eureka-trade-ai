# Relatório de SLOs — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Feedback & Optimization. Decisões: `feedback-optimization-questions.md`, Q1 a Q5, todas na opção A, com o resumo confirmado. Data: 2026-12-01.

> **Sem produção nem tráfego real.** Não existe ambiente na nuvem, e o Deployment Execution foi pulado. A conformidade abaixo vem da CI e da carga oficial (`test-results.md` da Performance Validation), não de 30 dias de operação. Sem tráfego real, nenhum orçamento de erro está sendo consumido [Q1].

## Sources

- `operation/observability-setup/slo-config.md` (os 6 SLOs, SLIs e políticas), `alarms.md` e `dashboards.md`.
- `operation/performance-validation/test-results.md` e `nfr-validation-matrix.md`: a execução `46555212466` no `533ceb1`.
- `operation/incident-response/incident-plan.md`: severidades e revisão pós-incidente.
- `construction/build-and-test/test-results.md`: SLO-U2-3 e SLO-U4-1.

## Conformidade

| SLO | Meta | Evidência | Situação |
|---|---|---|---|
| SLO-PNL-1 | 95% das leituras de C4, C5 e C6 em até 1 s | carga oficial: p95 de 0,104 s a 0,134 s nas 9 leituras | Dentro da meta na carga; 30 dias sem medida |
| SLO-PNL-2 | 99,5% dos blocos REAL de C4 entregues (prazo do bloco de 1,2 s, era 800 ms) | carga oficial: 0 `TIMEOUT` em 1.942 leituras do C4 | Dentro da meta na carga; na nuvem, só a contagem pelo log (OBS-G5) |
| SLO-U2-1 | 99,9% das leituras REAL reconciliadas, e toda divergência é defeito | 0 divergências na carga; CI verde (`RealPnlPropertyTest`) | Dentro da meta; o alarme `real-ops-pnl-reconciliation-mismatch` fica pronto para a nuvem |
| SLO-U2-2 | 95% das leituras de atribuição `PNL` em até 500 ms | carga oficial: p95 de 0,25 s | Dentro da meta na carga |
| SLO-U2-3 | 95% das avaliações de compra da barreira em até 500 ms | Build and Test (`RealRiskMeasurementIT`) | Como no Build and Test; sem mudança nesta etapa |
| SLO-U4-1 | `BUDGET_EXCEEDED` em até 0,1% das leituras | Build and Test: 18,3% (semente A) e 100% (semente B) | **Orçamento esgotado por regra:** a flag `memetrade.real.own-quantity-sell` continua desligada até a decisão F7 e a medida oficial |

## Orçamento de erro

- **Consumo:** nenhum, porque não há tráfego real. O orçamento só começa a contar depois do primeiro apply e da abertura da mainnet ao fundador.
- **Política:** sem mudança no `slo-config.md`, seção 4. Toda divergência do SLO-U2-1 vira defeito com teste de regressão. Uma execução do `pnl-by-mode` acima da meta impede a promoção do SHA para a mainnet.
- **Alarmes:** os 3 alarmes novos do `alarms.md` continuam abaixo do ponto de quebra. Os 2 propostos continuam como propostas.

## Lições para os SLOs

1. **O caminho de 1 pessoa não diz nada sobre 20.** O SLO-PNL-1 já estava atendido com 1 pessoa no Build and Test. Com 20 pessoas, ele só foi cumprido depois de 6 correções (Loop-back 2). O SLO deve continuar valendo por execução de carga, além dos 30 dias.
2. **A causa podia estar fora do P&L.** A última quebra foi do GC serial da JVM, não do código do P&L. O relatório de carga agora mostra as pausas do GC e o heap (lição guardada no `project.md`, `## Testing Posture`).
3. **O SLI precisa medir o que o usuário espera.** A atribuição passou a medir o tempo que a leitura espera, e o trabalho feito em segundo plano ganhou medidor próprio (`pnl_real_pass_build_seconds`), só registrado.
