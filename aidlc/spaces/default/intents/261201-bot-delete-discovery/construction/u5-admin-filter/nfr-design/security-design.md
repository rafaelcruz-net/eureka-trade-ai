# Desenho de segurança — U5 `u5-admin-filter`

Base: `nfr-requirements/security-requirements.md` (NFR3.1 a NFR3.14), `performance-requirements.md`, `scalability-requirements.md`, `reliability-requirements.md`, `observability-requirements.md` e `tech-stack-decisions.md` desta Unit, `functional-design/functional-spec.md` (F1 a F7, seção 7), `inception/contract-design/contract-summary.md` (C5, C6, C8, C10) e `nfr-design-questions.md` (Q1).

## SD-1 — Autorização em duas camadas (NFR3.1, NFR3.2, NFR3.3)

- As quatro rotas novas ficam sob `/api/v1/admin/`, que a regra de rota do admin já protege. O controlador novo (`AdminDiscoveryController` e `AdminBetaGoalsController` no `administration.web`) chama `AdminAccess.requireAdministrator(request)` no começo de cada método. É a mesma defesa em profundidade dos controladores de admin de hoje.
- O `actor` da versão e da auditoria é o `Principal` devolvido por `requireAdministrator`. Os DTOs de entrada não têm campo de autor; o Jackson ignora um campo desconhecido, então um `createdBy` no corpo nunca chega ao domínio.
- Nenhuma assinatura de carteira nova. As travas no servidor são os mínimos (SD-2), a versão base e a contagem confirmada (SD-3).

## SD-2 — Validação no servidor (NFR3.4, NFR3.5)

- O `discovery.domain` ganha uma função pura `DefaultFilterPolicy.check(draft, current, riskLimit)` que devolve `Accepted(version, loosened)` ou uma lista de `Violation(field, code, minimum)`. Ela confere a forma (BR1.2), os mínimos (BR1.3, risco ≤ `riskLimit.mediumMax`), a versão base (BR1.5) e os valores iguais (BR1.6), nessa ordem, e é testada sem banco.
- O repositório do `discovery` só tem `INSERT` e `SELECT` em `default_filter_version`. Uma regra ArchUnit nova proíbe, no `discovery.infra`, texto SQL com `update default_filter_version` ou `delete from default_filter_version`, por varredura das constantes de texto das classes. A chave primária `version` impede duas versões com o mesmo número.

## SD-3 — Idempotência e recusas (NFR3.6, NFR3.14)

- O POST passa pelo `IdempotencyGuard` comum, com escopo `ADMIN_DEFAULT_FILTER_VERSION`. A ação e o registro da chave fazem commit juntos na transação do chamador.
- Toda recusa de domínio (422 ou 409) é uma exceção lançada dentro da ação. O rollback desfaz também o registro da chave, então a mesma chave pode ser usada de novo depois que o problema for corrigido.
- Corpo diferente com a mesma chave: 409 `IDEMPOTENCY_CONFLICT` pelo mecanismo comum.
- A tela gera uma chave nova (`crypto.randomUUID()`) a cada envio, inclusive o reenvio depois de um 409 `AFFECTED_COUNT_CHANGED`.
- Testes: um por tipo de recusa (`FILTER_INVALID`, `FILTER_BELOW_MINIMUM`, `FILTER_UNCHANGED`, `FILTER_VERSION_CONFLICT`, `AFFECTED_COUNT_CHANGED`). Em cada um, a mesma chave e o mesmo corpo, depois da correção do estado, executam a ação de novo; repetir a mesma chave e o mesmo corpo de um 201 devolve o 201 guardado.

## SD-4 — Auditoria (NFR3.7, NFR3.8; Q1)

- **Versão criada:** o `discovery.infra` publica `DEFAULT_FILTER_VERSION_CREATED` por `audit.api.AuditEventPublisher`, na mesma transação do INSERT. A aresta `discovery → audit.api` entra na regra ArchUnit do `discovery`. Se a publicação falha, a exceção desfaz o INSERT e a resposta é 503 (NFR3.7).
- **Recusa:** o `administration.infra` ganha `FilterRefusalAudit`, no desenho do `RealCreationRefusalAudit`. É uma transação própria (`REQUIRES_NEW`), síncrona, chamada pelo controlador depois que a ação lançou e o rollback aconteceu, fora da chave de idempotência. Toda recusa gera exatamente um `DEFAULT_FILTER_VERSION_REFUSED`, sem limite por hora, porque só o administrador chega à rota.
- **Falha da auditoria da recusa:** a resposta continua sendo o 4xx de domínio, porque a recusa não gravou nada. A falha vira um log ERROR com o `correlationId` e o código da recusa (Q1).
- Testes: um evento por recusa; nenhum evento de criação numa recusa; 4xx mantido com o publicador falhando na recusa; 503 sem versão com o publicador falhando na criação.

## SD-5 — Dados pessoais e logs (NFR3.9, NFR3.10, NFR3.11)

- A consulta das metas só carrega `tenantId`, instantes, modo e status. O DTO de saída converte o `tenantId` em `accountRef` com os 8 primeiros caracteres e não tem campo de carteira.
- `FirstLogin.guestFirstLogins` lê só contas com usuário `BETA_USER` e status diferente de anonimizado. O `bot_creation_fact` já some com a conta anonimizada.
- Os logs da U5 usam só ids (versão, id do administrador) e códigos. Teste: a resposta e os logs capturados de um teste com três contas não contêm nenhum dos endereços de carteira semeados.

## SD-6 — Amostra da CoinGecko (NFR3.12)

- `scripts/record-coingecko-sample.sh` roda uma classe de teste marcada para uso manual, que usa o `CoinGeckoHttp` existente com a chave lida do ambiente. A chave vai só no cabeçalho da chamada. O arquivo gravado guarda só os corpos JSON das respostas e o horário.
- O teste da amostra procura no arquivo o nome do cabeçalho da chave e textos com o formato de chave, e falha se encontrar. O Gitleaks do pré-commit e do workflow `security` cobre o arquivo como qualquer outro.

## SD-7 — Leituras fora da conta (NFR3.13)

- `DiscoveryUsage`, `FirstLogin` e `PaperFirstOrder` ficam nos pacotes `api` dos seus módulos. Uma regra ArchUnit nova diz que só classes de `com.memetrade.administration..` dependem delas. Teste com uma classe de amostra no `bots.web` que viola a regra.
