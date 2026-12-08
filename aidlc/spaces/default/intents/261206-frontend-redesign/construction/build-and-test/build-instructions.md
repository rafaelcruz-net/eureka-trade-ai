# Instruções de build — intent `261206-frontend-redesign`

Data: 2026-12-08. Commit de referência: `43aa917` (HEAD de `main`, no remoto), com as quatro Units: `u1-web-foundation`, `u2-web-paper-screens`, `u3-web-real-screens` e `u4-admin`. Scope `mvp`, Test Strategy `Standard`.

O intent só troca o visual do `apps/web` e do `apps/admin` (Tailwind CSS v4 e shadcn/ui). Nenhuma chamada à API, regra de negócio, migração, contrato ou parte do backend mudou. Por isso o build que importa aqui é o dos dois apps Next.js; o backend, o TxSigner e o contrato continuam no mesmo build da CI, sem mudança.

Fontes: `code-generation-plan.md`, `code-summary.md` e `unit-test-instructions.md` das quatro Units; `.github/workflows/ci.yml`; `apps/web/package.json` e `apps/admin/package.json`; `team.md` (Way of Working, Testing Posture, Code Style).

## 1. Pré-requisitos

| Ferramenta | Versão | Observação |
|---|---|---|
| Node.js | 24 LTS (`.nvmrc` e `engines`) | o mesmo da CI |
| pnpm | 10.18.3 por `corepack` (`corepack pnpm@10.18.3`) | sem workspace pnpm: cada app instala sozinho (ADR-001 do intent) |
| Docker e Docker Compose | os de hoje | só para o `scripts/verify.sh` e para o `docker build --target build` que mede o tamanho das rotas |
| Playwright (Chromium) | 1.56, do `apps/web` | `pnpm --dir apps/web exec playwright install --with-deps chromium` |
| JDK 21 e Maven Wrapper | os de hoje | só para o backend e o TxSigner, sem mudança neste intent |

Pacotes novos deste intent, todos com versão exata e publicados há mais de 5 dias (U1 e U4, `code-summary.md` seção 1):

- `dependencies` dos dois apps: `@radix-ui/react-dialog` 1.3.1, `@radix-ui/react-alert-dialog` 1.2.1, `@radix-ui/react-slot` 1.5.0, `@radix-ui/react-label` 2.1.17, `@radix-ui/react-separator` 1.2.0, `lucide-react` 1.84.0, `clsx` 2.1.1, `tailwind-merge` 3.7.2 e `class-variance-authority` 0.7.1. Só no `apps/web`: `get-nonce` 1.0.1 (dependência direta, importada pelo `NonceProvider`).
- `devDependencies` dos dois apps: `tailwindcss` 4.3.5 e `@tailwindcss/postcss` 4.3.5. O `postcss` continua 8.5.28 pelo `pnpm.overrides`.

A U2 e a U3 não acrescentaram pacote (`git diff 36c5bb6 HEAD -- apps/web/package.json apps/web/pnpm-lock.yaml` vazio); a U3 não mudou o `apps/admin` desde a U4 (`git diff 6fd45cd HEAD` dos mesmos arquivos do admin vazio).

## 2. Ambiente

- Nenhuma variável nova. Os dois apps continuam lendo as variáveis de hoje (`NEXT_PUBLIC_*` só com a origem pública da API). Nenhum segredo entra em `NEXT_PUBLIC_*` (`project.md`, Forbidden).
- Fontes: Inter (400, 500, 600) e JetBrains Mono (400) por `next/font/google`, baixadas no build e servidas pelo próprio app (a CSP só aceita `font-src 'self'`). Nos testes Jest, `jest.setup.ts` simula o `next/font/google` nos dois apps, então nenhum teste usa rede.
- Configuração do Tailwind: `postcss.config.mjs` em cada app e o `@theme` no `src/app/theme.css`; não existe `tailwind.config.js`. O `theme.css` é igual byte a byte nos dois apps (conferido nesta etapa com `diff`).
- Fim de linha LF (`.gitattributes`, `.editorconfig`).

## 3. Instalação

Na raiz do repositório:

```bash
corepack pnpm@10.18.3 --dir apps/web install --frozen-lockfile
corepack pnpm@10.18.3 --dir apps/admin install --frozen-lockfile
```

A CI instala igual, a partir dos lockfiles versionados (`project.md`, Mandated).

## 4. Build

| Passo | Comando | Onde roda |
|---|---|---|
| Lint | `corepack pnpm@10.18.3 --dir apps/web exec eslint .` e o mesmo no `apps/admin` | CI (`frontend`, `admin`) e local |
| Formatação | `corepack pnpm@10.18.3 --dir apps/web exec prettier --check .` e o mesmo no `apps/admin` | CI e local (ver a seção 6 sobre a pasta `aidlc/.aidlc-sessions`) |
| Tipos | `corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit` e o mesmo no `apps/admin` | CI e local |
| Tipos gerados da API | `corepack pnpm@10.18.3 --dir apps/web run check:api` e `--dir apps/admin run check:api` | CI (`contract` e `admin`) e local |
| Build de produção do web | `docker build --target build -f apps/web/Dockerfile .` (roda `next build` e o `guest-bundle-test.mjs`) | CI (imagens do `verify.sh`, jobs `smoke` e `e2e`) e local com memória suficiente |
| Build de produção do admin | `docker build --target build -f apps/admin/Dockerfile .` | o mesmo |
| Imagens completas | `bash scripts/verify.sh` (sobe a composição de teste) | CI (`smoke`, `e2e`) |

No Windows, o `next build` fora do contêiner falha ao copiar a saída `standalone` (EPERM em links simbólicos, registro da U1). Por isso as tabelas de tamanho por rota das Units vêm do estágio `build` dos Dockerfiles.

## 5. Verificação do build

1. Lint, formatação, tipos e `check:api` verdes nos dois apps.
2. `jest --coverage` com o piso de 80% de linhas em cada app (`coverageThreshold.global.lines = 80`), sem exclusão nova no `collectCoverageFrom`.
3. `docker build --target build` verde nos dois apps; no web, o `guest-bundle-test.mjs` não acha nenhuma rota administrativa no pacote.
4. `bash scripts/verify.sh` termina com `walking skeleton verified`; nesta etapa a prova é o run `ci` 47966412347 do `43aa917` (seção 2 do `test-results.md`), porque a máquina local não sobe o ambiente (memória; `team.md`, "Verificação dos pontos de controle").

## 6. Problemas comuns

| Sintoma | Causa | O que fazer |
|---|---|---|
| `prettier --check .` acusa `aidlc/.aidlc-sessions/*.binding.json` | arquivo local do AI-DLC dentro do app, ignorado pelo `.gitignore` da raiz (`**/aidlc/.aidlc-sessions/`) e inexistente na CI | rodar com `--ignore-path .prettierignore --ignore-path .gitignore --ignore-path ../../.gitignore`, ou `prettier --check src e2e` |
| `pnpm exec playwright` não acha o binário | resolução do `pnpm exec` nesta máquina | usar `apps/web/node_modules/.bin/playwright` a partir de `apps/web` |
| `playwright test --list` lista 0 casos | sem filtro, o Playwright tenta carregar `e2e/support/test-wallet.test.ts` (que é do Jest) | passar o filtro `"spec.ts"` |
| `next build` falha com EPERM no Windows | links simbólicos da saída `standalone` | medir pelo `docker build --target build` |
| `verify.sh` morre por falta de memória | notebook com pouca memória | prova pelo `ci` verde do mesmo commit, com a árvore limpa fora dos registros do AI-DLC |
| Erro 429 do Maven Central no `backend` ou no build da imagem | falha de infraestrutura | repetir só o job e registrar o caso (`project.md`, Corrections); o código não muda |
| Estilo de um diálogo do Radix some só no navegador | `<style>` da trava de rolagem sem o nonce, bloqueado pela CSP estrita | o `NonceProvider` registra o nonce do `x-nonce`; os specs `csp-radix` e `u3-real-csp` falham em qualquer violação |
