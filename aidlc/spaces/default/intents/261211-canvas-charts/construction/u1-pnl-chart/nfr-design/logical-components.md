# Componentes lógicos — U1 `u1-pnl-chart`

Base:
- `inception/domain-design/components.md` e `decisions.md`;
- os demais arquivos de `nfr-design/` desta Unit;
- `inception/contract-design/contract-summary.md`.

| Componente lógico | Processo | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| `ChartSeriesScheduler` (`shared.scheduling`) | `worker` | uma thread do pool de agendamento | as horas ficam `NOT_RECORDED` até voltar; nenhuma rota cai | `try` por passada, ShedLock e cron alinhado |
| `PaperPnlHistoryPass` (`pnl`) | `worker` | por conta | só a conta que falhou fica sem a hora | `try` por conta, transação curta, `lock_timeout` de 1 s |
| Entrada `PaperTotalAt` do `PnlTotals` (`pnl`) | `worker` | transação só de leitura | a conta fica sem a hora | REPEATABLE READ só de leitura, sem aninhar |
| `BotDirectory.accountsWithPaperBots` (`bots`) | `worker` | consulta paginada | a passada encerra e tenta de novo em 5 min | ArchUnit: só a passada chama |
| Tabela de retratos | PostgreSQL (RDS de hoje) | o banco | a leitura da série cai junto com o resto da API | chave primária (conta, hora), sem chave estrangeira com bloqueio pesado |
| `PnlHistoryController` e `PnlHistoryRateLimiter` (`pnl/web`) | API | por requisição | só o cartão mostra o erro | limitador antes do banco; erro em `ProblemDetail` |
| `ReconciliationRunLimiterEvictionJob` (já existe) | API | a thread já existente | o limitador cresce até a próxima limpeza | ganha a limpeza do limitador novo, sem thread nova |
| `PnlSnapshotTestSeeder` | API, só no perfil `test` | subida do teste | só o spec da fatia | `@Profile("test")` |
| `ChartKit` e `PnlChartCard` (`apps/web`) | navegador | o cartão | só o cartão; os outros cartões continuam | estado próprio e `CardError` |

## Recursos compartilhados

- **Pool de agendamento do `worker`:** ganha uma thread, que fica em 32 (33 com o REAL, o teto).
- **Pool de conexões do `worker`:** ganha uma conexão, que fica em 40.
- **Banco:** a mesma instância RDS. A tabela nova não tem chave estrangeira para o ledger nem para os bots, para a gravação não bloquear essas tabelas.
- **Pool da API:** não muda, porque a limpeza do limitador reaproveita o job existente.

## Fronteiras verificadas

- **`shared.scheduling`:** não importa nenhum módulo de negócio (ArchUnit novo).
- **`pnl`:** lê o ledger só pelo `LedgerReadModel` e fica fora do REAL (regras de hoje).
- **Chamadas restritas:** a consulta fora do tenant e a entrada `PaperTotalAt` só são chamadas pela passada (ArchUnit novo).

## Assumptions & Open Questions

None.
