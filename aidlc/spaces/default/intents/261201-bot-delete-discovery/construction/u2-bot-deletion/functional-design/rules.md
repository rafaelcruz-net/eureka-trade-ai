# Regras de Negócio — U2 u2-bot-deletion

Base: `inception/requirements-analysis/requirements.md` (FR6 a FR9, NFR1 a NFR3, NFR5 a NFR8), `inception/user-stories/stories.md` (US2.1 a US2.6, US3.1, US3.2), `inception/contract-design/contract-summary.md` (C2, C8), `inception/refined-mockups/` (M5, M7, M8, M11) e `functional-design-questions.md` (Q1 a Q5).

```yaml
rules:
  - id: BR1.1
    statement: A pessoa exclui só bot próprio, pela lista de bots e pela tela do bot.
    category: authorization
    applies_to: DELETE /api/v1/bots/{botId}
    trigger: pedido de exclusão
    logic: SE o bot existe no tenant e é da pessoa do contexto de autenticação ENTÃO seguir para as demais regras; o tenant nunca vem do corpo nem do caminho
    violation: 404 BOT_NOT_FOUND (BR5.1)
    source: FR6.1, NFR3
  - id: BR1.2
    statement: Só bot em DRAFT, VALIDATED ou STOPPED, sem posição aberta, pode ser excluído.
    category: constraint
    applies_to: exclusão de bot PAPER
    trigger: pedido de exclusão, conferido sob a trava do bot
    logic: SE state em {ACTIVE, PAUSED, CLOSING_PENDING} ENTÃO recusar com o reason STATE_<estado>; SE a conta PAPER do bot tem posição OPEN ou CLOSE_PENDING ENTÃO recusar com OPEN_POSITION e a quantidade; SENÃO excluir
    violation: 409 BOT_DELETE_NOT_ALLOWED com reason, state e openPositions no ProblemDetail
    source: FR6.5, AC2.3.1
  - id: BR1.3
    statement: Só é apagado de verdade o DRAFT sem versão de limites gravada e sem nenhuma ordem.
    category: policy
    applies_to: exclusão permitida
    trigger: exclusão que passou na BR1.2
    logic: SE state = DRAFT E currentLimitsVersion ausente E o bot não tem ordem PAPER nem REAL ENTÃO apagar o bot e o que depende dele (seleção e registro da criação, por cascata) e responder HARD_DELETED sem undoDeadline; SENÃO marcar (BR2.1) e responder MARKED com undoDeadline
    violation: não se aplica
    source: FR6.3, FR6.4, AC2.2.1, AC2.2.2, Q3
  - id: BR1.4
    statement: Até a U4, a exclusão de bot REAL é recusada.
    category: constraint
    applies_to: exclusão de bot REAL
    trigger: pedido de exclusão de bot com market = REAL, em qualquer estado
    logic: SE market = REAL ENTÃO recusar com reason REAL_NOT_AVAILABLE, sem ler posições REAL
    violation: 409 REAL_DELETE_NOT_AVAILABLE, auditado como recusa (BR1.6)
    source: unit-of-work U2 (fronteira com a U4)
  - id: BR1.5
    statement: Um bot PAPER parado pela pessoa nunca tem posição aberta; não existe ação "Encerrar posições" para o PAPER.
    category: policy
    applies_to: bot PAPER em CLOSING_PENDING ou STOPPED com posição
    trigger: recusa da exclusão por CLOSING_PENDING ou OPEN_POSITION
    logic: o comando de parar já pede o encerramento das posições, e o bot só chega a STOPPED com a conta PAPER fechada; a recusa de CLOSING_PENDING diz que as posições estão sendo encerradas automaticamente e quantas faltam; a única exceção é a anonimização da conta, que leva bots a STOPPED sem encerrar posições e deixa a pessoa sem acesso ao app; nesse caso a recusa OPEN_POSITION continua valendo e o diálogo diz que o bot tem posições abertas que não podem ser encerradas por esta tela; a rota position-close-requests fica para a U4 (REAL)
    violation: não se aplica
    source: FR6.10, AC2.3.2, Q1
  - id: BR1.6
    statement: Toda recusa de exclusão é auditada.
    category: policy
    applies_to: BOT_DELETE_NOT_ALLOWED e REAL_DELETE_NOT_AVAILABLE
    trigger: recusa
    logic: a transação da exclusão é desfeita por inteiro (nada do bot é gravado); depois do rollback, numa transação própria, gravar o evento BOT_DELETE_REFUSED com bot, conta, modo, estado, reason e horário e contar a recusa na métrica por reason, como o auditRefusal existente; a mesma regra vale para BOT_UNDO_REFUSED (BR3.1) e para o TENANT_MISMATCH dos 404 (BR5.2)
    violation: não se aplica
    source: FR6.5, AC2.3.1, AC2.4.5, AC2.5.2, NFR5
  - id: BR1.7
    statement: Só a resposta de sucesso fica guardada sob a Idempotency-Key.
    category: policy
    applies_to: DELETE /bots/{botId} e POST /bots/{botId}/deletion/undo
    trigger: pedido com Idempotency-Key
    logic: antes de tudo, SE a chave já tem uma resposta guardada ENTÃO devolvê-la sem ler o bot; senão, travar o bot (BR2.2) e só então reservar a chave dentro da transação que grava; o 200 MARKED, HARD_DELETED ou do desfazer fica guardado com a gravação; um 409 ou 404 desfaz a reserva, para "tente de novo" na tela com a mesma chave não repetir a resposta de erro
    violation: não se aplica
    source: FR6.7, AC2.1.7, AC2.2.3
  - id: BR2.1
    statement: A marca de exclusão vive só em BotDeletion.
    category: constraint
    applies_to: bot marcado
    trigger: exclusão que não é apagamento
    logic: gravar uma BotDeletion com deletedAt, undoDeadline = deletedAt + 15 s, stateBeforeDeletion, market e actorUserId; aumentar a versão do bot; o estado do bot não muda
    violation: não se aplica
    source: FR6.4, AC2.1.2, ADR-002
  - id: BR2.2
    statement: Excluir, desfazer, os comandos do bot e o início do ciclo nunca disputam o mesmo bot; a primeira gravação vence.
    category: constraint
    applies_to: exclusão e desfazer
    trigger: pedido de exclusão ou desfazer
    logic: tentar a trava do bot sem esperar, por um caminho novo da ordem de travas do módulo, ao lado da trava atual que espera 2 s e responde 503; SE o bot está travado por um ciclo ou por outro comando ENTÃO não gravar nada e responder 409 BOT_CONFLICT; a versão comparada é a lida sob a trava; SE If-Match veio e é diferente dela ENTÃO 409 BOT_CONFLICT; sem If-Match vale a versão lida sob a trava, como no PUT /selection; SENÃO conferir as regras e gravar sob a trava
    violation: 409 BOT_CONFLICT, sem efeito e sem auditoria de exclusão
    source: AC2.6.1, Q4, ADR-002
  - id: BR2.3
    statement: Repetir a exclusão de um bot já marcado responde sucesso sem efeito novo.
    category: policy
    applies_to: exclusão de bot marcado
    trigger: pedido de exclusão (outra Idempotency-Key ou a mesma)
    logic: SE o bot da pessoa já tem BotDeletion ENTÃO responder 200 MARKED com o undoDeadline da marca existente, sem nova auditoria, sem métrica e sem mudar a versão; a mesma Idempotency-Key devolve a mesma resposta guardada
    violation: não se aplica
    source: FR6.7, AC2.1.7
  - id: BR2.4
    statement: Repetir a exclusão de um rascunho já apagado responde 404, sem auditoria de divergência de conta.
    category: policy
    applies_to: exclusão de id que não existe mais
    trigger: pedido de exclusão
    logic: SE o id não existe em nenhum tenant ENTÃO responder 404 BOT_NOT_FOUND sem gravar TENANT_MISMATCH; a mesma Idempotency-Key do pedido que apagou devolve a resposta HARD_DELETED guardada
    violation: 404 BOT_NOT_FOUND
    source: FR6.7, AC2.2.3
  - id: BR2.5
    statement: Nenhum caminho de excluir, apagar rascunho ou desfazer altera o ledger.
    category: constraint
    applies_to: ledger PAPER e REAL
    trigger: exclusão, apagamento e desfazer
    logic: nenhum desses caminhos faz UPDATE nem DELETE em lançamento, ordem ou posição; o rascunho apagado nunca tem ordem (BR1.3)
    violation: falha de teste (ledger byte a byte antes e depois)
    source: NFR1, AC2.1.3
  - id: BR2.6
    statement: Excluir um bot não apaga nem anonimiza dados pessoais.
    category: constraint
    applies_to: conta, carteira e dados pessoais
    trigger: exclusão
    logic: nenhuma tabela de identidade, carteira ou privacidade é tocada; isso continua só no fluxo de privacidade
    violation: falha de teste
    source: FR6.9, AC2.1.6
  - id: BR2.8
    statement: O fluxo de privacidade enxerga todo bot da pessoa, marcado ou não, e a marca segue o bot.
    category: constraint
    applies_to: BotOwnerDataPort (countOwnerBots e anonymizeOwnerBots) e BotDeletion
    trigger: resumo de acesso, anonimização e exclusão da conta
    logic: countOwnerBots continua contando os bots marcados (eles ainda existem); anonymizeOwnerBots continua renomeando e parando os bots marcados; a BotDeletion não guarda dado pessoal (actorUserId é o mesmo id de dono que o bot já guarda) e fica com o bot anonimizado; quando o bot é apagado pelo fluxo da conta, a marca vai junto
    violation: falha de teste (pessoa com bot marcado: resumo de acesso conta o bot e a anonimização o renomeia)
    source: FR6.9, CR-1
  - id: BR2.7
    statement: Excluir e apagar o rascunho são auditados com bot, conta, modo e horário.
    category: policy
    applies_to: exclusão com efeito
    trigger: MARKED ou HARD_DELETED
    logic: gravar BOT_DELETED (com stateBeforeDeletion e undoDeadline) ou BOT_HARD_DELETED, na mesma transação da gravação; contar na métrica por outcome e modo
    violation: não se aplica
    source: FR9.3, AC2.5.3, NFR5
  - id: BR3.1
    statement: O servidor aceita o desfazer até o undoDeadline, 15 s depois da exclusão registrada.
    category: validation
    applies_to: POST /api/v1/bots/{botId}/deletion/undo
    trigger: pedido de desfazer
    logic: SE agora (relógio injetável) <= undoDeadline da marca ENTÃO desfazer (BR3.2); SENÃO recusar e a marca fica para sempre
    violation: 409 UNDO_WINDOW_EXPIRED, auditado como BOT_UNDO_REFUSED
    source: FR7.4, AC2.4.4, Q2
  - id: BR3.2
    statement: Desfazer devolve o bot exatamente como estava.
    category: policy
    applies_to: desfazer dentro da janela
    trigger: BR3.1 aceita
    logic: apagar a BotDeletion e aumentar a versão do bot; estado, seleção, limites e nome não mudam, porque a exclusão não os mudou
    violation: não se aplica
    source: FR7.3, AC2.4.3
  - id: BR3.3
    statement: Desfazer é auditado.
    category: policy
    applies_to: desfazer com efeito
    trigger: BR3.2
    logic: gravar BOT_DELETION_UNDONE com bot, conta, modo, deletedAt e horário; contar na métrica do desfazer
    violation: não se aplica
    source: FR7.5, AC2.4.5, FR9.3
  - id: BR3.4
    statement: Desfazer um bot próprio que não está marcado responde sucesso sem efeito.
    category: policy
    applies_to: desfazer repetido
    trigger: pedido de desfazer de bot sem marca
    logic: SE o bot da pessoa existe e não tem BotDeletion ENTÃO responder 200 sem auditoria nem métrica
    violation: não se aplica
    source: FR7.3 (idempotência do desfazer)
  - id: BR3.5
    statement: O nome do bot não é único, então desfazer nunca esbarra em outro bot com o mesmo nome.
    category: constraint
    applies_to: desfazer
    trigger: BR3.2
    logic: o desfazer age só pelo botId; não confere nem muda nomes
    violation: não se aplica
    source: AC2.4.6
  - id: BR4.1
    statement: A lista de bots e as contagens não mostram nem contam bots marcados como excluídos.
    category: constraint
    applies_to: leituras de produto - GET /api/v1/bots, contagens ativos, total e filtrados, despacho dos ciclos e contagem de bots que usam o filtro padrão
    trigger: leitura
    logic: essas consultas excluem os bots com BotDeletion; as leituras do fluxo de privacidade não (BR2.8), e o limite de 3 bots ativos não muda porque um bot marcado nunca está ACTIVE
    violation: falha de teste
    source: FR6.11, AC3.2.1
  - id: BR4.2
    statement: A leitura de um bot próprio excluído pelo id responde 404, sem auditoria de divergência de conta.
    category: constraint
    applies_to: GET /api/v1/bots/{botId} e as leituras do bot (seleção, último ciclo, decisões)
    trigger: leitura pelo id
    logic: SE o bot da pessoa tem BotDeletion ENTÃO responder 404 BOT_NOT_FOUND sem gravar TENANT_MISMATCH
    violation: 404 BOT_NOT_FOUND
    source: FR6.11, AC3.2.2
  - id: BR4.3
    statement: Um bot próprio excluído não pode ser ativado, editado nem receber outro comando.
    category: constraint
    applies_to: PUT /draft, POST /commands/{command}, POST /limits, PUT /selection
    trigger: comando sobre bot marcado, conferido sob a trava do bot
    logic: SE o bot da pessoa tem BotDeletion ENTÃO não gravar nada e responder 409 BOT_CONFLICT (o bot mudou: foi excluído), inclusive para o comando que perdeu a disputa com a exclusão; não existe rota de clonar
    violation: 409 BOT_CONFLICT
    source: FR6.6, AC2.1.4, AC2.6.1
  - id: BR4.4
    statement: Um bot excluído não roda ciclo nem gera ordem.
    category: constraint
    applies_to: despacho dos ciclos e início do ciclo do worker
    trigger: escolha dos bots do slot e início do ciclo
    logic: o despacho não escolhe bots com BotDeletion; SE um ciclo já despachado encontra a marca ao travar o bot ENTÃO é pulado sem decisão nem ordem e sem linha de ciclo, com log e contagem do ciclo pulado
    violation: não se aplica
    source: FR6.6, AC2.1.4, AC2.6.2, ADR-002
  - id: BR5.1
    statement: Excluir, desfazer ou ler um bot de outra conta responde 404, nunca o dado.
    category: authorization
    applies_to: DELETE /bots/{botId}, POST /bots/{botId}/deletion/undo e as leituras do bot
    trigger: id que não é da pessoa
    logic: responder 404 BOT_NOT_FOUND igual ao de um id inexistente
    violation: 404 BOT_NOT_FOUND
    source: FR9.1, AC2.5.1, NFR3
  - id: BR5.2
    statement: A tentativa contra bot de outra conta em excluir e desfazer é auditada como TENANT_MISMATCH pela consulta de dono.
    category: policy
    applies_to: caminho do 404 de excluir e de desfazer
    trigger: 404
    logic: nos dois casos de 404 (id inexistente e bot de outra conta) perguntar a bots.api.BotOwnership.ownedByAnotherTenant, que devolve só sim ou não; SE sim ENTÃO gravar TENANT_MISMATCH; o PnlController passa a usar a mesma consulta
    violation: não se aplica
    source: FR9.2, AC2.5.2, ADR-006
  - id: BR5.3
    statement: Só três chamadores podem perguntar sobre bot de outra conta.
    category: constraint
    applies_to: bots.api.BotOwnership
    trigger: build (ArchUnit)
    logic: só o PnlController e os caminhos do 404 de excluir e de desfazer do bots.web chamam ownedByAnotherTenant; o pnl.api.BotDirectory perde esse método
    violation: falha do teste ArchUnit
    source: FR9.2, NFR3, ADR-006
  - id: BR6.1
    statement: Um bot excluído com ordem continua no P&L do próprio modo, com a marca "Excluído" e a data, sem link.
    category: policy
    applies_to: linhas por bot do P&L (/api/v1/pnl/by-mode, /bots/{botId}/pnl/lines) e tela M8
    trigger: leitura do P&L
    logic: SE o bot tem BotDeletion ENTÃO a linha traz deletedAt e linkable = false; a tela mostra o nome, "Excluído" e a data no fuso da pessoa, em texto
    violation: não se aplica
    source: FR8.1, FR8.4, AC3.1.1, AC3.1.4
  - id: BR6.2
    statement: Um bot excluído que nunca teve ordem não aparece no P&L.
    category: policy
    applies_to: linhas por bot do P&L
    trigger: leitura do P&L
    logic: SE o bot tem BotDeletion E não tem nenhuma ordem no modo ENTÃO omitir a linha
    violation: não se aplica
    source: M8, components (Pnl)
  - id: BR6.3
    statement: O total do modo inclui os bots excluídos e confere com o ledger desse modo; os modos nunca são somados.
    category: calculation
    applies_to: totais do P&L por modo
    trigger: leitura do P&L
    logic: o total continua sendo o do ledger do modo; a marca de exclusão não tira nenhuma linha do cálculo; nenhum total soma PAPER e REAL
    violation: falha de teste (cenário de resultado conhecido)
    source: FR8.2, FR8.3, AC3.1.2, AC3.1.3, NFR2
  - id: BR7.1
    statement: O diálogo de exclusão abre a variante certa a partir do que o servidor diz.
    category: policy
    applies_to: tela M5
    trigger: escolher "Excluir"
    logic: deletionKind HARD_DELETE abre "Apagar o rascunho" (sem desfazer); MARK abre "Excluir" com nome, modo e o que acontece com o histórico; REFUSED abre "Ainda não dá para excluir" com o estado e a ação (parar o bot, ou esperar o encerramento automático em CLOSING_PENDING, ou, num bot REAL, o aviso de que a exclusão REAL ainda não está disponível); uma recusa 409 do servidor troca para essa variante
    violation: não se aplica
    source: FR6.2, AC2.1.1, AC2.3.2, M5
  - id: BR7.2
    statement: O aviso "Desfazer" fica 10 s só na lista de bots, pausa com foco ou mouse, e vale só para a última exclusão.
    category: policy
    applies_to: tela M7
    trigger: exclusão MARKED
    logic: mostrar o aviso por 10 s com o nome do bot; pausar a contagem com foco ou mouse sobre ele; uma exclusão nova substitui o aviso; sair da lista encerra o aviso e o bot fica excluído (Q5); excluir pela tela do bot leva para a lista com o aviso; o rascunho apagado não tem aviso
    violation: não se aplica
    source: FR6.8, FR7.1, FR7.2, AC2.1.5, AC2.4.1, AC2.4.2, Q5
  - id: BR7.3
    statement: Um 404 logo depois de uma exclusão bem-sucedida é tratado como "já excluído".
    category: policy
    applies_to: tela M5
    trigger: repetição do pedido que recebe 404
    logic: SE a tela já recebeu sucesso desse bot ENTÃO mostrar "já excluído" e seguir como sucesso
    violation: não se aplica
    source: FR6.7, AC2.2.3
  - id: BR7.4
    statement: A tela de um bot excluído ou de outra conta, aberta por link, mostra "Bot não encontrado" sem nenhum dado do bot.
    category: policy
    applies_to: tela M11
    trigger: 404 na leitura do bot
    logic: mostrar "Bot não encontrado", "Ele pode ter sido excluído." e "Ver meus bots"
    violation: não se aplica
    source: FR6.11, FR9.1, M11
```

## Resumo das regras

| Grupo | Regras | O que decidem |
|---|---|---|
| Quem e quando exclui | BR1.1 a BR1.7 | bot próprio, só `DRAFT`, `VALIDATED` ou `STOPPED` sem posição; apagamento só do rascunho sem limites e sem ordem; REAL recusado até a U4; PAPER sem "Encerrar posições"; recusas auditadas depois do rollback; só o sucesso fica sob a chave de idempotência |
| Marca e efeitos | BR2.1 a BR2.8 | a marca só em `BotDeletion`; trava sem espera e 409 para quem perde; repetição sem efeito novo; ledger e dados pessoais intactos; fluxo de privacidade enxerga os marcados; auditoria |
| Desfazer | BR3.1 a BR3.5 | janela de 15 s no servidor; o bot volta igual; auditoria; repetição sem efeito; nome repetido não importa |
| Leituras, comandos e ciclo | BR4.1 a BR4.4 | lista e contagens de produto sem excluídos; 404 sem auditoria para o próprio excluído; 409 para comandos; nenhum ciclo |
| Outra conta | BR5.1 a BR5.3 | 404 igual ao inexistente; `TENANT_MISMATCH` pela consulta de dono; só três chamadores |
| P&L | BR6.1 a BR6.3 | linha "Excluído" com data e sem link; excluído sem ordem omitido; totais conferem com o ledger, sem somar modos |
| Telas | BR7.1 a BR7.4 | variantes do diálogo, aviso "Desfazer", "já excluído" e "Bot não encontrado" |
