# Perguntas do NFR Design — `u1-launch-hardening`

Conversa: português (Brasil). Fontes: os seis documentos de `nfr-requirements/` desta Unit (`security-requirements.md` NFR2.1 a NFR2.6 e NFR3.1 a NFR3.5); código: `shared/config/RuntimeSettingsGuard.java` (lê o `Environment`, só sobe na API e no worker), `ops/MigrationRunner.java` (perfil `migrate`, só `DataSource` e Liquibase, sem o guard), `txsigner/infra/aws/ProductionChecks.java` (função pura com `Input`), `txsigner/infra/MigrationExit.java`.

## Q1. [Arquiteto] Como as migrações ficam presas ao TLS

O `MigrationRunner` não carrega o `RuntimeSettingsGuard`, e o perfil `migrate` nunca é `production`.

A. Uma regra só, `DatabaseTls.check(url, required)` (função pura, um por aplicação: `shared.config` na API e `infra` no TxSigner), e uma variável explícita `MEMETRADE_DB_TLS_REQUIRED=true` que o Terraform põe em toda tarefa que conecta ao RDS. A API e o worker exigem a variável no perfil `production`; o `MigrationRunner`, o `MigrationExit` e o `ProductionChecks` chamam a mesma regra antes de abrir a primeira conexão. Local e CI não definem a variável (recomendado)
B. Somar o perfil `production` ao `migrate` nas tarefas de migração
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **TLS em todos os processos:** uma regra pura `DatabaseTls.check(url, required)` em cada aplicação e a variável `MEMETRADE_DB_TLS_REQUIRED=true` em toda tarefa que conecta ao RDS. A API e o worker exigem a variável em produção; as duas migrações e o TxSigner chamam a regra antes da primeira conexão; local e CI seguem sem TLS [Q1].
- O resto vem dos requisitos aprovados: CIDR no par direto e nos saltos, `DB_URL_PARAMS` e `TXSIGNER_DB_URL_PARAMS`, pacote de CAs com hash nas duas imagens, `PGSSLMODE` no bootstrap.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
