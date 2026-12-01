## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-01T21:57:44Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | apps/api/src/main/java/com/memetrade/identity/domain/ratelimit/InternalNetworks.java > `literal(String)` (regex `IPV4`, comentário "Safe: the value is a literal") | O regex `^d{1,3}(.d{1,3}){3}$` aceita `999.1.1.1`, que não é um IPv4 válido. `InetAddress.getByName` então trata o texto como nome de host e faz consulta DNS. Reproduzi com `-Djdk.net.hosts.file`: `999.1.1.1` resolveu para `10.99.99.99`. Como atrás do balanceador o par direto é sempre confiável, qualquer cliente externo pode mandar `X-Forwarded-For: 999.1.1.1` e provocar uma consulta DNS bloqueante por requisição. Isso contradiz o contrato do próprio arquivo ("never a host name: no DNS lookup ever happens") e o NFR3.1. Nenhum teste cobre octeto acima de 255. | Validar cada octeto (0 a 255) antes de chamar `InetAddress`, ou converter os bytes por conta própria sem passar por `getByName`. Acrescentar a `InternalNetworksTest` e a `ClientIpResolverTest` casos com `999.1.1.1`, `256.0.0.1` e `1.2.3.4.5`, conferindo que não há resolução (por exemplo, com `-Djdk.net.hosts.file` ou um resolvedor falso) e que o salto é tratado como não confiável. | New |
| R-02 | Minor | apps/api/src/main/java/com/memetrade/shared/config/DatabaseTlsEnvironmentPostProcessor.java > `required(Environment)` | Fora do perfil `production`, inclusive no `db-migrate` (perfil `migrate`, que usa a credencial do dono do esquema), a regra só vale se a variável `MEMETRADE_DB_TLS_REQUIRED=true` estiver na definição da tarefa. Sem ela, a migração na nuvem conecta sem verificação e sem erro. Isso segue o `security-design.md`, mas a garantia depende do Terraform, que está adiado para o Environment Provisioning (NFR3.4 e NFR2.1). | Registrar no `code-summary.md` e na lista de conferências do Environment Provisioning que a tarefa `db-migrate` e a `txsigner-migrate` precisam receber `MEMETRADE_DB_TLS_REQUIRED=true`, com teste offline do Terraform. Avaliar exigir a variável também quando o perfil for `migrate` e `spring.datasource.url` apontar para host que não seja local. | New |
| R-03 | Minor | apps/api/src/main/java/com/memetrade/identity/web/ClientIpResolver.java > `resolve`, `request.getHeader(FORWARDED_FOR_HEADER)` | `getHeader` devolve só a primeira linha do cabeçalho. Se o balanceador ou o contêiner entregar o cabeçalho em mais de uma linha, o salto que o proxy confiável acrescentou pode ficar fora da leitura, e um valor forjado na primeira linha passa a valer como cliente. Nenhum teste cobre cabeçalho repetido. | Juntar todas as linhas (`getHeaders`) com vírgula antes de dividir os saltos, e acrescentar um teste com duas linhas de `X-Forwarded-For`. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| traceability (sensor, `traceability.json`) | Leitura manual: OK, Deferred e N/A coerentes. Cada alvo OK é um arquivo existente do manifesto. NFR2.6, NFR3.4, NFR4.2 e NFR5.2 ficam Deferred com o destino nomeado. | Sem GAP nem ORPHAN encontrado. |
| `./apps/api/mvnw test` nos 9 testes do escopo da Unit (`ClientIpResolverTest`, `InternalNetworksTest`, `ForwardedHeaderSourceTest`, `ArchitectureTest`, `DatabaseTlsTest`, `DatabaseTlsEnvironmentPostProcessorTest`, `DerivedDataSourcesUrlTest`, `RdsCaBundleTest`, `WorkflowsTest`) | 73 testes, 0 falhas, BUILD SUCCESS (com `-Djacoco.skip=true`) | Passam. A saída de partida recusada não traz URL nem senha. |
| `./apps/txsigner/mvnw test` (`DatabaseTlsTest`, `DatabaseTlsEnvironmentPostProcessorTest`, `ProductionChecksTest`) | 19 testes, 0 falhas, BUILD SUCCESS | Passam. |
| SHA-256 das três cópias de `global-bundle.pem` | `90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b` nas três, sem CR; `git ls-files --eol` mostra `w/lf` | Confere com os três `Dockerfile` e o `.gitattributes` (`eol=lf`), então a conferência `sha256sum -c` não quebra por fim de linha. |
| Prova manual de DNS em `InetAddress.getByName("999.1.1.1")` | Resolveu pelo arquivo de hosts | Confirma o achado Major. |

### Summary

A Unit está implementável e os testes do escopo passam. O pós-processador de TLS roda antes de qualquer bean nos cinco processos, a mensagem de recusa não vaza URL, o hash do pacote de CAs confere e o `WorkflowsTest` recusa `write` fora do `id-token` do job `deploy`. O defeito que pesa é a validação de IPv4 em `InternalNetworks`, que deixa um salto forjado do `X-Forwarded-For` provocar consulta DNS, contra o contrato "só literais". Com 1 Major e 2 Minor o veredicto é READY, mas recomendo corrigir o Major antes de aprovar.
