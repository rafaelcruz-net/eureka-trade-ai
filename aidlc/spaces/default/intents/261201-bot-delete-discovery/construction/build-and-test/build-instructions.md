# Instruções de build — intent `261201-bot-delete-discovery`

Data: 2026-12-05. Commit de referência: `9283e48` (HEAD de `main`, já no remoto), que contém as cinco Units: `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete` e `u5-admin-filter`.

O intent não cria app novo. Ele muda `apps/api` (módulos `discovery` novo, `decision`, `bots`, `marketdata`, `realexecution`, `riskcontrol`, `botwallet`, `pnl`, `ledger`, `identity`, `riskassessment`, `administration`, `audit`, `privacy`), `apps/web`, `apps/admin` (U5), `infra/observability/discovery-alerts.yml`, `infra/terraform/` (flag e pools da U1 e da U4), `scripts/load/`, `scripts/record-coingecko-sample.sh` e os specs `apps/web/e2e/zz-*`. O `apps/txsigner` não muda, mas o build dele continua obrigatório (`team.md`, Frequência).

Fontes: `code-generation-plan.md`, `code-summary.md` e `unit-test-instructions.md` de cada Unit em `construction/<unit>/code-generation/`; `.github/workflows/ci.yml`; `scripts/verify.sh`; `team.md` (Way of Working, Walking Skeleton, Testing Posture).

## 1. Pré-requisitos

| Ferramenta | Versão | Onde está fixada | Observação |
|---|---|---|---|
| JDK | 21 (Temurin) | `<java.version>21</java.version>` em `apps/api/pom.xml` e `apps/txsigner/pom.xml`; `actions/setup-java` no `ci.yml` | O `maven-enforcer` confere a versão. |
| Maven | wrapper | `apps/api/mvnw`, `apps/txsigner/mvnw` | Não instalar Maven global. |
| Node | 24 LTS | `.nvmrc` (`24`) e `engines` (`>=24 <25`) nos dois apps web | Local: Node 24.22.1. |
| pnpm | 10.18.3 | `packageManager` em `apps/web/package.json` e `apps/admin/package.json` | No Git Bash desta máquina o `pnpm` não está no `PATH`: use `corepack pnpm@10.18.3 ...` (o `corepack pnpm` sem versão chama outro pnpm e falha). |
| Docker | Docker Desktop com Compose | — | Testcontainers (PostgreSQL 17), a imagem do `promtool` pelo digest e o `scripts/verify.sh`. O Docker Desktop precisa estar no ar antes de qualquer IT. |
| Bash | Git Bash no Windows; bash na CI | — | `scripts/verify.sh`, `scripts/verify-checkpoint.sh`, `scripts/load-test.sh`, `scripts/record-coingecko-sample.sh`. |
| Terraform e Checkov | — | — | **Não instalados nesta máquina.** Os testes da IaC rodam à mão (`team.md`, Testes da IaC). |

## 2. Instalação das dependências

```bash
# Backend e TxSigner: o wrapper baixa as dependências no primeiro build
sh apps/api/mvnw -B -ntp -f apps/api/pom.xml dependency:go-offline
sh apps/txsigner/mvnw -B -ntp -f apps/txsigner/pom.xml dependency:go-offline

# Apps web, sempre a partir dos lockfiles versionados
corepack pnpm@10.18.3 --dir apps/web install --frozen-lockfile
corepack pnpm@10.18.3 --dir apps/admin install --frozen-lockfile
corepack pnpm@10.18.3 --dir apps/web exec playwright install chromium
```

## 3. Ambiente

- `.env` local criado a partir do `.env.example` (o repositório guarda só o exemplo, sem valores). Build e testes não pedem segredo de verdade: o `verify.sh` gera carteiras e chaves de teste efêmeras com ferramentas só de teste.
- A chave da CoinGecko só é lida do `.env` de quem roda `bash scripts/record-coingecko-sample.sh` (U5, gravação manual da amostra). Ela nunca entra na amostra, no log nem na saída, e nenhum teste da CI a usa.
- Flags do REAL desligadas por padrão: `memetrade.real.enabled=false`, `txsigner.real.enabled=false` e, da U4, `memetrade.real.close-requests.enabled=false` (`MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED`, Terraform `real_close_requests_enabled`). Não ligue nenhuma para build ou teste; o overlay `infra/docker-compose.real.yml` liga o que o `verify.sh` precisa, só no ambiente local.
- Migrações novas do intent (Liquibase, só acréscimos, cada changeset com rollback): `0028` a `0031` (U1: filtro padrão versionado, `kind` da seleção, `cycle_selection_record`, `bot_creation_fact`, `market_token_resolved`), `0032-bot-deletion` (U2), `0033-real-discovery-acceptance` (U3) e `0034-real-close-request` (U4). A U5 não cria migração. Os ITs aplicam as mesmas migrações no PostgreSQL do Testcontainers.
- Pools do worker: a U1 levou o worker a 30 métodos agendados (30 threads e 38 conexões) e a U4 a 31 e 39 (`RuntimeSettingsGuard`, `application-worker.yml`, `docker-compose.yml`, `infra/terraform/main.tf`).

## 4. Comandos de build

Os mesmos da CI (`.github/workflows/ci.yml`):

| Parte | Comando | O que inclui |
|---|---|---|
| Backend | `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml verify` | compilação, Spotless (palantir), enforcer (Java, dependências proibidas, SDK Solana só no teste), Surefire, Failsafe com Testcontainers, ArchUnit e JaCoCo mesclado com piso de 80% de linhas |
| Regras de alerta | `docker run --rm -v "$PWD/infra/observability:/rules" --entrypoint promtool <imagem pelo digest do ci.yml> check rules /rules/<arquivo>.yml` | os 7 arquivos, agora com `discovery-alerts` (U1) |
| TxSigner | `sh apps/txsigner/mvnw -B -ntp -f apps/txsigner/pom.xml verify` | testes, JaCoCo 80% e Spotless |
| Web | `corepack pnpm@10.18.3 --dir apps/web run lint`, `format:check`, `typecheck`, `test:coverage`, `check:api` | ESLint, Prettier, `tsc --noEmit`, Jest com piso de 80% e tipos gerados iguais ao `openapi-guest.yaml` |
| Admin | os mesmos scripts com `--dir apps/admin` | o mesmo, contra o `openapi-admin.yaml` (U5) |
| Contrato | `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest='*OpenApiContractTest' -Dsurefire.failIfNoSpecifiedTests=false test` | os contratos OpenAPI do convidado e do admin |
| Ponta a ponta | `bash scripts/verify.sh` | sobe o Compose de teste com o validador Solana local e o KMS simulado, espera os serviços, roda os specs Playwright (os quatro últimos são `zz-discovery-paper`, `zz-bot-deletion`, `zz-real-discovery` e `zz-real-close-delete`), varre os logs da API, do worker e do admin por endereços completos de carteira e devolve código diferente de zero em qualquer falha |
| Ponto de controle | `bash scripts/verify-checkpoint.sh` | roda o `verify.sh` local; se a máquina não aguentar, a prova é o `ci` verde do mesmo commit (`team.md`, Verificação dos pontos de controle) |
| Carga offline | `node --test scripts/load/*.test.mjs` | testes `node:test` dos cenários de carga (não rodam na CI) |

O spec `apps/web/e2e/zz-admin-default-filter/` (U5) ainda **não** está na lista do `scripts/verify.sh`. A linha é do responsável do projeto, depois de `e2e/zz-real-close-delete`. Enquanto isso, ele só roda à mão, com o ambiente do `verify.sh` no ar:

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/zz-admin-default-filter
```

## 5. Verificação do build

1. **Prova oficial:** o run `ci` 47573254487 do commit `9283e48`, tentativa 1, com os 7 jobs (`backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke`, `e2e`) em `success`. Conferir com `gh run view 47573254487 --json jobs`; os números estão em `test-results.md`.
2. **Segurança:** o run `security` 47573254361 do mesmo commit, com `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)` e `dependencies` em `success`.
3. **Pontos de controle locais:** o `bash scripts/verify-checkpoint.sh` da U4 e o da U5, em 2026-12-05, terminaram com 79 specs aprovados cada um.
4. **Árvore local:** fora dos registros do AI-DLC (`aidlc/spaces/default/intents/261201-bot-delete-discovery/`), não há mudança no commit `9283e48`.
5. **Execução local leve feita nesta etapa:** `node --test scripts/load/*.test.mjs` no `9283e48`: 129 testes, 0 falhas.

## 6. Problemas comuns

| Sintoma | Causa | Saída |
|---|---|---|
| `mvnw verify` completo ou `verify.sh` morto sem mensagem (código 137 ou máquina travada) | memória insuficiente neste notebook (Failsafe com Testcontainers, ou o Compose inteiro) | rode só as classes da Unit com `-Dtest=`/`-Dit.test=` e `-Djacoco.skip=true`, como nos `unit-test-instructions.md`; a prova completa e a cobertura do backend vêm do run `ci` do commit, que precisa estar no remoto e com a árvore limpa fora dos registros do AI-DLC |
| ITs falham com `Could not find a valid Docker environment` | o Docker Desktop não está no ar | abra o Docker Desktop e espere o motor subir antes de rodar o Failsafe ou o `verify.sh` |
| `429 Too Many Requests` do Maven Central na CI ou no build da imagem | falha de infraestrutura | repita só o job que falhou e registre o caso como defeito; não mude código, Dockerfile nem workflow para contornar (`project.md`, Corrections) |
| `pnpm: command not found` no Git Bash | o pnpm não está no `PATH` | `corepack pnpm@10.18.3 ...` |
| `ERR_PNPM_BAD_PM_VERSION` | o corepack chamou outra versão do pnpm | fixe a versão: `corepack pnpm@10.18.3` |
| `DiscoveryStarvationMeasurementIT` demora | a semente tem 8,64 milhões de linhas | é esperado: 450 s na CI e uns 21 min nesta máquina |
| `pull access denied for memetrade-api` no começo do `verify.sh` | a imagem local ainda não existe; o Compose tenta o registro antes de construir | esperado; o script constrói a imagem em seguida |
| `terraform: command not found` | o Terraform não está instalado nesta máquina | os testes da IaC (`terraform -chdir=infra/terraform test`) ficam com o responsável, antes do próximo `apply` |
