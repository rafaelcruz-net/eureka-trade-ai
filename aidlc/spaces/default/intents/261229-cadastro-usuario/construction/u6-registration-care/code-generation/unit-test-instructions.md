# Instruções de teste: U6 `u6-registration-care`

Fontes: `code-generation-plan.md`, `rules.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real, ArchUnit e JaCoCo, já configurados. Precisa do Docker no ar.
- **Apps**: Jest com Testing Library, com piso de 80% em cada um.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RegistrationCompletionIT,RegistrationErasureIT,AccountStandingRoutesIT' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RegistrationChange*Test,RegistrationChange*IT,RegistrationCorrection*Test,RegistrationCorrection*IT,RegistrationChecks*Test,RegistrationEntry*Test,RegistrationEntry*IT,RegistrationCompletion*IT,CpfMasker*Test,CpfMasker*IT,ActionReason*Test,AdminActionReasons*IT,UserDirectory*IT,AdminUsers*Test,AdminUsers*IT,AccessSummary*Test,AccessSummary*IT,RegistrationErasure*IT,Anonymization*IT,AccountStanding*Test,AccountStandingRoutesIT,Migration0042IT,MigrationsBackwardCompatIT,GuestOpenApiContractTest,AdminOpenApiContractTest,RouteRegistryTest,U7ContractsTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,RetentionEnforcerDeclarationTest,PrivacyArchitectureTest,RegistrationArchitectureTest,U3ArchitectureTest,U8ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**App e admin, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest --coverage=false src/features/account src/features/registration src/features/data-requests src/lib/i18n
pnpm --dir apps/admin exec jest --coverage=false src/features/users src/features/data-requests src/features/layout
```

**Spec**: `e2e/registration-care` roda só na CI, nos jobs `smoke` e `e2e`, com o cadastro ligado.

## Cobertura esperada

O piso é de 80% de linhas na API, no `apps/web` e no `apps/admin`, sem exclusão nova.

## Volume

| Componente | Testes |
|---|---|
| Migração | 6 |
| Leitura e máscara | 10 |
| Conferência dos campos | 14 |
| Mudança pela pessoa | 18 |
| Motivo e correção | 20 |
| Cópia dos dados | 8 |
| Exclusão | 9 |
| Lista e busca | 13 |
| Rotas e entrada | 12 |
| App: Conta e cópia | 25 |
| Admin: Usuários e cópia | 25 |
| Navegador | 5 |

## Dublês e dados

- **Relógio**: sempre injetável.
- **Pessoas**: só inventadas; CPF do ajudante de teste e e-mails em `example.test`.
- **Banco**: PostgreSQL real com as migrações da aplicação; os testes de concorrência usam duas conexões e pontos de encontro, sem espera por tempo.

## Regras

- Os testes dos Steps 3 a 8 falham antes do código, e a falha é registrada em `code-summary.md`.
- A trava nunca é desligada para um teste passar.
- Um teste instável é defeito e nunca é ignorado.
