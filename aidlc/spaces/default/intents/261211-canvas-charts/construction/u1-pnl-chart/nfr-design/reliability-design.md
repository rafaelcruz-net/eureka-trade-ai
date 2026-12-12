# Desenho de confiabilidade — U1 `u1-pnl-chart`

Base:
- `nfr-requirements/reliability-requirements.md` (NFR7.1 a NFR7.11);
- `functional-design/functional-spec.md` (F1, F4);
- `inception/contract-design/contract-summary.md` (C5);
- `inception/domain-design/decisions.md` (ADR-003, ADR-007);
- no código: a `RuntimeSettingsGuard`, o `application-worker.yml` e o padrão de transação e limpeza do `EquityMarkingJob` e do `MarketHistoryCleanup`.

## Agendamento e janela (NFR7.1, NFR7.2, NFR7.5, NFR7.6)

- **Disparo:** o `ChartSeriesScheduler` (`shared.scheduling`) tem um método `@Scheduled(cron = "0 */5 * * * *", zone = "UTC")`, e o cron é desligado nos perfis em que o `worker` não roda.
- **Ordem das passadas:** a cada disparo, ele chama as `SeriesPass` injetadas, em ordem fixa. Cada chamada fica num `try` próprio, e uma exceção vira `PassOutcome(failed = true)` com log, sem impedir a próxima.
- **Trava:** cada passada pega o ShedLock próprio (`charts_pnl_pass`), com `lockAtMostFor` de 4 min 30 s e `lockAtLeastFor` de 30 s.
- **Regra da janela,** com o instante `t` do início da passada e a hora alvo `hh = truncar(t, hora)`:
  - de `hh:00` a `hh:14:59`, grava só `KNOWN`;
  - de `hh:15:00` a `hh:19:59`, faz a tentativa final: grava `KNOWN` ou `UNKNOWN(PRICE_UNKNOWN)` para as contas sem retrato;
  - de `hh:20` em diante, não grava a hora `hh`.
- **Disparo atrasado:** um disparo que começa às `hh:17` ainda fecha a hora. Uma hora sem nenhuma passada até `hh:20` fica sem retrato e é lida como `NOT_RECORDED`.

## Transações (NFR7.3, NFR7.4)

- **Leitura:** o total de cada conta é lido pela entrada nova do `PnlTotals` (`PaperTotalAt(AccountRef, Instant)`), numa transação só de leitura (REPEATABLE READ), com o mesmo cálculo do `PaperModeBlockReader`.
- **Gravação:** o retrato é gravado depois, numa transação nova e curta (`REQUIRES_NEW`), com `SET LOCAL lock_timeout = '1s'` e `INSERT ... ON CONFLICT (tenant_id, user_id, hour_start) DO NOTHING`. Um conflito conta como "já gravado", sem erro.
- **Sem aninhamento:** as duas transações nunca ficam uma dentro da outra. A passada não tem transação externa.

## Falhas isoladas (NFR7.6, NFR7.10)

- Cada conta fica num `try` próprio. Uma falha de leitura ou de gravação registra `WARN` com o identificador interno e o motivo, soma em `charts_pass_account_failures_total`, e a passada segue.
- Uma conta que falha em todas as tentativas da janela fica sem retrato e é lida como `NOT_RECORDED`.
- Uma falha da consulta das contas encerra a passada com `failed = true`. A próxima passada, 5 min depois, tenta de novo.

## Leitura e fechamento da hora (NFR7.7, NFR7.9)

- A última hora fechada é `truncar(agora − 20 min, hora)` (ADR-007).
- No 30D, a série termina no bloco de 4 h que contém essa hora, então o bloco corrente nunca fica vazio.

## Configuração do `worker` (NFR7.8)

- `application-worker.yml`: o pool de agendamento vai de 31 para 32 (o REAL leva a 33), e o pool de conexões, `DB_POOL_MAX_SIZE` mínimo, de 39 para 40.
- `RuntimeSettingsGuard`: `MIN_WORKER_SCHEDULER_POOL` vai de 31 para 32 (o máximo continua 33), e `MIN_WORKER_POOL` de 39 para 40. O `RuntimeSettingsGuardWorkerCountTest` passa a contar o método novo.

## Seeder do perfil de teste (NFR7.11)

- O `PnlSnapshotTestSeeder` roda num `ApplicationReadyEvent` depois do `SmokeAccountSeeder`, com `@Order`.
- Ele grava, com `ON CONFLICT DO NOTHING`, as 24 horas fechadas antes da subida: valores `KNOWN` crescentes e uma hora `UNKNOWN(PRICE_UNKNOWN)` na 12ª hora.
- O spec da fatia roda depois do `zz-paper-real-unico`, que cria o bot PAPER, então o `hasPaperBot` é verdadeiro na leitura. O texto pronto da linha do `verify.sh` registra essa ordem.

## Saúde

- A saúde de hoje (`LedgerJobsHealth`) ganha a passada de retratos. Ela fica `DOWN` só para o painel de operação quando nenhuma passada conclui em 15 min, e não derruba a prontidão do `worker`.

## Backup e volta

- Os retratos seguem o backup do banco de hoje. A migração só cria a tabela nova (expand), então voltar a imagem não exige mexer no banco.

## Assumptions & Open Questions

None.
