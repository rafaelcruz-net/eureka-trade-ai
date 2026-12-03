# Requisitos de segurança — U2 `u2-bot-deletion`

A U2 abre duas rotas de escrita no bot (excluir e desfazer) e amplia a única consulta fora do tenant (`ownedByAnotherTenant`) a mais dois chamadores. As exigências abaixo derivam do NFR1, do NFR2 e do NFR3 do intent, das regras BR1 a BR5 do Functional Design e da Q2.

## Autenticação e autorização

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR3.1 | As duas rotas novas exigem a sessão da pessoa (papel `BETA_USER`). O tenant e a pessoa vêm só do contexto de autenticação, nunca do corpo nem do caminho (BR1.1). | Teste de integração: sem token responde 401; com o token de outra pessoa no mesmo tenant responde 404 e não muda nada. |
| NFR3.2 | Excluir, desfazer e ler bot de outra conta respondem 404 `BOT_NOT_FOUND`, com o mesmo corpo do id inexistente (BR5.1). | Teste de integração por rota: o corpo do 404 de outra conta é igual ao do id aleatório, com exceção do `correlationId`; o bot da outra conta não muda (estado, versão e ausência de marca). |
| NFR3.3 | A consulta fora do tenant sai do `pnl.api.BotDirectory` e passa para `bots.api.BotOwnership`, que devolve só sim ou não. Só três chamadores podem usá-la: o `PnlController` e os caminhos do 404 de excluir e de desfazer (BR5.3). | A regra ArchUnit `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS`, ampliada, falha para qualquer outro chamador de `BotOwnership.ownedByAnotherTenant`, de suas implementações (`BotDirectoryImpl` ou a que a substituir) e de `JdbcBotRepository.ownedByAnotherTenant`. As amostras de recusa (`AskingOtherTenantsSample` e `AskingThroughTheImplementationSample`) passam a chamar `BotOwnership` e continuam provando a recusa. |
| NFR3.4 | A consulta fora do tenant roda nos dois casos de 404 (id inexistente e bot de outra conta), na thread do pedido, para o tempo de resposta não revelar qual dos dois é (BR5.2). | Teste de unidade com contador: a consulta é chamada nos dois casos. |
| NFR3.5 | Comandos de escrita sobre um bot próprio excluído respondem 409 `BOT_CONFLICT` sem gravar nada (BR4.3). Leituras pelo id respondem 404 sem `TENANT_MISMATCH` (BR4.2). | Testes de integração para `PUT /draft`, `POST /commands/{command}`, `POST /limits`, `PUT /selection` e as leituras do bot. |

## Auditoria e proteção contra excesso

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR3.6 | `BOT_DELETED`, `BOT_HARD_DELETED` e `BOT_DELETION_UNDONE` ficam na mesma transação da gravação, com bot, conta, modo e horário. Não têm limite de frequência, porque cada um corresponde a um efeito real (BR2.7, BR3.3). | Teste de integração: um evento por efeito; a repetição sem efeito não grava evento. |
| NFR3.7 | `TENANT_MISMATCH` de excluir e de desfazer é gravado no máximo uma vez por hora para a mesma pessoa e o mesmo bot [Q2]. O mecanismo é a interface pública `audit.api.RateLimitedAuditPublisher.publishOncePerHour`, a mesma que já está por trás das leituras do P&L, chamada direto pelo `bots`; o `ReadRefusalAudit` do `pnl` não é usado. A impressão digital do evento é o SHA-256 de `ação\|caminho\|bot\|motivo`, com o caminho `BOT_DELETE` ou `BOT_UNDO` nos detalhes. Por isso ela nunca coincide com a do P&L, que é feita só da pessoa e da ação, e uma não esconde a outra. Toda tentativa conta na métrica `bot_deletion_refusals{reason="TENANT_MISMATCH"}`, gravada ou não (NFR5.3). | Teste de integração com relógio injetável: 10 tentativas contra o mesmo bot em uma hora gravam 1 evento e contam 10; duas tentativas contra dois bots diferentes gravam 2 eventos; uma leitura recusada do P&L na mesma hora não impede o evento de excluir; depois de uma hora, grava de novo. |
| NFR3.8 | `BOT_DELETE_REFUSED` e `BOT_UNDO_REFUSED` são gravados depois do rollback, pela mesma `publishOncePerHour`, de forma síncrona: a chamada roda na thread do pedido, no pool de conexões da própria auditoria, e não passa por fila (BR1.6). A impressão digital é `ação\|bot\|motivo`, então o limite é um por hora para a mesma pessoa, o mesmo bot e o mesmo motivo [Q2]. Se a escrita falhar (sem conexão em 250 ms, prazo de 200 ms vencido ou erro do banco), a resposta ao pedido não muda, a falha conta em `bot_deletion_audit_failures` e vai para o log como ERROR. O evento pode se perder só nesse caso, nunca por fila cheia. | Teste de integração: a recusa fica auditada mesmo com o rollback; 5 recusas iguais em uma hora gravam 1 evento e contam 5; com a escrita da auditoria falhando, a resposta continua 409 e o contador de falhas sobe. |
| NFR3.9 | Nenhum evento, log ou métrica leva nome de bot, endereço de carteira, token de sessão ou `Idempotency-Key`. Os eventos guardam só ids, modo, estado, motivo e horários. | Teste que lê os detalhes dos eventos gravados e o log capturado. |

## Integridade e separação

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR1.1 | Nenhum caminho de excluir, apagar o rascunho ou desfazer faz UPDATE ou DELETE em lançamento, ordem ou posição, PAPER ou REAL (BR2.5). | Teste de integração que compara byte a byte as tabelas do ledger PAPER e REAL antes e depois de excluir bots com histórico, de desfazer e de apagar um rascunho; o papel de banco da aplicação continua sem DELETE nessas tabelas. |
| NFR2.1 | A marca guarda o modo do bot, e nenhuma leitura nova soma PAPER e REAL (BR6.3). | Teste de P&L com bots excluídos nos dois modos: cada bloco mostra só o próprio modo, e os totais conferem com o ledger do modo. |
| NFR3.10 | O fluxo de privacidade continua enxergando os bots marcados: o resumo de acesso conta esses bots, e a anonimização os renomeia e os para (BR2.8). | Teste de integração: pessoa com um bot marcado e um não marcado; o resumo conta 2; depois da anonimização, os dois se chamam "Bot anonimizado". |

## Sources

- `nfr-requirements-questions.md`, Q2 [Q2].
- `construction/u2-bot-deletion/functional-design/rules.md`: BR1.1, BR1.6, BR2.5, BR2.7, BR2.8, BR3.3, BR4.2, BR4.3, BR5.1 a BR5.3 e BR6.3.
- `inception/requirements-analysis/requirements.md`: NFR1, NFR2 e NFR3.
- Código lido: `pnl/api/BotDirectory.java`, `pnl/application/ReadRefusalAudit.java` (`publishOncePerHour`), `bots/api/BotOwnerDataPort.java` e `PnlViewsArchitectureTest`.

## Assumptions & Open Questions

None.
