## Review

**Reviewer:** aidlc-architecture-reviewer-agent
**Iteration:** 1
**Verdict:** READY
**Verdict Dictated:** no

O desenho se apoia no código atual e, nos caminhos conferidos, a compra passa pela barreira do PAPER ou do REAL, e as vendas e o saque não ganham conferência nova. Não achei espera cruzada na ordem de travas proposta. O ponto que pede atenção é a forma da leitura com trava: feita num comando só, ela pode deixar uma compra passar depois da recusa confirmada. Há também quatro pontos menores.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/nfr-design/reliability-design.md > RD-2. Travas (com performance-design.md > PD-1 e PD-4) | O desenho não diz se travar a conta e ler a situação são um ou dois comandos, e PD-1 e PD-4 induzem a um só ("uma linha da conta com dois encontros", "uma leitura em cada passo", total 5 ou 6). Em READ COMMITTED, um `SELECT ... FOR SHARE OF conta` com junção ao cadastro e à recusa, que espera a recusa confirmar, segue com a foto anterior à espera. A recusa não altera a linha de `app_user`, então a conta é lida como pendente e `botsMayBuy` libera a reserva, a assinatura ou o envio depois da recusa (quebra NFR8.4 e BR5.8). O mesmo vale em completar e recusar: a conferência "sem cadastro" pode não ver o cadastro recém-gravado por outra aba, e a recusa fica junto com o cadastro (NFR8.2). | Escrever que a trava é um comando próprio e que a situação (ou a existência do cadastro) é lida num comando seguinte, já com a trava. Ajustar as contagens de PD-4 e NFR7.6 (idas ao banco) ou dizer como se cumprem. Exigir no teste de concorrência o caso em que o passo da compra espera a recusa já em andamento. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/nfr-design/security-design.md > SD-5, linha "Reserva" | `handOver` "fecha a reserva", mas `real_risk_reservation` só aceita `OPEN`, `HANDED_OVER` e `EXPIRED` (restrição e gatilho de `0018-real-risk.sql`), e RD-4 não alarga essa lista. O desenho não diz em que estado ela fecha, e um estado novo falharia no banco. | Dizer que a reserva fecha como `EXPIRED` (e se conta ou não na métrica de reservas vencidas) ou incluir o estado novo e o gatilho na migração 0041. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/nfr-design/reliability-design.md > RD-3, linha "na fila, na assinatura ou no envio" | "Os prazos de hoje a encerram" não vale para uma ordem `SIGNED`: não há prazo nesse estado, e o `OrderDriver` a retoma até conseguir enviar. Enquanto a leitura falhar, ela fica em andamento, segura a reserva, e o bot não cria outra ordem, nem de venda; a liquidação também espera por ela. | Corrigir a frase e decidir: aceitar isso enquanto a falha durar (e dizer no runbook) ou dar um limite à ordem `SIGNED` não enviada. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/nfr-design/security-design.md > SD-6. Posições | SD-6 pede "a mesma leitura do fechamento, com a quantidade própria do bot". O fechamento usa a quantidade disponível (`BotHoldingsAdapter.available` soma `availableBaseUnits`), não a própria (`ownTokenBaseUnits`). BR6.1 manda mostrar a que o fechamento usaria. | Dizer qual dos dois campos vai na resposta, de acordo com BR6.1. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/nfr-design/reliability-design.md > RD-2. Travas | NFR8.10 diz que um saque e uma venda são gravados enquanto a recusa segura a trava. Uma venda decidida no ciclo não é: o ciclo pede a trava compartilhada no começo e espera a exclusiva. Só as vendas fora do ciclo (fechamento, liquidação, saída automática) seguem. | Dizer em RD-2 que NFR8.10 vale para vendas fora do ciclo, e que o teste usa uma delas; a venda do ciclo espera ou fica para o ciclo seguinte (NFR5.3). | New |

### Summary

Pronto para implementar, com um ponto maior a fechar antes do código: separar, no desenho, a trava da conta da leitura da situação.
