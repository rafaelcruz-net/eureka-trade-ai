# Desenho de escala — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

| ID | Desenho |
|---|---|
| NFR4.9 | A seleção lê `market_token_resolved` pelo índice de liquidez, do maior valor até o limite inferior da regra, e para em 11 linhas (PD-1). O custo cresce com os tokens acima do limite de liquidez que não passam nas demais regras, não com o universo inteiro. A escrita é um job do worker a cada 60 s que resolve só os tokens com observação nova, campo que ficou velho ou fonte que mudou de status, em lotes de 500. |
| NFR4.10 | `cycle_selection_record (record_id pk, bot_id, tenant_id, cycle_at, filter_kind, filter_version, risk_score_max, selected_count, selected jsonb, open_position_mints jsonb, reason)`, dono `decision`. Índices `(bot_id, cycle_at DESC)`, parcial `(bot_id, cycle_at DESC) WHERE selected_count > 0` e `(cycle_at)` para o expurgo. O expurgo é do `decision`, no padrão de `BotsRetentionDeclarationConfig`: o job `cycleSelectionPurge` declara um `RetentionEnforcerDeclaration` (30 dias, `CREATED`) e entra no `RetentionCatalog` como `CYCLE_SELECTION_RECORDS`. Ele apaga em lotes de 1.000 (`record_id in (select ... where cycle_at < :cutoff limit 1000)`) e repete até zero, como `purgeWithoutDecision`. |
| NFR4.11 | Nenhuma meta acima de 20 pessoas; o `u5` roda com 20 (PD-3). |
| NFR4.12 | Tabelas novas nascem com os índices na própria migração. Na tabela `bot`, que já existe, entra só a coluna `active_since`, sem índice novo. Nenhuma coluna removida. |

O worker continua com o pool atual; a leitura prévia usa uma conexão e a devolve antes de a transação do ciclo pedir a dela, então cada ciclo usa no máximo uma conexão de cada vez.

## Sources

- `nfr-requirements/scalability-requirements.md`: NFR4.9 a NFR4.12.
- `performance-design.md`: PD-1, PD-2, PD-3.
- Código lido: `bots/infra/JdbcCycleRepository.java`, `privacy/domain/RetentionCatalog.java`.

## Assumptions & Open Questions

None.
