# Requisitos de confiabilidade — U2 `u2-bot-deletion`

A exclusão precisa ser atômica, idempotente e nunca disputar com o ciclo. O relógio da janela do desfazer vem do relógio injetável do servidor.

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR10.1 | Excluir, apagar o rascunho e desfazer gravam tudo numa única transação: a marca (ou a remoção), a versão do bot, a auditoria do efeito e a resposta guardada sob a `Idempotency-Key`. Uma falha no meio não deixa nada pela metade. | Teste de integração com falha injetada depois da marca: nenhuma marca, a versão não muda, não há evento e a chave fica livre. |
| NFR10.2 | Excluir e desfazer são idempotentes (BR1.7, BR2.3, BR2.4, BR3.4). A mesma chave devolve a mesma resposta de sucesso; um pedido novo sobre o bot já marcado responde `MARKED` sem efeito; um rascunho já apagado responde 404. | Testes de integração para cada caso. |
| NFR10.3 | Só o primeiro a gravar vence entre excluir, comandos e ciclo (BR2.2, BR4.3, BR4.4). Um ciclo que segura a trava faz a exclusão receber 409. Um ciclo que encontra a marca é pulado sem decisão nem ordem. | Teste de integração com duas threads (exclusão contra ativação e exclusão contra ciclo), repetido 50 vezes: em toda rodada, exatamente um vence e nenhum bot marcado gera ordem. |
| NFR10.4 | A janela do desfazer usa o relógio injetável da API em UTC: `undoDeadline` = `deletedAt` + 15 s (Q2 do Functional Design). As instâncias da API usam relógio sincronizado (NTP do ECS). Os 5 s de folga cobrem a latência e a diferença entre instâncias. | Testes com relógio fixo: aceita em 15 s exatos e recusa em 15,001 s. |
| NFR10.5 | As migrações seguem o expand-contract (NFR10 do intent): só acrescentam tabela, índice e restrição; nenhuma coluna é removida, e cada changeset tem rollback. | O IT de migração aplica, desfaz e aplica de novo a migração nova numa base com bots e ordens; a contagem de changesets nos ITs de migração existentes é atualizada. |
| NFR10.6 | Uma falha na métrica ou no log nunca desfaz a exclusão. A métrica é registrada depois do commit. | Teste com registro de métricas que lança erro: a exclusão continua gravada. |

## Sources

- `construction/u2-bot-deletion/functional-design/rules.md`: BR1.7, BR2.2 a BR2.4, BR3.1, BR3.4, BR4.3 e BR4.4; `functional-design-questions.md` Q2 e Q4.
- `inception/requirements-analysis/requirements.md`: NFR7 e NFR10.
- `aidlc/spaces/default/memory/team.md`: Deployment (expand-contract) e Testing Posture (Determinismo).

## Assumptions & Open Questions

None.
