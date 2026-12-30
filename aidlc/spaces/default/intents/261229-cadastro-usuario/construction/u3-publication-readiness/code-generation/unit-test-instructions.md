# Instruções de teste: U3 `u3-publication-readiness`

Fontes: `code-generation-plan.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **API**: JUnit 5, Testcontainers com PostgreSQL real e JaCoCo, já configurados. Precisa do Docker no ar.
- **Alerta**: `promtool`. **Infraestrutura**: `terraform` e Checkov. Os três em contêiner, sem conta da AWS.

## Comandos desta Unit

Todos rodam da raiz do repositório.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RetentionCatalogTest,TermsV5ContentTest,WaitlistAlarmParityTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**API, testes da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='RetentionCatalogTest,RetentionTableSourceTest,RetentionConformanceTest,PrivacyRetentionConformanceTest,RetentionEnforcerDeclarationTest,TermsV*Test,RequiredTermsVersionTest,RegistrationStartupTest,LegalDocuments*Test,BootstrapMaintenanceIT,RolesBootstrapIT,AnonymizationObservabilityIT,RegistrationTerraformTest,WaitlistAlarmParityTest,ComposeFilesTest,LogScanIT' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Regra de alerta:**

```bash
docker run --rm -v "$PWD/infra/observability:/rules" --entrypoint promtool prom/prometheus:v3.5.0 test rules /rules/tests/waitlist-alerts.test.yml
```

**Terraform**, numa cópia da pasta fora do repositório, para não deixar arquivos: `terraform fmt -check -recursive`, `init -backend=false`, `validate` e `test`, com a imagem `hashicorp/terraform:1.9.8`; e Checkov com `bridgecrew/checkov:3`.

## Cobertura esperada

O piso é de 80% de linhas na API, sem exclusão nova.

## Volume

| Componente | Testes |
|---|---|
| Prazos | 6 |
| Texto da v6 | 9 |
| v6 sem valer e aprovada numa cópia | 7 |
| Preparo do banco e log | 8 |
| Nomes, valores e paridade | 3 |
| Terraform | 11 |
| Regra de alerta | 4 |

## Dublês e dados

Só pessoas inventadas, com e-mail em `example.test`. Relógio fixo. As chaves dos testes são geradas na hora ou óbvias de teste, e nenhuma se parece com um valor real. A v6 "aprovada" existe só numa cópia temporária criada pelo teste.
