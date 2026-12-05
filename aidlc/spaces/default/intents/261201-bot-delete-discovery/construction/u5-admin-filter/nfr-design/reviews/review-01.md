## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-05T19:20:24Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/nfr-design/logical-components.md > Arestas novas entre módulos (`administration` → `ledger.api`); security-design.md > SD-7 | O desenho cria a aresta `administration` → `ledger.api` (`PaperFirstOrder`). A regra ArchUnit existente `NO_LEDGER_PNL_OR_PAPER` em `apps/api/src/test/java/com/memetrade/architecture/U8ArchitectureTest.java` proíbe qualquer dependência de `com.memetrade.administration..` em `com.memetrade.ledger..`, com a justificativa de que o administrador nunca lê o ledger nem uma operação de uma pessoa (AC7.4.2). Ninguém no desenho menciona essa regra: o `mvnw verify` da Geração de Código falha, ou alguém enfraquece a regra sem decisão registrada. A SD-7 trata só de restringir os chamadores e não do conflito. | Registrar no desenho uma decisão explícita: ou a regra `NO_LEDGER_PNL_OR_PAPER` ganha uma exceção estreita só para `ledger.api.PaperFirstOrder` (agregado de uma data por bot, sem valor, sem quantidade e sem conta), com teste que continue proibindo o resto do ledger, do pnl e do decision; ou a primeira ordem passa a vir por uma interface de outro módulo permitido. Registrar a decisão como alteração da AC7.4.2. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/nfr-design/security-design.md > SD-3 (escopo `ADMIN_DEFAULT_FILTER_VERSION`) | No código, `IdempotencyScope` não é um enum de escopos: é montado por `authenticated(principal, IdempotentOperation)` a partir do tenant, do usuário e do nome da operação. O texto "escopo `ADMIN_DEFAULT_FILTER_VERSION`" sugere uma constante global. A chave fica por administrador, e não global ao filtro; é aceitável, mas precisa ficar claro. | Dizer que `ADMIN_DEFAULT_FILTER_VERSION` é um `IdempotentOperation` novo e que o escopo resultante é por tenant e administrador. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u5-admin-filter/nfr-design/security-design.md > SD-4 (`DEFAULT_FILTER_VERSION_CREATED` e `DEFAULT_FILTER_VERSION_REFUSED`) | As duas ações novas precisam entrar em `audit.api.AuditActions`; o desenho não cita essa alteração, nem o `actor` e o `target` dos eventos de recusa, como o `RealCreationRefusalAudit` faz. | Listar as duas constantes em `AuditActions` e o `target` e os `details` de cada evento, sem dado pessoal. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Leitura do `traceability.json` contra as NFRx.y | Os 49 ids de `upstream_ids` (NFR1.1, NFR2.1, NFR3.1 a NFR3.14, NFR4.1 a NFR4.13, NFR5.1 a NFR5.6, NFR6.1, NFR7.1, NFR7.2, NFR8.1, NFR8.2, NFR9.1, NFR10.1 a NFR10.6, NFR11.1, NFR11.2) têm linha em `coverage`, todos OK, com alvo existente | Cobertura completa nos ids conferidos; não conferi cada id contra todos os arquivos de requisitos. |
| Idempotência (`JdbcIdempotencyStore.tryClaim`, `IdempotencyGuard`) | O registro da chave nasce na transação do chamador, então o rollback de uma recusa desfaz a chave | A premissa da SD-3 se sustenta no código. |

### Summary

O desenho é coerente e implementável, com autorização em duas camadas, auditoria da recusa em transação própria e leituras agregadas restritas. O ponto que pode quebrar a construção é a nova aresta `administration` → `ledger.api`, que a regra ArchUnit U8 hoje proíbe sem exceção. Com um só achado Major, o veredito é READY, e o ajuste deve entrar antes da Geração de Código.
