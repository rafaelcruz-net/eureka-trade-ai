## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T10:33:52Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/nfr-design/security-design.md > SD-3 (Quem chama) | O SD-3 diz que o `DiscoverySelectionReader` chama `blockedSolanaMints()` "dentro da transação de leitura da U1". No código, o `DiscoverySelectionReader` não tem uma transação só: cada passo (linha do bot, filtro padrão, candidatos) abre a sua própria transação `REQUIRES_NEW` somente leitura e cada uma aplica o seu `set local statement_timeout`. O método novo é `MANDATORY`, então falha com `IllegalTransactionStateException` se for chamado fora de um desses blocos. O texto também não diz em que ordem o passo entra (antes dos candidatos, porque o filtro por `<> ALL` precisa da lista) nem que falha vira `BLOCKLIST_UNAVAILABLE`. | Dizer que a leitura da lista é um passo novo, com transação `REQUIRES_NEW` somente leitura e o seu próprio `applyTimeout()`, executado antes da consulta de candidatos. Dizer também que qualquer `RuntimeException` desse passo vira `BLOCKLIST_UNAVAILABLE`, como já acontece com `FILTER_UNAVAILABLE` e `LISTING_UNAVAILABLE`. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/nfr-design/security-design.md > SD-2 (Eventos de efeito) | O SD-2 cita o outbox da auditoria pela interface `AuditPublisher`. Essa interface não existe no código. A pública é `audit.api.AuditEventPublisher`, `MANDATORY`, que grava em `audit_outbox` na transação de quem chama. A interface `RateLimitedAuditPublisher` é só a das recusas. | Trocar `AuditPublisher` por `AuditEventPublisher` no SD-2 e no `logical-components.md`, para quem implementar não procurar uma interface que não existe. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/nfr-design/security-design.md > SD-2 (Executor, métrica de perda) | O SD-2 mantém o nome `bot_deletion_audit_failures` e acrescenta a etiqueta `operation`. Hoje o `BotDeletionMetrics` registra os contadores de antemão, um por valor de `cause`, e `auditFailed(cause)` lança `IllegalArgumentException` para qualquer chave desconhecida. Com o Prometheus, todos os medidores de um mesmo nome têm de ter o mesmo conjunto de etiquetas. O desenho não diz que o registro, o método `auditFailed`, o `BotDeletionMetricsTest` e as regras de alerta de `infra/observability/` mudam juntos. | Registrar no desenho que `auditFailed` passa a receber `cause` e `operation`, que todos os contadores são recriados com as duas etiquetas, e que o teste e as regras de alerta que lêem a métrica são conferidos (`promtool`) na mesma Unit. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u3-real-discovery/nfr-design/security-design.md > SD-4 (Append-only) | O SD-4 afirma que a cascata do DELETE "roda com os direitos do dono da tabela". Isso só vale se o dono da tabela nova for o mesmo papel de migração das demais e o papel da aplicação não for o dono. O desenho não manda copiar o laço de `GRANT` e `REVOKE TRUNCATE` da migração 0018. Se a tabela nascer com outro dono ou com `GRANT ALL`, o `INSERT`/`SELECT` só do NFR3.5 deixa de valer sem que nenhum teste falhe. | Escrever no SD-4 que a migração 0033 reaproveita o padrão de privilégios da 0018 (concessão `SELECT, INSERT` à aplicação e `REVOKE TRUNCATE` do dono), e que o teste de integração do NFR3.5 roda com o papel da aplicação, não com o do Liquibase. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência do traceability.json | PASS: os 29 IDs de `nfr-requirements/` (NFR2.1, NFR3.1 a NFR3.10, NFR4.1 a NFR4.13, NFR5.1 a NFR5.4, NFR10.1) estão em `upstream_ids` e em `coverage`, todos com `OK` | Os alvos das NFR de segurança (SD-1 a SD-4) existem em `security-design.md`. Não verifiquei um a um os alvos dos arquivos de desempenho, escalabilidade, confiabilidade e observabilidade, que ficam fora do escopo desta revisão. |

### Summary

O desenho de segurança é implementável e coerente com o código existente: o executor, o `RealRiskGate`, a regra ArchUnit de módulos (`riskcontrol.api` já é permitida ao `bots`), o padrão append-only da 0018 e a idempotência por impressão digital conferem. As quatro lacunas são de precisão e não bloqueiam: a transação do passo da lista de bloqueio, o nome da interface de auditoria, a mudança de etiquetas da métrica e a cópia dos privilégios da 0018.
