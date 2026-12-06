# CI Pipeline — Perguntas

Base: `construction/build-and-test/build-and-test-summary.md`, `test-results.md` e `cross-unit-traceability.md`, os `code-summary.md` das cinco Units e `.github/workflows/` (`ci.yml`, `security.yml`, `load-test.yml`).

O que já existe e não depende de pergunta:

- A CI é o GitHub Actions. O workflow `ci` (7 jobs) e o `security` (4 jobs) rodaram verdes no `182af9b`, com todas as suítes deste intent, o piso de 80% e os 79 specs de ponta a ponta.
- O tronco é `main`, com commits direto e a correção no commit seguinte quando a CI fica vermelha (team.md).
- Só o responsável altera `.github/workflows/`, e a linha de cada spec novo no `scripts/verify.sh` também é do responsável.

Ficam três decisões.

## Q1. [Pipeline] A CI muda neste intent?

A. Não. O `ci` e o `security` já rodam tudo o que este intent criou, e as pendências da CI continuam com o responsável, como estão no team.md: ações em Node 24, CodeQL v4, Terraform e Checkov na CI e o `deploy.yml`. Esta etapa registra os portões de qualidade como estão, mais os do intent: o `load-test` com os cenários `u5`, `pnl-by-mode` e `real` antes da implantação, e a amostra da CoinGecko antes dos convites.
B. Sim. Esta etapa propõe um texto pronto de mudança no `ci.yml` (por exemplo, um job de Terraform), para o responsável aplicar.
X. Other (please specify)

[Answer]: A

## Q2. [Pipeline] Quando o spec `e2e/zz-admin-default-filter` entra no `verify.sh`?

A. O responsável acrescenta a linha no fim da lista do `scripts/verify.sh`, depois de `e2e/zz-real-close-delete`, como nas Units anteriores. Até lá, TGT-E2E-ADMIN, U5-NFR6.1 e U5-NFR8.2 continuam `Unverified`, e a verificação de fronteira registra isso como pendência do responsável.
B. O responsável autoriza, aqui, que a linha entre no commit desta etapa, e o próximo run do `ci` prova o spec.
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] O que fazer com o registro desatualizado da U2 (`NFR3.8` e `NFR5.7` apontam para `DeletionAuditExecutor.java`, que a U3 renomeou para `BotRefusalAuditExecutor.java`)?

A. Reabrir a Geração de Código só da U2 para trocar os dois alvos no `traceability.json` dela. O custo é uma revisão nova da U2, o ponto de controle da U2 (cerca de 25 minutos de `verify.sh`) e um run do `ci`. Assim a verificação de fronteira entre Construction e Operation passa sem item descoberto por erro de registro. O comportamento já está testado e verde.
B. Registrar como defeito conhecido do registro na verificação de fronteira e seguir, sem reabrir a U2.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
