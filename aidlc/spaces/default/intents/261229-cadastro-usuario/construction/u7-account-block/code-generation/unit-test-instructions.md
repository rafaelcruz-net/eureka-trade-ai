# Instruções de teste: U7 `u7-account-block`

Fontes: `code-generation-plan.md`, `rules.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real, ArchUnit e JaCoCo, já configurados. Precisa do Docker no ar.
- **Apps**: Jest com Testing Library, com piso de 80% em cada um.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='AccountStandingsIT,AccountRestrictedCycleIT,RegistrationErasureIT' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='AccountBlock*Test,AccountBlock*IT,AccountBotRelease*IT,AccountStanding*Test,AccountStanding*IT,AccountRestricted*IT,AccountCounts*IT,BotLifecycle*Test,BotAnonymizeStopTest,UserDirectory*IT,AdminUsers*Test,AdminUsers*IT,RegistrationChange*IT,RegistrationCompletion*IT,RegistrationCorrection*IT,RegistrationErasure*IT,Anonymization*IT,Migration0043IT,MigrationsBackwardCompatIT,LockClauseSourceTest,GuestOpenApiContractTest,AdminOpenApiContractTest,RouteRegistryTest,U7ContractsTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,RetentionEnforcerDeclarationTest,PrivacyArchitectureTest,RegistrationArchitectureTest,U3ArchitectureTest,U8ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**App e admin, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest --coverage=false src/features/standing src/features/registration src/components/shell src/lib/i18n src/middleware
pnpm --dir apps/admin exec jest --coverage=false src/features/users src/lib
```

**Spec**: `e2e/registration-block` roda só na CI, nos jobs `smoke` e `e2e`, com o cadastro ligado.

## Cobertura esperada

O piso é de 80% de linhas na API, no `apps/web` e no `apps/admin`, sem exclusão nova.

## Volume

| Componente | Testes |
|---|---|
| Migração | 5 |
| Situação | 13 |
| Bloquear | 19 |
| Desbloquear e pausar | 15 |
| Compras e saídas | 12 |
| O que a pessoa alcança | 12 |
| Exclusão | 6 |
| Rotas do admin, lista e contagem | 8 |
| App: conta bloqueada | 17 |
| Admin: Usuários | 19 |
| Navegador | 4 |

## Dublês e dados

- **Relógio**: sempre injetável.
- **Pessoas**: só inventadas; CPF do ajudante de teste e e-mails em `example.test`.
- **Banco**: PostgreSQL real com as migrações da aplicação; os testes de concorrência usam duas conexões e pontos de encontro, sem espera por tempo.
- **Contas que sobram**: cada teste limpa os bloqueios que cria, porque o banco é compartilhado.

## Regras

- Os testes dos Steps 3 a 8 falham antes do código, e a falha é registrada em `code-summary.md`.
- A trava nunca é desligada para um teste passar.
- Um teste instável é defeito e nunca é ignorado.
