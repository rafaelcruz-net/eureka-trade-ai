# Análise de custo — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Feedback & Optimization. Decisão: Q2, opção A. Data: 2026-12-01.

## Sources

- `team.md`, Deployment: orçamento de US$ 350 por conta (`devnet` e `mainnet`).
- `scalability-requirements.md` das Units: U2-NFR8.2 (cerca de US$ 0,40 por mês) e U4-NFR8.2 (cerca de US$ 1,90 por mês).
- `operation/observability-setup/alarms.md` e `dashboards.md`: métricas e alarmes que entram no CloudWatch.
- `operation/performance-validation/test-results.md`: as 7 execuções do Loop-back 2.
- `gh run list --workflow load-test.yml`: 9 execuções desde 2026-11-27.

## Nuvem

Não há conta AWS, então não há custo, Cost Explorer nem Trusted Advisor para ler. Quando houver conta:

| Item | Custo mensal estimado | Origem |
|---|---|---|
| U2: 1 métrica personalizada e 1 alarme (`real-ops-pnl-reconciliation-mismatch`) | cerca de US$ 0,40 | U2-NFR8.2 |
| U4: 4 métricas personalizadas e 2 alarmes | cerca de US$ 1,90 | U4-NFR8.2 |
| U1 e U3 | US$ 0 (métricas só no log) | NFR8.2 das duas |
| Loop-back 2: G1, `block-timeout` e passada guardada | US$ 0: nenhuma métrica nova vai para o CloudWatch, e a tarefa `api-worker` continua com 1 vCPU e 3 GB | `dashboards.md` |

O orçamento de US$ 350 por conta não muda.

## GitHub Actions

O repositório é privado, então os minutos contam na cota do plano (`team.md`).

| Uso | Minutos | Observação |
|---|---|---|
| 9 execuções do `load-test` (`pnl-by-mode`) desde 2026-11-27 | cerca de 140 | uma execução leva de 15 a 20 minutos de runner |
| Repetições por 429 do Maven Central (DEF-PV-2) | um job inteiro de `backend` ou `smoke` a cada vez | aconteceu na CI do `a9cf4d3` e na do `71bbdfd` |
| CI por push (`ci` e `security`) | sem mudança neste intent | — |

## Recomendações

1. **Corrigir o DEF-PV-2** (cache das dependências Maven no build da imagem). Economiza as repetições e o tempo de espera. Fica com o responsável, que é o dono do Dockerfile e dos workflows.
2. **Disparar o `pnl-by-mode` só quando o P&L mudar**, ou antes de uma promoção para a mainnet. Ele já é um workflow manual.
3. **Antes de passar de 20 pessoas**, medir de novo com mais pessoas, antes de aumentar a memória da tarefa. Um `mem_limit` maior no ECS mudaria o custo da tarefa `api-worker` (`test-results.md`, capacidade).
