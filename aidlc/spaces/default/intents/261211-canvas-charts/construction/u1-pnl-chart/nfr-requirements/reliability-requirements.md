# Confiabilidade — U1 `u1-pnl-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR7);
- `construction/u1-pnl-chart/functional-design/functional-spec.md` (F1, F4) e `rules.md` (BR1.2 a BR1.4, BR2.3, BR3.2, BR3.4);
- `inception/domain-design/decisions.md` (ADR-003, ADR-007);
- `inception/contract-design/contract-summary.md` (C5);
- os achados da revisão do desenho funcional (horário da última tentativa e transação da passada), resolvidos aqui.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR7.1 | O `ChartSeriesScheduler` dispara alinhado ao relógio UTC nos minutos múltiplos de 5 (cron `0 */5 * * * *`, zona UTC), e não por intervalo desde a subida | teste do agendamento |
| NFR7.2 | Janela de gravação da hora `hh`: vale uma passada que começa em [`hh:00`, `hh:20`). As passadas que começam em [`hh:00`, `hh:15`) só gravam `KNOWN`. A primeira passada que começa em [`hh:15`, `hh:20`) é a tentativa final: grava `KNOWN` se o total for conhecido, senão `UNKNOWN(PRICE_UNKNOWN)`. Um disparo atrasado até `hh:19:59` ainda fecha a hora. Se nenhuma passada começar até `hh:20`, a hora fica sem retrato e é lida como `NOT_RECORDED` | testes com relógio fixo em `hh:14:59`, `hh:15:00`, `hh:17:30` e `hh:20:00` |
| NFR7.3 | Transação por conta: o total é lido por uma entrada nova do `PnlTotals` que recebe a conta (`AccountRef`) e o instante, sem `Principal` web. Ela roda o mesmo cálculo do `PaperModeBlockReader` numa transação só de leitura (REPEATABLE READ), e o retrato é gravado depois, numa transação própria e curta, com `lock_timeout` de 1 s. As duas transações nunca se aninham | teste de integração: igualdade com o total do bloco PAPER no mesmo instante; ArchUnit de que a entrada só é chamada pelo `PaperPnlHistory` |
| NFR7.4 | Gravação idempotente: um retrato já existente (chave única conta e hora) faz a gravação não fazer nada (`ON CONFLICT DO NOTHING` ou equivalente), sem erro e sem trocar o gravado | teste de integração com duas passadas na mesma hora |
| NFR7.5 | Uma passada com 1 000 contas termina em menos de 5 min. O ShedLock usa `lockAtMostFor` de 4 min 30 s, para a trava se soltar antes da próxima passada | cenário de carga (duração registrada); configuração |
| NFR7.6 | A falha numa conta é registrada e não impede as outras. Uma exceção da passada nunca sobe ao agendador: vira `failed = true` no `PassOutcome`, e a outra passada roda mesmo assim | teste de unidade do agendador e teste de integração |
| NFR7.7 | A hora `hh` só é legível a partir de `hh:20` (ADR-007), o fim da janela de NFR7.2. Assim, uma hora lida nunca muda de `UNKNOWN` para `KNOWN` | testes da leitura com relógio fixo |
| NFR7.8 | O pool de agendamento do `worker` vai de 31 para 32 (`MIN_WORKER_SCHEDULER_POOL`; com o REAL, 33, dentro do teto), e o pool de conexões de 39 para 40 (`MIN_WORKER_POOL`). A `RuntimeSettingsGuard` e o teste de contagem são ajustados | `RuntimeSettingsGuardWorkerCountTest` |
| NFR7.9 | O bloco corrente do 30D nunca fica vazio: a série termina no bloco que contém a última hora fechada (C1) | teste da leitura às `00:10 UTC` |
| NFR7.10 | Degradação: uma falha da leitura mostra o erro só no cartão, e o resto do painel continua (BR5.3). Se a passada parar, as horas viram `NOT_RECORDED`, e o gráfico mostra a lacuna, nunca zero | teste Jest; teste de integração |
| NFR7.11 | Seeder do perfil de teste: roda depois do `SmokeAccountSeeder` e grava só as horas sem retrato, então rodar de novo não duplica. O spec da fatia roda depois do `zz-paper-real-unico`, que cria o bot PAPER da conta do smoke, para o `hasPaperBot` ser verdadeiro na leitura | teste do seeder; ordem da pasta `zz-` registrada no texto pronto do `verify.sh` |

## Recuperação

- **Backup:** os retratos seguem o backup do banco de hoje, sem regra nova.
- **Perda de retratos:** perder retratos não é corrigido depois. As horas perdidas viram `NOT_RECORDED`, porque um retrato não pode ser recalculado com o preço daquela hora (NFR7.10).
- **Rollback:** a migração segue o padrão expand-contract. A tabela nova não muda nenhuma tabela existente, então voltar a imagem não exige mexer no banco (`team.md`, Rollback).

## Assumptions & Open Questions

None.
