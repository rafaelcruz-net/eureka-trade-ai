# Especificação de infraestrutura — U1 `u1-web-foundation`

Base: `construction/u1-web-foundation/nfr-design/logical-components.md`, `security-design.md` e `performance-design.md`, `infrastructure-design-questions.md` (Q1), `apps/web/Dockerfile`, `docker-compose.yml` e `aidlc/spaces/default/memory/team.md` (Deployment: só o ambiente local roda hoje).

## Implantação

| Item | Valor | Muda nesta Unit? |
|---|---|---|
| Ambiente | local, com Docker Compose (`docker-compose.yml`), mais a CI | não |
| Imagem | `memetrade-web`, construída pelo `apps/web/Dockerfile` (deps → `pnpm build` → runtime `standalone`) | não; o `pnpm build` passa a processar o Tailwind pelo PostCSS e a baixar as fontes |
| Porta | `127.0.0.1:3000` | não |
| Nuvem | nenhuma; a AWS vem depois deste trabalho | não |

## Serviços de infraestrutura

| Serviço | Uso nesta Unit | Configuração | Motivo |
|---|---|---|---|
| Contêiner `web` (Next.js) | serve as telas com o visual novo | mesmo `Dockerfile`; `postcss.config.mjs` novo no `apps/web` | Tailwind v4 pelo `@tailwindcss/postcss` (NFR4.3) |
| Rede no build da imagem | baixar as fontes do Google uma vez, no `pnpm build` (Q1) | sem mudança: o estágio de build já tem rede para o `pnpm install` | `next/font/google` serve as fontes pelo próprio app (NFR9.4) |
| Registro do npm | instalar os pacotes novos (Radix, lucide, clsx, tailwind-merge, cva, get-nonce, tailwindcss, @tailwindcss/postcss) | `pnpm install --frozen-lockfile` com o lockfile versionado | NFR4.1, NFR4.3 |
| Middleware do Next | CSP e nonce, como hoje | sem mudança na política | NFR3.1 |

Não há recurso compartilhado novo entre as Units: o `apps/admin` só copia o tema na U4.

## Riscos de infraestrutura

| Risco | Efeito | O que fazer |
|---|---|---|
| Build sem rede para o Google Fonts | o `pnpm build` falha | o mesmo build já depende de rede para o `pnpm install`; se faltar rede, o build falha antes, com a mesma causa |
| Versão do PostCSS presa em `pnpm.overrides` (8.5.28) | conflito com o `@tailwindcss/postcss` | confirmar na geração de código que a versão do plugin aceita essa versão; se não aceitar, a mudança do override volta para o fundador |
