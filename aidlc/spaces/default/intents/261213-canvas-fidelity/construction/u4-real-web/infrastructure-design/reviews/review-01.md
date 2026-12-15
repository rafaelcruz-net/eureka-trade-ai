## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-15
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/infrastructure-design/infrastructure-specification.md > "REAL desligado por padrão", linha de `infra/docker-compose.real.yml` | A tabela diz que a camada `docker-compose.real.yml` liga só `MEMETRADE_REAL_ENABLED`, `MEMETRADE_REAL_SEED_TEST_RELEASE` e `TXSIGNER_REAL_ENABLED`. O arquivo também liga `MEMETRADE_REAL_EXITS_ENABLED` e `MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED` (api e worker), e o `application.yml` da api tem `own-quantity-sell` e `close-requests` desligados por padrão. A conferência de "flags sem mudança" fica incompleta. | Listar na tabela as flags de saídas condicionais e de pedidos de fechamento (e a `own-quantity-sell`) com o valor padrão e o valor da camada de teste. Assim a lista cobre tudo o que a U4 promete não tocar. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/infrastructure-design/infrastructure-specification.md > "Observação para o fundador" (e cicd-pipeline.md > "Capturas") | O desenho de infraestrutura corrige o NFR4.3 do `nfr-design/performance-design.md`, que diz que o `captures` não liga o REAL. Conferi no `run-captures.sh` e no `docker-compose.real.yml` que a correção está certa: o REAL fica ligado no servidor local do `captures`. Mas o texto upstream continua dizendo o contrário, então dois artefatos aprovados se contradizem. A conclusão (as respostas simuladas por `page.route` continuam necessárias) vale nos dois casos. | Registrar no resumo da Unit, ou numa errata do NFR4.3, que o estado de partida do `captures` é "REAL ligado". A geração de código não deve seguir a frase antiga. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u4-real-web/infrastructure-design/cicd-pipeline.md > "Antes do push", linha de `pnpm --dir apps/web build` e `check:bundle` | O `next build` do `apps/web` é um passo local novo, e `project.md` diz que a máquina local não aguenta o `verify.sh` por falta de memória. O desenho não diz o que fazer se o build local falhar por memória. `check:bundle` não roda em nenhum workflow, e eu confirmei isso. | Acrescentar uma linha: se o build local não couber na memória, o passo é dispensado e registrado no resumo da Unit, e o sinal passa a ser o `smoke` da CI. O passo continua sendo uma conferência extra, sem virar portão. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência de `scripts/verify.sh` (linhas 11, 161 e 162) | OK | A camada `docker-compose.real.yml` está na linha 11. Há 30 pastas de spec (11 mais 19), e todas as pastas `real-*`, `u3-real-csp`, `zz-paper-real-unico`, `zz-real-discovery` e `zz-real-close-delete` estão na lista. Nenhuma linha nova é necessária. |
| `.github/workflows/ci.yml` | OK | Os jobs `backend`, `frontend`, `contract`, `smoke`, `admin`, `txsigner` e `e2e` existem como descritos. O `e2e` só roda em push para `main` e depende dos seis outros. O job `admin` roda `check:api`. Nenhum job roda `node --test` nem `check:bundle`, como a pendência diz. |
| `captures.yml` e `run-captures.sh` | OK | `timeout-minutes: 180` já está aplicado. O script roda uma cópia do `verify.sh`, que sobe a camada do REAL. |
| `application.yml` da api e do TxSigner | OK | `memetrade.real.enabled: false` é fixo. `txsigner.real.enabled` é `false`. O REAL só liga na camada de teste local. |
| `apps/web/e2e-captures/captures.spec.ts` | OK | O teste `U3: W15 to W20 …` e o auxiliar `real()` que aceita `real-unavailable` e `real-activation-terms` existem como descritos. Hoje não há `page.route` do REAL, o que bate com a mudança prevista. |
| Arquivos de guarda e de teste citados no "Antes do push" | OK | Os 10 caminhos conferidos existem, nos dois apps. |
| `apps/admin/src/lib/theme/contrast.ts` | OK | É importado só por `theme.test.ts`, `real-admin.test.tsx` e `parity.test.ts`. A afirmação "código de produção do admin sem mudança" se sustenta. |
| `tsconfig.json` do web | OK | `**/*.ts` inclui `e2e-captures`, então o `typecheck` cobre o `captures.spec.ts`. |

### Summary

O desenho cumpre o escopo da U4: não há mudança de infraestrutura, a prova do ponto de controle é o run verde do `ci`, o `verify.sh` e os workflows ficam com o fundador, e o REAL continua desligado por padrão (conferido nos arquivos). As três ressalvas são Minor: a lista de flags da camada de teste está incompleta, o NFR4.3 do NFR Design ficou contraditório com este artefato, e falta uma saída para o build local. Nenhuma bloqueia a implementação.
