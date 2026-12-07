# Infrastructure Design (U2 `u2-web-paper-screens`) — Perguntas

Base: `construction/u2-web-paper-screens/nfr-design/` (security-design, performance-design, logical-components), `apps/web/Dockerfile`, `docker-compose.yml`, `scripts/verify.sh` e `aidlc/spaces/default/memory/team.md` (Way of Working, Deployment).

Esta Unit não muda infraestrutura: a imagem `web`, o Docker Compose e os workflows da CI continuam iguais, e nenhum pacote entra. A única mudança fora do `apps/web` é a linha do spec novo no `verify.sh`, que é do responsável.

## Q1. [CI] Onde entra o spec novo `e2e/zz-u2-screen-width` no `scripts/verify.sh`?

O Playwright roda os arquivos em ordem alfabética, e `zz-u2-screen-width` já fica depois de `zz-real-close-delete` e `zz-real-discovery`.

A. No fim da lista de specs do comando `playwright test` do `verify.sh`, depois de `e2e/zz-real-close-delete`. O responsável faz a edição quando a geração de código da U2 pedir, e o spec roda nos jobs `smoke` e `e2e` (Recommended)
B. Fora do `verify.sh`, rodado só à mão no ponto de controle
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
