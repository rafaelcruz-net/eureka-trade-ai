# Portões de qualidade — intent `261206-frontend-redesign`

Base: `construction/build-and-test/build-and-test-summary.md` (Target Verification Matrix) e `test-results.md` (seção 8), os `code-summary.md` das quatro Units, team.md (Way of Working, Testing Posture, Deployment) e `ci-pipeline-questions.md` (Q1 a Q3).

## Portões antes de o commit valer para um ponto de controle ou implantação

| Portão | Critério | Onde | Situação no `04b582f` |
|---|---|---|---|
| Formatação e lint | ESLint, Prettier e Spotless sem erro; ESLint proíbe `style` (`react/forbid-dom-props`, `react/forbid-component-props`) | `ci` | verde |
| Tipos | `tsc --noEmit` nos dois apps | `ci` | verde |
| Unitários | 100% passando | `ci` / `frontend`, `admin`, `backend`, `txsigner` | web 1.311, admin 363, 0 falhas (medido no `43aa917`; o `04b582f` só muda testes e as seis páginas) |
| Cobertura | ≥ 80% de linhas por app, contando `src/components/ui`, sem exclusão nova | Jest | web 94,59%; admin 90,82% |
| Contraste | texto ≥ 4,5:1, borda e anel ≥ 3:1, lido do arquivo de tema | `theme.test.ts` dos dois apps | verde |
| Lista fechada de dependências | só os pacotes de interface decididos (Q1 da descoberta de práticas); SDK Solana proibido | `real-lint.test.ts` dos dois apps | verde |
| Sem streaming escondido | nenhum `loading.tsx` em `src/app` e nenhum `Suspense` em `src` fora dos testes (D-U2-2, D-U2-3) | `streaming-guard.test.ts` | verde |
| Contrato | testes de contrato e `check:api` | `ci` / `contract`, `admin` | verde |
| Ponta a ponta | `verify.sh` com todos os specs da lista, sem mudança nos de hoje | `ci` / `smoke` e `e2e` | 105 + 105, verde; `zz-admin-default-filter` ainda fora da lista (Q3) |
| CSP estrita | nenhuma violação no navegador; `<style>` do Radix com o nonce | `csp-radix`, `u3-real-csp` | verde |
| Segurança | nenhum achado Crítico ou Alto; Médio é aviso | `security` | verde; achados Médios do Dependabot como aviso |
| Segredos | Gitleaks sem achado | pré-commit e `security` | verde |

## Portão de visual (manual, Q2)

| Portão | Critério | Onde | Situação |
|---|---|---|---|
| Capturas em três motores | cada tela pronta em Chromium, Firefox e WebKit, em 1280 e 360 px, sem rolagem lateral; contorno de foco por teclado | `captures` (manual) | verde no run 48359093598 (`04b582f`); roda de novo no fim de cada parte que muda o visual e antes da publicação na AWS |
| Conferência à mão | telas abertas à mão no Safari do computador e, no web, no Chrome do Android e no Safari do iPhone | `manual-check.md` | pendente; aceita pelo fundador ("Accept failure", 2026-12-09) até a publicação na AWS |

## Portões de implantação na mainnet (team.md, Deployment)

| Portão | Critério | Situação |
|---|---|---|
| CI | `ci` e `security` verdes no SHA | cumprido no `04b582f` |
| Aprovação | o fundador aprova o Environment `mainnet` | na implantação |
| Carga | não exigida: este intent não toca o REAL no servidor, o TxSigner nem leituras pesadas (só a tela) | não se aplica |
| `deploy.yml` | existe e só implanta pelo Environment `mainnet` | pendência do responsável |

## Metas que seguem como pendência aceita

Os 10 alvos `Unverified` do Build and Test (`AC5.1.8`, `AC5.2.3`, `BR1.24`, `BR2.19`, `BR3.15`, `BR4.20`, `U1-NFR8.1`, `U2-NFR8.2`, `U3-NFR8.4`, `U4-NFR8.3`) dependem da conferência à mão do fundador, com as colunas em branco do `manual-check.md`, até a publicação na AWS. Nenhum alvo foi relaxado.
