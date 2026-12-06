# Rastreabilidade entre Units — intent `261201-bot-delete-discovery`

Data: 2026-12-05. Commit de referência: `9283e48`. Gerado a partir da saída de `aidlc engine sensor-traceability --stage build-and-test`, executado da raiz do projeto nesta etapa (código de saída 0, saída JSON de uma linha).

Fontes: a saída do sensor, que lê o `traceability.json` da Code Generation de cada Unit (`construction/<unit>/code-generation/traceability.json`, ao lado do `code-generation-plan.md`, do `code-summary.md` e do `unit-test-instructions.md` da Unit) e os requisitos e critérios de aceite do intent.

## Veredito

**FAIL** (`"pass": false`), só pela amostra da CoinGecko.

- **Execução atual (2026-12-06, depois da correção do registro da U2 pedida na CI Pipeline, Q3):** IDs avaliados **141**, cobertos **139**, descobertos **2**: `FR3.5` e `AC5.3.1`. `NFR3` e `NFR5` passaram a cobertos: o `traceability.json` da U2 aponta `NFR3.8` e `NFR5.7` para `apps/api/src/main/java/com/memetrade/bots/infra/BotRefusalAuditExecutor.java` (revisão da U2 READY, ponto de controle da U2 verificado com 79 specs).
- Execução anterior (2026-12-05, `9283e48`): cobertos 137, descobertos 4 (`FR3.5`, `AC5.3.1`, `NFR3`, `NFR5`). Motivo informado pelo sensor naquela execução (texto literal): `u2-bot-deletion: NFR3.8: target file does not exist: apps/api/src/main/java/com/memetrade/bots/infra/DeletionAuditExecutor.java; u2-bot-deletion: NFR5.7: target file does not exist: apps/api/src/main/java/com/memetrade/bots/infra/DeletionAuditExecutor.java`.
- Observação: a linha `BR1.6` do mesmo `traceability.json` da U2 ainda cita o nome antigo `DeletionAuditExecutor.java`; o sensor não a acusa (o FR é coberto pelas ACs) e ela ficou fora da correção aprovada.

## Elementos descobertos

| ID | Unit dona | O que falta | Diagnóstico | Etapa dona da correção |
|---|---|---|---|---|
| `AC5.3.1` | `u5-admin-filter` | o `traceability.json` da U5 marca `Deferred`: a amostra real da CoinGecko não foi gravada e o `CoinGeckoSampleFilterTest` está em `apps/api/src/test/pending/coingecko/`, fora da compilação | pendência conhecida e aceita na Code Generation; bloqueia os convites (TGT-COINGECKO na matriz) | deployment-execution (o fundador roda `bash scripts/record-coingecko-sample.sh` e comita a amostra com o teste) |
| `FR3.5` | `u5-admin-filter` | coberto por `AC5.3.1`, `AC5.3.2` e `AC5.3.3`; fica descoberto porque `AC5.3.1` não foi construído | consequência do item acima; `AC5.3.2` (alerta da U1) e `AC5.3.3` (métricas da U2) estão `N/A` com motivo | a mesma |
| `NFR3` (corrigido em 2026-12-06) | `u2-bot-deletion` (`NFR3.8`) | o alvo `apps/api/src/main/java/com/memetrade/bots/infra/DeletionAuditExecutor.java` não existia | a U3 renomeou o arquivo para `BotRefusalAuditExecutor.java` (`git mv`, Step 8 da U3) e o `traceability.json` da U2 não foi atualizado. O comportamento existe e está testado (`BotRefusalAuditExecutorTest`, `BotDeletionAuditLimitIT`, verdes no `ci` 47573254487); é defeito do registro, não falta de código | code-generation `u2-bot-deletion` (corrigir o alvo no `traceability.json`) |
| `NFR5` (corrigido em 2026-12-06) | `u2-bot-deletion` (`NFR5.7`) | o mesmo alvo inexistente | o mesmo diagnóstico; a métrica `bot_deletion_audit_failures` está em `BotRefusalAuditExecutor` e testada | a mesma |

## Cobertura por ID

| ID | Coberto | Por meio de | Unit(s) dona(s) | Arquivo alvo ou motivo |
|---|---|---|---|---|
| `FR1.1` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3`, `AC1.1.4`, `AC1.1.5` | pelas ACs | — |
| `FR1.2` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3`, `AC1.1.4`, `AC1.1.5` | pelas ACs | — |
| `FR1.3` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3` | pelas ACs | — |
| `FR1.4` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3` | pelas ACs | — |
| `FR1.5` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3`, `AC1.1.4`, `AC1.1.5`, `AC4.2.1`, `AC4.2.2`, `AC4.2.3`, `AC4.2.4` | pelas ACs | — |
| `FR2.1` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC1.3.5`, `AC1.3.6`, `AC1.3.7`, `AC4.2.1`, `AC4.2.2`, `AC4.2.3`, `AC4.2.4` | pelas ACs | — |
| `FR2.2` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC1.3.5`, `AC1.3.6`, `AC1.3.7` | pelas ACs | — |
| `FR2.3` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC1.3.5`, `AC1.3.6`, `AC1.3.7`, `AC4.2.1`, `AC4.2.2`, `AC4.2.3`, `AC4.2.4` | pelas ACs | — |
| `FR2.4` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC1.3.5`, `AC1.3.6`, `AC1.3.7`, `AC4.2.1`, `AC4.2.2`, `AC4.2.3`, `AC4.2.4` | pelas ACs | — |
| `FR2.5` | sim | `AC4.2.1`, `AC4.2.2`, `AC4.2.3`, `AC4.2.4` | pelas ACs | — |
| `FR2.6` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR2.7` | sim | `AC1.3.1`, `AC1.3.2`, `AC1.3.3`, `AC1.3.4`, `AC1.3.5`, `AC1.3.6`, `AC1.3.7` | pelas ACs | — |
| `FR2.8` | sim | `AC1.5.1`, `AC1.5.2` | pelas ACs | — |
| `FR3.1` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3`, `AC1.1.4`, `AC1.1.5` | pelas ACs | — |
| `FR3.2` | sim | `AC5.1.1`, `AC5.1.2` | pelas ACs | — |
| `FR3.4` | sim | `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `FR3.5` | **não** | `AC5.3.1`, `AC5.3.2`, `AC5.3.3` | pelas ACs | não construído: `AC5.3.1` |
| `FR3.3` | sim | `AC1.4.1`, `AC1.4.2`, `AC1.4.3`, `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `FR4.1` | sim | `AC1.1.1`, `AC1.1.2`, `AC1.1.3`, `AC1.1.4`, `AC1.1.5`, `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR4.2` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR4.3` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR4.4` | sim | `AC1.2.1`, `AC1.2.2`, `AC1.2.3`, `AC1.2.4`, `AC1.2.5` | pelas ACs | — |
| `FR5.1` | sim | `AC4.1.1`, `AC4.1.2`, `AC4.1.3`, `AC4.1.4`, `AC4.1.5` | pelas ACs | — |
| `FR5.2` | sim | `AC4.1.1`, `AC4.1.2`, `AC4.1.3`, `AC4.1.4`, `AC4.1.5` | pelas ACs | — |
| `FR5.3` | sim | `AC4.1.1`, `AC4.1.2`, `AC4.1.3`, `AC4.1.4`, `AC4.1.5` | pelas ACs | — |
| `FR6.1` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7` | pelas ACs | — |
| `FR6.2` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7` | pelas ACs | — |
| `FR6.3` | sim | `AC2.2.1`, `AC2.2.2`, `AC2.2.3` | pelas ACs | — |
| `FR6.4` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7`, `AC4.3.1`, `AC4.3.2`, `AC4.3.3` | pelas ACs | — |
| `FR6.5` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7`, `AC2.3.1`, `AC2.3.2`, `AC2.3.3`, `AC4.3.1`, `AC4.3.2`, `AC4.3.3` | pelas ACs | — |
| `FR6.10` | sim | `AC2.3.1`, `AC2.3.2`, `AC2.3.3`, `AC4.3.1`, `AC4.3.2`, `AC4.3.3` | pelas ACs | — |
| `FR6.6` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7`, `AC2.6.1`, `AC2.6.2` | pelas ACs | — |
| `FR6.7` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7`, `AC2.2.1`, `AC2.2.2`, `AC2.2.3` | pelas ACs | — |
| `FR6.11` | sim | `AC3.2.1`, `AC3.2.2` | pelas ACs | — |
| `FR6.8` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7` | pelas ACs | — |
| `FR6.9` | sim | `AC2.1.1`, `AC2.1.2`, `AC2.1.3`, `AC2.1.4`, `AC2.1.5`, `AC2.1.6`, `AC2.1.7` | pelas ACs | — |
| `FR7.1` | sim | `AC2.4.1`, `AC2.4.2`, `AC2.4.3`, `AC2.4.4`, `AC2.4.5`, `AC2.4.6` | pelas ACs | — |
| `FR7.2` | sim | `AC2.4.1`, `AC2.4.2`, `AC2.4.3`, `AC2.4.4`, `AC2.4.5`, `AC2.4.6` | pelas ACs | — |
| `FR7.3` | sim | `AC2.4.1`, `AC2.4.2`, `AC2.4.3`, `AC2.4.4`, `AC2.4.5`, `AC2.4.6` | pelas ACs | — |
| `FR7.4` | sim | `AC2.4.1`, `AC2.4.2`, `AC2.4.3`, `AC2.4.4`, `AC2.4.5`, `AC2.4.6` | pelas ACs | — |
| `FR7.5` | sim | `AC2.4.1`, `AC2.4.2`, `AC2.4.3`, `AC2.4.4`, `AC2.4.5`, `AC2.4.6` | pelas ACs | — |
| `FR8.1` | sim | `AC3.1.1`, `AC3.1.2`, `AC3.1.3`, `AC3.1.4`, `AC4.3.1`, `AC4.3.2`, `AC4.3.3` | pelas ACs | — |
| `FR8.2` | sim | `AC3.1.1`, `AC3.1.2`, `AC3.1.3`, `AC3.1.4` | pelas ACs | — |
| `FR8.3` | sim | `AC3.1.1`, `AC3.1.2`, `AC3.1.3`, `AC3.1.4`, `AC4.3.1`, `AC4.3.2`, `AC4.3.3` | pelas ACs | — |
| `FR8.4` | sim | `AC3.1.1`, `AC3.1.2`, `AC3.1.3`, `AC3.1.4` | pelas ACs | — |
| `FR9.1` | sim | `AC2.5.1`, `AC2.5.2`, `AC2.5.3` | pelas ACs | — |
| `FR9.2` | sim | `AC2.5.1`, `AC2.5.2`, `AC2.5.3` | pelas ACs | — |
| `FR9.3` | sim | `AC2.5.1`, `AC2.5.2`, `AC2.5.3` | pelas ACs | — |
| `FR10.1` | sim | `AC5.1.1`, `AC5.1.2` | pelas ACs | — |
| `FR10.2` | sim | `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `FR10.5` | sim | `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `FR10.6` | sim | `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `FR10.3` | sim | `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `FR10.4` | sim | `AC5.2.1`, `AC5.2.2`, `AC5.2.3`, `AC5.2.4`, `AC5.2.5` | pelas ACs | — |
| `NFR1` | sim | 3 IDs `NFR1.y` das Units | `u2-bot-deletion`, `u4-real-close-delete`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR2` | sim | 7 IDs `NFR2.y` das Units | `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR3` | **não** | 57 IDs `NFR3.y` das Units | `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit — não construído: `u2-bot-deletion: NFR3.8` |
| `NFR4` | sim | 64 IDs `NFR4.y` das Units | `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit — N/A: `NFR4.8` |
| `NFR5` | **não** | 37 IDs `NFR5.y` das Units | `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit — não construído: `u2-bot-deletion: NFR5.7`; N/A: `NFR5.1`, `NFR5.2`, `NFR5.6` |
| `NFR11` | sim | 3 IDs `NFR11.y` das Units | `u1-discovery-paper`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR6` | sim | 3 IDs `NFR6.y` das Units | `u1-discovery-paper`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR7` | sim | 4 IDs `NFR7.y` das Units | `u1-discovery-paper`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR8` | sim | 4 IDs `NFR8.y` das Units | `u1-discovery-paper`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR9` | sim | 2 IDs `NFR9.y` das Units | `u1-discovery-paper`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit |
| `NFR10` | sim | 16 IDs `NFR10.y` das Units | `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete`, `u5-admin-filter` | alvos por ID no `traceability.json` de cada Unit — N/A: `NFR10.3` |
| `AC1.1.1` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/SelectionStep.tsx` |
| `AC1.1.2` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/domain/SelectionValidator.java` |
| `AC1.1.3` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/BotFilterPanel.tsx` |
| `AC1.1.4` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/SelectionStep.tsx` |
| `AC1.1.5` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/infra/JdbcBotCreationFacts.java` |
| `AC1.2.1` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/BotFilterPanel.tsx` |
| `AC1.2.2` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/LastCycleTokens.tsx` |
| `AC1.2.3` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/messages.ts` |
| `AC1.2.4` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/messages.ts` |
| `AC1.2.5` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/LastCycleTokens.tsx` |
| `AC1.3.1` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/decision/domain/DiscoverySelection.java` |
| `AC1.3.2` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/decision/domain/DiscoverySelection.java` |
| `AC1.3.3` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/decision/domain/DiscoverySelection.java` |
| `AC1.3.4` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/worker/CycleRunner.java` |
| `AC1.3.5` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/decision/infra/CycleSelectionRecordRepository.java` |
| `AC1.3.6` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/infra/DiscoveryMetrics.java` |
| `AC1.3.7` | sim | — | `u1-discovery-paper` | `scripts/load/u5-discovery.mjs` |
| `AC1.4.1` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/EditSelectionDialog.tsx` |
| `AC1.4.2` | sim | — | `u1-discovery-paper` | `apps/web/src/features/bots/EditSelectionDialog.tsx` |
| `AC1.4.3` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/worker/DiscoverySelectionReader.java` |
| `AC1.5.1` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/worker/CycleRunner.java` |
| `AC1.5.2` | sim | — | `u1-discovery-paper` | `apps/api/src/main/java/com/memetrade/bots/worker/CycleRunner.java` |
| `AC2.1.1` | sim | — | `u2-bot-deletion` | `apps/web/src/features/bots/DeleteBotDialog.tsx` |
| `AC2.1.2` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionServiceIT.java` |
| `AC2.1.3` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionLedgerIntegrityIT.java` |
| `AC2.1.4` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/web/BotDeletionCommandsIT.java` |
| `AC2.1.5` | sim | — | `u2-bot-deletion` | `apps/web/src/features/bots/BotDetail.tsx` |
| `AC2.1.6` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionPrivacyIT.java` |
| `AC2.1.7` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionServiceIT.java` |
| `AC2.2.1` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/domain/BotDeletionPolicy.java` |
| `AC2.2.2` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionServiceIT.java` |
| `AC2.2.3` | sim | — | `u2-bot-deletion` | `apps/web/src/features/bots/DeleteBotDialog.tsx` |
| `AC2.3.1` | sim | — | `u2-bot-deletion`, `u4-real-close-delete` | `apps/api/src/main/java/com/memetrade/bots/domain/BotDeletionPolicy.java`; `apps/api/src/main/java/com/memetrade/bots/application/BotDeletionService.java` |
| `AC2.3.2` | sim | — | `u2-bot-deletion`, `u4-real-close-delete` | `apps/web/src/features/bots/DeleteBotDialog.tsx`; `apps/web/src/features/bots/DeleteBotDialog.tsx` |
| `AC2.3.3` | sim | — | `u4-real-close-delete` | `apps/web/src/features/bots/RealCloseDialog.tsx` |
| `AC2.4.1` | sim | — | `u2-bot-deletion` | `apps/web/src/features/bots/UndoToast.tsx` |
| `AC2.4.2` | sim | — | `u2-bot-deletion` | `apps/web/src/features/bots/UndoToast.tsx` |
| `AC2.4.3` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/application/BotDeletionService.java` |
| `AC2.4.4` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/domain/BotDeletionPolicy.java` |
| `AC2.4.5` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/application/BotDeletionService.java` |
| `AC2.4.6` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionServiceIT.java` |
| `AC2.5.1` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/web/BotDeletionControllerIT.java` |
| `AC2.5.2` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/web/DeletionNotFound.java` |
| `AC2.5.3` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/application/BotDeletionService.java` |
| `AC2.6.1` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/application/BotDeletionRaceIT.java` |
| `AC2.6.2` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/worker/CycleRunner.java` |
| `AC3.1.1` | sim | — | `u2-bot-deletion` | `apps/web/src/features/pnl/PnlDeletedRow.tsx` |
| `AC3.1.2` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/pnl/BotDeletionPnlIT.java` |
| `AC3.1.3` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/pnl/BotDeletionPnlIT.java` |
| `AC3.1.4` | sim | — | `u2-bot-deletion` | `apps/web/src/features/pnl/PnlDeletedRow.tsx` |
| `AC3.2.1` | sim | — | `u2-bot-deletion` | `apps/api/src/test/java/com/memetrade/bots/web/BotDeletionReadsIT.java` |
| `AC3.2.2` | sim | — | `u2-bot-deletion` | `apps/api/src/main/java/com/memetrade/bots/application/BotQueries.java` |
| `AC4.1.1` | sim | — | `u3-real-discovery` | `apps/web/src/features/bots/RealDiscoveryAcceptance.tsx` |
| `AC4.1.2` | sim | — | `u3-real-discovery` | `apps/api/src/main/java/com/memetrade/bots/application/BotCommandService.java` |
| `AC4.1.3` | sim | — | `u3-real-discovery` | `apps/web/src/features/bots/EditSelectionDialog.tsx` |
| `AC4.1.4` | sim | — | `u3-real-discovery` | `apps/api/src/main/java/com/memetrade/bots/domain/RealDiscoveryAcceptancePolicy.java` |
| `AC4.1.5` | sim | — | `u3-real-discovery` | `apps/api/src/main/java/com/memetrade/bots/infra/JdbcRealDiscoveryAcceptanceRepository.java` |
| `AC4.2.1` | sim | — | `u3-real-discovery` | `apps/api/src/main/java/com/memetrade/bots/worker/DiscoverySelectionReader.java` |
| `AC4.2.2` | sim | — | `u3-real-discovery` | `apps/api/src/main/java/com/memetrade/marketdata/infra/JdbcMarketListingQuery.java` |
| `AC4.2.3` | sim | — | `u3-real-discovery` | `apps/api/src/test/java/com/memetrade/bots/application/RealDiscoveryBuyThroughBarrierIT.java` |
| `AC4.2.4` | sim | — | `u3-real-discovery` | `apps/api/src/test/java/com/memetrade/bots/worker/DiscoveryRealRulesIT.java` |
| `AC4.3.1` | sim | — | `u4-real-close-delete` | `apps/api/src/main/java/com/memetrade/bots/domain/BotDeletionPolicy.java` |
| `AC4.3.2` | sim | — | `u4-real-close-delete` | `apps/web/src/features/bots/DeleteBotDialog.tsx` |
| `AC4.3.3` | sim | — | `u4-real-close-delete` | `apps/api/src/test/java/com/memetrade/bots/web/RealBotDeletionLedgerIT.java` |
| `AC5.1.1` | sim | — | `u5-admin-filter` | `apps/admin/src/features/default-filter/DefaultFilterPage.tsx` |
| `AC5.1.2` | sim | — | `u5-admin-filter` | `apps/api/src/main/java/com/memetrade/discovery/infra/JdbcDefaultFilterRepository.java` |
| `AC5.2.1` | sim | — | `u5-admin-filter` | `apps/api/src/main/java/com/memetrade/administration/web/AdminDiscoveryController.java` |
| `AC5.2.2` | sim | — | `u5-admin-filter` | `apps/api/src/main/java/com/memetrade/discovery/domain/DefaultFilterPolicy.java` |
| `AC5.2.3` | sim | — | `u5-admin-filter` | `apps/admin/src/features/default-filter/DefaultFilterPage.tsx` |
| `AC5.2.4` | sim | — | `u5-admin-filter` | `apps/api/src/main/java/com/memetrade/riskassessment/infra/JdbcRiskBandLimits.java` |
| `AC5.2.5` | sim | — | `u5-admin-filter` | `apps/admin/src/features/default-filter/DefaultFilterPage.tsx` |
| `AC5.3.1` | **não** | — | `u5-admin-filter` | nenhum (Deferred na U5) |
| `AC5.3.2` | sim | — | `u5-admin-filter` | N/A: entregue pela U1 (alerta DiscoveryBotStarved em infra/observability/discovery-alerts.yml); a U5 não muda |
| `AC5.3.3` | sim | — | `u5-admin-filter` | N/A: entregue pela U2 (métricas de exclusão, desfazer e recusa); a U5 não muda |
| `AC5.4.1` | sim | — | `u5-admin-filter` | `apps/api/src/main/java/com/memetrade/administration/domain/BetaGoalsCalculator.java` |
| `AC5.4.2` | sim | — | `u5-admin-filter` | `apps/api/src/main/java/com/memetrade/administration/domain/BetaGoalsCalculator.java` |

## Itens marcados `N/A` pelas Units

| ID | Unit | Motivo registrado |
|---|---|---|
| `AC5.3.2` | `u5-admin-filter` | entregue pela U1 (alerta `DiscoveryBotStarved` em `infra/observability/discovery-alerts.yml`); a U5 não muda |
| `AC5.3.3` | `u5-admin-filter` | entregue pela U2 (métricas de exclusão, desfazer e recusa); a U5 não muda |
| `NFR4.8` (em `NFR4`) | `u5-admin-filter` | sem cenário novo no `load-test` por decisão (Q1 das NFR); nada de código |
| `NFR5.1`, `NFR5.2`, `NFR5.6` (em `NFR5`) | `u5-admin-filter` | alerta da U1 e métricas da U2 não mudam; nenhuma métrica nem alerta novo; nenhum SLO novo |
| `NFR10.3` (em `NFR10`) | `u5-admin-filter` | o caminho `FILTER_UNAVAILABLE` do ciclo (U1) não muda |

## Achados para o portão de aprovação

1. `FR3.5` e `AC5.3.1` continuam descobertos até a amostra da CoinGecko entrar; isso já bloqueia os convites.
2. `NFR3` e `NFR5` só estão descobertos por um caminho velho no `traceability.json` da U2. A correção é trocar o alvo de `NFR3.8` e `NFR5.7` para `apps/api/src/main/java/com/memetrade/bots/infra/BotRefusalAuditExecutor.java` e rodar o sensor de novo; esta etapa não alterou o registro da Code Generation.
