# Instruções de build — Gráficos do canvas

Base: os `code-generation-plan.md`, `code-summary.md` e `unit-test-instructions.md` de `construction/u1-pnl-chart`, `u2-scanner-trend` e `u3-token-price-chart`; `team.md` (Way of Working, Testing Posture e Deployment) e `project.md` (Walking Skeleton, Testing Posture e Corrections).

O intent muda a API e o worker (`apps/api`: módulos `pnl`, `marketdata`, `scanner`, `shared.scheduling`, dois changesets novos, `0035-pnl-snapshot` e `0036`), o `apps/web` (gráficos em SVG, colunas do scanner e detalhe do token), uma cópia do `contrast.ts` no `apps/admin`, as composições Docker e o Terraform (pools do worker em 32 e 40, 33 e 41 com o REAL) e os cenários de carga em `scripts/load/`. O TxSigner não muda. Nenhum workflow de `.github/workflows/` mudou.

Commit de referência: `b08d6de` (U1, U2 e U3 completas).

## Pré-requisitos

- Java 21 e o Maven wrapper de `apps/api` (`./apps/api/mvnw`).
- Node 24 LTS (fixado em `.nvmrc` e em `engines`) e pnpm 10.18.3, o fixado em `packageManager`. Se o `corepack` da máquina trouxer outra versão, use `npx -y pnpm@10.18.3 ...`, com o mesmo lockfile.
- Docker de pé para os testes de integração (Testcontainers com PostgreSQL real e as migrações da aplicação) e para o `scripts/verify.sh`.
- Nenhuma variável de ambiente nova. A propriedade nova `memetrade.marketdata.trend-read-timeout` (padrão `2s`, aceita de 1 s a 5 s pela `RuntimeSettingsGuard`) já vem no `application.yml`.

## Instalação das dependências

A partir dos lockfiles versionados:

```bash
pnpm --dir apps/web install --frozen-lockfile
pnpm --dir apps/admin install --frozen-lockfile
```

Nenhuma dependência de produção nova entrou: o `pom.xml` da API e os `package.json` dos dois apps não mudaram neste intent (a lista fechada do `real-lint.test.ts` continua igual).

## Build e verificação

**Backend (job `backend` da CI):**

```bash
./apps/api/mvnw -B -ntp -f apps/api/pom.xml verify
```

Roda o enforcer, o Spotless, os testes de unidade (Surefire) e de integração (Failsafe, Testcontainers), o ArchUnit e o JaCoCo com o piso de 80% de linhas sobre o relatório mesclado (`report-merged`, em `apps/api/target/site/jacoco/`). Depois, o job confere as regras de alerta:

```bash
for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts; do
  docker run --rm -v "$PWD/infra/observability:/rules" --entrypoint promtool \
    prom/prometheus@sha256:63805ebb8d2b3920190daf1cb14a60871b16fd38bed42b857a3182bc621f4996 \
    check rules "/rules/${rules}.yml"
done
```

A lista de arquivos é fechada no `ci.yml`. Um arquivo novo de regras das passadas dos gráficos (estágio de observabilidade) só é conferido pela CI depois que o fundador o acrescenta a essa lista.

**Apps web (jobs `frontend` e `admin`):**

```bash
pnpm --dir apps/web lint && pnpm --dir apps/web format:check && pnpm --dir apps/web typecheck
pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/admin lint && pnpm --dir apps/admin format:check && pnpm --dir apps/admin typecheck
pnpm --dir apps/admin exec jest --coverage
pnpm --dir apps/admin check:api
```

**Contrato (job `contract`):** os testes de contrato do OpenAPI (`GuestOpenApiContractTest` e os demais) e `pnpm --dir apps/web check:api`, que confere que o `schema.d.ts` gerado bate com o `openapi-guest.yaml`.

**Ponta a ponta (jobs `smoke` e `e2e`):**

```bash
bash scripts/verify.sh
```

O `verify.sh` constrói as imagens, sobe o ambiente, roda os 110 casos de Playwright (inclusive `e2e/zz-pnl-chart`, logo depois de `e2e/zz-paper-real-unico`) e devolve código diferente de zero em qualquer falha.

**Cenários de carga (teste do código do cenário, fora da CI):**

```bash
node --test scripts/load/load-test-charts.test.mjs
```

## Como a prova é obtida neste projeto

Desde 2026-12-12, a prova de cada ponto de controle é só o run verde do `ci` do commit, com a árvore limpa fora dos registros do AI-DLC e o commit no remoto (`project.md`, Walking Skeleton). A máquina local não aguenta o `verify.sh` nem o `mvnw verify` completo. Por isso, neste estágio:
- o build e todas as suítes completas vêm do `ci` run `49163904407` e do `security` run `49163904496` do commit `b08d6de`;
- localmente, rodou só o comando barato `node --test scripts/load/load-test-charts.test.mjs` (o teste do cenário não roda na CI);
- os resultados por classe que os desenvolvedores rodaram em grupos pequenos estão nos `code-summary.md` das Units.

## Problemas conhecidos

- **Falta de memória na máquina local:** o `verify.sh` e o `mvnw verify` completo morrem por memória. A prova é o run do `ci` do commit.
- **Erro 429 do Maven Central na CI:** é falha de infraestrutura. Repete-se só o job que falhou e registra-se o defeito; o código não muda (`project.md`, Corrections). Neste intent isso aconteceu no `smoke` do `08bda54` e no `e2e` do `9e166fc`.
- **Listas fechadas que deixam a CI vermelha:** antes do push de uma Unit que cria rota, limpeza, migração ou arquivo copiado entre os apps, rode `RouteRegistryTest`, `U7ContractsTest`, `RetentionEnforcerDeclarationTest`, as contagens de changesets dos `Migration00xxIT`, `MetricsLabelsIT` e os testes de paridade entre `apps/web` e `apps/admin` (`project.md`, Testing Posture). Foram eles que deixaram vermelhos o `fbfae0e`, o `5f1c596` e o `bb5a4eb`.
- **`EXPLAIN` instável com tabela pequena:** os testes de plano semeiam volume e rodam `ANALYZE` antes de conferir o índice (U3, desvio 4).
- **Teste de tempo no Jest com cobertura:** os testes de tempo da geometria usam o melhor de 20 medidas; uma medida isolada passa de 16 ms com a instrumentação (U2, desvio 6; U3, achado 3).

## Assumptions & Open Questions

None.
