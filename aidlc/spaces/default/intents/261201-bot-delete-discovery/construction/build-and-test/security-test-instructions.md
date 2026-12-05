# Instruções de testes de segurança — intent `261201-bot-delete-discovery`

Data: 2026-12-05. Commit de referência: `9283e48`. Há requisitos de segurança em todas as cinco Units (`nfr-requirements/security-requirements.md`), então este arquivo existe mesmo na estratégia `Standard`.

Fontes: `nfr-requirements/security-requirements.md` e `nfr-design/security-design.md` de cada Unit; `code-generation-plan.md` (Testing Contract), `unit-test-instructions.md` e `code-summary.md` de cada Unit; `team.md` (Segurança na CI, Integridade da CI, testes obrigatórios por risco); `project.md` (Forbidden e Mandated).

## 1. Varreduras automáticas (workflow `security`)

Roda em todo push para `main` e em todo PR. Achado Crítico ou Alto bloqueia; Médio gera aviso; exceções em `security/exceptions.yml`, com validade de no máximo 90 dias.

| Job | Ferramenta | O que procura |
|---|---|---|
| `secrets` | Gitleaks (histórico e árvore) | segredos versionados, inclusive a amostra da CoinGecko quando ela entrar (U5-NFR3.12) |
| `sast (java-kotlin)`, `sast (javascript-typescript)` | CodeQL | injeção, desserialização, XSS e demais consultas padrão |
| `dependencies` | OWASP Dependency-Check (`-DfailBuildOnCVSS=7`) e `pnpm audit --audit-level high` nos dois apps | dependências com CVE alto ou crítico |

O hook `.githooks/pre-commit` roda o Gitleaks antes de cada commit.

```bash
gh run list --workflow security --limit 3
gh run view <run-id> --json jobs
```

## 2. Alvos de segurança do intent e onde são testados

Todos rodam no `mvnw verify` do backend (job `backend` do `ci`) ou nos jobs `frontend`, `admin`, `contract`, `smoke` e `e2e`.

| Tema | Alvos | Testes |
|---|---|---|
| Isolamento entre contas: tenant só do token; outra conta → 404 igual ao do id inexistente, sem dado e sem gravação | U1-NFR3.1 a 3.3, 3.5; U2-NFR3.1 a 3.5; U3-NFR3.1 a 3.3; U4-NFR3.1 a 3.3, 3.11 | `SelectionControllerIT`, `DiscoveryTenantIT`, `BotsArchitectureTest` (`ONLY_THE_404_PATH_ASKS_OTHER_TENANTS`), `BotDeletionControllerIT`, `BotDeletionNotFoundTimingIT`, `DeletionNotFoundTest`, `PnlViewsArchitectureTest`, `RealDiscoveryAcceptanceIT`, `CloseRequestJobTenantIT`, `PositionCloseRequestIT`, `PositionClosePreviewIT`, `CloseRequestArchitectureTest` |
| Tarefas de sistema fora do tenant que não devolvem dado de cliente | U1-NFR3.11; U5-NFR3.13 | `CycleSelectionPurgeIT`, regra ArchUnit dos dois métodos, `U5AdminFilterArchitectureTest` (`CrossTenantReadSample`) |
| Rotas só do ADMIN, nas duas camadas (rota e controlador); autor só do token | U5-NFR3.1, 3.2, 3.3 | `AdminGuestRoutesIT`, `AdminDiscoveryControllerIT`, `DefaultFilterCreationIT` (corpo com `createdBy` → 400), `route-registry.yml` com `negativeTest` |
| Validação de entrada e limite de corpo | U1-NFR3.6, 3.7; U5-NFR3.4 | `SelectionValidatorTest`, `SelectionBodyLimitIT` (16 KB → 413), `DefaultFilterPolicyTest` |
| Idempotência pelo mecanismo comum do `identity` | U1-NFR3.12; U2-NFR10.2; U3 (BR1.10); U4-NFR3.5; U5-NFR3.6, 3.14 | `SelectionControllerIT`, `BotDeletionServiceIT`, `RealDiscoveryAcceptanceIT`, `CloseRequestJobIT`, `CloseRequestJobConcurrencyIT`, `AdminDiscoveryControllerIT` |
| Auditoria: efeito na mesma transação; recusa depois do rollback, uma por hora | U1-NFR3.8; U2-NFR3.6 a 3.8; U3-NFR3.6, 3.7; U4-NFR3.9, 3.10; U5-NFR3.7, 3.8, 5.4 | `SelectionLogTest`, `BotDeletionAuditLimitIT`, `AuditLanesIT`, `BotRefusalAuditExecutorTest`, `RealDiscoveryAcceptanceIT`, `CloseRequestJobIT`, `DefaultFilterCreationIT` |
| Append-only: aceite e versão do filtro nunca alterados; ledger sem UPDATE nem DELETE | U3-NFR3.5; U5-NFR3.5, NFR1.1; U2-NFR1.1; U4-NFR1.1 | `Migration0033IT`, `U5AdminFilterArchitectureTest` (`VersionWriterSample`), `LedgerArchitectureTest`, `BotDeletionLedgerIntegrityIT`, `RealBotDeletionLedgerIT` |
| REAL desligado por padrão (API, worker, TxSigner): nenhuma carteira, assinatura ou chamada ao KMS | U1-NFR2.1, 2.3; U3-NFR3.10; U4-NFR3.7, NFR10.2 | `DiscoveryRealRulesIT`, `CloseRequestRealOffByDefaultIT`, `RealOffByDefaultRoutesIT` |
| Política de conteúdo do TxSigner inalterada; venda de encerramento recusada pela política fica `FAILED` `SIGNING_REFUSED` | U4-NFR3.8 | `CloseRequestJobIT`; a suíte do `apps/txsigner` (job `txsigner`) |
| Controles do REAL: descoberta REAL só com aceite e lista de bloqueio lida; barreira recusa token bloqueado; quantidade de venda limitada ao bot; kill switch poupa só a venda `CLOSE_REQUEST` | U3-NFR3.4, 3.9; U4-NFR3.4, 3.6 | `RealDiscoveryAcceptancePolicyTest`, `RealDiscoverySelectionReaderTest`, `RealDiscoveryBuyThroughBarrierIT`, `RealRiskPolicyTest`, `RealExecutionWalletServiceRecheckTest`, `CloseRequestCancellationIT`, `CloseRequestJobIT` |
| Nenhum endereço de carteira, token de sessão, `Authorization`, nonce ou chave em log, evento ou resposta | U1-NFR3.10; U2-NFR3.9; U3-NFR3.8; U4-NFR5.5; U5-NFR3.9, 3.11, 3.12 | `SelectionLogTest`, `BotDeletionServiceObservabilityTest`, `RealDiscoveryLogTest`, `RealCloseLogTest`, `AdminBetaGoalsControllerIT` (`theAnswerHasNoWalletAddress`), varredura de logs do `verify.sh` (API, worker e admin, por endereço completo); `CoinGeckoSampleReplayTest` |
| Dados pessoais: anonimização apaga registros novos e enxerga bots marcados; metas sem contas anonimizadas | U1-NFR3.9; U2-NFR3.10; U5-NFR3.10 | `DiscoveryErasureIT`, `BotDeletionPrivacyIT`, `FirstLoginIT`, `AdminBetaGoalsControllerIT` (`anAnonymizedAccountIsLeftOut`) |

Comando direcionado (sem JaCoCo, para máquinas com pouca memória):

```bash
cd apps/api && ./mvnw -q -Djacoco.skip=true -Dsurefire.failIfNoSpecifiedTests=false -Dtest='*ArchitectureTest,SelectionValidatorTest,DeletionNotFoundTest,RealDiscoveryAcceptancePolicyTest,RealRiskPolicyTest,SelectionLogTest,RealDiscoveryLogTest,RealCloseLogTest,DefaultFilterPolicyTest' -Dit.test='SelectionControllerIT,SelectionBodyLimitIT,DiscoveryTenantIT,DiscoveryRealRulesIT,DiscoveryErasureIT,BotDeletionControllerIT,BotDeletionPrivacyIT,BotDeletionAuditLimitIT,RealDiscoveryAcceptanceIT,CloseRequestJobTenantIT,CloseRequestRealOffByDefaultIT,CloseRequestJobIT,AdminGuestRoutesIT,AdminDiscoveryControllerIT,DefaultFilterCreationIT,AdminBetaGoalsControllerIT' verify
```

## 3. Lacunas conhecidas

- **U5-NFR3.11 e U5-NFR5.5:** a U5 não tem teste de captura de log nem conferência do `correlationId` no corpo das recusas do admin (`code-summary.md` da U5, "sem teste de captura de log nesta Unit"). A varredura de logs do `verify.sh` só pegará as rotas do admin quando o `zz-admin-default-filter` entrar na lista, e mesmo assim só procura endereços completos de carteira.
- **U5-NFR3.12:** o comando `bash scripts/record-coingecko-sample.sh` ainda não rodou (a amostra real é do fundador). O Gitleaks do pré-commit e do workflow `security` varre a amostra quando ela for comitada.
- **Controles antes do beta multiusuário (G1):** DAST, varredura de imagens e SBOM por release continuam candidatos e não fazem parte deste intent (`team.md`, Deployment).

## 4. Dados e ambiente

- Nenhum teste usa devnet, mainnet, KMS real, chave real, carteira real ou mint real. O REAL roda no validador Solana local, com o KMS simulado e a Jupiter gravada.
- A conta de administrador do smoke e a carteira de teste são geradas só no código de teste (`verify.sh`, `SmokeWalletTool`).
