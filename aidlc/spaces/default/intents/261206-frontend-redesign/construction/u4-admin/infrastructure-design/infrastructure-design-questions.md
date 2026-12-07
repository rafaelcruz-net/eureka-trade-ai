# Infrastructure Design (U4 `u4-admin`) — Perguntas

Base: `construction/u4-admin/nfr-design/` (security-design, performance-design, logical-components), `apps/admin/Dockerfile`, `docker-compose.yml`, `scripts/verify.sh` e `aidlc/spaces/default/memory/team.md` (Way of Working, Deployment).

Esta Unit muda o build da imagem `admin`:

- **Pacotes novos:** o build instala os pacotes de interface, Tailwind e `@tailwindcss/postcss`.
- **Fontes:** o `pnpm build` baixa as fontes do Google uma vez, como já acontece no `web`.

O Docker Compose e os workflows da CI não mudam. A única mudança fora do `apps/admin` é a linha do spec novo no `verify.sh`, que é do responsável.

## Q1. [CI] Onde entra o spec novo `e2e/u4-admin-width` no `scripts/verify.sh`?

O Playwright roda os arquivos em ordem alfabética, então a posição na linha não muda a ordem de execução. O spec só lê.

A. Na lista de specs do `playwright test` do `verify.sh`, logo depois de `e2e/u8-admin-feedback`, perto dos outros specs do admin. O responsável faz a edição quando a geração de código da U4 pedir, e o spec roda nos jobs `smoke` e `e2e` (Recommended)
B. No fim da lista, depois de `e2e/zz-u2-screen-width`
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
