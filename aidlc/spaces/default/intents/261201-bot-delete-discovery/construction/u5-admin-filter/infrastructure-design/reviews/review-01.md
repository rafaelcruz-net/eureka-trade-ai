## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T19:40:26Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/infrastructure-design/monitoring-design.md > Metrics & KPIs e Alerts (`DiscoveryBotStarved`) | O documento trata `DiscoveryBotStarved` como alerta "existente" que chega ao e-mail do fundador. Em `infra/observability/discovery-alerts.yml` ele é só uma regra Prometheus, validada à mão com `promtool`. A CI não a roda e `infra/terraform` não tem equivalente de CloudWatch. Não há evidência de que ela dispare na mainnet. É a única rede de proteção para o caso de uma versão do filtro que aperta demais deixar bots sem token. | Registrar que o alerta só vale quando a regra estiver ligada na mainnet. Ou incluir no ensaio da janela pré-convites a conferência de que um `discovery_bots_without_selection_24h > 0` chega ao fundador. Ou apontar a pendência como dono do responsável. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/infrastructure-design/cicd-pipeline.md > Implantação (passo 2) | O texto manda implantar "pelo `deploy.yml`". `.github/workflows/` tem só `ci.yml`, `load-test.yml` e `security.yml`. Segundo o team.md, o `deploy.yml` é pendência do responsável antes da primeira implantação. O passo descreve um caminho que ainda não existe. | Condicionar o passo: "quando o `deploy.yml` existir; até lá, o fluxo manual do fundador". Ou citar a pendência do team.md. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/infrastructure-design/cicd-pipeline.md > Amostra da CoinGecko | `scripts/record-coingecko-sample.sh` não existe em `scripts/`. O documento não diz que a Geração de Código o entrega, nem quem o escreve. O bloqueio dos convites (BR5.1) depende desse script. | Dizer que o script e o `CoinGeckoSampleFilterTest` são entregas da Geração de Código desta Unit, com o script lendo a chave só do `.env` local (NFR3.12). | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/infrastructure-design/traceability.json > coverage NFR3.12 | A NFR3.12 trata de o comando ler a chave só do `.env` e nunca a escrever na amostra, no log nem na saída. O alvo declarado é "Gitleaks cobre a amostra", que é só uma detecção posterior. A garantia principal é a do script. | Apontar o alvo para o passo do script em `cicd-pipeline.md` (Amostra da CoinGecko) e manter o Gitleaks como controle complementar. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| traceability.json x nfr-requirements | Os 10 ids (NFR3.1, 3.12, 4.8, 5.2, 5.3, 5.6, 8.2, 9.1, 10.1, 10.6) existem em `nfr-requirements/` | Referências resolvem. |
| `.github/workflows/` e `scripts/verify.sh` | `zz-real-close-delete` é o último spec do `verify.sh`. `e2e/zz-admin-default-filter` entra depois dele, como diz o pipeline. O workflow `ci` tem os jobs citados. | Coerente com o ci.yml e o verify.sh. |
| infra/terraform | Sem referência a `DiscoveryBotStarved`. Existem o 5xx do ALB e os critérios de aborto do deploy. | Sustenta o primeiro finding. O 5xx "existente" está confirmado. |

### Summary

A Unit não muda a infraestrutura (sem migração, flag nem alarme), e a decisão do responsável sobre a exceção estreita do ArchUnit para `ledger.api.PaperFirstOrder` está refletida no job `backend`. Há quatro pontos Minor, nenhum bloqueante: o alerta de bot sem token pode não estar ligado na nuvem, o `deploy.yml` e o script da amostra ainda não existem, e um alvo de rastreabilidade está fraco.
