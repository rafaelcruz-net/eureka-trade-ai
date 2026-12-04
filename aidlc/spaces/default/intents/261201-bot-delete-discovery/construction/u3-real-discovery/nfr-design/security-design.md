# Desenho de segurança — U3 `u3-real-discovery`

## SD-1 — Aceite nas rotas existentes (NFR3.1, NFR3.2, NFR3.4)

- **Rotas.** Nenhuma rota nova. O campo `realDiscoveryAccepted` entra em `DraftInput` (lido só na etapa 3) e em `RawSelection` (lido só em `PUT /selection`). As duas rotas continuam no `BotController`, sob a cadeia de segurança dos bots, com `Idempotency-Key` e, na seleção, `If-Match`.
- **Tenant e pessoa.** Saem do `Principal` do contexto de autenticação. O `BotCommandService` lê o bot sob a trava com `TenantScope`. Um bot de outra conta ou excluído responde 404 pelo caminho atual da U2, antes de qualquer conferência do aceite, e não grava aceite (NFR3.2).
- **Onde a regra é conferida.** Uma classe pura nova, `RealDiscoveryAcceptancePolicy`, no `bots.domain`, decide pelo mercado, pelo tipo da seleção, pela etapa e pelo campo normalizado. Ela devolve:
  - `NOT_REQUIRED`, com o campo normalizado para `false` (BR1.6);
  - `MISSING`;
  - `ACCEPTED`.

  O serviço chama a política sob a trava, depois das violações atuais e antes de qualquer escrita. A conferência acontece:
  - na etapa 3 (`validate`);
  - em `changeSelection`, inclusive quando a seleção não muda (BR1.4);
  - em `start` e `resume` de bot REAL em DISCOVERY, pela existência de um aceite (BR1.9).

  Os testes da política são escritos antes do código (NFR3.4).
- **Atomicidade.** A linha do aceite e o evento `REAL_DISCOVERY_ACCEPTED` são gravados na transação do comando, junto da escrita do bot. Um conflito de versão ou um rollback não deixa nenhum dos dois (NFR4.13).
- **Idempotência.** O conteúdo comparado pela chave usa o `DraftInput` e a `RawSelection` com o campo já normalizado pela política (BR1.10). Mandar `true` num bot PAPER e repetir sem o campo é o mesmo conteúdo.

## SD-2 — Auditoria das recusas fora da thread do pedido (NFR3.6, NFR3.7, NFR3.8; Q1)

- **Executor.** O `DeletionAuditExecutor` da U2 passa a se chamar `BotRefusalAuditExecutor`. A thread, a fila de 64, o descarte depois de 1 s, o prazo de 200 ms e a faixa `REFUSAL` do pool `pnl-mismatch-audit` não mudam [Q1].
  - O nome da thread passa a `bot-refusal-audit-1`.
  - A métrica de perda continua `bot_deletion_audit_failures`, para não quebrar o painel, e ganha a etiqueta `operation`. Mudam juntos:
    - o método `auditFailed`, que passa a receber `cause` e `operation`;
    - os contadores, todos registrados de antemão com as duas etiquetas, porque o Prometheus exige o mesmo conjunto de etiquetas num nome;
    - o `BotDeletionMetricsTest`;
    - toda regra de `infra/observability/` que leia a métrica, conferida pelo `promtool` na mesma Unit.
- **Evento novo.** `REAL_DISCOVERY_ACCEPTANCE_MISSING`, entregue depois do rollback, no `catch` do serviço, como as recusas da exclusão. A impressão digital é `SHA-256("REAL_DISCOVERY_ACCEPTANCE_MISSING|<route>|<botId>")`, com `route` = `DRAFT_VALIDATE`, `SELECTION` ou `START`. Com a deduplicação da `publishOncePerHour` por ação, tenant e pessoa, o resultado é uma recusa por hora para a mesma pessoa, bot e rota (NFR3.7).
- **Resposta.** Sempre 422 `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`. Uma auditoria perdida (fila cheia, prazo, conexão ou erro) só conta na métrica e no log ERROR, sem dado pessoal.
  - **Desvio aprovado na Q1:** a BR1.8 do Functional Design previa 503 quando a auditoria da recusa falhasse.
- **Eventos de efeito.** `REAL_DISCOVERY_ACCEPTED` vai pelo outbox da auditoria (`audit.api.AuditEventPublisher`, `MANDATORY`, que grava em `audit_outbox`), na transação do comando, sem limite (NFR3.6).
- **Detalhes.** Os eventos levam só `botId`, `tenantId`, `origin` ou `route`, o instante e a impressão digital. Nunca levam o texto do aviso, o nome do bot, a chave de idempotência nem cabeçalhos (NFR3.8). O teste lê os eventos gravados e o log capturado.

## SD-3 — Lista de bloqueio só de mints, na transação de quem lê (NFR3.8, NFR3.9, NFR4.5)

- **Método novo** em `riskcontrol.api.RealRiskGate`: `Set<String> blockedSolanaMints()`.
  - Implementado no `TransactionalRealRiskGate` com `@Transactional(propagation = MANDATORY, readOnly = true)`, ou seja, participa da transação de quem chama.
  - Lê só a coluna do mint, com `chain = 'solana'`. O motivo e o autor nunca saem do `riskcontrol` por esse caminho.
- **Quem chama.** O `DiscoverySelectionReader`, num passo novo entre o filtro padrão e os candidatos. Como os passos atuais, o passo tem a sua própria transação `REQUIRES_NEW` somente leitura e o seu `applyTimeout()` (1 s). Qualquer `RuntimeException` desse passo vira `BLOCKLIST_UNAVAILABLE`, como acontece com `FILTER_UNAVAILABLE` e `LISTING_UNAVAILABLE`. Uma regra ArchUnit nova, `ONLY_SELECTION_READER_READS_BLOCKED_MINTS`, permite essa chamada só a essa classe.
- **Nenhuma compra sem a lista.** Com `BLOCKLIST_UNAVAILABLE`, o `SelectionInput` chega ao `decision` com esse estado e sem candidatos. A barreira do REAL continua recusando a compra de token bloqueado, como segunda defesa (NFR3.9). Os testes da seleção com a lista são escritos antes do código.
- **REAL desligado.** O teste obrigatório "REAL desligado por padrão" ganha um bot REAL em descoberta (NFR3.10).
- **Separação dos modos.** O `DiscoverySelectionReader` só chama o método novo quando `market = REAL` e `kind = DISCOVERY`. O ciclo PAPER nunca chega a ele (NFR2.1), e o teste do ciclo PAPER confere zero chamadas.

## SD-4 — Banco e permissões (NFR3.3, NFR3.5)

- **Tabela.** `bot_real_discovery_acceptance`, com:
  - `acceptance_id uuid PK`;
  - `bot_id uuid NOT NULL REFERENCES bot ON DELETE CASCADE`;
  - `tenant_id`, `user_id` e `accepted_at timestamptz`;
  - `origin` com `CHECK` em `WIZARD_VALIDATE` e `EDIT_SELECTION`.

  Tem um índice `(bot_id)` e um índice `(tenant_id)`.
- **Append-only.** Segue o padrão das migrações 0005, 0007 e 0018:
  - um gatilho `BEFORE UPDATE` e um `BEFORE TRUNCATE` recusam a operação;
  - o papel da aplicação recebe só `SELECT` e `INSERT`.

  A migração 0033 copia o padrão de privilégios da 0018: o dono da tabela é o papel de migração, a aplicação recebe só `SELECT` e `INSERT`, e o `TRUNCATE` é revogado. O DELETE direto falha por falta de permissão. O teste do NFR3.5 roda com o papel da aplicação, não com o do Liquibase. A cascata da chave estrangeira roda com os direitos do dono da tabela e continua apagando os aceites junto do rascunho apagado de verdade.
- **Leitura pelo tenant.** O repositório novo, `JdbcRealDiscoveryAcceptanceRepository` no `bots.infra`, recebe o `TenantScope` em todo método. A regra ArchUnit atual de tenant do `bots` passa a cobri-lo (NFR3.3).

## Sources

- `nfr-design-questions.md`, Q1 [Q1].
- `construction/u3-real-discovery/nfr-requirements/security-requirements.md`: NFR2.1 e NFR3.1 a NFR3.10.
- `construction/u3-real-discovery/functional-design/rules.md`: BR1.1 a BR1.10 e BR2.1 a BR2.9.
- Código lido: `bots/infra/DeletionAuditExecutor.java`, `bots/application/BotCommandService.java` (`auditRefusal`, `changeSelection`, `validate`), `riskcontrol/api/RealRiskGate.java` e `db/changelog/changes/0018-real-risk.sql`.

## Assumptions & Open Questions

1. [assumption] Renomear o executor muda o nome de uma classe da U2, já em `main`. A métrica de perda mantém o nome para o painel não quebrar, e os testes da U2 são renomeados junto.
