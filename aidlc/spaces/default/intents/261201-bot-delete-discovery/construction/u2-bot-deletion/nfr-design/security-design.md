# Desenho de segurança — U2 `u2-bot-deletion`

Base: `nfr-requirements/security-requirements.md` (NFR1.1, NFR2.1, NFR3.1 a NFR3.10), `functional-design/functional-spec.md` (F1 a F4), `inception/contract-design/contract-summary.md` (C2, C8) e `nfr-design-questions.md` (Q1, Q2).

## SD-1 — Rotas e autorização (NFR3.1, NFR3.5)

- **Rotas.** `DELETE /api/v1/bots/{botId}` e `POST /api/v1/bots/{botId}/deletion/undo` ficam no `BotController`, sob a mesma cadeia de segurança das rotas de bots: sessão `BETA_USER`, aceite dos termos vigente e `Idempotency-Key` obrigatória. Sem a chave, a resposta é 400, como nas outras escritas.
- **Escopo do tenant.** O `TenantScope` (tenant e dono) vem só do contexto de autenticação. O caminho traz só o `botId`.
- **Comandos de escrita.** `PUT /draft`, `POST /commands/{command}`, `POST /limits` e `PUT /selection` travam o bot como hoje e, sob a trava, leem a marca. Com marca, lançam `BotRuleViolation(CONFLICT)`, que vira 409 `BOT_CONFLICT` pelo `BotWebErrors` atual. Nada é gravado, e não há evento de auditoria.
- **Leituras pelo id.** Leem a marca na mesma consulta do bot, com `left join bot_deletion` pela chave. Com marca, respondem 404 `BOT_NOT_FOUND` sem consultar a dona e sem auditoria.

## SD-2 — Consulta de dono e 404 de tempo igual (NFR3.2 a NFR3.4; Q1)

1. **Interface.** `bots.api.BotOwnership` tem só `boolean ownedByAnotherTenant(UUID tenantId, UUID botId)`, que consulta pela chave primária sem filtro de tenant e devolve só o booleano.
   - O método sai de `pnl.api.BotDirectory`.
   - `BotDirectoryImpl` continua implementando o `BotDirectory` e passa a implementar também o `BotOwnership`.
2. **Ordem do 404, igual nos dois casos.** A rota de excluir e a de desfazer:
   - (a) buscam o bot da pessoa;
   - (b) se não acham, chamam `ownedByAnotherTenant`, sempre, inclusive quando o id não existe;
   - (c) se a resposta é `true`, entregam a escrita do `TENANT_MISMATCH` ao `DeletionAuditExecutor` (SD-3) com `execute(...)` e não esperam;
   - (d) respondem 404 com o corpo de sempre.
   - A diferença de trabalho entre os dois casos fica só em colocar a tarefa na fila, que leva microssegundos.
3. **Teste de tempo.** `BotDeletionNotFoundTimingIT` mede 200 pedidos de cada caso, depois de 20 aquecimentos descartados. Confere que a diferença entre os p95 é ≤ 20 ms e que a consulta de dono foi chamada nos dois casos. Um contador de chamadas na consulta cobre a NFR3.4.
4. **ArchUnit.** A regra `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` passa a nomear como únicos chamadores de `BotOwnership.ownedByAnotherTenant`, de `BotDirectoryImpl.ownedByAnotherTenant` e de `JdbcBotRepository.ownedByAnotherTenant`:
   - o método do 404 do `PnlController`;
   - os dois métodos do 404 de excluir e desfazer do `BotController` (ou da classe de 404 do `bots.web` que os concentre).
   - As amostras `AskingOtherTenantsSample` e `AskingThroughTheImplementationSample` passam a chamar `BotOwnership` e continuam falhando na regra.
5. **Dependência nova.** `pnl.web` passa a depender de `bots.api`, só pelo `BotOwnership` (ADR-006). Como `bots.application` já depende de `pnl.api` (`BotDirectory`), a dependência entre os dois módulos passa a ir nos dois sentidos. Esse ciclo é aceito como decisão, limitado a esses dois pontos.
   - Uma regra ArchUnit nova, `PNL_SEES_ONLY_BOT_OWNERSHIP`, faz falhar qualquer classe do `pnl` que dependa de uma classe do `bots` que não seja `bots.api.BotOwnership`.
   - A `BotsArchitectureTest` continua permitindo ao `bots` só o `pnl.api`.

## SD-3 — Auditoria limitada fora da thread do pedido (NFR3.6 a NFR3.9; Q2)

- **Executor.** O `DeletionAuditExecutor` do `bots.infra` (`@ProcessRole(API)`) tem 1 thread daemon (`bot-deletion-audit-1`) e `ArrayBlockingQueue` de 64, com `AbortPolicy`. Em cada tarefa:
  - descarta a tarefa que esperou mais de 1 s na fila, medido com `System.nanoTime()` desde a entrega, e conta o descarte em `bot_deletion_audit_failures{cause="DEADLINE"}`. Assim, um evento nunca é gravado com mais de 1 s de atraso sobre a recusa, e a janela de uma hora da impressão digital não se desloca;
  - chama `audit.api.RateLimitedAuditPublisher.publishOncePerHour(command, fingerprint, deadline, Lane.REFUSAL)`, com o prazo de 200 ms contado de quando a tarefa começa. A raia limita as recusas do P&L e da exclusão, somadas, a 1 conexão do pool (ver `scalability-design.md`, NFR4.8);
  - leva o MDC (`correlationId`) do pedido.
- **Eventos que passam por ele.**
  - `TENANT_MISMATCH`, com `details.path` = `BOT_DELETE` ou `BOT_UNDO` e a impressão digital `SHA-256("TENANT_MISMATCH|<path>|<botId>")`. A impressão digital do P&L é feita só da pessoa e da ação, então as duas nunca coincidem.
  - `BOT_DELETE_REFUSED` e `BOT_UNDO_REFUSED`, com a impressão digital `SHA-256("<ação>|<botId>|<reason>")`. Eles são entregues depois do rollback da transação do pedido, no `catch` do serviço, como o `auditRefusal` existente.
  - A `publishOncePerHour` já deduplica por ação, tenant, pessoa e impressão digital, então o limite é de um por hora por pessoa, bot e motivo [Q2 dos requisitos].
- **Perda.** Fila cheia (`RejectedExecutionException`) ou falha da escrita (sem conexão em 250 ms, `DeadlinePassed` ou erro do banco) perdem o evento.
  - A perda conta em `bot_deletion_audit_failures{cause}`, com `cause` = `QUEUE_FULL`, `DEADLINE`, `CONNECTION_TIMEOUT` ou `ERROR`, e gera um log ERROR sem dados pessoais.
  - A resposta ao pedido nunca muda por isso.
  - **Desvio aprovado na Q2:** a NFR3.8 previa escrita síncrona, sem perda por fila cheia.
- **Eventos de efeito.** `BOT_DELETED`, `BOT_HARD_DELETED` e `BOT_DELETION_UNDONE` não passam pelo executor. Eles entram no outbox da auditoria na mesma transação da gravação (`AuditPublisher` existente), sem limite (NFR3.6).
- **Detalhes dos eventos.** Só levam ids (bot e tenant), `market`, `stateBeforeDeletion`, `reason`, `deletedAt`, `undoDeadline` e a impressão digital. Nunca o nome do bot, a chave de idempotência ou cabeçalhos (NFR3.9). O teste lê os eventos gravados e o log capturado.

## SD-4 — Integridade do ledger e dos modos (NFR1.1, NFR2.1)

- **Ledger.** Nenhum código da U2 escreve em tabela do `ledger` ou do `realexecution`. O apagamento do rascunho só remove o `bot`, e a cascata leva `bot_selection` e `bot_creation_fact`. Antes de apagar, uma consulta confere que não há ordem PAPER (`paper_order`) nem REAL (`real_order`) do bot. Se houver, o bot é marcado, não apagado (BR1.3).
- **Teste de igualdade.** `BotDeletionLedgerIntegrityIT` lê com `md5(string_agg(...))` as tabelas de lançamentos, ordens e posições, PAPER e REAL, antes e depois de: excluir 3 bots com histórico, desfazer 1 e apagar 1 rascunho. Os resumos têm de ser iguais.
- **Modos.** A marca guarda o `market`. O P&L lê `deletedAt` por bot dentro do próprio bloco e não cria total novo.

## SD-5 — Banco e permissões (NFR3.10)

- **Tabela.** `bot_deletion (bot_id uuid PK REFERENCES bot ON DELETE CASCADE, tenant_id, deleted_at, undo_deadline, state_before_deletion, market, actor_user_id)`, com `CHECK` nos enums e um índice por `tenant_id`.
- **Permissões.** O papel da aplicação recebe `SELECT`, `INSERT` e `DELETE`, sem `UPDATE`.
- **Privacidade.** O `countOwnerBots` e o `anonymizeOwnerBots` não juntam a marca, então continuam vendo todos os bots. A cascata leva a marca quando o fluxo da conta apaga o bot.
- **Teste.** `BotDeletionPrivacyIT` cobre a NFR3.10.

## Sources

- `nfr-requirements/security-requirements.md`; `nfr-design-questions.md` Q1 e Q2 [Q1, Q2].
- Código lido: `audit/api/RateLimitedAuditPublisher.java`, `audit/infra/MismatchAuditWriter.java`, `pnl/application/ReadRefusalAudit.java`, `pnl/web/PnlController.java` (o 404), `bots/infra/LockOrder.java`, `bots/web/BotWebErrors.java` e `bots/api/BotOwnerDataPort.java`.

## Assumptions & Open Questions

1. [assumption] A tolerância de 20 ms entre os p95 dos dois 404 é uma escolha deste estágio, feita para o teste não ser instável no runner da CI. A diferença esperada fica abaixo de 1 ms.
