# Desenho de segurança — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (tabela de outro módulo no expurgo, no gauge e na exclusão de conta; 413 em corpo `chunked`).

## SD-1 — Rotas e isolamento (NFR3.1 a NFR3.5)

| Rota | Autenticação | Tenant | Bot de outra conta |
|---|---|---|---|
| `PUT /api/v1/bots/{botId}/draft` (seleção com `kind`) | sessão de usuário | `TenantScope.of(principal)` | 404 `BOT_NOT_FOUND`, pelo `BotDirectory.ownedByAnotherTenant` já restrito |
| `PUT /api/v1/bots/{botId}/selection` | sessão de usuário + `Idempotency-Key` | idem | idem |
| `GET /api/v1/bots/{botId}/selection/last-cycle` | sessão de usuário | idem | idem |
| `GET /api/v1/discovery/default-filter` | sessão de usuário (`BETA_USER` ou `ADMIN`); sem sessão → 401 | não é dado de cliente | — |

- Os DTOs não têm `tenantId`; o desserializador já rejeita campo desconhecido (`FAIL_ON_UNKNOWN_PROPERTIES`), o que dá 422 para um `tenantId` no corpo (NFR3.1, NFR3.7).
- Os repositórios novos (`CycleSelectionRecordRepository`, `BotCreationFactRepository`) recebem `TenantScope` em todo método chamado pelo caminho do pedido. A regra `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` ganha as classes novas da seleção na lista verificada (NFR3.3).
- O worker grava o registro de ciclo com o `tenantId` da linha do bot que ele mesmo leu (NFR3.5).

## SD-2 — Tarefas de sistema sem tenant (NFR3.11)

Cada tabela é tocada só pelo módulo dono, como a `team.md` manda ("um módulo fala com outro só pela interface pública").

- **Expurgo (dono `decision`):** `decision.infra.CycleSelectionRecordRepository.purgeOlderThan(Instant cutoff, int batch)`, que devolve `int`, chamado só pelo job `cycleSelectionPurge` do próprio `decision`. O job declara um `RetentionEnforcerDeclaration`, no padrão de `BotsRetentionDeclarationConfig`, e entra no `RetentionCatalog`. O `privacy` não lê nem apaga a tabela.
- **Gauge (dono do dado do bot `bots`, dono do registro `decision`):** o `DiscoveryStarvationJob` do `bots` lê na própria tabela os bots `ACTIVE` em descoberta com `active_since` há 24 horas ou mais (no máximo os 200 bots do beta) e chama a interface pública nova `decision.api.CycleSelectionHistory.botsWithSelectionSince(Set<UUID> botIds, Instant since)`. A interface devolve só o subconjunto de ids que teve algum ciclo com `selected_count > 0`; o `bots` conta a diferença por modo.

Só esses dois métodos não recebem `TenantScope`.

- `purgeOlderThan` devolve `int`.
- `botsWithSelectionSince` recebe e devolve `Set<UUID>`: só ids de bot, nunca tenant, mint ou outro dado.

O conjunto de ids circula só entre o `DiscoveryStarvationJob` e a interface. Ele não vai para log, métrica nem resposta web; o que sai do job é a contagem por modo.

Regra ArchUnit nova `SYSTEM_TASKS_ONLY_IN_WORKER`:
- `purgeOlderThan` só é chamado pelo job de expurgo do `decision`;
- `botsWithSelectionSince` só é chamado pelo `DiscoveryStarvationJob`;
- os dois chamadores têm `@ProcessRole(WORKER)`;
- nenhuma classe de `..web..` alcança esses métodos;
- o único tipo de retorno permitido a `botsWithSelectionSince` é `Set<UUID>`.

## SD-3 — Validação e tamanho do corpo (NFR3.6, NFR3.7) [Q4]

- `SelectionValidator` (domínio de `bots`) aplica BR1.2, BR1.3 e BR4.1 a toda gravação nova e devolve `422 BOT_SELECTION_INVALID` com `errors[]` apontando o campo; os valores recebidos nunca vão para o log.
- `SelectionBodyLimitFilter` (`OncePerRequestFilter`), só para `PUT /api/v1/bots/*/selection` e `PUT /api/v1/bots/*/draft`, registrado depois da cadeia do Spring Security. Assim uma chamada sem sessão recebe 401 antes, e o filtro roda antes do `DispatcherServlet`.
  - Com `Content-Length` acima de 16.384, o filtro responde 413 sem ler o corpo.
  - Nos demais casos, inclusive `chunked`, o filtro envolve o `InputStream` num contador que lança `PayloadTooLargeException` ao passar de 16.384 bytes lidos. Essa exceção estoura dentro do Jackson e chega como `HttpMessageNotReadableException` com essa causa. O `@RestControllerAdvice` da API ganha um caso que procura `PayloadTooLargeException` na cadeia de causas e responde `413` `ProblemDetail` com o código `PAYLOAD_TOO_LARGE`. Nada chega ao domínio, porque a desserialização falhou.
  - Testes: `Content-Length` grande dá 413; `chunked` de 20 KB sem `Content-Length` dá 413 com 0 gravações; o maior rascunho válido (todos os campos no máximo) tem menos de 4 KB.

## SD-4 — Idempotência e auditoria (NFR3.8, NFR3.12)

- `PUT /selection` passa pelo `command(...)` de `BotCommandService` com uma operação nova `IdempotentOperation.BOT_SELECTION_CHANGE`, o mesmo mecanismo comum do módulo de identidade: replay devolve a resposta guardada, sem gravação nem evento; chave igual com corpo diferente devolve o erro atual de chave reutilizada.
- `BOT_SELECTION_CHANGED` é emitido por `audit.byPerson(...)` só quando a seleção gravada difere da anterior (`kind`, regras ou mints), com `kindBefore`, `kindAfter`, `rulesBefore` e `rulesAfter` (campo e operador, sem valor), `mintsAdded`, `mintsRemoved`, a versão do bot e o `correlationId`. Nenhum endereço de carteira.

## SD-5 — Separação dos modos e REAL (NFR2.1 a NFR2.3)

- BR1.3: `SelectionValidator` recusa `DISCOVERY` com `market = REAL` nas três entradas.
- Bots REAL com regras usam o mesmo `DiscoverySelectionReader` e o mesmo `EXIT_ONLY`; o caminho de execução REAL não muda, e com a configuração padrão (`memetrade.real.enabled=false`, `txsigner.real.enabled=false`) nada assina nem envia transação. Teste com contador no TxSigner e no KMS simulado igual a 0.
- Todas as métricas novas levam `mode`; o registro de ciclo é lido por bot.

## SD-6 — Dados pessoais e logs (NFR3.9, NFR3.10)

- `CycleSelectionRecord` e `BotCreationFact` guardam só `tenant_id` como dado ligado à pessoa. A exclusão de conta do `privacy` chama, no padrão de `botwallet.api.RealAnonymization` e na mesma transação (`MANDATORY`), duas portas novas dos módulos donos. A primeira é `decision.api.SelectionRecordErasure.eraseTenant(UUID tenantId)`, que apaga os registros de ciclo do tenant. A segunda é `bots.api.CreationFactErasure.eraseTenant(UUID tenantId)`, que apaga o `BotCreationFact`. O `privacy` nunca toca essas tabelas. O teste de integração da exclusão de conta confere 0 linhas do tenant nas duas tabelas.
- Logs das rotas novas: só `botId`, `kind` e `correlationId` (teste de captura do appender).

## Sources

- `nfr-design-questions.md`: Q4 [Q4].
- `nfr-requirements/security-requirements.md`: NFR2.1 a NFR2.3, NFR3.1 a NFR3.12.
- `reviews/review-01.md` (revisão 1 do NFR Design).
- Código lido: `bots/application/BotCommandService.java` (`command`, `IdempotentOperation`, `audit.byPerson`), `bots/worker/CycleRunner.java`, `bots/infra/BotsRetentionDeclarationConfig.java` (expurgo declarado pelo módulo dono), `botwallet/api/RealAnonymization.java` (porta de exclusão de conta do módulo dono).
- `aidlc/spaces/default/memory/team.md`: Code Style (tenant, `BotDirectory`, erros); `project.md`: Forbidden e Mandated.

## Assumptions & Open Questions

1. Desvio registrado em relação a NFR3.11: o requisito dizia que as duas tarefas de sistema devolvem só `int` e `Map<Mode, Long>`, sem id de bot. Como o `cycle_selection_record` é do `decision` e o `bots` não pode ler essa tabela (revisão 1 do NFR Design), a consulta do gauge passou a ser feita em duas partes. Por isso a interface `CycleSelectionHistory.botsWithSelectionSince` devolve ao worker um conjunto de ids de bot. A garantia do requisito continua: nada disso sai do worker, e o que é publicado é só a contagem por modo. A regra ArchUnit passa a conferir o tipo `Set<UUID>` e os chamadores.
