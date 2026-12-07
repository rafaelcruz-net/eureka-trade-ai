# Especificação de infraestrutura — U2 `u2-web-paper-screens`

Base: `construction/u2-web-paper-screens/nfr-design/logical-components.md`, `security-design.md` e `performance-design.md`, `infrastructure-design-questions.md` (Q1), `apps/web/Dockerfile`, `docker-compose.yml`, `scripts/verify.sh` e `aidlc/spaces/default/memory/team.md` (Deployment: só o ambiente local roda hoje).

## Implantação

| Item | Valor | Muda nesta Unit? |
|---|---|---|
| Ambiente | local, com Docker Compose (`docker-compose.yml`), mais a CI | não |
| Imagem | `memetrade-web`, do `apps/web/Dockerfile` (deps → `pnpm build` → runtime `standalone`) | não; o build processa as classes novas das telas da U2 |
| Porta | `127.0.0.1:3000` | não |
| Nuvem | nenhuma; a AWS vem depois deste trabalho | não |

## Serviços de infraestrutura

| Serviço | Uso nesta Unit | Configuração | Motivo |
|---|---|---|---|
| Contêiner `web` (Next.js) | serve as telas W4 a W14 com o visual novo | mesmo `Dockerfile`, mesmo `postcss.config.mjs` da U1 | nenhum pacote novo (NFR4.6, NFR9.7) |
| Registro do npm | nenhum pacote novo; `pnpm install --frozen-lockfile` com o lockfile de hoje | sem mudança | NFR4.6 |
| Middleware do Next | CSP e nonce, como hoje | sem mudança na política | NFR3.8 |
| `scripts/verify.sh` | roda o spec novo `e2e/zz-u2-screen-width` no fim da lista (Q1) | o responsável acrescenta a linha depois de `e2e/zz-real-close-delete` | NFR3.7, NFR6.2 |
| Conta do smoke (banco do ambiente de teste) | o spec novo cria um rascunho de bot e o apaga no fim | sem mudança de semente nem de migração | NFR6.2 |

Não há recurso compartilhado novo entre as Units.

## Riscos de infraestrutura

| Risco | Efeito | O que fazer |
|---|---|---|
| O spec novo parar antes de apagar o rascunho | sobra um rascunho na conta do smoke daquela execução | o spec roda por último e o `afterAll` apaga pela API; o ambiente do `verify.sh` é recriado a cada execução |
| O limite de consulta de convite (10 por minuto por IP) | o spec novo ou o `u3-identity-access` recebem 429 | o spec carrega `/convite/<código inválido>` uma única vez; um 429 nessa página é falha de infraestrutura, a repetir, e nunca motivo para subir o limite |
| A edição do `verify.sh` não feita antes do commit | o spec novo não roda na CI | a geração de código pede a edição ao responsável antes do commit da Unit |
