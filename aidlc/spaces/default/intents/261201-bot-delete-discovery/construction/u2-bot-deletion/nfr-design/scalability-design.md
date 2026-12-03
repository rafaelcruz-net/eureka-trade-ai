# Desenho de escalabilidade — U2 `u2-bot-deletion`

Base: `nfr-requirements/scalability-requirements.md` (NFR4.6 a NFR4.8) e `nfr-design-questions.md` Q2.

| ID | Desenho |
|---|---|
| NFR4.6 | A chave primária `bot_id` em `bot_deletion` garante no máximo uma marca por bot. Não há expurgo: a marca vive enquanto o bot existir, e a cascata a leva junto quando o bot é apagado. O crescimento é limitado pela quantidade de bots. |
| NFR4.7 | O desenho PD-1 (anti-junção pela chave) e a semente de 30% de bots excluídos na carga (PD-2). |
| NFR4.8 | O pedido usa uma conexão do pool principal, liberada no fim da transação.<br><br>**Pool da auditoria limitada.** O pool `pnl-mismatch-audit` tem 2 conexões e hoje serve três executores, quatro threads no total:<br>• `ReconciliationAuditGate`: 2 threads;<br>• `ReadRefusalAudit`: 1 thread;<br>• `DeletionAuditExecutor`, novo: 1 thread.<br><br>Contar threads não garante nada. A garantia vem de uma **raia** na interface: `RateLimitedAuditPublisher` ganha `publishOncePerHour(command, fingerprint, deadline, Lane lane)`, com `Lane.RECONCILIATION` (o caminho atual, sem raia) e `Lane.REFUSAL`.<br><br>**Como a raia funciona.** A implementação, `MismatchAuditWriter`, guarda um `Semaphore(1)` só para a raia `REFUSAL`. Antes de pedir a conexão, a escrita tenta o semáforo até o prazo e o libera no fim. Se não consegue, lança `DeadlinePassed`, contado como `DEADLINE`.<br><br>**Quem usa cada raia.** O `ReadRefusalAudit` e o `DeletionAuditExecutor` usam `REFUSAL`. O `ReconciliationAuditGate` continua no método atual, que passa a ser `RECONCILIATION`.<br><br>**Resultado.** As recusas do P&L e da exclusão, somadas, ocupam no máximo 1 das 2 conexões, e a divergência do P&L REAL sempre tem a outra [Q2]. Nenhum pool cresce, e o orçamento do PostgreSQL continua em 69 de 100 (80 com o REAL). O Javadoc de `RateLimitedAuditPublisher` ("Used only by the P&L") passa a citar o `bots` e as raias.<br><br>**Teste.** `AuditLanesIT` satura as filas do `ReadRefusalAudit` e do `DeletionAuditExecutor` com escritas lentas. Durante a saturação, uma divergência do P&L REAL é gravada (`WRITTEN`) dentro do prazo dela, e nunca há mais de 1 conexão da raia `REFUSAL` aberta ao mesmo tempo. |

A API e o worker continuam sem estado. A marca fica só no banco, e qualquer instância atende excluir e desfazer.

## Sources

- `nfr-requirements/scalability-requirements.md`; `nfr-design-questions.md` Q2 [Q2].
- Código lido: `application.yml` (pool `pnl-mismatch-audit`), `audit/api/RateLimitedAuditPublisher.java`.

## Assumptions & Open Questions

None.
