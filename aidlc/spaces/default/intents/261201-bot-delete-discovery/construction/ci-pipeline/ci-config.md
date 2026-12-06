# Configuração da CI — intent `261201-bot-delete-discovery`

Base: `construction/build-and-test/build-and-test-summary.md` e `test-results.md` (evidência dos runs `ci` `47584708031` e `security` `47584708040` no `182af9b`), os `code-summary.md` das Units `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete` e `u5-admin-filter`, `ci-pipeline-questions.md` (Q1 a Q3) e `.github/workflows/` (`ci.yml`, `security.yml`, `load-test.yml`).

## Ferramenta e gatilhos

| Item | Valor |
|---|---|
| Ferramenta | GitHub Actions, no repositório privado `rafaelcruz-net/eureka-trade-ai` |
| Tronco | `main`, commits direto; CI vermelha corrigida no commit seguinte (team.md) |
| `ci` | todo PR, todo push para `main` e `workflow_dispatch` |
| `security` | mesmo gatilho do `ci` |
| `load-test` | só manual (`workflow_dispatch`) |
| Dono dos arquivos | só o responsável altera `.github/workflows/` e a lista de specs do `scripts/verify.sh` |

## Jobs e o que cada um roda deste intent

| Workflow / job | O que roda | Partes deste intent cobertas |
|---|---|---|
| `ci` / `backend` | `docker compose config`, `mvnw verify` do `apps/api` (Spotless, unitários, integração, JaCoCo 80%, enforcer, ArchUnit), `promtool check rules` | as cinco Units: seleção da descoberta (U1), exclusão e P&L (U2), REAL em descoberta (U3), encerramento REAL (U4), filtro padrão, metas e logs do admin (U5); regras `discovery-alerts.yml` |
| `ci` / `frontend` | lint, formatação, tipos e Jest do `apps/web` (piso 80%) | telas M1 a M8, M10, M11 e REAL |
| `ci` / `admin` | lint, formatação, tipos, Jest do `apps/admin` (piso 80%) e `check:api` | telas M9 e "Metas do beta" |
| `ci` / `contract` | testes de contrato do OpenAPI e `check:api` do `apps/web` | contratos C1 a C5 |
| `ci` / `txsigner` | `mvnw verify` do `apps/txsigner` | sem mudança neste intent; continua verde |
| `ci` / `smoke` | `bash scripts/verify.sh` | specs `zz-discovery-paper`, `zz-bot-deletion`, `zz-real-discovery`, `zz-real-close-delete`; `zz-admin-default-filter` entra quando o responsável acrescentar a linha (Q2) |
| `ci` / `e2e` | `verify.sh` de novo, só no push para `main`, depois dos seis jobs | os mesmos |
| `security` | Gitleaks (histórico e árvore), CodeQL Java e TypeScript, OWASP Dependency-Check, `pnpm audit` | todo o código novo |
| `load-test` (manual) | cenários `u5`, `pnl-by-mode`, `real` e os demais | metas de carga das U1 a U4 (dono: Performance Validation) |

## Mudanças neste intent

Nenhuma mudança em `.github/workflows/` (Q1). As pendências da CI continuam com o responsável, como no team.md:

- ações em Node 24 e CodeQL v4;
- proteção do download do Maven (o 429 do Maven Central derrubou o `smoke` e o `sast (java-kotlin)` do `182af9b`, e os jobs passaram ao ser repetidos);
- `terraform fmt`, `validate` e `test` e Checkov na CI;
- o `deploy.yml`, antes da primeira implantação.

## Artefatos

- Imagens da API, do worker, do web, do admin e do TxSigner, marcadas com o SHA do commit (team.md, Rollback). A publicação no ECR é do `deploy.yml` e do passo do fundador com MFA.
- Relatórios da CI: `target/surefire-reports`, `target/failsafe-reports`, `jacoco.xml`, cobertura do Jest e relatório do Playwright, anexados ao run.

## Falhas de infraestrutura

Um 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou (`gh run rerun <id> --failed`) e registra-se o caso como defeito, sem mudar o código (project.md, Corrections).
