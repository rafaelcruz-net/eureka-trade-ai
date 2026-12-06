# Infrastructure Design (U1 `u1-web-foundation`) — Perguntas

Base: `construction/u1-web-foundation/nfr-design/` (security-design, performance-design, logical-components), `apps/web/Dockerfile`, `docker-compose.yml` e `aidlc/spaces/default/memory/team.md` (Way of Working, Deployment).

Esta Unit não muda infraestrutura: o contêiner `web` continua sendo construído pelo mesmo `Dockerfile`, os workflows da CI não mudam e não há ambiente na nuvem. A única decisão de infraestrutura é onde as fontes são obtidas no build.

## Q1. [Infraestrutura] Como as fontes Inter e JetBrains Mono entram no build da imagem?

A. Pelo `next/font/google`: o `pnpm build` dentro do `Dockerfile` baixa as fontes do Google uma vez, no build, e o app as serve por conta própria. O build já tem rede, que o `pnpm install` usa. Nada é baixado pelo navegador de outro servidor (Recommended)
B. Pelo `next/font/local`: os arquivos das fontes (licença SIL OFL) entram no repositório, e o build fica sem depender da rede do Google
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
