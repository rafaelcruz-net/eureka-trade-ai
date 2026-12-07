# Especificação de infraestrutura — U4 `u4-admin`

Base: `construction/u4-admin/nfr-design/logical-components.md`, `security-design.md` e `performance-design.md`, `infrastructure-design-questions.md` (Q1), `apps/admin/Dockerfile`, `docker-compose.yml`, `scripts/verify.sh` e `aidlc/spaces/default/memory/team.md` (Deployment: só o ambiente local roda hoje).

## Implantação

| Item | Valor | Muda nesta Unit? |
|---|---|---|
| Ambiente | local, com Docker Compose (`docker-compose.yml`), mais a CI | não |
| Imagem | `memetrade-admin`, construída pelo `apps/admin/Dockerfile` (deps → `pnpm build` → runtime) | não no `Dockerfile`; o `pnpm build` passa a processar o Tailwind pelo PostCSS e a baixar as fontes |
| Porta | `127.0.0.1:3001` | não |
| Nuvem | nenhuma; a AWS vem depois deste trabalho | não |

## Serviços de infraestrutura

| Serviço | Uso nesta Unit | Configuração | Motivo |
|---|---|---|---|
| Contêiner `admin` (Next.js) | serve A1 a A17 com o visual novo | mesmo `Dockerfile`; `postcss.config.mjs` novo no `apps/admin` | Tailwind v4 (NFR4.9) |
| Rede no build da imagem | baixar Inter e JetBrains Mono uma vez, no `pnpm build` | sem mudança: o estágio de build já tem rede para o `pnpm install` | `next/font` serve as fontes pelo próprio app (NFR9.11) |
| Registro do npm | instalar os pacotes de interface e as ferramentas de build | `pnpm install --frozen-lockfile` com o lockfile do admin versionado | NFR4.7, NFR4.9 |
| Middleware do admin | CSP e nonce, como hoje | sem mudança | NFR3.10 |
| `scripts/verify.sh` | roda o spec novo `e2e/u4-admin-width` | o responsável acrescenta a linha logo depois de `e2e/u8-admin-feedback` (Q1); o spec usa `SMOKE_ADMIN_WALLET_FILE` e `ADMIN_BASE_URL`, que o `verify.sh` já exporta | NFR6.3 |
| Contêiner `admin` em execução | o runtime só serve o CSS e as fontes já gerados no build; o build roda fora do contêiner de runtime | `mem_limit: 512m` sem mudança | o limite foi considerado; o uso de memória do contêiner fica conferido no resumo da Unit |

O spec novo não altera dados de negócio. O login do admin grava nonce, sessão e evento de auditoria, como no `u8-admin-feedback`.

## Riscos de infraestrutura

| Risco | Efeito | O que fazer |
|---|---|---|
| Build sem rede para as fontes, ou Google Fonts indisponível no `pnpm build` | o build da imagem do admin falha (o mesmo risco que o `web` já corre) | falha de download de fonte é falha de infraestrutura: repete-se só o job e registra-se como defeito, como na regra do 429 do Maven |
| Versão do PostCSS presa em `pnpm.overrides` | conflito com o `@tailwindcss/postcss` | usar no admin as mesmas versões do web, que já funcionam com o override |
| Edição do `verify.sh` feita depois do commit | o spec novo não roda na CI | o commit da Unit só é pedido depois de a linha constar no `verify.sh` |
| Limite do endpoint de renovação da sessão do admin | o spec novo recebe 429 | conferido na geração de código; se necessário, o spec navega pelo menu em painel |
