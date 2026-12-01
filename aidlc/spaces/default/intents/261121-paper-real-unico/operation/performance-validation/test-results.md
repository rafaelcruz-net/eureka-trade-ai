# Resultados da carga — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Performance Validation. Decisões: `performance-validation-questions.md`, Q1 a Q5. Data: 2026-12-01.

## Situação

**Aprovado.** A execução oficial `46555212466` do `load-test` (`pnl-by-mode`), no commit `533ceb1` com a CI `46549726315` verde, aprovou os grupos U2 e U3. Pela regra R-04, isso fecha o portão de carga das duas Units, e nenhuma fica pendente.

- Relatórios: `docs/perf/u2-real-bot-pnl-2026-12-01.md` e `docs/perf/u3-pnl-views-2026-12-01.md`, no repositório desde o `136ba87`, e o `load-test-report.json` do artefato `load-test-report` do run, guardado por 30 dias.
- Ambiente: GitHub Actions, Docker Compose, perfis `test,loadtest`, registrado como **ambiente de CI, não produção** [Q1]. O plano está em `load-test-plan.md`.

## Resultado da execução oficial

20 pessoas, 600 s medidos depois de 60 s de aquecimento.

| Leitura | Leituras | p50 | p95 | p99 | Meta do p95 | Diferentes de 200 | `UNAVAILABLE` |
|---|---|---|---|---|---|---|---|
| `byModeAll` | 648 | 0,054 s | 0,124 s | 0,179 s | 1 s (histograma: 0,134 s) | 0 | 0 |
| `realPnl` | 647 | 0,047 s | 0,109 s | 0,192 s | só registro (histograma: 0,134 s) | 0 | 0 |
| `byModeRange30` | 648 | 0,051 s | 0,112 s | 0,209 s | 1 s | 0 | 0 |
| `byModeRange366` | 646 | 0,051 s | 0,116 s | 0,198 s | 1 s | 0 | 0 |
| `linesFirst` | 647 | 0,051 s | 0,109 s | 0,235 s | 1 s | 0 | 0 |
| `linesNext` | 646 | 0,051 s | 0,116 s | 0,197 s | 1 s | 0 | 0 |
| `compareAll` | 647 | 0,051 s | 0,111 s | 0,192 s | 1 s | 0 | 0 |
| `compareRange30` | 648 | 0,050 s | 0,104 s | 0,186 s | 1 s | 0 | 0 |
| `compareRange366` | 648 | 0,050 s | 0,114 s | 0,173 s | 1 s | 0 | 0 |

- **Vazão:** cerca de 5.800 leituras em 600 s (9,7 por segundo), sem erro, sem fila crescendo e sem espera no pool (maior espera de 0 s).
- **Atribuição no caminho `PNL`:** p95 de 0,25 s (meta de 0,5 s). As passadas das threads próprias tiveram p95 de 2 s; esse valor é só registrado e fica fora do caminho da leitura.
- **Blocos REAL e lados do C6 `UNAVAILABLE`:** 0 em todas as causas; 0 divergências na reconciliação.
- **Plano:** a leitura REAL principal usa o índice da `0023`, sem `Seq Scan` no ledger.
- **Reuso da passada:** 5.785 HIT e 40 REFRESH; nenhum MISS, STALE, EXPIRED, EVICTED, JOINED ou LATE. No fim, 1.043.620 eventos guardados.
- **Memória:** API com 776 MB e Postgres com 370 MB (limite do cenário de 900 MB). Heap de no máximo 482 MB, de 512 MB.
- **GC (G1):** 241 pausas, que somaram 2,48 s em 600 s; a maior foi de 0,22 s.

## Histórico do Loop-back 2

Cada execução reprovada voltou ao NFR Design e à Code Generation da U2 (Etapas 34 a 39 do `code-generation-plan.md` da U2), com a decisão do fundador registrada antes da medida seguinte.

| Execução (commit) | Resultado | Causa encontrada | Correção (decisão) |
|---|---|---|---|
| `46447431671` (`5f18a57`) | reprovado | a passada REAL era refeita em cada leitura e enchia a fila do pool | uma passada por pessoa de cada vez, válida por 300 s (`69e4f13`) |
| `46474933294` (`0a3e933`) | reprovado: 111 `TIMEOUT` REAL, 114 no C6, atribuição de 0,8 s | a passada que passava do prazo da leitura se perdia | a passada é feita por threads próprias e guardada mesmo quando a leitura atrasa (`a9cf4d3`) |
| `46493868157` (`a9cf4d3`) | reprovado: 644 EVICTED, 280 LATE, 100 `TIMEOUT` | o cache de 1.000.000 de eventos não cabia as 20 pessoas | `max-events` de 2.000.000 (`c5b3a66`) |
| `46507620310` (`c5b3a66`) | reprovado: 11 `TIMEOUT` REAL, 27 no C6, atribuição de 0,8 s | passadas vencidas eram refeitas na leitura, e a atribuição media as passadas das threads | renovação em segundo plano e atribuição medida no que a leitura espera (`be19e3b`) |
| `46522881563` (`be19e3b`) | reprovado: 46 `TIMEOUT` REAL, 45 no C6, 45 diferentes de 200, p99 perto de 1 s em todas as leituras | pausas do GC serial com cerca de 1 milhão de eventos no heap | G1 com pausas curtas, `block-timeout` de 1,2 s e registro do GC (`71bbdfd`) |
| `46542440362` (`71bbdfd`) | grupo U2 aprovado; grupo U3 reprovado por 1 `UNAVAILABLE` em `byModeRange30` | um único bloco acima de 1,2 s; a U3 não tinha a tolerância da U2 para o mesmo bloco | tolerância da U2 nas leituras C4 RANGE (`533ceb1`) |
| `46555212466` (`533ceb1`) | **aprovado (U2 e U3)** | — | — |

A tolerância decidida no `533ceb1` não precisou ser usada: a execução oficial não teve nenhum `TIMEOUT`.

## Análise dos gargalos

1. **Passada REAL por leitura (até o `a9cf4d3`).** Refazer o histórico de cerca de 14.600 ordens em cada leitura enchia o pool `pnl-mode-block` e estourava o prazo. Uma passada guardada por pessoa, conferida pela versão dos dados e feita por threads próprias, tirou esse custo do caminho da leitura. Segue o `performance-design.md` da U2 (decisão F8). O `scalability-design.md` da U2 foi atualizado com os valores finais: 2 milhões de eventos e 300 s com renovação.
2. **Memória e GC da API (até o `be19e3b`).** Com cerca de 1 milhão de eventos guardados num heap de 512 MB, o GC serial, que a JVM escolhe num contêiner de 1 GB, pausava todas as threads. Isso apareceu como `TIMEOUT` e respostas diferentes de 200 até nas leituras que não usam a passada (C5). Com o G1, a maior pausa caiu para 0,22 s, e o p99 de todas as leituras ficou abaixo de 0,24 s.
3. **Banco.** O Postgres não foi gargalo: 370 MB, plano pelo índice da `0023` e nenhuma espera no pool de conexões.

## Validação de escala e capacidade

Não há auto scaling a validar: a API é uma tarefa só, e as Units U1 a U4 não acrescentam réplica nem gatilho de escala (NFR1.11 da U1, NFR1.17 da U2, NFR1.13 da U3 e NFR8.1 da U4, nos `scalability-requirements.md`).

**Recomendação de capacidade (para o Feedback & Optimization)** [Q4]:
- Uma tarefa da API atende as 20 pessoas da semente com folga de latência (p95 de 0,13 s, contra a meta de 1 s), mas pouca folga de heap (482 MB de 512 MB) e de cache (1,04 milhão de eventos de 2 milhões).
- Antes de passar de 20 pessoas com esse volume por pessoa, é preciso rever juntos o `-Xmx`, o `max-events` e o `mem_limit`, e medir de novo com mais pessoas. No ECS, a tarefa `api-worker` tem 1 vCPU e 3 GB para duas JVMs de 512 MB.
- A cada implantação, acompanhar `pnl_real_pass_cache_events`, `pnl_real_pass_reuse_total{outcome="EVICTED"}` e as pausas do GC. Hoje só o relatório da carga os mostra. Os painéis do `dashboards.md` do Observability Setup não mudam, porque essas métricas não estão na lista do CloudWatch.

## Defeitos registrados

Teste instável é defeito e nunca é ignorado em silêncio (`team.md`) [Q5].

| ID | Defeito | Situação | Dono | Correção |
|---|---|---|---|---|
| DEF-PV-1 | Empate do planner no `RealOpenSellsPlanIT`: o Postgres escolhia um dos dois índices parciais das ordens em andamento, e a CI `46454255465` do `69e4f13` ficou vermelha. | Resolvido no `0a3e933`, por decisão do fundador: o teste aceita qualquer um dos dois índices. | — | Regressão coberta pelo próprio `RealOpenSellsPlanIT`. |
| DEF-PV-2 | Erro 429 do Maven Central: o `mvnw` do build do Docker e a resolução de plugins do `backend` baixam do Maven Central, e o cache do wrapper no `ci.yml` não cobre isso. A CI do `a9cf4d3` e a do `71bbdfd` caíram por isso e passaram ao repetir os jobs. | Aberto. | Responsável do projeto (Dockerfile e `.github/workflows/` são dele). | Candidata: cache das dependências Maven no build da imagem, com um cache mount do BuildKit ou um espelho. Enquanto isso, os jobs são repetidos e o caso fica registrado. |
| TGT-E2E-FLAKY | Falha intermitente do `e2e` (Build and Test). | Aberto, sem mudança. | O registrado no Build and Test. | O registrado no Build and Test. |

## Pendências

- **U2-NFR1.24:** repetição de C4 na devnet. Fica `Unverified` até o primeiro apply, com o mesmo cenário apontado para o ambiente.
- **U4:** a leitura da quantidade própria continua `Not Met` no Build and Test (falha aceita pelo fundador), e a flag continua desligada. Não pertence a esta etapa.
