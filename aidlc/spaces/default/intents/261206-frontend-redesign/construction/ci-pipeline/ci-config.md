# Configuração da CI — intent `261206-frontend-redesign`

Base: `construction/build-and-test/build-and-test-summary.md` e `test-results.md` (evidência dos runs `ci` 48339913209, `security` 48339913284 e `captures` 48359093598 no `04b582f`), os `code-summary.md` das Units `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens` e `u4-admin`, `ci-pipeline-questions.md` (Q1 a Q3) e `.github/workflows/` (`ci.yml`, `security.yml`, `load-test.yml`, `captures.yml`).

## Ferramenta e gatilhos

| Item | Valor |
|---|---|
| Ferramenta | GitHub Actions, no repositório privado `rafaelcruz-net/eureka-trade-ai` |
| Tronco | `main`, commits direto; CI vermelha corrigida no commit seguinte (team.md) |
| `ci` | todo PR, todo push para `main` e `workflow_dispatch` |
| `security` | mesmo gatilho do `ci` |
| `load-test` | só manual (`workflow_dispatch`) |
| `captures` | só manual (`workflow_dispatch`), no fim de cada parte que muda o visual dos apps web e antes da publicação na AWS (Q2) |
| Dono dos arquivos | só o responsável altera `.github/workflows/` e a lista de specs do `scripts/verify.sh` |

## Jobs e o que cada um roda deste intent

| Workflow / job | O que roda | Partes deste intent cobertas |
|---|---|---|
| `ci` / `frontend` | lint, formatação, tipos e Jest do `apps/web` (piso 80%, `src/components/ui` incluído) | U1 a U3: tema, moldura, UI kit, telas W1 a W20, `theme.test.ts`, `real-lint`, `streaming-guard.test.ts` |
| `ci` / `admin` | lint, formatação, tipos, Jest do `apps/admin` (piso 80%) e `check:api` | U4: tema, moldura, UI kit e telas A1 a A17 |
| `ci` / `contract` | testes de contrato do OpenAPI e `check:api` do `apps/web` | contratos sem mudança neste intent |
| `ci` / `backend`, `txsigner` | `mvnw verify` da API e do TxSigner | sem mudança neste intent; continuam verdes |
| `ci` / `smoke` | `bash scripts/verify.sh` | os 79 specs de hoje sem mudança e os quatro novos: `csp-radix`, `u4-admin-width`, `u3-real-csp`, `zz-u2-screen-width` (105 casos) |
| `ci` / `e2e` | `verify.sh` de novo, só no push para `main`, depois dos seis jobs | os mesmos |
| `security` | Gitleaks (histórico e árvore), CodeQL Java e TypeScript, OWASP Dependency-Check, `pnpm audit` | os pacotes de interface novos (Radix, `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority`) e todo o código novo |
| `captures` (manual) | ambiente do `verify.sh` e `apps/web/e2e-captures` no Chromium, no Firefox e no WebKit; sobe as capturas como artefato `screens` e o relatório como `captures-report` | AC5.2.1 e a evidência de motor do Firefox e do WebKit para AC5.1.8 e NFR8 |

## Mudanças neste intent

- **`captures.yml`** (novo, `b503689`, a pedido do responsável): workflow manual, `permissions: contents: read`, ações fixadas pelo SHA. Roda só à mão (Q2).
- **`ci.yml` e `security.yml`**: sem mudança (Q1).
- **`scripts/verify.sh`**: os quatro specs novos entraram na lista pelas mãos do responsável durante as Units. O `e2e/zz-admin-default-filter` continua fora da lista, pendência do responsável (Q3).

As pendências da CI continuam com o responsável, como no team.md:

- ações em Node 24 e CodeQL v4;
- proteção do download do Maven (o 429 do Maven Central derrubou o `backend` do `b503689` e o `e2e` do `04b582f`, D-BT-2, e os jobs passaram ao ser repetidos);
- `terraform fmt`, `validate` e `test` e Checkov na CI;
- o `deploy.yml`, antes da primeira implantação.

## Artefatos

- Imagens da API, do worker, do web, do admin e do TxSigner, marcadas com o SHA do commit (team.md, Rollback). A publicação no ECR é do `deploy.yml` e do passo do fundador com MFA.
- Relatórios da CI: cobertura do Jest e relatório do Playwright anexados ao run; no `captures`, os artefatos `screens` (capturas por Unit e motor, com o `captures.json`) e `captures-report`. As capturas do run 48359093598 estão versionadas em `construction/<unit>/code-generation/screenshots/` (`32410ab`).

## Falhas de infraestrutura

Um 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou (`gh run rerun <id> --failed`) e registra-se o caso como defeito, sem mudar o código (project.md, Corrections).
