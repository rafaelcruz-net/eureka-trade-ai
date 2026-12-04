## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T15:33:56Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/code-generation/source-manifest.json > writes | O manifesto lista `apps/api/src/main/java/com/memetrade/bots/infra/DeletionAuditExecutor.java` e `apps/api/src/test/java/com/memetrade/bots/infra/DeletionAuditExecutorTest.java`, que já não existem no disco (foram renomeados por `git mv` para `BotRefusalAuditExecutor` e `BotRefusalAuditExecutorTest`, que também constam). Os dois caminhos antigos são entradas de escrita que apontam para arquivos removidos. Todos os demais caminhos reivindicados existem e pertencem à Unit; nenhum arquivo alterado ficou fora do manifesto. | Registrar os dois caminhos antigos como remoções (ou tirá-los de `writes`), para o manifesto refletir a árvore. | New |
| R-02 | Minor | apps/api/src/test/java/com/memetrade/contract/GuestOpenApiContractTest.java > lista `unified` do teste de separação REAL/PAPER (c1/c2) | Para acomodar a nova resposta 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`, três rotas inteiras (`/api/v1/bots/{botId}/draft`, `/selection` e `/commands/{command}`) entram na lista que fica isenta da varredura "o item do caminho não contém REAL". A isenção cobre o item inteiro, então um vazamento futuro da palavra REAL em qualquer outro trecho dessas três rotas deixa de ser detectado. O teste novo `c3...` confere só o `realDiscoveryAccepted` e o 422. | Estreitar a varredura (por exemplo, ignorar só a descrição do 422 dessas rotas) ou registrar a isenção como decisão consciente do responsável. Não bloqueia. | New |
| R-03 | Minor | apps/api/src/main/java/com/memetrade/bots/application/BotCommandService.java > validate (curto-circuito de `VALIDATED`) | O passo 3 de um rascunho já `VALIDATED` devolve o bot antes de consultar a política de aceite. Hoje é seguro, porque nenhum bot REAL em descoberta chega a `VALIDATED` sem ter gravado um aceite (a recusa da U1 impedia a descoberta no REAL, e a U3 grava o aceite na mesma transação da validação) e a edição de seleção exige novo aceite. A garantia depende dessa ordem histórica e é reforçada só pelo `requireRecordedAcceptance` no start/resume. | Sem ação obrigatória. Opcional: um teste que prove que um REAL em descoberta `VALIDATED` sem linha de aceite (semeado direto no banco) é recusado no start com `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`, fixando a defesa da BR1.9. | New |
| R-04 | Minor | (execução) cobertura de 80% e suíte completa | Não rodei o `mvnw verify` completo com JaCoCo, nem o spec `zz-real-discovery` pelo `verify.sh` (ele ainda não está na lista, por decisão do responsável). A cobertura de 80% fica sem execução própria neste review. Os comandos desta Unit rodaram e passaram (ver abaixo). | O responsável confere o piso de 80% e o e2e no run `ci` do commit da Unit. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Backend unit (`RealDiscoveryAcceptancePolicyTest,RealDiscoverySelectionReaderTest,BotRefusalAuditExecutorTest,RealDiscoveryAcceptanceMetricsTest,BotDeletionMetricsTest,GuestOpenApiContractTest,*ArchitectureTest`) | PASS, exit 0 | Política do aceite, leitura em passos, auditoria limitada, contrato OpenAPI e ArchUnit (inclusive `ONLY_SELECTION_READER_READS_BLOCKED_MINTS` e a prova de que um segundo chamador quebra a regra) verdes. Os ERROR de log vistos são de testes que forçam fila cheia e prazo estourado. |
| Backend integration (`RealDiscovery*IT,CandidatesExcludedMintsIT,CycleSelectionRecordCompatibilityIT,PaperDiscoveryIgnoresBlockListIT,Migration0033IT,AuditLanesIT,AnonymizationMigrationIT,Migration0026IT` via `verify`) | PASS, exit 0; relatórios do failsafe sem falhas (por exemplo `RealDiscoveryAcceptanceIT` 13, `Migration0033IT` 7, `CandidatesExcludedMintsIT` 5, `RealDiscoverySelectionFailuresIT` 5, `RealDiscoveryAcceptanceRaceIT` 2, `PaperDiscoveryIgnoresBlockListIT` 1, `CycleSelectionRecordCompatibilityIT` 3) | A lista de bloqueio só é lida por REAL com descoberta; o bloco sai antes do corte de 10; a tabela de aceites é append-only; `BLOCKLIST_UNAVAILABLE` é gravado como `LISTING_UNAVAILABLE` com `unavailable_detail`; a corrida e o prazo do aceite têm teste. |
| Web (`BotWizard.test.tsx`, `BotDetail.test.tsx`, `EditSelectionDialog.test.tsx`) | PASS: 3 suítes, 52 testes | Caixa de aceite desmarcada ao abrir, botão desabilitado até marcar e tratamento do 422 cobertos. |
| Load (`node --test load-test-real.test.mjs load-test-u5-discovery.test.mjs`) | PASS: 47 de 47 | Os limites de NFR4.1 continuam fixos. |
| traceability.json | 62 IDs em `upstream_ids` e 62 linhas em `coverage`, sem diferença; todos os 62 alvos `OK` existem; todos os `BR` de `rules.md` estão cobertos | Formato e cobertura conferem. |

### Summary

A implementação cumpre os pontos de foco com evidência executada. O aceite é exigido no passo 3 do rascunho, em toda gravação de seleção (inclusive a mesma seleção) e no start/resume, sempre com 422. A linha de aceite e o evento de auditoria entram na transação do comando, e a chave de idempotência é normalizada. A leitura da lista de bloqueio vale só para REAL com descoberta, exclui no banco antes do corte, conta os removidos e, ao falhar, vira só saídas, gravada como `LISTING_UNAVAILABLE` sem mudar o CHECK. A migração 0033 é só de expansão, com trigger de UPDATE e TRUNCATE, privilégios e rollback. Não achei limiar reduzido, exclusão de cobertura, `@Disabled` nem regra ArchUnit afrouxada, e restam só quatro itens Minor, nenhum bloqueante.
