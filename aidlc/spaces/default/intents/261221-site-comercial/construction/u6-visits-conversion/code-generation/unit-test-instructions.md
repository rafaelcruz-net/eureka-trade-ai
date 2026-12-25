# Instruções de teste: U6 `u6-visits-conversion`

Fontes: `code-generation-plan.md`, `security-design.md` (SD-11), `rules.md` e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

Tudo já existe no projeto: JUnit 5 e Testcontainers na API, Jest no `apps/site` e no `apps/admin`, Playwright no `apps/web`, `node:test` na carga, Terraform 1.9.8 e `promtool` em contêiner. O Docker precisa estar no ar. Nenhum teste chama a AWS nem a internet.

## Comandos desta Unit

Todos rodam da raiz do repositório, com o Bash.

**Conferência antes do primeiro teste (Step 1), com um teste que já existe e passa:**

```bash
(cd apps/api && ./mvnw -q test -Dtest=WaitlistIpLimiterTest -Djacoco.skip=true)
```

**API, testes de unidade:**

```bash
(cd apps/api && ./mvnw -q test -Dtest='OriginWindowsTest,WaitlistIpLimiterTest,WaitlistGateFilterTest,DeclaredRobotTest,SiteVisitServiceTest,VisitGateFilterTest,SiteVisitsAlarmParityTest,SiteVisitsArchitectureTest,WaitlistSummaryCalculatorTest,GuestCorsPolicyTest,AuthenticationFilterTest' -Djacoco.skip=true)
```

**API, testes de integração:**

```bash
(cd apps/api && ./mvnw -q verify -Dtest=NoUnitTest -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='Migration0039IT,SiteVisitsRouteIT,SiteVisitsStoreIT,SiteVisitsPrivacyIT,AdminWaitlistSummaryIT' -Djacoco.skip=true)
```

**Site:**

```bash
(cd apps/site && node node_modules/jest/bin/jest.js src/features/visits src/client.test.tsx --coverage=false)
```

**Admin:**

```bash
(cd apps/admin && node node_modules/jest/bin/jest.js src/features/waitlist src/lib/percent.test.ts --coverage=false)
```

**Carga:**

```bash
node --test scripts/load/load-test-waitlist.test.mjs
```

**Terraform, depois do `init` descrito nas instruções da U5:**

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/terraform hashicorp/terraform:1.9.8 test -no-color -filter=tests/waitlist_api.tftest.hcl -filter=tests/observability_metrics.tftest.hcl
```

**Regras de alerta:**

```bash
MSYS_NO_PATHCONV=1 docker run --rm --entrypoint promtool -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/observability/tests prom/prometheus@sha256:63805ebb8d2b3920190daf1cb14a60871b16fd38bed42b857a3182bc621f4996 test rules site-visits-alerts.test.yml
```

Os casos de ponta a ponta novos ficam em `apps/web/e2e/site-waitlist`, que o `verify.sh` já roda na CI. O `verify.sh` não roda na máquina local.

## Cobertura esperada

O piso de 80% de linhas da API, do `apps/site` e do `apps/admin` é conferido por Build and Test na suíte completa. Nenhuma exclusão nova entra.

## Volume

| Componente | Testes novos |
|---|---|
| Janelas por origem | 4 |
| Regra de robôs | 6 |
| Serviço e gravação | 8 |
| Entrada da rota e rota | 14 |
| Privacidade da contagem | 4 |
| Migração | 4 |
| Resumo na API | 11 |
| Chamada do site | 8 |
| Bloco do resumo e porcentagem | 13 |
| Alertas, alarmes e fronteiras | 6 |
| Carga | 4 |
| Ponta a ponta | 3 |

## Dublês e dados

- **Relógio**: sempre o injetável, também nas bordas do dia UTC.
- **Banco**: PostgreSQL em contêiner, com as migrações da aplicação. A linha presa é simulada por outra transação aberta.
- **Navegador**: a resposta da contagem é simulada, menos no caso que soma de verdade.
- **Dados pessoais**: nenhum. Os IPs são das faixas de documentação.

## Regras

- Um teste ajustado confere a mesma regra, não perde caso e é listado no resumo.
- Nenhum limite muda para um teste passar.
- Um teste instável é defeito e nunca é ignorado.
