## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-01T19:20:27Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/domain-design/components.md > component TxSignerProductionChecks (behaviour) | O design diz que o `ProductionChecks` do TxSigner passa a recusar a partida sem `sslmode=verify-full` e `sslrootcert`, mas a classe real (`ProductionChecks.violations(Input, Supplier)`) é uma função pura cujo `Input` não tem a URL do banco, e o `Input` tem dois construtores públicos usados por chamadores existentes. O design não diz de onde a URL entra, nem como o `Input` muda sem quebrar os chamadores. O mesmo vale para o `RuntimeSettingsGuard` da API, que hoje só lê propriedades numéricas e não sabe o perfil ativo. | Registrar no design de cada guarda a origem da URL do banco (`spring.datasource.url` no `Environment`; campo novo no `Input` com o construtor antigo preservado) e como o perfil `production` é detectado. | New |
| R-02 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/domain-design/decisions.md > ADR-001 e components.md > component IdentityAccess | O `ClientIpResolver` atual usa `trustedProxies.contains(...)` (conjunto de strings) em dois pontos: no par direto e no laço de saltos do `X-Forwarded-For`. O design só fala do par direto. Se só o par direto passar a aceitar CIDR, o salto do próprio balanceador (que o ALB acrescenta ao fim da cabeça) não é reconhecido como confiável e o limite por IP volta a contar o IP do balanceador. Além disso, `InternalNetworks.invalid` fixa no texto de erro o nome `MEMETRADE_LEGAL_RATE_LIMIT_INTERNAL_NETWORKS`, então uma entrada inválida de `TRUSTED_PROXIES` falharia a partida citando a variável errada. | Dizer no design que as duas comparações do resolvedor usam as faixas CIDR (incluindo IPv4 mapeado em IPv6, já tratado em `InternalNetworks`), e que a mensagem de erro passa a nomear a variável de quem chama. Exigir um teste do salto do balanceador dentro da faixa e de um IP fora dela. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/domain-design/components.md > component ApiRuntimeSettingsGuard | O componente se chama `ApiRuntimeSettingsGuard`, mas a classe é `shared.config.RuntimeSettingsGuard`, que também roda no worker; a regra de TLS vale para os dois processos. O nome do catálogo não bate com a classe e engana o gerador de código sobre o alcance. | Renomear o componente para `RuntimeSettingsGuard` (API e worker) ou explicar o apelido. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/domain-design/decisions.md > ADR-003 | A conferência cobre só a URL das conexões de serviço. O passo do fundador "roda a migração do TxSigner" (team.md, Deployment) e a migração Flyway da API usam o banco por outro caminho de configuração, que o design não menciona. Esse caminho poderia conectar ao RDS sem TLS verificado. | Dizer se a migração do TxSigner e a da API usam a mesma URL já conferida, ou incluí-las na conferência. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/domain-design/traceability.json > FR3.2 e FR7.1 | FR3.2 (API, worker e TxSigner) aponta só para `ApiRuntimeSettingsGuard`; `TxSignerProductionChecks` não aparece em nenhuma linha. FR7.1 aponta para `Invite`, que é entidade, não componente. | Acrescentar o `TxSignerProductionChecks` ao alvo de FR3.2 e apontar FR7.1 para `IdentityAccess` (dono do `Invite`). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| traceability (leitura manual de `traceability.json`) | 21 de 21 FRn.m de `requirements.md` presentes; status só OK e N/A; nenhum GAP ou ORPHAN | Estrutura válida; os alvos de FR3.2 e FR7.1 pedem o ajuste do Minor acima. A execução do sensor em si não foi feita por este revisor. |

### Summary

O catálogo é enxuto e coerente: quatro componentes existentes, sem dependências novas e sem ciclos, e os requisitos de infraestrutura estão corretamente tratados como N/A. As duas lacunas relevantes são de implementabilidade: a origem da URL do banco nas guardas de partida e a comparação por CIDR também no laço de saltos do `X-Forwarded-For`; nenhuma bloqueia a aprovação, mas valem ser fechadas antes da geração de código.
