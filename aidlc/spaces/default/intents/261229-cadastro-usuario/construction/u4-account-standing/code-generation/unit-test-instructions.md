# Instruções de teste: U4 `u4-account-standing`

Fontes: `code-generation-plan.md`, `rules.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real, ArchUnit e JaCoCo, já configurados. Precisa do Docker no ar.
- **App**: Jest com Testing Library, com piso de 80%. **Carga**: `node:test`.
- **Alerta**: `promtool`. **Infraestrutura**: `terraform test`, em contêiner.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='TermsReacceptanceFilterTest,SigningSessionIT,OrderGateIT' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='AccountStanding*Test,AccountStanding*IT,RegistrationCompletion*Test,RegistrationCompletion*IT,RegistrationEntry*Test,RegistrationEntry*IT,RegistrationErasureIT,RegistrationLimitsTest,InviteAttemptWindowsTest,AccountCounts*Test,AccountCounts*IT,AccountRestricted*Test,AccountRestricted*IT,BotPositions*IT,RealPositions*IT,Migration0041IT,MigrationsBackwardCompatIT,Anonymization*IT,CycleIT,OrderGateIT,DecisionConsumerIT,OrderDriverIT,SigningSessionIT,DashboardStreamIT,GuestOpenApiContractTest,RouteRegistryTest,U7ContractsTest,RiskControlContractsTest,RiskGateCatalogTest,CloseRequestMetricsTest,RetentionConformanceTest,NeverSumModesArchitectureTest,ModeBoundaryArchitectureTest,ComposeFilesTest,WaitlistAlarmParityTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**App, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest --coverage=false src/features/bots src/features/real src/lib/i18n
```

**Carga:**

```bash
node --test scripts/load/*.test.mjs
```

**Regra de alerta:**

```bash
docker run --rm -v "$PWD/infra/observability:/rules" --entrypoint promtool prom/prometheus:v3.5.0 test rules /rules/tests/waitlist-alerts.test.yml
```

**Specs**: nenhum novo. Os de hoje rodam só na CI, nos jobs `smoke` e `e2e`, com o cadastro ligado.

## Cobertura esperada

O piso é de 80% de linhas na API e no `apps/web`, sem exclusão nova.

## Volume

| Componente | Testes |
|---|---|
| Migração | 7 |
| Situação da conta | 14 |
| Completar o cadastro | 20 |
| Limites | 7 |
| Exclusão | 6 |
| Trava de rotas | 20 |
| Rotas do cadastro e da situação | 12 |
| PAPER e ciclo | 12 |
| REAL, da barreira ao envio | 16 |
| Assinatura da pessoa | 7 |
| Painel ao vivo | 5 |
| Posições | 9 |
| Contagem, agendador e infraestrutura | 6 |
| App: textos e tipos | 4 |
| Carga | 2 |
| Regra de alerta | 4 |

## Dublês e dados

- **Relógio**: sempre injetável.
- **Pessoas**: só inventadas; CPF do ajudante de teste e e-mails em `example.test`.
- **Banco**: PostgreSQL real com as migrações da aplicação; os testes de concorrência usam duas conexões e pontos de encontro, sem espera por tempo.
- **REAL**: TxSigner, rede e roteador dublados, como nos testes de hoje; nenhuma rede nem chave real.

## Regras

- Os testes dos Steps 3 a 11 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste que hoje cria conta sem cadastro com a trava ligada passa a criá-la com cadastro; a trava nunca é desligada para um teste passar.
- Um teste instável é defeito e nunca é ignorado.
