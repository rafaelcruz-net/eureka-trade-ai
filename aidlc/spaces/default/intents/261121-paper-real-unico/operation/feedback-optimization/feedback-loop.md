# Ciclo de feedback — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Feedback & Optimization. Decisões: Q4 e Q5, opção A. Data: 2026-12-01. Este documento é a entrada para o próximo ciclo de ideação.

## Sources

- `operation/performance-validation/test-results.md` e `nfr-validation-matrix.md`.
- `operation/observability-setup/slo-config.md`, `alarms.md` e `dashboards.md`.
- `operation/incident-response/incident-plan.md` e `runbooks.md`.
- `construction/build-and-test/test-results.md` (U4 e TGT-E2E-FLAKY).
- `team.md`, Way of Working: pendências da CI do responsável.
- `slo-report.md`, `cost-analysis.md` e `drift-report.md` desta etapa.

## O que o intent entregou

A visão única do P&L com bots PAPER e REAL lado a lado, em blocos separados que nunca são somados: U1 (esqueleto por modo), U2 (P&L REAL por bot, com rateio e conferência), U3 (filtro de modo, período, linhas por bot, comparação e cartões do painel) e U4 (venda pela quantidade própria, atrás de uma flag desligada). A carga de 20 pessoas passou nos grupos U2 e U3, com p95 de 0,13 s.

## Para o próximo ciclo

| # | Item | Dono | Por quê |
|---|---|---|---|
| F1 | **Leitura da quantidade própria da U4:** medida por passo, decisão F7 (consulta enxuta de S4, cache por bot ou orçamento maior) e medida oficial | fundador e próxima Code Generation da U4 | o SLO-U4-1 está esgotado, e a flag não pode ser ligada assim |
| F2 | **Capacidade acima de 20 pessoas:** rever juntos o heap, o `max-events` e o `mem_limit`, e medir de novo com mais pessoas | próximo intent que abrir o REAL a convidados | o heap chegou a 482 MB de 512 MB, e o cache a 1,04 milhão de eventos de 2 milhões |
| F3 | **Repetição de C4 na devnet** (U2-NFR1.24) e conferência dos SLOs depois do primeiro apply | Environment Provisioning e Deployment Execution | sem conta AWS ainda |
| F4 | **DEF-PV-2: erro 429 do Maven Central** no build da imagem e no `backend` | responsável (Dockerfile e workflows) | derrubou a CI duas vezes e gasta minutos |
| F5 | **TGT-E2E-FLAKY** | o registrado no Build and Test | teste instável é defeito |
| F6 | **PRs do Dependabot com versão principal nova** (Postgres 19, Temurin 25 e Next 16) | responsável | mudam o que foi medido (`drift-report.md`) |
| F7 | **Pendências da CI** (Node 24, CodeQL v4, proteção do download do Maven, Terraform e Checkov na CI) | responsável | já registradas no `team.md` |
| F8 | **Métricas de capacidade na nuvem:** decidir se `pnl_real_pass_cache_events`, `EVICTED` e as pausas do GC entram no CloudWatch | fundador, no Observability Setup do próximo intent | hoje só o relatório de carga as mostra; cada métrica soma custo |

## Lições do intent

1. **Uma pessoa não prova vinte.** O P&L REAL cumpria a meta com 1 pessoa no Build and Test e só cumpriu com 20 depois de 6 correções. Uma carga com a concorrência real vem antes de fechar uma Unit de leitura pesada.
2. **Medir o que o usuário espera, separado do trabalho de fundo.** A atribuição passou a medir o tempo que a leitura espera, e as passadas em segundo plano ganharam medidor próprio.
3. **Olhar além do código.** A última quebra foi do GC da JVM. O relatório de carga agora mostra o GC e o heap (guardado no `project.md`, `## Testing Posture`).
4. **Infraestrutura instável não muda código.** Um erro 429 do Maven repete só o job e vira defeito (guardado no `project.md`, `## Corrections`).
5. **Cada mudança de meta passa pelo fundador.** As 5 decisões do Loop-back 2 ficaram registradas antes da medida seguinte. Nenhuma meta foi afrouxada sem registro.

## Trabalho manual a automatizar

Continuam manuais, por decisão: as mudanças nos workflows e no Dockerfile, a liberação da flag da U4 e os passos do fundador com MFA [Q5].

Candidatos:
- cache das dependências Maven no build da imagem (fecha o F4);
- repetição automática do job que falhou por 429, no `ci.yml`, com o responsável;
- resumo do relatório de carga no próprio run (`$GITHUB_STEP_SUMMARY`), para ler o resultado sem baixar o artefato.
