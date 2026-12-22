# Instruções de teste: U1 `u1-site-skeleton`

Fontes: `code-generation-plan.md`, `rules.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real, ArchUnit e JaCoCo, já configurados. Precisa do Docker no ar.
- **Site**: Jest com Testing Library e `@swc/jest`, configurados no Step 2, com `coverageThreshold.global.lines = 80`.
- **Navegador**: Playwright do `apps/web`, com `@axe-core/playwright`.
- **Carga**: `node:test`. **Alertas**: `promtool`, pela imagem do Prometheus.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RetentionCatalogTest,GuestCorsPolicyTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes de unidade e de integração da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='Waitlist*Test,Waitlist*IT,EmailAddressTest,Migration0038IT,GuestCorsPolicyTest,RouteRegistryTest,U7ContractsTest,GuestOpenApiContractTest,RetentionCatalogTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,RetentionEnforcerDeclarationTest,ClientIpResolverTest,ForwardedHeaderSourceTest,ArchitectureTest,ComposeFilesTest,AuditPropertiesTest,U6SettingsTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Site, Jest da Unit** (o `apps/site` nasce nesta Unit, então todos os testes dele são dela):

```bash
pnpm --dir apps/site exec jest --coverage=false
```

**Site, build com a guarda da CSP e o peso:**

```bash
SITE_API_ORIGIN=http://localhost:8080 SITE_APP_ORIGIN=http://localhost:3000 pnpm --dir apps/site build
```

**Carga, lógica do cenário:**

```bash
node --test scripts/load/load-test-waitlist.test.mjs
```

**Alertas:**

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$PWD/infra/observability:/rules" --entrypoint promtool prom/prometheus test rules /rules/tests/waitlist-alerts.test.yml
```

**Spec da fatia, com o ambiente do `verify.sh` no ar (na CI):**

```bash
SITE_BASE_URL=http://localhost:3002 pnpm --dir apps/web exec playwright test e2e/site-waitlist
```

## Cobertura esperada

O piso é de 80% de linhas no `apps/site` e na API, sem exclusão nova na API. Build and Test o confere nas suítes completas. Meta desta Unit para o módulo `waitlist`: 90%.

## Volume

| Componente | Testes |
|---|---|
| Migração | 5 |
| Gravação e regras do pedido | 14 |
| Limpeza | 10 |
| Interface do módulo | 10 |
| Configuração | 8 |
| E-mail | 6, sobre a tabela de casos |
| Limite por IP | 8 |
| Rota, privacidade e CORS | 20 |
| Retenção | 6 |
| Métricas | 6 |
| Semeador de carga | 2 |
| Site: tema, fontes, textos e pacotes | 18 |
| Site: página e formulário | 25 |
| Site: build, CSP, peso e servidor | 22 |
| Cenário de carga | 5 |
| Regras de alerta | 9 casos |
| Spec da fatia | 9 casos |

## Dublês e dados

- **Relógio**: sempre injetável; limites exatos de 90 dias, de 1 minuto e de virada do dia UTC.
- **E-mails**: só no domínio reservado `example.com`. IPs das faixas de documentação.
- **Tabela de casos**: `apps/api/src/test/resources/waitlist/email-cases.json`, a mesma para a API e para o site.
- **Banco**: PostgreSQL real com as migrações da aplicação; cada teste limpa o que criou e não depende da ordem.
- **Navegador no Jest**: `fetch` dublado e temporizadores falsos.
- **Spec**: só um caso fala com a API de verdade, com dois envios e um e-mail novo por execução; os outros usam respostas simuladas.

## Regras

- Os testes dos Steps 4, 6 e 8 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste instável é defeito e nunca é ignorado.
