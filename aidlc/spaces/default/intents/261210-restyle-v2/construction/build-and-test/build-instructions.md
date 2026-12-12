# Instruções de build — Reestilização v2

Base: os `code-summary.md` e `unit-test-instructions.md` de `construction/u1-theme-base`, `u2-paper-screens`, `u3-real-screens`, `u4-admin` e `u5-canvas-charts`, e `team.md` (Way of Working e Testing Posture).

A reestilização só muda os dois apps Next.js (`apps/web` e `apps/admin`). A API, o worker, o TxSigner, o banco e a AWS não mudam, e o build deles segue o de sempre.

## Pré-requisitos

- Node 24 LTS (fixado em `.nvmrc` e em `engines`).
- pnpm 10.18.3, o fixado em `packageManager` dos dois apps. Nesta máquina o `corepack` traz o pnpm 12.16.1 e recusa a versão fixada (`ERR_PNPM_BAD_PM_VERSION`), então os comandos rodam como `npx -y pnpm@10.18.3 ...`. Isso usa exatamente o mesmo lockfile.
- Para a verificação de ponta a ponta: Docker Desktop de pé e memória suficiente para o ambiente inteiro do `verify.sh`.

## Instalação das dependências

Nos dois apps, a partir do lockfile versionado:

```
cd apps/web   && npx -y pnpm@10.18.3 install --frozen-lockfile
cd apps/admin && npx -y pnpm@10.18.3 install --frozen-lockfile
```

Nenhuma variável nova de ambiente entra. A configuração de hoje fica: o `.env` local, ignorado pelo git, e `API_ORIGIN` no servidor.

## Build e verificação estática

```
cd apps/web   && npx -y pnpm@10.18.3 exec tsc --noEmit
cd apps/web   && npx -y pnpm@10.18.3 exec eslint .
cd apps/web   && npx -y pnpm@10.18.3 exec prettier --check src e2e
cd apps/admin && npx -y pnpm@10.18.3 exec tsc --noEmit
cd apps/admin && npx -y pnpm@10.18.3 exec eslint .
cd apps/admin && npx -y pnpm@10.18.3 exec prettier --check src
```

O build das imagens (os `Dockerfile` de `apps/web`, `apps/admin`, `apps/api` e `apps/txsigner`) acontece dentro do `scripts/verify.sh` e dos jobs `smoke` e `e2e` da CI. Os Dockerfiles não mudaram neste intent.

## Verificação de ponta a ponta

```
bash scripts/verify.sh
```

O comando do ponto de controle é `bash scripts/verify-checkpoint.sh`. Ele roda primeiro o `verify.sh` local; se a máquina não aguentar, usa o run do `ci` do mesmo commit (`team.md`, Walking Skeleton).

## Problemas conhecidos

- **`corepack` com outra versão do pnpm:** use `npx -y pnpm@10.18.3`, como acima.
- **`lint-rules.test.ts` e `real-lint.test.ts` vermelhos ao rodar o Jest pelo caminho direto** (`node node_modules/jest/bin/jest.js`): o ESLint não acha o `eslint-plugin-react-hooks` a partir do `eslint-config-next`. Pelo `pnpm exec`, os dois testes passam. Rode o Jest sempre pelo `pnpm exec`.
- **Verificação local morta por memória:** o `verify.sh` sobe o ambiente inteiro e o Claude Code pode interrompê-lo. A prova passa a ser o run do `ci` do commit.
- **Erro 429 do Maven Central na CI:** é falha de infraestrutura. Repete-se só o job que falhou e registra-se o defeito; o código não muda (`project.md`, Corrections).

## Assumptions & Open Questions

None.
