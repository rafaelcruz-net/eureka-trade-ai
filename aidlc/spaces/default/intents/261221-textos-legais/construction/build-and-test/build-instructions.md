# Instruções de build — textos legais v4

## Pré-requisitos

Java 21 com o Maven wrapper de `apps/api`, Node 24 com pnpm nos dois apps web, Docker para a pilha de ponta a ponta. O jeito de instalar é o mesmo de hoje (`team.md`, Ferramentas de build).

## Build

- API: `cd apps/api && ./mvnw -q -DskipTests package`. Os textos da v4 vão como recurso (`src/main/resources/terms/v4/`), sem passo novo de build.
- Apps web: `pnpm install --frozen-lockfile` e `pnpm build` em `apps/web` e em `apps/admin`.
- Formatação: `./mvnw spotless:check` na API; `pnpm lint`, `pnpm format:check` e `pnpm typecheck` nos apps.

## Verificação

A prova é o run `ci` do commit, com os jobs `backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke` e `e2e`, mais o run `security`. O `verify.sh` não roda na máquina local, que não tem memória para ele (`project.md`).

## Problemas conhecidos

- No Windows local, `pnpm` não está no `PATH`. Use `npx --no-install` de dentro de cada app.
- O `mvnw verify` completo não cabe na memória local. Rode só as classes escopadas de `unit-test-instructions.md`.
