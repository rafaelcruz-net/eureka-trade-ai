# Resumo do código — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: Code Generation (Passo 4 e Passo 5). Data: 2026-12-01. Plano: `code-generation-plan.md` aprovado pelo fundador (Testing Contract `sha256:bd0bbf3d5ba72e048d6b13921d03aeb6acee9add3e9ff5e9f759a00d8797af31`, metodologia `custom`; como nada desta Unit está no núcleo financeiro, em dados pessoais ou na política de assinatura, valeu a ordem "implementar cada camada e depois escrever e rodar os testes dela").

## O que foi construído

- **SP-07 (FR3.1):** `TRUSTED_PROXIES` aceita IP ou faixa CIDR (IPv4 e IPv6, só literais). O `ClientIpResolver` monta um `InternalNetworks` com `parse("TRUSTED_PROXIES", ...)`, olha o par direto e, se ele for confiável, anda pelo `X-Forwarded-For` da direita para a esquerda até o primeiro salto fora das faixas. Com todos os saltos confiáveis, devolve o mais à esquerda e registra `WARN` só com a quantidade de saltos, nunca o valor do cabeçalho. Entrada inválida impede a partida com mensagem que começa por `TRUSTED_PROXIES`.
- **SP-17 (FR3.2):** `DatabaseTls.check(url, required)` (função pura) e `DatabaseTlsEnvironmentPostProcessor`, registrado em `META-INF/spring.factories`, na API (`com.memetrade.shared.config`) e no TxSigner (`com.memetrade.txsigner.infra`). O pós-processador roda antes de qualquer bean, `DataSource` ou Liquibase, então cobre a API, o worker, o `db-migrate` (`MigrationRunner`), o TxSigner e o `txsigner-migrate`. Em `production`, `MEMETRADE_DB_TLS_REQUIRED` precisa existir e ser `true`; fora dele, a variável decide (ausente = sem exigência). A URL entra por `DB_URL_PARAMS` (API) e `TXSIGNER_DB_URL_PARAMS` (TxSigner), vazias por padrão.
- **Pacote de CAs (NFR2.3):** `global-bundle.pem` baixado em **2026-12-01** de `https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem`, 114 certificados, fim de linha LF, **SHA-256 `90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b`**. Três cópias idênticas (`apps/api/rds/`, `apps/txsigner/rds/`, `infra/postgres/bootstrap/rds/`). Cada `Dockerfile` copia o arquivo no estágio final (dono root, só leitura para o usuário do app) e confere `sha256sum -c` contra o hash fixado; o mesmo hash está em `RdsCaBundleTest.PINNED_SHA256`. Registrar data e hash na mensagem do commit (pedido do plano).
- **`WorkflowsTest` (FR4.1):** a regra de permissões virou `permissionViolations(arquivo, texto)`: topo exatamente `contents: read`; nada de `pull_request_target`; nenhum `write` em job, exceto `id-token: write` no job `deploy` do `deploy.yml`; e nenhum outro `: write` no texto. Testada com textos de workflow em memória.
- **Runbook (NFR6.2):** `docs/runbooks/rds-ca-bundle.md` com o comando `openssl` que lista a validade das CAs da `us-east-1`, o passo de troca do pacote, a consulta `pg_stat_ssl` (NFR2.6) e o que fazer quando a partida é recusada.

## Arquivos criados e alterados

Criados (código de produção e configuração):
- `apps/api/src/main/java/com/memetrade/shared/config/DatabaseTls.java`
- `apps/api/src/main/java/com/memetrade/shared/config/DatabaseTlsEnvironmentPostProcessor.java`
- `apps/api/src/main/resources/META-INF/spring.factories`
- `apps/txsigner/src/main/java/com/memetrade/txsigner/infra/DatabaseTls.java`
- `apps/txsigner/src/main/java/com/memetrade/txsigner/infra/DatabaseTlsEnvironmentPostProcessor.java`
- `apps/txsigner/src/main/resources/META-INF/spring.factories`
- `apps/api/rds/global-bundle.pem`, `apps/txsigner/rds/global-bundle.pem`, `infra/postgres/bootstrap/rds/global-bundle.pem`
- `docs/runbooks/rds-ca-bundle.md`

Alterados:
- `apps/api/src/main/java/com/memetrade/identity/web/ClientIpResolver.java`
- `apps/api/src/main/java/com/memetrade/identity/domain/ratelimit/InternalNetworks.java` (`parse(settingName, cidrs)`; `parse(cidrs)` continua com o nome dos documentos legais)
- `apps/api/src/main/java/com/memetrade/identity/domain/ratelimit/LegalDocumentsRateLimiter.java` (só o Javadoc; ver desvios)
- `apps/api/src/main/resources/application.yml`, `apps/txsigner/src/main/resources/application.yml`
- `apps/api/Dockerfile`, `apps/txsigner/Dockerfile`, `infra/postgres/bootstrap/Dockerfile` (autorizados pelo fundador)

Testes criados: `InternalNetworksTest`, `ForwardedHeaderSourceTest`, `architecture/clientip/DirectPeerReadingSample` (amostra da regra), `DatabaseTlsTest`, `DatabaseTlsEnvironmentPostProcessorTest`, `DerivedDataSourcesUrlTest`, `RdsCaBundleTest` (API); `DatabaseTlsTest`, `DatabaseTlsEnvironmentPostProcessorTest` (TxSigner). Testes alterados: `ClientIpResolverTest`, `ArchitectureTest`, `WorkflowsTest` (autorizado).

Não tocados, como pedido: `.github/workflows/`, `infra/terraform/`, `docker-compose.yml`, `scripts/verify.sh`.

## Decisões de implementação

- O pós-processador roda com `Ordered.LOWEST_PRECEDENCE`, depois do que carrega os `application*.yml` e ativa os perfis, e lê a URL efetiva do ambiente (NFR2.2).
- Endurecimento além do plano: quando `spring.liquibase.url` existe, ela passa pela mesma regra (uma migração poderia conectar por uma URL própria e escapar do `verify-full`). Hoje nada na infraestrutura define essa URL.
- `DatabaseTls` lê os parâmetros da URL com decodificação de `%XX` e fica com o último valor de um parâmetro repetido, como o driver do PostgreSQL. O caminho de `sslrootcert` precisa começar por `/` (as imagens são Linux).
- As mensagens de recusa citam só o parâmetro e a variável; nunca a URL, o host, o usuário ou a senha (NFR2.4, NFR5.1). Os testes de partida capturam a saída (`OutputCaptureExtension`) e conferem que `secret` e o host não aparecem.
- A regra ArchUnit cobre `getRemoteAddr()` chamado por `HttpServletRequest` ou `ServletRequest` e tem um teste que prova que ela falha numa classe de amostra.
- `DerivedDataSourcesUrlTest` chama os cinco métodos `@Bean` reais (trava do kill switch, retenção da auditoria, auditoria de divergência, retenção do feedback, retenção do risco) com uma URL de nuvem e lê a URL de cada pool Hikari; nenhum pool conecta (`initializationFailTimeout = -1`) e todos são fechados.

## Testes e resultados

Passo 2 (antes de qualquer mudança), linha de base verde: API `ArchitectureTest` 12, `ClientIpResolverTest` 3, `WorkflowsTest` 10; TxSigner `ProductionChecksTest` 5.

Depois de `./apps/api/mvnw -q -f apps/api/pom.xml spotless:apply` e `./apps/txsigner/mvnw -q -f apps/txsigner/pom.xml spotless:apply`:

API, comando da Unit (`./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='ClientIpResolverTest,InternalNetworksTest,ForwardedHeaderSourceTest,ArchitectureTest,DatabaseTlsTest,DatabaseTlsEnvironmentPostProcessorTest,DerivedDataSourcesUrlTest,RdsCaBundleTest,WorkflowsTest' -Dsurefire.failIfNoSpecifiedTests=false`): **73 testes, 0 falhas, 0 erros** — `ClientIpResolverTest` 10, `InternalNetworksTest` 7, `ForwardedHeaderSourceTest` 3, `ArchitectureTest` 14, `DatabaseTlsTest` 7, `DatabaseTlsEnvironmentPostProcessorTest` 9, `DerivedDataSourcesUrlTest` 3, `RdsCaBundleTest` 4, `WorkflowsTest` 16.

API, testes vizinhos do código mudado (regressão, mesmo modo de execução): `LegalDocumentsRateLimiterTest` 11, `IdentityPropertiesTest` 3, `ComposeFilesTest` 28, `RealSeedProfileGuardTest` 10, `RecordedSwapProfileGuardTest` 5, `LoadtestPnlSeedProfileGuardTest` 2 — **59 testes, 0 falhas**.

TxSigner, comando da Unit (`./apps/txsigner/mvnw -q -f apps/txsigner/pom.xml test -Dtest='DatabaseTlsTest,DatabaseTlsEnvironmentPostProcessorTest,ProductionChecksTest' -Dsurefire.failIfNoSpecifiedTests=false`): **19 testes, 0 falhas** — `DatabaseTlsTest` 6, `DatabaseTlsEnvironmentPostProcessorTest` 8, `ProductionChecksTest` 5.

Imagem: `docker build -t memetrade-db-bootstrap:u1 infra/postgres/bootstrap` verde, com a linha `/bootstrap/rds/global-bundle.pem: OK` do `sha256sum -c`.

Cobertura: as classes novas e mudadas são exercitadas pelos testes acima; a medida do JaCoCo (piso de 80% no backend e no TxSigner, sem mudança de configuração) acontece no `mvnw verify` da CI.

## Testes escritos e não executados aqui

- `docker build -t memetrade-api:u1 apps/api` e `docker build -t memetrade-txsigner:u1 apps/txsigner`: não rodados localmente (opcionais pelas instruções). Cada um baixa todas as dependências Maven dentro do contêiner, pesado para a memória desta máquina Windows. A CI constrói as duas imagens e o `sha256sum -c` confere o hash; o mesmo comando já passou no build do bootstrap.
- A suíte completa (`mvnw verify` de cada aplicação, com Testcontainers e JaCoCo) e o `bash scripts/verify.sh` não foram rodados localmente, como o pedido manda. Eles rodam nos jobs `backend`, `txsigner`, `smoke` e `e2e` da CI. Os ITs com Testcontainers não definem `MEMETRADE_DB_TLS_REQUIRED` nem o perfil `production`, então o pós-processador não exige TLS neles; o Compose e o `verify.sh` continuam sem as variáveis novas (conferido por busca).

## Desvios do plano

- `LegalDocumentsRateLimiter.java` (fora da lista do plano) teve só o Javadoc reescrito: ele citava o texto `X-Forwarded-For`, e o `ForwardedHeaderSourceTest` exige que o texto apareça só no `ClientIpResolver.java`. Sem mudança de comportamento.
- Além do plano: a regra do TLS também se aplica a `spring.liquibase.url` quando ela existe (endurecimento, ver decisões), com um teste em cada aplicação.
- A regra ArchUnit ficou no `ArchitectureTest` (o plano permitia arquivo novo), para entrar no comando da Unit sem mudar as instruções de teste.
- O desenho citava também restringir `getHeader(...)` nos filtros de limite por ArchUnit; o plano aprovado pediu só a regra de `getRemoteAddr()` e o teste de fonte do texto `X-Forwarded-For`, que cobre a leitura do cabeçalho. Segui o plano.

## Pendências

- **Environment Provisioning (Terraform):** `TRUSTED_PROXIES = join(",", module.network.public_subnet_cidrs)` com teste offline (NFR3.4); `DB_URL_PARAMS`, `TXSIGNER_DB_URL_PARAMS`, `MEMETRADE_DB_TLS_REQUIRED=true`, `PGSSLMODE=verify-full` e `PGSSLROOTCERT=/bootstrap/rds/global-bundle.pem` nas definições de tarefa (NFR2.1). Sem `MEMETRADE_DB_TLS_REQUIRED=true`, a API, o worker e o TxSigner **não sobem** em `production`: isso é intencional, e a variável precisa entrar junto com a imagem nova.
- **Fundador:** aplicar o `deploy.yml` (o `WorkflowsTest` já aceita `id-token: write` só no job `deploy` dele); o commit registra a data do download e o hash do pacote.
- **Janela da mainnet (Deployment Execution, FR5.2):** consulta `pg_stat_ssl` (NFR2.6), alarmes `metrics-absent-*` (NFR5.2), `load-test` verde do mesmo SHA e repetição do C4 com TLS (NFR4.2), porque a Unit toca o TxSigner.
- Commit: não feito (pedido); fica para o fundador.
