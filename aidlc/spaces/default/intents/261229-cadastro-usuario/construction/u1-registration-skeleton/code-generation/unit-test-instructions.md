# Instruções de teste: U1 `u1-registration-skeleton`

Fontes: `code-generation-plan.md`, `rules.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real, ArchUnit e JaCoCo, já configurados. Precisa do Docker no ar.
- **App**: Jest com Testing Library, já configurado, com piso de 80%.
- **Navegador**: Playwright do `apps/web`. **Carga**: `node:test`.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='LoginVerificationServiceTest,AuditEventValidatorTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes de unidade e de integração da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='Registration*Test,Registration*IT,Cpf*Test,CountryCodesTest,RequestDigestTest,EmailAddressTest,InviteAttemptWindowsTest,JdbcRegistrationStoreIT,Migration0040IT,MigrationsBackwardCompatIT,AnonymizationMigrationIT,LoginVerificationServiceTest,InviteLookupIT,AuditEventValidatorTest,SensitiveValueScannerTest,AnonymizationServiceTest,AnonymizationIT,SmokeInviteSeederIT,SmokeWalletToolTest,RouteRegistryTest,U7ContractsTest,GuestOpenApiContractTest,RetentionCatalogTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,RetentionEnforcerDeclarationTest,ArchitectureTest,U3ArchitectureTest,ComposeFilesTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**App, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest --coverage=false src/features/registration src/features/auth/InviteScreen.test.tsx
```

**Carga, lógica dos cenários que criam conta:**

```bash
node --test scripts/load/load-test-registration.test.mjs scripts/load/load-test-data-requests.test.mjs scripts/load/load-test-reacceptance.test.mjs scripts/load/load-test-real.test.mjs
```

**Spec da fatia**: `apps/web/e2e/user-registration` precisa do ambiente do `verify.sh`, com chaves e convite gerados por ele. Roda só na CI, nos jobs `smoke` e `e2e`.

## Cobertura esperada

O piso é de 80% de linhas na API e no `apps/web`, sem exclusão nova. Build and Test o confere nas suítes completas. Meta desta Unit para o pacote do cadastro: 90%.

## Volume

| Componente | Testes |
|---|---|
| Migração | 6 |
| E-mail comum | 4, sobre a tabela de casos |
| Campos, idade e CPF | 24 |
| Cifra e marca | 10 |
| Chaves e subida | 12 |
| Gravação | 8 |
| Limites | 8 |
| Criação | 20 |
| Auditoria e verificador de valores | 8 |
| Exclusão | 10 |
| Rotas e métricas | 22 |
| Semeadores e composições | 8 |
| App: formulário | 24 |
| App: tela do convite | 26 |
| Carga | 5 |
| Spec da fatia | 6 casos |

## Dublês e dados

- **Relógio**: sempre injetável; virada do dia em São Paulo, 18 anos exatos, 29 de fevereiro, janelas de 1 minuto e de 1 hora.
- **Pessoas**: só inventadas. CPF do ajudante de teste, com semente fixa; e-mail em `example.test`; nome que diz ser de teste.
- **Chaves**: geradas no próprio teste ou na configuração de teste, sem valor de produção.
- **Banco**: PostgreSQL real com as migrações da aplicação; cada teste limpa o que criou e não depende da ordem.
- **Navegador no Jest**: `fetch` e carteira dublados, temporizadores falsos.

## Regras

- Os testes dos Steps 4 a 12 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste instável é defeito e nunca é ignorado.
