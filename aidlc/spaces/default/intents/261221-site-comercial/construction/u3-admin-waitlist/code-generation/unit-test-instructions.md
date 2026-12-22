# Instruções de teste: U3 `u3-admin-waitlist`

Fontes: `code-generation-plan.md`, `rules.md` e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

JUnit 5, AssertJ, Testcontainers e ArchUnit na API; Jest com Testing Library no admin; Playwright para ponta a ponta. Todas já estão configuradas. Os testes `*IT` da API precisam do Docker ligado.

## Comandos desta Unit

Todos rodam da raiz do repositório. Os da API e os do admin não dependem um do outro e podem rodar ao mesmo tempo.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='WaitlistRequestsIT,RouteRegistryTest' -Dsurefire.failIfNoSpecifiedTests=false test
corepack pnpm --dir apps/admin exec jest src/features/invites src/features/layout
```

**Testes da Unit na API:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='WaitlistAdministrationIT,AdminWaitlistRouteIT,WaitlistRequestsIT,WaitlistRouteIT,WaitlistRouteOffIT,WaitlistPrivacyIT,AdminInviteRouteIT,AdminGuestRoutesIT,AdminOpenApiContractTest,GuestOpenApiContractTest,RouteRegistryTest,U7ContractsTest,U5ContractsTest,WaitlistArchitectureTest,ArchitectureTest,MetricsLabelsIT,LogScanIT,TermsV5ContentTest,TermsV5ActivationTest,RequiredTermsVersionTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Testes da Unit no admin:**

```bash
corepack pnpm --dir apps/admin exec jest src/features/waitlist src/features/invites src/features/layout src/lib src/app src/components
corepack pnpm --dir apps/admin run check:api
```

**Lista dos casos de ponta a ponta e teste do filtro de capturas:**

```bash
corepack pnpm --dir apps/web exec playwright test --list e2e/site-waitlist e2e/u4-admin-width
corepack pnpm --dir apps/web exec jest e2e-captures
```

Os specs de ponta a ponta rodam na CI, nos jobs `smoke` e `e2e`. O `verify.sh` não roda na máquina local.

## Cobertura esperada

O piso é de 80% de linhas na API e no admin, sem exclusão nova. Build and Test o confere nas suítes completas.

## Volume

| Componente | Testes novos |
|---|---|
| Emitir e apagar, com concorrência e repetição | 14 |
| Rotas, sigilo e papel | 12 |
| Cliente HTTP do admin | 4 |
| Tela da lista | 11 |
| Diálogos e foco | 16 |
| Travas da v5 | 2 |
| Ponta a ponta | 1 caso novo e 1 tela a mais na medida de 360 px |

## Dublês e dados

- **Banco**: PostgreSQL real em contêiner, com as migrações da aplicação.
- **Relógio**: fixo na API; na tela, o relógio e o fuso são fixados no teste.
- **Falha ao auditar**: um dublê que lança erro, só no teste de S2.
- **Concorrência**: duas transações reais, coordenadas por trava, sem espera por tempo.
- **API na tela**: o cliente falso de `test-support.tsx`.
- **Dados pessoais**: só e-mails `@example.com`.

## Regras

- Os testes do Step 2 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste ajustado confere a regra nova, não perde caso e é listado no resumo.
- Um teste instável é defeito e nunca é ignorado.
