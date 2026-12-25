# Instruções de build: intent `261221-site-comercial`

Todos os comandos rodam da raiz do repositório, com o Bash.

## Pré-requisitos

- Java 21, Node 24 LTS (`.nvmrc`), Docker no ar e `corepack` ligado.
- Terraform 1.9.8, Checkov 3 e `promtool` rodam em contêiner.
- Nenhuma credencial da AWS e nenhum segredo são necessários.

## Dependências

```bash
(cd apps/site && corepack pnpm install --frozen-lockfile)
(cd apps/admin && corepack pnpm install --frozen-lockfile)
(cd apps/web && corepack pnpm install --frozen-lockfile)
```

A API e o TxSigner baixam as dependências pelo wrapper do Maven.

## Build

| Parte | Comando | O que confere |
|---|---|---|
| Site | `(cd apps/site && SITE_API_ORIGIN=http://localhost:8080 SITE_APP_ORIGIN=http://localhost:3000 node scripts/build.ts)` | saída estática em `apps/site/out/`, CSP por hash e peso |
| API | `(cd apps/api && ./mvnw verify)` | build, testes, cobertura e formatação |
| Admin | `(cd apps/admin && corepack pnpm build)` | build de produção |
| App | `(cd apps/web && corepack pnpm build)` | build de produção |

O build do site falha se um script sem hash, um `style` ou um recurso de fora aparecer na página, ou se um peso passar do limite.

## Conferências estáticas

- **Site**: `lint`, `format:check` e `typecheck` do `apps/site`.
- **Admin**: `(cd apps/admin && node scripts/check-api-types.mjs)`.
- **Terraform**: `fmt -check -recursive`, `validate` e Checkov, com os comandos de `u5-site-infra/code-generation/unit-test-instructions.md`.
- **Alertas**: `promtool check rules` em `infra/observability/`.

Nenhum `plan` contra a conta real e nenhum `apply` fazem parte desta etapa.

## Problemas conhecidos

| Sintoma | Causa e saída |
|---|---|
| Erro 429 do Maven Central | falha de infraestrutura; repita só o job |
| `pnpm` não encontrado | use `corepack pnpm`, dentro da pasta do app |
| `node --test scripts/load` não acha o módulo | passe os arquivos: `scripts/load/*.test.mjs` |
| Teste da `Permissions-Policy` falha numa cópia do Terraform | ele lê `apps/site/scripts/site-server.ts`; copie esse arquivo também |
| `verify.sh` na máquina local | não rode, por falta de memória; a prova é o `ci` |
