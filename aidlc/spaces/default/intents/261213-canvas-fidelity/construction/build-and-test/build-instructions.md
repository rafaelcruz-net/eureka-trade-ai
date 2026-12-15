# Instruções de build — Fidelidade ao canvas

Este intent muda os dois apps Next.js (`apps/web` e `apps/admin`) e, em dois pontos pequenos, a API:
- a busca de token na lista do scanner (U2);
- o campo `selectionKind` no resumo do bot (U3).

O TxSigner, o worker, o banco (nenhuma migração), a CSP, os pacotes, os Dockerfiles e a AWS não mudam. O único arquivo novo de fonte é a JetBrains Mono 500, nos dois apps.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- Os arquivos `code-generation-plan.md`, `unit-test-instructions.md` e `code-summary.md` de `construction/u1-base-comum`, `u2-scanner-painel`, `u3-resto-paper`, `u4-real-web` e `u5-admin`.
- `team.md`: "Ferramentas de build", "Cobertura da CI" e "Verificação dos pontos de controle". `project.md`: Walking Skeleton (2026-12-12 e 2026-12-14) e Corrections (o 429 do Maven Central).
- O log do `ci` 49656009821 (commit `181d1de`), lido com `gh run view --log`.

## Pré-requisitos

- **Node e pnpm:** Node 24 LTS (`.nvmrc` e `engines`) e pnpm 10.18.3, o do `packageManager` dos dois apps.
- **Java:** JDK e o Maven wrapper (`apps/api/mvnw`, `apps/txsigner/mvnw`).
- **Docker:** só para os testes de integração da API (Testcontainers) e para o `verify.sh`, que roda só na CI.

Nesta máquina Windows, o `pnpm` não está no PATH e o `corepack` recusa a versão fixada. As cinco Units rodaram os binários de `apps/<app>/node_modules/.bin`, que são os mesmos do `pnpm exec`. Outra saída é `npx -y pnpm@10.18.3 ...`, com o mesmo lockfile.

## Instalação das dependências

A instalação parte dos lockfiles versionados, como na CI:

```
pnpm --dir apps/web   install --frozen-lockfile
pnpm --dir apps/admin install --frozen-lockfile
```

Nenhuma variável de ambiente nova entra. Fica a configuração de hoje: o `.env` local, ignorado pelo git, e `API_ORIGIN` no servidor.

## Build e verificação estática

Estes são os passos que os jobs `frontend` e `admin` do `ci` rodam, na mesma ordem:

```
pnpm --dir apps/web lint
pnpm --dir apps/web format:check
pnpm --dir apps/web typecheck
pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/web check:api          # no job contract

pnpm --dir apps/admin lint
pnpm --dir apps/admin format:check
pnpm --dir apps/admin typecheck
pnpm --dir apps/admin exec jest --coverage
pnpm --dir apps/admin check:api
```

A API e o TxSigner (jobs `backend` e `txsigner`):

```
cd apps/api      && ./mvnw verify     # Spotless, unidade, integração, JaCoCo 80%, enforcer, ArchUnit
cd apps/txsigner && ./mvnw verify
```

O build das imagens de `apps/web`, `apps/admin`, `apps/api` e `apps/txsigner` acontece dentro do `scripts/verify.sh`, nos jobs `smoke` e `e2e`.

O `check:bundle` do web (`node scripts/guest-bundle-test.mjs`) precisa de um `next build` antes:

```
pnpm --dir apps/web build && pnpm --dir apps/web check:bundle
```

Nenhum job do `ci.yml` roda o `check:bundle` hoje. O `team.md` diz que ele roda no job `frontend`, mas o log do `ci` 49656009821 mostra que não. Ver `security-test-instructions.md`.

## Verificação de ponta a ponta e ponto de controle

```
bash scripts/verify-checkpoint.sh
```

Desde 2026-12-12, a prova de cada ponto de controle é só o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto. O `verify-checkpoint.sh` espera e confere esse run. **O `bash scripts/verify.sh` não roda nesta máquina**, porque ela não tem memória para o ambiente inteiro (`project.md`, Walking Skeleton). O `verify.sh` tem 111 casos: a linha da fatia `e2e/canvas-fidelity-slice` entrou no commit `9c55737`.

## Problemas conhecidos

- **`pnpm` fora do PATH, ou o `corepack` com outra versão:** use os binários de `node_modules/.bin` ou `npx -y pnpm@10.18.3`.
- **`next build` no Windows:** a compilação termina, mas a cópia da saída `standalone` falha com `EPERM ... symlink`, porque o Windows desta máquina não deixa criar links simbólicos. O `check:bundle` roda sobre a saída compilada mesmo assim (U4). O sinal do build é o job `smoke`, que constrói a imagem no Linux.
- **`./mvnw verify` da API morto por memória na máquina local (U2):** o JaCoCo mesclado e a suíte inteira da API são provados pelo job `backend`.
- **429 do Maven Central na CI ou no build de imagem:** é falha de infraestrutura. Repete-se só o job que falhou e registra-se o defeito. O código não muda (`project.md`, Corrections). Neste intent isso aconteceu:
  - no `backend` da U2;
  - no `txsigner` e no `smoke` da U3;
  - no `smoke` do `2eb035a`;
  - no download do Maven do `dependencies` do `security` no `c5ec61a`.
- **`prettier --check .` no Windows** avisa sobre `apps/<app>/aidlc/.aidlc-sessions/*.binding.json`. São arquivos de sessão do AI-DLC, ignorados pelo git, que não chegam à CI, porque a CI faz um checkout limpo. Na máquina local, `--ignore-path ../../.gitignore` tira o aviso (U5).

## Assumptions & Open Questions

None.
