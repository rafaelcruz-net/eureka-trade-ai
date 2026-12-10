# CI Pipeline — Perguntas

Base: `construction/build-and-test/build-and-test-summary.md`, `test-results.md` (seção 8) e `cross-unit-traceability.md`, os `code-summary.md` das quatro Units e `.github/workflows/` (`ci.yml`, `security.yml`, `load-test.yml` e `captures.yml`).

O que já existe e não depende de pergunta:

- A CI é o GitHub Actions. No `04b582f`, o `ci` (7 jobs) e o `security` (4 jobs) passaram, com todas as suítes deste intent, o piso de 80% nos dois apps e os 105 casos de ponta a ponta.
- O workflow manual `captures` (`.github/workflows/captures.yml`) entrou neste intent no `b503689`, a pedido do responsável. Ele sobe o ambiente do `verify.sh` e roda `apps/web/e2e-captures` no Chromium, no Firefox e no WebKit. O run 48359093598 passou.
- O tronco é `main`, com commits direto e a correção no commit seguinte quando a CI fica vermelha (team.md).
- Só o responsável altera `.github/workflows/`, e a linha de cada spec novo no `scripts/verify.sh` também é do responsável.

Ficam três decisões.

## Q1. [Pipeline] O `ci` e o `security` mudam neste intent?

A. Não. Eles já rodam tudo o que este intent criou: lint, formatação, tipos e Jest com o piso nos dois apps, os quatro specs novos no `verify.sh` e o `security`. As pendências da CI continuam com o responsável, como estão no team.md: ações em Node 24, CodeQL v4, proteção do download do Maven, Terraform e Checkov na CI e o `deploy.yml`. Esta etapa só registra os portões como estão.
B. Sim. Esta etapa propõe um texto pronto de mudança no `ci.yml` para o responsável aplicar.
X. Other (please specify)

[Answer]: A

## Q2. [Pipeline] Quando o workflow manual `captures` roda?

A. Só à mão, no fim de cada parte que muda o visual dos apps web e antes da publicação na AWS, como neste intent. Custa cerca de 1 h de minutos do Actions por execução e não entra no `ci`.
B. Também a cada push para `main` que mude `apps/web` ou `apps/admin`, como um job a mais do `ci`. Prova os três motores em toda mudança, mas soma cerca de 1 h de minutos do Actions por push.
X. Other (please specify)

[Answer]: A

## Q3. [Pipeline] Quando o spec `e2e/zz-admin-default-filter` entra no `verify.sh`?

A. Continua pendência do responsável, como no intent `261201-bot-delete-discovery`: ele acrescenta a linha no fim da lista do `scripts/verify.sh` quando decidir. A U4 manteve a navegação em linha abaixo de 1280 px para não quebrar esse spec.
B. O responsável autoriza, aqui, que a linha entre no commit desta etapa, e o próximo run do `ci` prova o spec.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
