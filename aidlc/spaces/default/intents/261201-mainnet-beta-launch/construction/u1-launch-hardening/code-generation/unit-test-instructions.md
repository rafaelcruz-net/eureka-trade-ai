# Instruções de testes de unidade — `u1-launch-hardening`

Conversa: português (Brasil). Estratégia: Standard (5 a 8 testes por componente) e piso de 80% de linhas (JaCoCo, medido na CI). Ordem: implementar cada camada e depois escrever e rodar os testes dela (nenhuma parte desta Unit está no núcleo financeiro, em dados pessoais ou na política de assinatura).

## Ferramentas

JUnit 5, AssertJ, ArchUnit e o `SpringApplicationBuilder` do Spring Boot para os testes de contexto, sem banco (nenhum Testcontainers novo). Maven Wrapper de cada aplicação.

## Comandos desta Unit (só os testes da Unit)

API:

```bash
./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='ClientIpResolverTest,InternalNetworksTest,ForwardedHeaderSourceTest,ArchitectureTest,DatabaseTlsTest,DatabaseTlsEnvironmentPostProcessorTest,DerivedDataSourcesUrlTest,RdsCaBundleTest,WorkflowsTest' -Dsurefire.failIfNoSpecifiedTests=false
```

TxSigner:

```bash
./apps/txsigner/mvnw -q -f apps/txsigner/pom.xml test -Dtest='DatabaseTlsTest,DatabaseTlsEnvironmentPostProcessorTest,ProductionChecksTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Antes do primeiro teste novo (Step 2 do plano), os mesmos comandos rodam com os testes que já existem (`ClientIpResolverTest`, `WorkflowsTest`, `ProductionChecksTest`) e passam.

Imagens (conferência do hash do pacote de CAs):

```bash
docker build -t memetrade-api:u1 apps/api
docker build -t memetrade-txsigner:u1 apps/txsigner
docker build -t memetrade-db-bootstrap:u1 infra/postgres/bootstrap
```

## Cobertura esperada

As classes novas (`DatabaseTls`, os dois pós-processadores) e as mudadas (`ClientIpResolver`, `InternalNetworks`) com pelo menos 80% de linhas; o piso global de 80% do backend e do TxSigner continua.

## Dublês

- `MockHttpServletRequest` para o `ClientIpResolver`.
- `SpringApplicationBuilder` com `web(WebApplicationType.NONE)` e propriedades em memória para os pós-processadores; o teste confere que a exceção acontece antes de qualquer `DataSource`.
- Textos de workflow de exemplo em strings para o `WorkflowsTest`; nenhum acesso de rede.

## Dados de teste

Faixas privadas (`10.40.0.0/24`, `fd00::/8`), IPs de documentação (`203.0.113.7`, `2001:db8::1`) e URLs JDBC com senha fictícia (`secret`), para conferir que ela nunca aparece na mensagem.
