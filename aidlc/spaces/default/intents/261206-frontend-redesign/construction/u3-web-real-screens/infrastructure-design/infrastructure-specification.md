# Especificação de infraestrutura — U3 `u3-web-real-screens`

Base: `construction/u3-web-real-screens/nfr-design/logical-components.md`, `security-design.md` e `performance-design.md`, `infrastructure-design-questions.md` (Q1), `apps/web/Dockerfile`, `docker-compose.yml`, `scripts/verify.sh` e `aidlc/spaces/default/memory/team.md` (Deployment: só o ambiente local roda hoje).

## Implantação

| Item | Valor | Muda nesta Unit? |
|---|---|---|
| Ambiente | local, com Docker Compose (`docker-compose.yml`), mais a CI | não |
| Imagem | `memetrade-web`, do `apps/web/Dockerfile` | não no `Dockerfile`; o `pnpm build` passa a gerar o CSS sem o `legacy.css` |
| Porta | `127.0.0.1:3000` | não |
| Nuvem | nenhuma; a AWS vem depois deste trabalho | não |

## Serviços de infraestrutura

| Serviço | Uso nesta Unit | Configuração | Motivo |
|---|---|---|---|
| Contêiner `web` (Next.js) | serve as telas do REAL e o app inteiro sem o `legacy.css` | mesmo `Dockerfile` e `postcss.config.mjs` | NFR9.15 |
| Registro do npm | nenhum pacote novo; `pnpm install --frozen-lockfile` com o lockfile de hoje | sem mudança | NFR4.11 |
| Middleware do Next | CSP e nonce, como hoje | sem mudança | NFR3.12 |
| `scripts/verify.sh` | roda o spec novo `e2e/u3-real-csp` | o responsável acrescenta a linha logo depois de `e2e/real-v2-exits` (Q1); o spec usa as variáveis de hoje (`SMOKE_WALLET_FILE`, `WEB_BASE_URL`) | NFR3.11, NFR6.4 |
| Conta do smoke | o spec novo só lê dela, depois dos `real-*`; o login grava sessão e auditoria, como nos outros specs | sem mudança de semente | NFR6.4 |

## Riscos de infraestrutura

| Risco | Efeito | O que fazer |
|---|---|---|
| A saída do `legacy.css` muda o visual de uma tela não coberta por spec de largura | regressão visual sem CI vermelha | o spec novo mede também `/`, `/scanner`, `/bots` e `/conta`; capturas no ponto de controle |
| O spec novo roda com a conta em estado diferente do esperado (sem carteira ativa) | o spec falha | asserção inicial com mensagem clara; a dependência de ordem está no cabeçalho |
| Edição do `verify.sh` feita depois do commit | o spec novo não roda na CI | o commit da Unit só é pedido depois de a linha constar no `verify.sh` |
| `docker build` local sem memória para medir o JS | a tabela "antes" fica sem número | vale o `pnpm build` local ou o build da imagem no job `smoke`, com a origem anotada |
