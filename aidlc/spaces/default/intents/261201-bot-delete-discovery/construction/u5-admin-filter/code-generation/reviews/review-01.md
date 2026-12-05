## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T20:53:39Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/code-generation/unit-test-instructions.md > Cobertura | A cobertura JaCoCo do backend (piso de 80%) não foi medida: o `mvnw verify` completo morre por falta de memória nesta máquina. Nesta revisão os ITs rodaram com `-Djacoco.skip=true -Dspotless.check.skip=true -Denforcer.skip=true`, e o piso do backend só será provado no run `ci` do commit. | O responsável confere o run `ci` verde do commit da Unit (job `backend`) antes de aprovar o ponto de controle. | New |
| R-02 | Minor | apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts e scripts/verify.sh | O spec de ponta a ponta da Unit não foi executado e ainda não está no `scripts/verify.sh` (a linha, depois de `zz-real-close-delete`, é do responsável). Enquanto isso, o fluxo navegador, admin, API e banco da Unit não tem prova automática na CI. | O responsável acrescenta `e2e/zz-admin-default-filter` ao `verify.sh` e confere o run verde. | New |
| R-03 | Minor | apps/api/src/test/pending/coingecko/CoinGeckoSampleFilterTest.java | O teste da amostra real da CoinGecko está fora do que o Maven compila (correto: a CI não o roda nem o pula), mas só compilou por `javac` avulso. A pendência FR3.5, AC5.3.1 e BR5.1 bloqueia os convites e depende da gravação manual pelo fundador. | Manter a pendência no relatório de validação, e o fundador gravar a amostra e mover o teste para `src/test/java` no mesmo commit. | New |
| R-04 | Minor | apps/api/src/test/java/com/memetrade/administration/AdminDiscoveryControllerIT.java e DefaultFilterCreationIT.java | Os ITs apagam as versões maiores que 1 de `default_filter_version` por SQL de teste, para isolar os casos. O código de produção só insere (a regra ArchUnit sobre `discovery/infra` passa), mas a regra de varredura de fontes não cobre código de teste. | Aceitável como está. Se a tabela passar a ser compartilhada por mais ITs, trocar por um banco ou esquema por classe. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dtest='DefaultFilterPolicyTest,BetaGoalsCalculatorTest,U8ArchitectureTest,U5AdminFilterArchitectureTest,AdminOpenApiContractTest' test` | PASS: relatórios do surefire com 17, 8, 10, 6 e 8 testes, 0 falha, 0 erro | A exceção estreita do ArchUnit (só `ledger.api.PaperFirstOrder`) passa em produção e as amostras de `LedgerReadModelSample`, `PnlSample` e `DecisionSample` a quebram. As regras de leituras entre contas e de bordas da descoberta, e a ausência de UPDATE ou DELETE em `default_filter_version`, passam. |
| Integração: `RiskBandLimitsIT, DiscoveryUsageIT, FirstLoginIT, PaperFirstOrderIT, DefaultFilterCreationIT, AdminDiscoveryControllerIT, AdminBetaGoalsControllerIT, AdminDiscoveryPerformanceIT` com `verify` e `-Djacoco.skip=true -Dspotless.check.skip=true -Denforcer.skip=true` | PASS: saída 0; 3, 6, 3, 5, 8, 6, 4 e 1 testes, 0 falha | Cobre idempotência, recusas com a chave liberada, auditoria e as quatro rotas ADMIN. JaCoCo, Spotless e enforcer foram pulados por memória (finding Minor 1). |
| `corepack pnpm@10.18.3 --dir apps/admin exec jest` nos dois arquivos da Unit | PASS: 2 suítes, 13 testes | As telas do filtro padrão e das metas. |
| `corepack pnpm@10.18.3 --dir apps/admin run check:api` | PASS: `schema.d.ts matches openapi-admin.yaml` | O tipo do frontend continua gerado do contrato. |

### Summary

A implementação segue o plano e as restrições pedidas. O ADMIN é exigido na rota e no método. A criação de versão e o evento de auditoria criado estão na mesma transação da chave de idempotência. As recusas lançam exceção dentro da ação, o que libera a chave, e são auditadas depois em REQUIRES_NEW. O INSERT usa `on conflict do nothing`. As metas usam `BigDecimal` e só devolvem o identificador curto da conta. O front não usa ponto flutuante, e o teste da amostra real fica fora do Maven. Restam apenas pendências Minor, de prova na CI e do fundador.
