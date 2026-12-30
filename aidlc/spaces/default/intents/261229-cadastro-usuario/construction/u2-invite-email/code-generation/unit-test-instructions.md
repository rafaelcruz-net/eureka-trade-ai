# Instruções de teste: U2 `u2-invite-email`

Fontes: `code-generation-plan.md`, `rules.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real, ArchUnit e JaCoCo, já configurados. Precisa do Docker no ar.
- **Admin**: Jest com Testing Library, já configurado, com piso de 80%.
- **Navegador**: Playwright do `apps/web`. **Alerta**: `promtool`. **Infraestrutura**: `terraform test`, em contêiner.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='WaitlistPurgeJobTest,InviteAdministrationIT' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='InviteServiceTest,InviteEmailPurge*Test,InviteEmailPurge*IT,InviteAdministrationIT,InviteConcurrencyIT,JdbcInviteRepositoryIT,AdminInviteRouteIT,AdminWaitlistRouteIT,WaitlistAdministrationIT,WaitlistAlarmParityTest,AdminReadLatencyIT,LogScanIT,AdminOpenApiContractTest,GuestOpenApiContractTest,RouteRegistryTest,U7ContractsTest,RetentionEnforcerDeclarationTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,ComposeFilesTest,AuditPropertiesTest,U4SettingsTest,U5SettingsTest,U6SettingsTest,U7SettingsTest,U8SettingsTest,ArchitectureTest,U3ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Admin, Jest da Unit:**

```bash
pnpm --dir apps/admin exec jest --coverage=false src/features/invites src/features/waitlist
```

**Regra de alerta:**

```bash
docker run --rm -v "$PWD/infra/observability:/rules" --entrypoint promtool prom/prometheus:v3.5.0 test rules /rules/tests/waitlist-alerts.test.yml
```

**Specs**: `u8-admin-feedback`, `site-waitlist` e `u4-admin-width` precisam do ambiente do `verify.sh` e rodam só na CI, nos jobs `smoke` e `e2e`.

## Cobertura esperada

O piso é de 80% de linhas na API e no `apps/admin`, sem exclusão nova.

## Volume

| Componente | Testes |
|---|---|
| Emissão e revogação | 12 |
| Lista de espera | 7 |
| Repetição e marca | 9 |
| Limpeza, métricas e propriedades | 14 |
| Rotas, log e contrato | 10 |
| Agendador e alarme | 3 |
| Admin: lista | 8 |
| Admin: diálogo de emissão | 15 |
| Admin: diálogo da lista de espera | 3 |
| Regra de alerta | 4 |

## Dublês e dados

- **Relógio**: sempre injetável; um instante antes, no exato e depois do vencimento.
- **E-mails**: só inventados, em `example.test` ou `example.com`.
- **Chaves**: as da configuração de teste.
- **Banco**: PostgreSQL real com as migrações da aplicação; cada teste limpa o que criou e não depende da ordem.
- **Navegador no Jest**: API dublada e relógio fixo.

## Regras

- Os testes dos Steps 2 a 6 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste instável é defeito e nunca é ignorado.
