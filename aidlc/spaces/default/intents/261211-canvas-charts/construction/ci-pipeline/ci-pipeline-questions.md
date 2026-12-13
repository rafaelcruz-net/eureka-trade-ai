# CI Pipeline — Perguntas

Base: `construction/build-and-test/build-and-test-summary.md`, `test-results.md` e `cross-unit-traceability.md`, os `code-summary.md` das três Units e `.github/workflows/` (`ci.yml`, `security.yml`, `load-test.yml`, `captures.yml`).

Estes pontos já estão decididos e não dependem de pergunta:

- **Ferramenta de CI:** é o GitHub Actions.
- **Último run:** o workflow `ci` (7 jobs) e o `security` (4 jobs) rodaram verdes no `b08d6de`. Esse run inclui todas as suítes das três Units, o piso de 80% e 110 casos de ponta a ponta.
- **Spec da fatia:** o `e2e/zz-pnl-chart` já está no `scripts/verify.sh`, logo depois de `zz-paper-real-unico`.
- **Tronco:** é `main`, com commits direto; quando a CI fica vermelha, a correção vem no commit seguinte (`team.md`).
- **Prova do ponto de controle:** só o run verde do `ci` do commit (`project.md`).
- **Arquivos do responsável:** só o responsável altera `.github/workflows/` e as linhas de spec do `scripts/verify.sh`.
- **Artefatos:** não há repositório de artefatos novo. As imagens continuam como estão, e a publicação delas é da etapa de implantação.

Restam duas decisões.

## Q1. [Pipeline] A CI muda neste intent?

A. Não. O `ci` e o `security` já rodam tudo o que este intent criou. Esta etapa registra os portões de qualidade como estão, mais os deste intent:
   - o cenário `charts` do `load-test`, verde no mesmo SHA, antes da implantação: o responsável cola no `load-test.yml` o trecho pronto do `code-summary.md` da U3, com `timeout-minutes: 150`;
   - o run do `captures` para a revisão visual: o responsável sobe o `timeout-minutes` do `captures.yml` de 90 para 180.

   As pendências da CI continuam com o responsável, como já estão no `team.md`: ações em Node 24, CodeQL v4, proteção do download do Maven, Terraform e Checkov na CI e o `deploy.yml`. O teste `node:test` do cenário de carga continua fora da CI, como os dos cenários anteriores.
B. Sim. Esta etapa propõe um texto pronto de mudança no `ci.yml`, para o responsável aplicar: um passo no job `backend` (ou um job pequeno) que roda `node --test scripts/load/*.test.mjs`, para que a lógica de semeadura e de relatório dos cenários de carga também quebre a CI.
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Como tratar, na verificação de fronteira entre Construction e Operation, o `NFR8` que a rastreabilidade deixa descoberto?

Os alarmes e o SLO da passada do preço são o U3-NFR8.10 e o U3-NFR8.11, marcados `Deferred`. Pelo `team.md` (Deployment, "Gráficos do canvas e publicação"), eles entram em `infra/observability/` e no CloudWatch nos estágios de operação.

A. Registrar o `NFR8` na verificação de fronteira como pendência com dono, a Observability Setup deste plano, e seguir. A Observability Setup escreve os alarmes com o rótulo que cada métrica publica de fato: `outcome` em `charts_series_reads_total` e `result` em `scanner_trend_reads_total` e em `charts_price_reads_total`. O responsável acrescenta o arquivo novo de regras ao laço do `promtool` no `ci.yml`.
B. Reabrir a Geração de Código da U3 para escrever agora as regras de alerta em `infra/observability/`, com a revisão nova da U3, um run do `ci` e o ponto de controle de novo. Os alarmes do CloudWatch continuam na operação.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- A CI não muda. O `ci` e o `security` continuam como estão, e esta etapa registra os portões de hoje mais os deste intent: o cenário `charts` do `load-test` verde no mesmo SHA antes da implantação, com o trecho do `load-test.yml` colado pelo responsável, e o run do `captures` para a revisão visual, com o `timeout-minutes` de 180 subido pelo responsável.
- As pendências da CI continuam com o responsável, como estão no `team.md`. O `node:test` dos cenários de carga continua fora da CI.
- O `NFR8` entra na verificação de fronteira como pendência da Observability Setup deste plano, e a passagem segue.
- Os alarmes vão usar o rótulo que cada métrica publica: `outcome` em `charts_series_reads_total` e `result` em `scanner_trend_reads_total` e em `charts_price_reads_total`. O responsável acrescenta o arquivo novo de regras ao laço do `promtool`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
