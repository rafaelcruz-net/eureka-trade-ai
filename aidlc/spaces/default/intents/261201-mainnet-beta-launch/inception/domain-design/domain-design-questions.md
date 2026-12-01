# Perguntas do Domain Design — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Fontes: `requirements.md` (FR3.1 SP-07, FR3.2 SP-17), CodeKB `architecture.md` e `component-inventory.md`, `team-practices.md`; código: `identity/web/ClientIpResolver.java` (só endereços exatos), `identity/domain/ratelimit/InternalNetworks.java` (faixas CIDR já usadas pelo limite dos documentos legais), `application.yml` da API e do TxSigner (URL do JDBC sem `sslmode`), `apps/api/Dockerfile` e `apps/txsigner/Dockerfile`.

O código novo deste intent é pequeno: ele não cria componente nem entidade; muda dois componentes que já existem (Identidade, na API, e a conexão com o banco da API, do worker e do TxSigner).

## Q1. [Arquiteto] Onde fica a regra do IP real do cliente (SP-07)

A. O `ClientIpResolver` passa a aceitar IP ou faixa CIDR em `TRUSTED_PROXIES`, reaproveitando o `InternalNetworks` do próprio módulo de identidade (só literais de IP, sem DNS, entrada inválida para a API na partida). Todo limite por IP continua usando esse mesmo resolvedor (recomendado)
B. Uma classe nova de CIDR no pacote compartilhado, usada pela identidade e pelos documentos legais
X. Other (please specify)

[Answer]: A

## Q2. [Arquiteto] Como o certificado do RDS chega à JVM (SP-17)

Com `sslmode=verify-full`, o driver do Postgres precisa do pacote de CAs do RDS para conferir o certificado e o nome do servidor.

A. O `Dockerfile` da API e o do TxSigner copiam o pacote de CAs do RDS (arquivo público, versionado no repositório e conferido por hash), e a URL do JDBC usa `sslmode=verify-full&sslrootcert=<arquivo>`. Muda os dois `Dockerfile`, que só mudam com a sua autorização (recomendado)
B. O pacote vai como recurso dentro do JAR e o driver o lê do classpath (`SingleCertValidatingFactory`), sem mexer no `Dockerfile`; esse validador aceita um certificado por vez, então só a CA da região `us-east-1` entra, e a troca de CA da AWS pede um commit novo
X. Other (please specify)

[Answer]: A

## Q3. [Arquiteto] Onde o `verify-full` vale

A. Só no perfil `production` (variáveis da tarefa no Terraform); o Compose local e a CI continuam com o Postgres do contêiner, sem TLS, e o `ProductionChecks` recusa subir em produção sem `sslmode=verify-full` (recomendado)
B. Em todos os ambientes, com TLS também no Postgres local
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **IP real do cliente (SP-07):** o `ClientIpResolver` aceita IP ou faixa CIDR em `TRUSTED_PROXIES`, reaproveitando o `InternalNetworks` da identidade; todo limite por IP usa esse resolvedor [Q1].
- **Certificado do RDS (SP-17):** os `Dockerfile` da API e do TxSigner copiam o pacote de CAs do RDS, versionado e conferido por hash, e a URL do JDBC usa `sslmode=verify-full&sslrootcert=<arquivo>`; você autorizou a mudança nos dois `Dockerfile` [Q2].
- **Onde vale:** só em produção; local e CI seguem sem TLS, e o `ProductionChecks` recusa subir em produção sem `verify-full` [Q3].
- **Componentes:** nenhum componente ou entidade novo; mudam a Identidade (API) e a conexão com o banco (API, worker e TxSigner).

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
