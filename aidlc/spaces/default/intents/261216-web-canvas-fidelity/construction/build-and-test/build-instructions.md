# Instruções de build — intent `261216-web-canvas-fidelity`

SHA final do código: `af02447` (U4). Partes alcançadas pelo intent: `apps/web` (U1 a U4), `apps/api` (U2 e U3: leituras novas, uma migração aditiva `0037`), `apps/admin` (só `theme.css`, fontes, `OFL.txt` e o teste de paridade; o visual não muda) e `scripts/load` (cenário `u5`). O `apps/txsigner` não mudou.

## Pré-requisitos

- Node 24 LTS (fixado em `.nvmrc` e em `engines`) e pnpm. Na máquina local de desenvolvimento o `pnpm` não está no `PATH`; os comandos locais usam `npx --no-install` de dentro de cada app (ver "Problemas conhecidos").
- JDK 21 (Temurin) e o Maven wrapper de `apps/api` e `apps/txsigner`.
- Docker com Docker Compose, só para o `scripts/verify.sh` (validador Solana local e KMS simulado). O `verify.sh` **não roda na máquina local** por falta de memória (regra do `project.md`); ele roda na CI (jobs `smoke` e `e2e`).
- Nenhum segredo no repositório: variáveis em `.env` local (modelo em `.env.example`).

## Instalação das dependências

Sempre a partir dos lockfiles versionados:

```bash
pnpm --dir apps/web install --frozen-lockfile
pnpm --dir apps/admin install --frozen-lockfile
```

O backend e o TxSigner baixam as dependências pelo Maven wrapper. Um 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou.

## Build

| Parte | Comando | Onde roda |
|---|---|---|
| `apps/web` | `pnpm --dir apps/web lint`, `format:check`, `typecheck`, `build`, `check:bundle`, `check:api` | CI `frontend` / `contract` |
| `apps/admin` | `pnpm --dir apps/admin lint`, `format:check`, `typecheck`, `check:api` | CI `admin` |
| `apps/api` | `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml verify` (Spotless, unitários, integração com Testcontainers, JaCoCo 80%, enforcer, ArchUnit) | CI `backend` |
| `apps/txsigner` | `sh apps/txsigner/mvnw -B -ntp -f apps/txsigner/pom.xml verify` | CI `txsigner` |
| Pilha local | `bash scripts/verify.sh` (sobe o Compose, espera a saúde, roda os 112 casos Playwright) | só CI `smoke` e `e2e` |

Formas locais que funcionam nesta máquina (sem `pnpm` no `PATH`):

```bash
# em apps/web
npx --no-install tsc --noEmit
npx --no-install eslint .
npx --no-install prettier --check .
# em apps/admin
npx --no-install tsc --noEmit
```

## Verificação do build

- O run `ci` 50193142200 no SHA `af02447` é a prova do build: os sete jobs verdes (`backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke`, `e2e`).
- O `frontend` faz o build do Next e o `check:bundle` ("GuestBundleTest: 2189 files of the guest build, no administrative route.").
- O `contract` confere `schema.d.ts` contra `openapi-guest.yaml` e roda `GuestOpenApiContractTest` e `AdminOpenApiContractTest` (37 testes).
- Localmente, nesta etapa: `tsc --noEmit` no `apps/web` e no `apps/admin`, os dois sem erro.

## Problemas conhecidos

- Os comandos `npx --no-install --prefix apps/web jest --config apps/web/jest.config.ts …` das instruções da U4 falham antes do primeiro teste: o `next/jest` não acha o `package.json` ("Can't resolve main package.json file"). Forma que funciona: rodar `npx --no-install jest <caminho>` de dentro de `apps/web` ou `apps/admin`.
- Os comandos `pnpm --dir apps/web exec …` das instruções da U1 a U3 funcionam na CI, mas não nesta máquina, onde o `pnpm` não está no `PATH`. Tradução: `npx --no-install <ferramenta>` de dentro do app.
- `node --test scripts/load` (instruções da U2 e da U3) falha no Node 24 local ("Cannot find module …\scripts\load"). Forma que funciona e que a CI usa: `node --test 'scripts/load/*.test.mjs'`.
- O `mvnw verify` completo da API não termina na máquina local (o failsafe é interrompido por falta de memória); a prova é o job `backend` da CI.
