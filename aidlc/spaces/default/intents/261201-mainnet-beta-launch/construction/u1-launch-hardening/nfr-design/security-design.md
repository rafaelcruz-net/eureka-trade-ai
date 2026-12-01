# Desenho de segurança — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Design. Decisão: `nfr-design-questions.md`, Q1, opção A. Data: 2026-12-01.

## Sources

- `nfr-requirements/security-requirements.md` (NFR2.1 a NFR2.6, NFR3.1 a NFR3.5), `reliability-requirements.md`, `observability-requirements.md`, `tech-stack-decisions.md`, `performance-requirements.md` e `scalability-requirements.md` desta Unit.
- Código: `identity/web/ClientIpResolver.java`, `identity/domain/ratelimit/InternalNetworks.java`, `identity/web/LegalDocumentsRateLimitFilter.java`, `shared/config/RuntimeSettingsGuard.java`, `ops/MigrationRunner.java`, `txsigner/infra/aws/ProductionChecks.java`, `txsigner/infra/MigrationExit.java`, os dois `application.yml` e `Dockerfile`.

## 1. IP real do cliente (NFR3.1 a NFR3.5)

- `IdentityProperties.trustedProxies` (lista de strings, vinda de `TRUSTED_PROXIES`) vira um `InternalNetworks` na construção do `ClientIpResolver`. O `InternalNetworks.parse` ganha o nome da configuração como argumento, para a mensagem de erro citar `TRUSTED_PROXIES` (NFR3.3) e a dos documentos legais continuar citando a própria variável.
- `resolve(request)`: se o par direto não está nas faixas, devolve o par direto e ignora o cabeçalho. Senão, percorre o `X-Forwarded-For` da direita para a esquerda e devolve o primeiro salto fora das faixas. Se todos estão nas faixas, devolve o salto mais à esquerda e registra um aviso sem o valor do cabeçalho (NFR3.2).
- Verificação (NFR3.5), em duas partes, porque o ArchUnit não vê literais de texto:
  - uma regra ArchUnit restringe as chamadas a `HttpServletRequest.getRemoteAddr()` ao `ClientIpResolver` e ao `LegalDocumentsRateLimitFilter` (isenção das redes internas) e as chamadas a `getHeader(...)`/`getHeaders(...)` nos filtros de limite ao `ClientIpResolver`;
  - um teste JUnit que lê os arquivos de `src/main/java` confere que o texto `X-Forwarded-For` (sem diferenciar maiúsculas) só aparece no `ClientIpResolver`.
- Terraform: o módulo de rede ganha a saída `public_subnet_cidrs`, e o `api_environment` usa `TRUSTED_PROXIES = join(",", module.network.public_subnet_cidrs)` em vez de faixas escritas à mão (NFR3.4); o comentário atual de `TRUSTED_PROXIES` em `main.tf` ("fica vazio") é trocado; teste offline confere o valor.

## 2. TLS verificado com o banco (NFR2.1 a NFR2.6)

**Regra única por aplicação.** `DatabaseTls.check(String url, boolean required)` é uma função pura:
- `required = false`: aceita qualquer URL (local e CI).
- `required = true`: a URL precisa trazer `sslmode=verify-full` e `sslrootcert=` com um caminho absoluto; senão lança uma exceção que nomeia o parâmetro que falta, sem repetir a URL nem a senha (NFR2.4).

Ela existe em `com.memetrade.shared.config` (API) e em `com.memetrade.txsigner.infra` (TxSigner), porque as duas aplicações não compartilham código.

**Quem chama: um ponto só, antes de qualquer bean.** Em cada aplicação, um `DatabaseTlsEnvironmentPostProcessor` (registrado em `META-INF/spring.factories` como `org.springframework.boot.env.EnvironmentPostProcessor`) roda quando o `Environment` já está resolvido e antes de qualquer bean, `DataSource` ou Liquibase. Ele lê `spring.datasource.url` efetiva, `MEMETRADE_DB_TLS_REQUIRED` e os perfis ativos e chama `DatabaseTls.check`. Como o `SpringApplicationBuilder` do `MigrationRunner` e o contexto do TxSigner (inclusive a execução da migração, que hoje termina no `MigrationExit`) também passam pelos pós-processadores, a mesma regra cobre os cinco processos sem depender de ordem de `@Component` ou de `ApplicationRunner`.

| Processo | Perfil | `required` |
|---|---|---|
| API e worker | `production` (com `worker`) | `MEMETRADE_DB_TLS_REQUIRED`; em `production` a variável é obrigatória e precisa ser `true` |
| `db-migrate` | `migrate` | `MEMETRADE_DB_TLS_REQUIRED` |
| TxSigner | `production` | variável; obrigatória em produção |
| `txsigner-migrate` | o da migração do TxSigner | variável |
| `db-bootstrap` (psql) | — | `PGSSLMODE=verify-full` e `PGSSLROOTCERT=/bootstrap/rds/global-bundle.pem` na definição de tarefa |

O `RuntimeSettingsGuard` e o `ProductionChecks` continuam com as conferências que já têm; a do TLS fica só no pós-processador. Um teste de cada aplicação sobe o contexto com `migrate`/`production` e uma URL sem `verify-full` e confere que nenhum `DataSource` chega a ser criado.

**Imagem do `db-bootstrap`.** `infra/postgres/bootstrap/Dockerfile` também precisa do pacote (cópia em `infra/postgres/bootstrap/rds/`, mesmo hash). É um terceiro `Dockerfile`, além dos dois que o fundador autorizou; a mudança entra no plano da Code Generation para a autorização explícita dele. Sem ela, o bootstrap fica com `PGSSLMODE=require` (cifrado, sem provar o servidor) como exceção registrada, e a NFR2.1 fica `Deferred` para ele.

**Montagem da URL (NFR2.2).** API: `jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}${DB_URL_PARAMS:}`, com `DB_URL_PARAMS = "?sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem"` na nuvem. As cinco fontes de dados derivadas (`AdministrationConfig`, `MismatchAuditDataSourceConfig` e as três de retenção) usam `determineUrl()` da principal e herdam os parâmetros; um teste de ligação confere a URL efetiva de cada uma. TxSigner: `...?currentSchema=txsigner${TXSIGNER_DB_URL_PARAMS:}`, com `TXSIGNER_DB_URL_PARAMS = "&sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem"`.

**Pacote de CAs (NFR2.3).** `apps/api/rds/global-bundle.pem` e `apps/txsigner/rds/global-bundle.pem`, cópias do pacote global público do RDS baixado de `https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem`; o commit registra a data do download e o SHA-256. O hash no repositório protege contra corrupção e troca acidental, não contra quem já pode fazer commit; a origem fica rastreável pela URL e pela data, e a troca do pacote é revisada pelo fundador como qualquer commit. Cada `Dockerfile` copia o arquivo para `/app/rds/` no estágio final e confere `sha256sum -c` contra o hash fixado no próprio `Dockerfile` (mudança autorizada pelo fundador). Um teste da CI confere que as duas cópias têm o hash fixado.

**Prova real (NFR2.6):** na janela da mainnet, `select ssl from pg_stat_ssl join pg_stat_activity using (pid) where usename in (...)` mostra `true` para os logins da API, do worker e do TxSigner.
