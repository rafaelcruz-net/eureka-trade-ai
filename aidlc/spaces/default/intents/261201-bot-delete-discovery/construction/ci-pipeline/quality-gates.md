# Portões de qualidade — intent `261201-bot-delete-discovery`

Base: `construction/build-and-test/build-and-test-summary.md` (Target Verification Matrix) e `test-results.md`, os `code-summary.md` das cinco Units, team.md (Way of Working, Testing Posture, Deployment) e `ci-pipeline-questions.md` (Q1 a Q3).

## Portões antes de o commit valer para um ponto de controle ou implantação

| Portão | Critério | Onde | Situação no `182af9b` |
|---|---|---|---|
| Formatação e lint | Spotless, ESLint, Prettier sem erro | `ci` | verde |
| Tipos | `tsc --noEmit` nos dois apps | `ci` | verde |
| Unitários e integração | 100% passando | `ci` / `backend`, `frontend`, `admin`, `txsigner` | 2.844 + 1.984 backend, 1.107 web, 234 admin, 261 TxSigner, 0 falhas |
| Cobertura | ≥ 80% de linhas por parte, sem reduzir o piso | JaCoCo e Jest | backend e TxSigner "All coverage checks have been met"; web 94,15%; admin 89,42% |
| Arquitetura | regras ArchUnit verdes, inclusive a exceção estreita `ledger.api.PaperFirstOrder` (decisão do fundador) | `ci` / `backend` | verde |
| Contrato | testes de contrato e `check:api` | `ci` / `contract`, `admin` | verde |
| Ponta a ponta | `verify.sh` com todos os specs | `ci` / `smoke` e `e2e` | 79 + 79, verde; `zz-admin-default-filter` ainda fora da lista (Q2) |
| Segurança | nenhum achado Crítico ou Alto; Médio é aviso | `security` | verde; `pnpm audit` com 10 moderados por app (aviso) |
| Segredos | Gitleaks sem achado | pré-commit e `security` | verde |

## Portões de implantação na mainnet (team.md, Deployment)

| Portão | Critério | Situação |
|---|---|---|
| CI | `ci` e `security` verdes no SHA | cumprido no `182af9b` |
| Aprovação | o fundador aprova o Environment `mainnet` | na implantação |
| Carga | um run verde do `load-test` do mesmo SHA, porque o intent toca o REAL e leituras pesadas: cenários `u5`, `pnl-by-mode` e `real` | não executado; dono: Performance Validation |
| `deploy.yml` | existe e só implanta pelo Environment `mainnet` | pendência do responsável |
| Flag da U4 | `memetrade.real.close-requests.enabled` desligada na implantação do código e ligada numa implantação separada | na implantação |

## Portões antes dos convites

| Portão | Critério | Situação |
|---|---|---|
| Amostra da CoinGecko (FR3.5, AC5.3.1) | amostra gravada pelo fundador e `CoinGeckoSampleFilterTest` verde, com pelo menos 1 token passando no filtro v1 | pendente; bloqueia os convites |
| Fatia na mainnet e pendências SP | conforme project.md (Forbidden) | do intent `261201-mainnet-beta-launch` |

## Metas que seguem com as etapas donas

As 29 metas `Unverified` do Build and Test (aceitas pelo fundador como falha registrada) seguem com as etapas donas listadas em `test-results.md`, seção 6. Nenhum alvo foi relaxado.
