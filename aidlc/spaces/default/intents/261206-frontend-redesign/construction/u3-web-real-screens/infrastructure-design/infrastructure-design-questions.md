# Infrastructure Design (U3 `u3-web-real-screens`) — Perguntas

Base: `construction/u3-web-real-screens/nfr-design/` (security-design, performance-design, logical-components), `apps/web/Dockerfile`, `docker-compose.yml`, `scripts/verify.sh` e `aidlc/spaces/default/memory/team.md` (Way of Working, Deployment).

Esta Unit não muda infraestrutura. A imagem `web`, o Docker Compose e os workflows da CI continuam iguais, e nenhum pacote entra. O build passa a gerar o CSS sem o `legacy.css`. A única mudança fora do `apps/web` é a linha do spec novo no `verify.sh`, que é do responsável.

## Q1. [CI] Onde entra o spec novo `e2e/u3-real-csp` no `scripts/verify.sh`?

A ordem real de execução é alfabética, pelo nome do arquivo, então a posição na linha é só de organização.

A. Na lista de specs do `playwright test` do `verify.sh`, logo depois de `e2e/real-v2-exits`, perto dos specs do REAL. O responsável faz a edição quando a geração de código da U3 pedir, antes do commit, e o spec roda nos jobs `smoke` e `e2e` (Recommended)
B. No fim da lista
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
