# Desenho de confiabilidade — U2 `u2-bot-deletion`

Base: `nfr-requirements/reliability-requirements.md` (NFR10.1 a NFR10.6) e `functional-design/rules.md` (BR1.7, BR2.2 a BR2.4, BR3.1 a BR3.4, BR4.3, BR4.4).

## RD-1 — Transação e idempotência (NFR10.1, NFR10.2)

Ordem dentro do `BotDeletionService` (no `bots.application`), numa `TransactionTemplate` READ COMMITTED:

1. **Resposta guardada.** Consulta a `Idempotency-Key` no `IdempotencyGuard` existente, fora da transação. Se há resposta de sucesso guardada para a mesma pessoa, a rota e o mesmo corpo, devolve a resposta e para.
2. **Transação.** Começa a transação e executa:
   - busca o bot da pessoa sem trava (404 vai para o SD-2);
   - se já tem marca, responde `MARKED` com o prazo existente, sem gravar e sem guardar a chave (BR2.3);
   - trava com `lockBotNoWait` (409 se falhar) e confere `If-Match`;
   - reserva a chave na mesma transação;
   - aplica as regras e grava a marca ou o apagamento, o evento de efeito no outbox e a resposta sob a chave.
3. **Commit.** Depois do commit, conta a métrica (NFR10.6). Se a contagem lançar exceção, ela é capturada e vai para o log WARN, sem efeito na resposta.
4. **Recusa ou conflito.** Uma `BotRuleViolation` desfaz a transação inteira, inclusive a reserva da chave. No `catch`, o serviço entrega a auditoria da recusa ao executor e conta a métrica (BR1.6, BR1.7).

O desfazer segue a mesma ordem. Um bot sem marca responde 200 sem efeito, sem guardar a chave (BR3.4).

**Teste de falha injetada.** `BotDeletionAtomicityIT` usa um `AuditPublisher` que lança erro depois da marca. Confere que não há marca, que a versão não mudou, que não há evento e que a chave ficou livre.

## RD-2 — Disputa com comandos e ciclo (NFR10.3)

- **Comandos.** O `lockBot` atual (passo `BOT`) é mantido. Sob a trava, o comando lê a marca. A exclusão usa `NOWAIT`: quem chega com o bot travado recebe 409 na hora. Um comando que esperava a trava da exclusão a obtém depois do commit, vê a marca e responde 409 (BR4.3).
- **Ciclo.**
  - O `SlotDispatcher` não escolhe bots marcados.
  - O `CycleRunner`, ao travar o bot no começo do ciclo, lê a marca. Com marca, encerra o ciclo sem decisão, sem ordem e sem linha de `bot_cycle`, registra `CYCLE_SKIPPED_DELETED` e conta `bot_cycles_skipped_deleted` (BR4.4).
  - Enquanto o ciclo segura a trava, a exclusão recebe 409.
- **Teste.** `BotDeletionRaceIT` roda 50 vezes, com duas threads e uma barreira, a exclusão contra a ativação e a exclusão contra o ciclo. Em cada rodada, exatamente um vence, e nenhum bot marcado tem ordem nova.

## RD-3 — Janela do desfazer (NFR10.4)

- **Prazo.** `undoDeadline = clock.instant() + 15 s`, gravado na marca. O desfazer compara `clock.instant()` com o valor gravado, nunca com um prazo recalculado.
- **Configuração.** O prazo vem de `memetrade.bots.deletion.undo-window` (padrão `PT15S`), com o `RuntimeSettingsGuard` exigindo entre 10 s e 30 s.
- **Testes.** Com `MutableClock`: aceito em +15 s exatos, recusado em +15,001 s.

## RD-4 — Migração (NFR10.5)

- **Arquivo.** Migração nova `0032-bot-deletion.sql`, com changesets e rollback:
  - (1) tabela `bot_deletion` com `CHECK`;
  - (2) índice por `tenant_id`;
  - (3) `GRANT SELECT, INSERT, DELETE` ao papel da aplicação.
- **Teste da migração.** `Migration0032IT` aplica, desfaz e aplica de novo numa base com bots e ordens, e confere que nenhuma linha de `bot` muda.
- **Contagens.** Os ITs que contam changesets (`AnonymizationMigrationIT`, `Migration0026IT`) somam os 3 novos.

## RD-5 — Degradação

- **Auditoria limitada indisponível.** Pool cheio ou banco lento: o evento se perde e é contado (SD-3). A exclusão segue.
- **Leitura das posições PAPER falha.** A exclusão de um bot PAPER `STOPPED` responde 503 `BOT_TECHNICAL_FAILURE` ("tente de novo"), sem marca. É um erro técnico e nunca é tratado como "sem posição".

## Sources

- `nfr-requirements/reliability-requirements.md`; `functional-design/rules.md`; `functional-design-questions.md` (Q2, Q4 do Functional Design).
- Código lido: `bots/application/BotCommandService.java` (`auditRefusal`, idempotência), `bots/infra/LockOrder.java`, `bots/worker/CycleRunner.java`.

## Assumptions & Open Questions

1. [assumption] O número da migração (`0032`) é o próximo livre hoje. A Geração de Código confirma o número no momento de escrever.
