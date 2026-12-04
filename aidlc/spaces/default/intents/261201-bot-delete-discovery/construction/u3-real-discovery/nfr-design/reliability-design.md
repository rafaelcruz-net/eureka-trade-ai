# Desenho de confiabilidade — U3 `u3-real-discovery`

## RD-1 — Falhas da leitura e precedência (NFR4.11)

- **Leitura em passos.** O `DiscoverySelectionReader` lê em passos, cada um com o seu `try` e a sua transação `REQUIRES_NEW` somente leitura, na ordem filtro, lista e candidatos, e para no primeiro que falha:
  - **filtro:** falha dá `FILTER_UNAVAILABLE`, como hoje;
  - **lista:** falha ou prazo dá `BLOCKLIST_UNAVAILABLE`, valor novo de `SelectionSnapshot` e de `decision.api.SelectionStatus`;
  - **candidatos e contagem:** falha dá `LISTING_UNAVAILABLE`, como hoje.
- **Sem efeito na transação do ciclo.** Nenhuma exceção sai do leitor: ela vira um `Unavailable`, que nunca chega nem aborta a transação do ciclo.
- **Só saídas.** O `decision` trata `BLOCKLIST_UNAVAILABLE` como as outras falhas: nenhum candidato para compra e avaliação das posições abertas.
- **Testes.** `RealDiscoverySelectionFailuresIT` força cada passo a falhar, um de cada vez e o filtro e a lista juntos. Ele confere o estado gravado, nenhuma ordem de compra e a avaliação de saída feita.

## RD-2 — Saída de token bloqueado (NFR4.12)

As posições abertas do bot entram no `SelectionInput.openPositions` em qualquer estado da leitura, como na U1. A venda passa pela barreira, que deixa passar a venda de bloqueado. `RealDiscoveryBlockedExitIT` cobre a posição num token bloqueado com a lista falhando.

## RD-3 — Atomicidade do aceite (NFR4.13)

A linha do aceite, o evento no outbox e a escrita do bot ficam na mesma transação do comando, sob a trava do bot. `RealDiscoveryAcceptanceRaceIT` dispara duas edições do mesmo bot com `CyclicBarrier` e duas conexões. O resultado esperado é um 200, um 409 `BOT_CONFLICT` e exatamente um aceite novo.

## RD-4 — Migração (NFR10.1)

Uma migração Liquibase nova, `0033-real-discovery-acceptance.sql`, só de expansão:

- a tabela dos aceites, com índices, gatilhos e permissões (SD-4);
- `ALTER TABLE` do registro de seleção do ciclo com `blocked_removed integer NOT NULL DEFAULT 0` e `CHECK (blocked_removed >= 0)`;
- uma coluna `unavailable_detail text NULL` com `CHECK (unavailable_detail IN ('BLOCKLIST'))`.

A restrição de `outcome` não muda. O estado `BLOCKLIST_UNAVAILABLE` é gravado como `outcome = 'LISTING_UNAVAILABLE'` com `unavailable_detail = 'BLOCKLIST'`, e a imagem nova lê a dupla de volta como `BLOCKLIST_UNAVAILABLE`. Assim uma imagem anterior à U3, que lê `outcome` com `SelectionStatus.valueOf` (`CycleSelectionRecordRepository`), continua lendo todas as linhas, durante a atualização rolling (tarefas antigas e novas convivendo) e depois de um rollback. Ela só vê `LISTING_UNAVAILABLE` no lugar do motivo novo. `Migration0033IT` conta os changesets e confere que os registros antigos ficam com 0 e sem detalhe. `CycleSelectionRecordCompatibilityIT` grava um ciclo com a lista indisponível e lê a linha com o mapeamento da versão anterior (`SelectionStatus.valueOf(outcome)` sobre os valores de antes da U3), sem erro. Os testes de migração existentes passam a contar os changesets novos.

## RD-5 — Auditoria das recusas (NFR3.7)

A perda de um evento de recusa não muda a resposta (SD-2, Q1). Ela é contada em `bot_deletion_audit_failures{cause, operation}` e aparece no log ERROR.

## Sources

- `construction/u3-real-discovery/nfr-requirements/reliability-requirements.md`: NFR4.11 a NFR4.13 e NFR10.1.
- `construction/u3-real-discovery/functional-design/functional-spec.md`: seção 2 e seção 5.
- `nfr-design-questions.md`, Q1 [Q1].

## Assumptions & Open Questions

1. [assumption] O nome da tabela do registro de seleção do ciclo e o da restrição de estado vêm da migração da U1. O Code Generation os lê do changelog antes de escrever a migração 0033.
