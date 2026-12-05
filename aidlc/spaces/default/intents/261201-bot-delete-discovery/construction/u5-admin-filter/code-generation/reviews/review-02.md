## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T23:50:36Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/code-generation/unit-test-instructions.md > Cobertura | A cobertura JaCoCo do backend (piso de 80%) não foi medida: o `mvnw verify` completo morre por falta de memória nesta máquina. Nesta revisão os ITs rodaram com `-Djacoco.skip=true -Dspotless.check.skip=true -Denforcer.skip=true`, e o piso do backend só será provado no run `ci` do commit. | O responsável confere o run `ci` verde do commit da Unit (job `backend`) antes de aprovar o ponto de controle. | Accepted risk |
| R-02 | Minor | apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts e scripts/verify.sh | O spec de ponta a ponta da Unit não foi executado e ainda não está no `scripts/verify.sh` (a linha, depois de `zz-real-close-delete`, é do responsável). Enquanto isso, o fluxo navegador, admin, API e banco da Unit não tem prova automática na CI. | O responsável acrescenta `e2e/zz-admin-default-filter` ao `verify.sh` e confere o run verde. | Accepted risk |
| R-03 | Minor | apps/api/src/test/pending/coingecko/CoinGeckoSampleFilterTest.java | O teste da amostra real da CoinGecko está fora do que o Maven compila (correto: a CI não o roda nem o pula), mas só compilou por `javac` avulso. A pendência FR3.5, AC5.3.1 e BR5.1 bloqueia os convites e depende da gravação manual pelo fundador. | Manter a pendência no relatório de validação, e o fundador gravar a amostra e mover o teste para `src/test/java` no mesmo commit. | Accepted risk |
| R-04 | Minor | apps/api/src/test/java/com/memetrade/administration/AdminDiscoveryControllerIT.java e DefaultFilterCreationIT.java | Os ITs apagam as versões maiores que 1 de `default_filter_version` por SQL de teste, para isolar os casos. O código de produção só insere (a regra ArchUnit sobre `discovery/infra` passa), mas a regra de varredura de fontes não cobre código de teste. | Aceitável como está. Se a tabela passar a ser compartilhada por mais ITs, trocar por um banco ou esquema por classe. | Accepted risk |
| R-05 | Minor | apps/api/src/test/java/com/memetrade/administration/AdminDiscoveryLogsIT.java > noLineOfTheU5CarriesAWalletASessionTokenTheAuthorizationHeaderOrTheCoinGeckoKey | The NFR3.11 test checks every line the appender captured, with no filter by request. Lines written by other threads or other suites in the same JVM only widen the check, so it cannot give a false pass. It could, in theory, give a false failure if another suite logged "authorization" or "bearer " on these two loggers while this test ran. Failsafe runs sequentially, and the 4 tests passed. | Optional: limit the scan to lines whose MDC correlation id belongs to this test's requests, or record the accepted residual risk. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| failsafe report TEST-com.memetrade.administration.AdminDiscoveryLogsIT.xml (read, not re-run) | tests=4, errors=0, failures=0, skipped=0, flakes=0, time=19.298 s | The four tests (NFR5.3 created, NFR5.3 refusal, NFR3.11, NFR5.5) pass. The timestamp was not quoted. |

Checks made:
- **NFR5.3:** exact message equality on the created lines (version, baseVersion, loosened, actor id) and on the refusal lines (code, baseVersion, currentVersion). The body values (61234, 123456, LIQUIDITY, 91) are shown absent. The logger names are asserted.
- **NFR3.11:** the forbidden values are the wallets of the administrator, the guest and the seeded account, plus both raw tokens, "authorization", "bearer ", COINGECKO_API_KEY and the x-cg headers. The scanned text includes the MDC values and the exception chain.
- **NFR5.5:** the body correlationId and the response header equal the request id. The MDC of the refusal line is found through that same id, and the 403 case is checked through the REQUEST_FORBIDDEN audit event.
- **Independence:** `AbstractU5AdminIT.onlyTheFirstVersion` runs `removeCreatedVersions` in `@BeforeEach` (`delete from default_filter_version where version > 1`), so the `version=2` and `versionCount()==1` assertions do not depend on order. Every assertion keys on UUIDs this test generated, and the seeded accounts and `Instant.now()` offsets are relative, not fixed dates. The Logback levels and appenders are restored in `@AfterEach`.
- **Traceability:** the NFR3.11 and NFR5.3 rows point to the existing test file and name the source files that write the logs. The NFR5.5 row exists in `traceability.json` (its line was too long to read in full).

### Summary

Step 20 closes NFR3.11, NFR5.3 and NFR5.5 with assertions that fail on a real regression. The test is independent of execution order and of other suites' data, and it passes (4/4). Only one optional Minor point remains.
