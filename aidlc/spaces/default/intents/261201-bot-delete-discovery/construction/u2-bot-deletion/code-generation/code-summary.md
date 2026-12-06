# Resumo do código — U2 `u2-bot-deletion`

Data: 2026-12-03. Plano aprovado, Steps 1 a 25 feitos pelo desenvolvedor e Step 26 (estes registros) pelo orquestrador. Não houve commit. O Testing Contract é `custom` (sha256:a5a77179…).

## O que foi construído

- **Domínio:**
  - `BotDeletionPolicy` (pura, relógio por parâmetro) decide `MARKED`, `HARD_DELETED` ou a recusa (`DeletionRefusal`), e calcula o `DeletionKind` mostrado na lista e na tela.
  - As regras BR1.2 a BR1.5, BR2.3 e BR3.1 ficam nela.
- **Banco:**
  - Migração `0032-bot-deletion.sql`: tabela `bot_deletion` com PK `bot_id` e cascata, `CHECK` dos enums, índice por tenant e `GRANT SELECT, INSERT, DELETE`, com rollback.
  - A ordem do master mudou e as contagens de changesets dos ITs de migração foram atualizadas.
- **Serviço:**
  - `BotDeletionService` segue a ordem RD-1: resposta guardada (`IdempotencyGuard.stored`, novo), busca, `LockOrder.lockBotNoWait`, `If-Match`, reserva da chave, regras, gravação, eventos no outbox e métrica depois do commit.
  - Recusas e conflitos desfazem tudo e não guardam a chave.
  - `JdbcBotDeletionRepository` cuida da marca, da existência de ordens e do apagamento.
- **Auditoria:**
  - `RateLimitedAuditPublisher` ganha a raia (`Lane`) e o `MismatchAuditWriter` um `Semaphore(1)` na raia `REFUSAL`.
  - O `ReadRefusalAudit` usa `REFUSAL`.
  - `DeletionAuditExecutor`: 1 thread, fila de 64, descarte depois de 1 s de espera e prazo de 200 ms, para `TENANT_MISMATCH`, `BOT_DELETE_REFUSED` e `BOT_UNDO_REFUSED`.
- **Consulta de dono:**
  - `bots.api.BotOwnership` substitui `pnl.api.BotDirectory.ownedByAnotherTenant`.
  - O 404 de excluir e de desfazer fica em `bots.web.DeletionNotFound` (consulta nos dois casos, escrita no executor).
  - ArchUnit: os chamadores permitidos são `PnlController` e `DeletionNotFound`; nova regra para o `pnl` só alcançar `BotOwnership`.
- **Rotas:**
  - `DELETE /api/v1/bots/{botId}` e `POST /api/v1/bots/{botId}/deletion/undo`, com os códigos `BOT_DELETE_NOT_ALLOWED`, `REAL_DELETE_NOT_AVAILABLE` e `UNDO_WINDOW_EXPIRED` e o schema `BotDeletionRefusedProblem` (`reason`, `state`, `openPositions`).
  - CORS com `DELETE` em `/api/v1/bots/*`.
  - `route-registry.yml` atualizado.
- **Leituras, comandos e ciclo:**
  - A lista e as contagens da pessoa ignoram os marcados (`JdbcBotRepository.NOT_DELETED`).
  - A leitura pelo id de um bot marcado dá 404 sem auditoria.
  - Os comandos respondem 409 `BOT_CONFLICT`.
  - O `CycleRunner` pula o ciclo de um bot marcado.
  - O campo `deletionKind` aparece na lista e no detalhe.
- **P&L:**
  - `BotEntry.deletedAt`; linhas por bot com `deletedAt` e `linkable`.
  - O excluído sem resultado é omitido.
  - Os totais não mudam.
- **Métricas e logs:**
  - `BotDeletionMetrics` (API): `bot_deletions`, `bot_deletion_undos`, `bot_deletion_refusals`, `bot_deletion_audit_failures`.
  - `DeletedBotCycleMetrics` (worker): `bot_cycles_skipped_deleted`.
  - Linhas de log do OD-2.
- **Contrato:** `openapi-guest.yaml` regenerado (`-Dopenapi.write=true`), `schema.d.ts` gerado e `check:api` verde.
- **Telas:**
  - `DeleteBotDialog` (M5, com as variantes).
  - `UndoToast` (M7).
  - `PnlDeletedRow` (M8).
  - `BotNotFound` (M11).
  - "Excluir" na lista e na tela do bot.
- **Ponta a ponta:** `apps/web/e2e/zz-bot-deletion/bot-deletion.spec.ts` (5 testes).
- **Carga:**
  - `scripts/load/bot-deletion-seed.mjs` marca pelo menos 30% dos bots de cada pessoa pela rota real, nos cenários `pnl-by-mode` e `u5`.
  - O cenário para se ficar abaixo disso.
- **Runbook:** `docs/runbooks/bot-deletion.md` (métricas, rollback, consulta obrigatória no smoke e portão com dois runs do `load-test`).

A lista completa de arquivos está em `source-manifest.json` (120 caminhos, nenhum apagado).

## Ordem dos testes (contrato `custom`)

Os testes das regras de exclusão, da privacidade e do P&L do bot excluído foram escritos antes do código e vistos falhar:

- **Step 3:** `BotDeletionPolicyTest` não compilava (`cannot find symbol BotDeletionPolicy`, `DeletionFacts`, `DeletionOutcome`, `DeletionRefusal`). Depois do Step 4: 25/25.
- **Step 6:** `BotDeletionServiceIT` e `BotDeletionPrivacyIT` não compilavam (`BotDeletionService`, `BotDeletionRefused`, `UndoWindowExpired`). Depois do Step 7: 22 e 4 verdes.
- **Step 15:** `BotDeletionPnlIT` deu 6 testes, 1 falha e 3 erros (`deletedAt` e `linkable` ausentes; excluído sem ordem ainda listado). Os 2 de invariantes já passavam. Depois do Step 16: 6/6.

As outras camadas foram testadas depois de implementadas.

## Testes executados

**Unitários (Surefire), todos verdes:**

- `RuntimeSettingsGuard*Test`: 13, sendo 6 novos.
- `BotDeletionPolicyTest`: 25.
- `DeletionAuditExecutorTest`: 7.
- `MismatchAuditWriterLaneTest`: 5.
- `DeletionNotFoundTest`: 3.
- `CycleSkipsDeletedBotTest`: 3.
- `BotDeletionMetricsTest`: 5.
- `BotDeletionServiceObservabilityTest`: 4.
- `GuestOpenApiContractTest`: 19.
- `RouteRegistryTest`: 9.
- `GuestCorsPolicyTest`: 13.
- `U5ContractsTest`: 3.
- Todos os `*ArchitectureTest`.
- Rodada larga de `pnl.**.*Test` e `bots.**.*Test`: zero falhas.
- `spotless:check` limpo.

**Integração (Failsafe), todos verdes:**

- Migração e auditoria: `Migration0032IT` 5, `AnonymizationMigrationIT` 6, `Migration0026IT` 3, `AuditLanesIT` 1, `BotDeletionAuditLimitIT` 4, `ReadRefusalAuditLimitIT` 3, `ReconciliationAuditLimitIT` 6.
- Rotas e 404: `BotDeletionControllerIT` 9, `BotDeletionNotFoundTimingIT` 1 (p95 de 25,6 ms contra 26,0 ms), `BotDeletionReadsIT` 4, `BotDeletionCommandsIT` 3, `BotDeletionPlanIT` 2 (anti-join pela chave).
- Serviço: `BotDeletionServiceIT` 22, `BotDeletionPrivacyIT` 4, `BotDeletionRaceIT` 2 (50 rodadas cada), `BotDeletionLockIT` 2, `BotDeletionAtomicityIT` 2, `BotDeletionTimingIT` 1 (p95 de 17,6 ms e 14,8 ms).
- P&L e ledger: `BotDeletionPnlIT` 6, `BotDeletionLedgerIntegrityIT` 2.
- Regressão: `ActiveDispatchIT`, `SelectionControllerIT`, `BotRoutesIT`, `CycleIT`, `DiscoveryCycleIT`, `RecordedSwapCycleIT`, `BotCommandsIT`, `PnlByModeMarketRouteIT`, `AnonymizationNoWalletLeftIT`, `DatabaseRolesIT`, `U2DatabaseRolesIT`, `MigrationsIT`, `BotListMarketIT`, `DashboardStreamIT`, `BotSchemaIT`, `PnlReadsDoNotBlockCycleIT`, `BotDirectoryOwnedByAnotherTenantIT`, `BotNotFoundTimingParityIT`, `BotPnlLinesTenantIT`, `PnlCompareEqualsByModeIT`, `BotPnlLinesSumIT` e `PnlRangeBoundaryIT`.

**App web:**

- `typecheck`, `lint`, Prettier e `check:api` limpos.
- `jest --coverage` completo: 95 suítes, 1.074 testes, **94,31% de linhas** (arquivos novos entre 93% e 100%).

**Carga (`node --test`):** 33/33 nos dois arquivos da U2 e 121/121 em `scripts/load/*.test.mjs`.

## Testes escritos e não executados

- **`apps/web/e2e/zz-bot-deletion/bot-deletion.spec.ts`:** só listado pelo Playwright (5 testes). Ele roda pelo `bash scripts/verify.sh`, e a pasta precisa ser acrescentada pelo responsável depois de `e2e/zz-discovery-paper`.
- **`./mvnw verify` completo do backend, com JaCoCo e o piso de 80%:** não rodou, porque morre por memória nesta máquina. As execuções parciais usaram `-Djacoco.skip=true`, sem mudar limite nem exclusão. O piso do backend será conferido no run `ci` do commit.
- **Workflow `load-test` (`pnl-by-mode` e `u5`):** não rodou; só os testes da semente. É exigido verde no mesmo SHA antes da implantação.

## Desvios do plano

1. **Raias no `RateLimitedAuditPublisher`:** o método de 3 argumentos continua abstrato, e o de 4 argumentos (com a raia) é `default`. É o contrário do plano, para que as lambdas dos testes existentes continuem compilando. O `MismatchAuditWriter` implementa os dois.
2. **`IdempotencyGuard.stored(request)`:** método `default` novo, para devolver a resposta guardada antes de ler o bot.
3. **`BotRuleViolation.Code.CONFLICT`:** acrescentado, porque não existia. Vira 409 `BOT_CONFLICT`.
4. **Código do 404:** é o `NOT_FOUND` existente, com o corpo do id desconhecido. Não foi criado um código `BOT_NOT_FOUND`.
5. **Resposta da exclusão:** fica em `bots.application.DeletionResultView` (schema `DeletionResult`). As recusas usam o schema próprio `BotDeletionRefusedProblem`, e o `Problem` compartilhado não muda.
6. **ArchUnit por classe:** a regra lista `PnlController` e `DeletionNotFound` como chamadores permitidos, não métodos. A lógica do 404 fica em `DeletionNotFound` para o `BotController` continuar sob a regra que proíbe a seleção de consultar outra conta.
7. **Contagens:** `countByState(scope)`, da pessoa, ignora os marcados. O `countByState()` global do admin não mudou. A contagem de quem usa o filtro padrão (C8) ainda não existe no código: é da U5, que deve usar `JdbcBotRepository.NOT_DELETED`.
8. **P&L:**
   - Em `/bots/{botId}/pnl/lines`, `deletedAt` e `linkable` ficam no nível da página.
   - Um bot REAL excluído sem realizado, taxas, não realizado nem rateio conta como "sem resultado".
   - No PAPER, a omissão vale para a janela pedida: numa RANGE sem fills do bot excluído, a linha some.
9. **`BotDeletionRaceIT` contra o ciclo:** o `CycleRunner` não existe no contexto da API, então o lado do ciclo é simulado com a mesma trava e a mesma leitura da marca. O pulo real está em `CycleSkipsDeletedBotTest`.
10. **`Migration0032IT`:** o histórico da base é feito de linhas de `bot` e `bot_cycle`, não de ordens do ledger.
11. **Tela M11:** o texto do link de volta é "Ver meus bots", como no mockup. O `BotDetail.test` foi atualizado.
12. **"Parar o bot":** na lista, o botão do diálogo de recusa chama o comando de parar direto, sem confirmação. Na tela do bot, abre a confirmação que já existe.
13. **Carga:** no `u5`, 2 bots novos excluídos por pessoa (40%); no `pnl-by-mode`, 4 de 12 (33%).
14. **Processo:** o desenvolvedor aplicou a mudança do `JdbcBotRepository.java` por um script `python3`, contra a regra de editar arquivos só pelas ferramentas de arquivo. O conteúdo foi conferido e os testes passam.

## Pendências

- **Do responsável:** acrescentar `e2e/zz-bot-deletion` ao `scripts/verify.sh`, depois de `e2e/zz-discovery-paper`.
- **Rollback (runbook, seção 4):** um bot excluído e reativado na versão anterior das imagens fica, depois da volta da U2, sem ciclo, mas responde 409 a todo comando, e a pessoa não consegue pará-lo pela tela. Esse caso vai ao fundador como incidente, pela consulta obrigatória no smoke.
- **Herdadas da revisão do Infrastructure Design:**
  - o portão de implantação pede dois runs do `load-test` (`pnl-by-mode` e `u5`), conforme o runbook;
  - as métricas só chegam ao CloudWatch pelo Observability Setup.

**Correção do registro (CI Pipeline, Q3, 2026-12-05):** no `traceability.json`, o alvo de `NFR3.8` e `NFR5.7` passou de `bots/infra/DeletionAuditExecutor.java`, renomeado pela U3, para `bots/infra/BotRefusalAuditExecutor.java`, que faz o mesmo papel; sem mudança de código nem de teste, e o `sensor-traceability` de build-and-test deixou de apontar `NFR3` e `NFR5` como descobertos.
