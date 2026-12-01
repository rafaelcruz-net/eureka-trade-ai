# Requisitos de segurança — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Requirements. Decisões: `nfr-requirements-questions.md`, Q1 a Q3, com o resumo confirmado. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md`: FR3.1 (SP-07), FR3.2 (SP-17), NFR2 (segurança antes dos convites) e NFR3 (antes da mainnet).
- `inception/domain-design/decisions.md`: ADR-001 a ADR-003; revisão do Domain Design (CIDR nos saltos; origem da URL e do perfil).
- CodeKB `technology-stack.md` (Spring Boot 3, pgjdbc, Temurin 21 Alpine).
- Código: `identity/web/ClientIpResolver.java`, `identity/domain/ratelimit/InternalNetworks.java`, `shared/config/RuntimeSettingsGuard.java`, `apps/txsigner/.../infra/aws/ProductionChecks.java`.

## IP real do cliente (SP-07)

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR3.1 | `TRUSTED_PROXIES` aceita IP ou faixa CIDR (IPv4 e IPv6), só literais de IP, sem DNS. | Teste de unidade: `10.40.0.0/24` confia em `10.40.0.17` e não em `10.40.1.17`; um nome de host é recusado. |
| NFR3.2 | A confiança vale no par direto e em cada salto do `X-Forwarded-For`: o resolvedor anda da direita para a esquerda e para no primeiro endereço fora das faixas. Quando todos os saltos estão nas faixas (só acontece com tráfego interno), devolve o salto mais à esquerda e registra um aviso, sem lançar erro. | Testes: com par direto e um salto do balanceador, devolve o primeiro IP de fora; um par direto fora das faixas nunca faz o cabeçalho ser lido; com todos os saltos nas faixas, devolve o mais à esquerda. |
| NFR3.3 | Uma entrada inválida impede a partida da API com uma mensagem que nomeia `TRUSTED_PROXIES` (não a variável dos documentos legais). | Teste de ligação de propriedades: `TRUSTED_PROXIES=10.40.0.0/33` falha a partida com a mensagem certa. |
| NFR3.4 | Em produção, só as duas subredes públicas do balanceador (`10.40.0.0/24`, `10.40.4.0/24`) entram em `TRUSTED_PROXIES`. | Teste offline do Terraform confere a variável do `api_environment`. |
| NFR3.5 | Todo limite por IP (login, consulta de convite, documentos legais) conta o IP devolvido pelo mesmo resolvedor. O `LegalDocumentsRateLimitFilter` continua lendo o par direto (`getRemoteAddr`) só para a isenção das redes internas, que olha o par e não o cliente. | Teste de arquitetura: só o `ClientIpResolver` lê o cabeçalho `X-Forwarded-For`; `getRemoteAddr` fica restrito ao `ClientIpResolver` e ao `LegalDocumentsRateLimitFilter`. |

## TLS verificado com o banco (SP-17)

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR2.1 | Na nuvem, todo processo que conecta ao RDS usa TLS verificado: a API e o worker (perfil `production`), o TxSigner (produção), o `db-migrate` e o `txsigner-migrate` (perfil `migrate`) com `sslmode=verify-full` e `sslrootcert` apontando para o pacote de CAs da imagem; o `db-bootstrap` (psql) com `PGSSLMODE=verify-full` e `PGSSLROOTCERT`. | Teste de partida: API e TxSigner em produção e as duas migrações com `migrate` não sobem sem `verify-full`; o Terraform (teste offline) passa os parâmetros a todas as definições de tarefa que conectam ao banco. |
| NFR2.2 | Os parâmetros entram na URL por uma variável própria, sem mudar a montagem de host, porta e nome: a API usa `jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}${DB_URL_PARAMS:}` (todas as fontes de dados da API herdam essa URL) e o TxSigner `...?currentSchema=txsigner${TXSIGNER_DB_URL_PARAMS:}` (começando por `&`). Vazias por padrão, então local e CI ficam sem TLS. As conferências de partida (`RuntimeSettingsGuard` na API, no worker e na migração; `ProductionChecks` no TxSigner e na migração dele) leem a URL efetiva e o perfil ativo do ambiente, não de valor fixo no código. | Teste de unidade das conferências com perfil e URL de entrada; teste de ligação: sem a variável, a URL local é a de hoje. |
| NFR2.3 | O pacote de CAs do RDS (`global-bundle.pem`) é versionado em `apps/api/rds/` e `apps/txsigner/rds/` (cada `Dockerfile` só enxerga a própria pasta), as duas cópias com o mesmo SHA-256, conferido no build de cada imagem; um pacote alterado falha o build. | `docker build` com o arquivo alterado falha na conferência; um teste confere que as duas cópias têm o mesmo hash. |
| NFR2.6 | A prova de que a conexão verificada funciona contra o RDS real acontece na janela da mainnet: `pg_stat_ssl` mostra `ssl = true` para as conexões da API, do worker e do TxSigner. | Conferência registrada no Deployment Execution (FR5.2). |
| NFR2.4 | Nenhuma URL do banco com senha e nenhuma senha aparecem em log ou mensagem de erro (`project.md`, Forbidden). | Teste de captura de log da recusa de partida. |
| NFR2.5 | Local e CI continuam sem TLS; nenhum teste da CI fala com RDS real. | `verify.sh` e a CI verdes sem mudança no Compose. |

## Fora desta unidade

- NFR2 e NFR3 da intenção também pedem SP-09, SP-10, SP-11, SP-13 a SP-16, SP-18 e SP-20, que são IaC ou workflow: ficam com o Infrastructure Design e o Environment Provisioning.
- SP-03, SP-04 e SP-06 ficam fora do intent (condição para ligar o REAL).
