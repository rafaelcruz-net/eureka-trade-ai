# Requisitos de escala — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (R-01, R-05).

O beta vai a até 20 pessoas só no PAPER (`team.md`, Deployment). A U1 muda o volume de duas coisas: a leitura do scanner no ciclo (agora sobre todo o universo, no banco) e uma linha nova por ciclo de bot (`CycleSelectionRecord`, com até 10 tokens) [Q2].

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR4.9 | A consulta da seleção escala com o universo do scanner sem agregar o universo nem trazê-lo para a memória. | Com 10.000 tokens (NFR4.4), os critérios do plano de NFR4.7 (≤ 11 linhas devolvidas, sem agregação sobre a foto, ≤ 3.000 linhas examinadas) e o p95 ≤ 100 ms registrado (NFR4.3). |
| NFR4.10 | O volume do registro de ciclo é limitado pela retenção de 30 dias (BR2.5). | Estimativa de referência: 20 pessoas × 10 bots × 1 ciclo por minuto × 30 dias = 8.640.000 registros no máximo, com até 10 tokens cada. A tarefa diária de expurgo (`CYCLE_SELECTION_RECORDS`) apaga por idade em lotes de no máximo 1.000, no mesmo padrão do expurgo atual dos ciclos (`JdbcCycleRepository.purgeWithoutDecision`), sem trava longa; ela é tarefa de sistema que só apaga e não devolve dado (NFR3.11). O teste de integração do expurgo confere que só os registros com mais de 30 dias saem. A leitura do último ciclo (`GET /selection/last-cycle`) usa índice por `(bot_id, cycle_at DESC)` e lê uma linha. |
| NFR4.11 | Mais de 20 pessoas no beta exige antes uma nova medida de capacidade (`team.md`, Deployment); a U1 não muda esse limite. | O cenário `u5` (NFR4.1) roda com 20 usuários; nenhuma meta desta Unit vale acima disso sem nova medida. |
| NFR4.12 | Os índices novos (seleção do scanner e registro de ciclo) entram por migração expand-contract, criados sem travar escrita (`CREATE INDEX CONCURRENTLY` quando a tabela já existe, como em `0023-real-entry-slot.sql`). | Teste de migração sobre o PostgreSQL em contêiner; nenhuma migração remove coluna (NFR10.1). |

## Sources

- `nfr-requirements-questions.md`: Q2 [Q2].
- `reviews/review-01.md`: R-01, R-05.
- `inception/requirements-analysis/requirements.md`: NFR4, NFR10.
- `construction/u1-discovery-paper/functional-design/rules.md`: BR2.5, BR2.9; `entities.md`: CycleSelectionRecord.
- Código lido: `bots/infra/JdbcCycleRepository.java` (expurgo por idade em lotes), `privacy/domain/RetentionCatalog.java`.
- `aidlc/spaces/default/memory/team.md`: Deployment (até 20 convidados, nova medida acima disso).

## Assumptions & Open Questions

1. [assumption] O intervalo de referência de 1 ciclo por minuto por bot e 10 bots por pessoa é usado só para dimensionar o expurgo e o índice (NFR4.10); o intervalo real do ciclo não muda na U1.
