# Regras de Negócio — U4 u4-real-close-delete

Base: `inception/requirements-analysis/requirements.md` (FR6.4, FR6.5, FR6.6, FR6.10, FR8.1, FR8.3, NFR3, NFR8), `inception/user-stories/stories.md` (US2.3, US4.3), `inception/domain-design/decisions.md` (ADR-004), `inception/contract-design/contract-summary.md` (C2, C4, C9) e `functional-design-questions.md` (Q1 a Q6).

```yaml
rules:
  # Grupo 1 — Pedido de encerramento REAL
  - id: BR1.1
    statement: Só um bot REAL parado, da própria conta, pode pedir o encerramento das posições.
    category: validation
    applies_to: POST /api/v1/bots/{botId}/position-close-requests
    trigger: pedido de encerramento
    logic: SE o bot não existe, é de outra conta (conferido pelo bots.api.RealBotOwnership e pela consulta de dono da U2) ou está excluído ENTÃO 404 (outra conta auditada como TENANT_MISMATCH); SE o bot é PAPER ENTÃO recusar (Q6); SE o estado não é STOPPED ENTÃO recusar; SENÃO seguir para BR1.2
    violation: 404 BOT_NOT_FOUND; 409 BOT_STATE_FORBIDS_CLOSE (PAPER ou estado diferente de STOPPED), auditado (BR4.3)
    source: FR6.10, AC2.3.3, C4, ADR-004, Q6
  - id: BR1.2
    statement: Com o REAL desligado, o encerramento é recusado e a saída é o saque.
    category: policy
    applies_to: POST /api/v1/bots/{botId}/position-close-requests e o envio de cada venda
    trigger: pedido de encerramento ou venda CLOSE_REQUEST
    logic: SE memetrade.real.enabled é falso ENTÃO recusar o pedido sem gravar nada; o txsigner.real.enabled é do outro processo e é conferido pelo TxSigner na assinatura, que hoje recusa a troca com REAL_DISABLED; essa recusa chega à ordem como hoje (FAILED com SIGNING_REFUSED) e a posição aparece FAILED; com memetrade.real.enabled desligado depois do pedido, o item sem ordem espera pela BR1.7; nenhum caminho assina com o REAL desligado
    violation: 409 REAL_DISABLED no pedido (a mensagem indica o saque), auditado (BR4.3)
    source: ADR-004, Q1, team.md (REAL desligado por padrão)
  - id: BR1.3
    statement: Um bot tem no máximo um pedido de encerramento aberto, e gravar o pedido muda a versão do bot.
    category: constraint
    applies_to: PositionCloseRequest
    trigger: pedido de encerramento
    logic: sob a trava do bot, SE existe pedido do bot com situação OPEN (BR1.9) ENTÃO recusar; SENÃO gravar o pedido e incrementar a versão do bot na mesma transação, para que uma exclusão, ativação ou edição concorrente perca a atualização condicional
    violation: 409 CLOSE_REQUEST_ALREADY_OPEN, auditado (BR4.3)
    source: C4, ADR-004
  - id: BR1.4
    statement: O pedido é idempotente pela Idempotency-Key.
    category: policy
    applies_to: POST /api/v1/bots/{botId}/position-close-requests
    trigger: repetição do POST com a mesma chave
    logic: SE a chave já foi usada com o mesmo conteúdo ENTÃO devolver a mesma resposta 202 com o mesmo requestId, sem pedido nem ordem nova; SE com conteúdo diferente ENTÃO recusar pelo mecanismo comum do identity
    violation: resposta repetida; 422 IDEMPOTENCY_KEY_REUSED no conteúdo diferente
    source: C4, team.md (deduplicação)
  - id: BR1.5
    statement: O pedido inclui cada mint com posição disponível do bot, na quantidade disponível lida na hora.
    category: calculation
    applies_to: PositionCloseItem
    trigger: pedido aceito pela BR1.1 e BR1.2
    logic: ler as posições do bot (BR2.1); SE a leitura falha ENTÃO 503 sem gravar nada; SE algum mint tem ownTokenBaseUnits >= 1 com availableTokenBaseUnits = 0 (venda em andamento) ou o bot tem ordem REAL em andamento ENTÃO recusar com ORDER_IN_PROGRESS; SE nenhum mint tem ownTokenBaseUnits >= 1 ENTÃO recusar com NO_OPEN_POSITIONS; SENÃO criar um item por mint com plannedBaseUnits = availableTokenBaseUnits
    violation: 409 ORDER_IN_PROGRESS ("O bot ainda tem uma ordem em andamento. Tente em alguns minutos."); 409 NO_OPEN_POSITIONS; 503 POSITIONS_UNAVAILABLE; as recusas 409 são auditadas (BR4.3)
    source: FR6.10, C9, Q2
  - id: BR1.6
    statement: Cada item gera no máximo uma ordem de venda, com origem CLOSE_REQUEST, chave requestId + ':' + mint e quantidade limitada pela posição do próprio bot.
    category: policy
    applies_to: RealOrder
    trigger: job de encerramento processa um item sem ordem e sem fim
    logic: reler a posição do bot no mint pela fonte da BR2.1 (availableTokenBaseUnits); quantidade = min(plannedBaseUnits, availableTokenBaseUnits); SE a quantidade é 0 ENTÃO encerrar o item sem ordem com o motivo NOTHING_TO_SELL (conta como vendida, BR1.9); SENÃO criar a ordem SELL do mint com origin CLOSE_REQUEST, botId, closeRequestId e essa quantidade; nunca usar o saldo da carteira, que é de todos os bots da pessoa; repetir o pedido, reprocessar o job ou repetir depois de uma ordem AMBIGUOUS nunca cria segunda ordem nem segunda transação (a chave é única); as falhas de RPC e da Jupiter repetem com a mesma chave pelas regras atuais do OrderDriver
    violation: chave já usada = a ordem existente é usada
    source: ADR-004, AC2.3.3, team.md (uma única transação por ordem REAL)
  - id: BR1.7
    statement: Todo item termina; a espera tem limite de 10 minutos.
    category: policy
    applies_to: PositionCloseItem
    trigger: o item não pode ganhar ordem por um destes motivos de espera - outra venda do mesmo mint da pessoa em andamento, outra ordem do bot em andamento, memetrade.real.enabled desligado, o PositionExitGuard responde WAIT
    logic: gravar waitStartedAt na primeira espera; o job tenta de novo a cada passagem com a mesma chave; SE o PositionExitGuard responde NOTHING_TO_SELL ENTÃO encerrar o item com NOTHING_TO_SELL; SE passaram 10 minutos de waitStartedAt sem a ordem criada ENTÃO encerrar o item com o motivo da última espera (OTHER_SALE_IN_PROGRESS, REAL_DISABLED ou EXIT_GUARD_WAIT); um item encerrado nunca ganha ordem depois
    violation: item FAILED com o motivo; "Tentar de novo" abre pedido novo (BR1.10)
    source: Q5, Q3
  - id: BR1.8
    statement: As vendas do pedido são feitas uma de cada vez, por ordem do mint.
    category: constraint
    applies_to: job de encerramento
    trigger: pedido com mais de um item
    logic: o job cria a ordem do próximo item só quando o bot não tem ordem em andamento (a restrição atual de uma ordem em andamento por bot vale também para CLOSE_REQUEST); os itens são tratados em ordem crescente de mint, para o resultado ser determinístico; um item em espera não impede que os seguintes sejam tentados na mesma passagem quando o motivo da espera é do próprio mint
    violation: não se aplica
    source: ADR-004, código atual (uma ordem em andamento por bot)
  - id: BR1.9
    statement: A situação do pedido e de cada posição é calculada dos itens e das ordens, nunca guardada.
    category: calculation
    applies_to: CloseRequestView
    trigger: leitura do pedido
    logic: CLOSED = ordem CONFIRMED ou item encerrado com NOTHING_TO_SELL; NO_ROUTE = ordem FAILED com NO_ROUTE; FAILED = ordem FAILED com outro código, ordem CANCELLED ou item encerrado com outro motivo; CLOSING = todo o resto (item sem ordem e sem fim, ou ordem em PROPOSED..SENT ou AMBIGUOUS); failureReason = o código da ordem (RealFailureCode, sem tradução) ou o motivo do item; pedido OPEN = alguma posição CLOSING; COMPLETED = todas CLOSED; PARTIALLY_FAILED = nenhuma CLOSING e alguma FAILED ou NO_ROUTE
    violation: não se aplica
    source: C2, C4, ADR-004
  - id: BR1.10
    statement: "Tentar de novo" é um pedido novo só com o que sobrou.
    category: policy
    applies_to: POST /api/v1/bots/{botId}/position-close-requests
    trigger: pessoa pede de novo depois de um pedido terminado
    logic: o pedido anterior precisa estar fora de OPEN (BR1.3); o pedido novo lê de novo as posições (BR1.5) e só inclui o que ainda está disponível; requestId e chaves novos
    violation: as mesmas de BR1.1 a BR1.5
    source: Q3
  - id: BR1.11
    statement: Nenhuma ordem CLOSE_REQUEST é criada antes de toda instância da API e do worker conhecer a origem nova.
    category: constraint
    applies_to: implantação e rollback
    trigger: implantação da U4 e volta para uma imagem anterior
    logic: a imagem anterior lê a origem das ordens REAL como enum e como texto; uma linha CLOSE_REQUEST lida por ela pode falhar; o mecanismo (flag desligada por padrão, ordem de implantação ou leitura tolerante) é escolhido na NFR Requirements e na Infrastructure Design
    violation: não se aplica
    source: team.md (Deployment, rollback), revisão 1

  # Grupo 2 — Posições REAL do bot
  - id: BR2.1
    statement: As posições REAL de um bot vêm da mesma leitura do P&L REAL; o bots a lê, e o realexecution recebe as quantidades por uma interface própria, sem depender do pnl.
    category: policy
    applies_to: bots (pedido e exclusão), realexecution.api.CloseQuantitySource (job)
    trigger: pedido de encerramento, exclusão de bot REAL, tela do bot REAL parado e criação de cada ordem de encerramento
    logic: o bots lê pnl.api.RealBotHoldings (dependência bots para pnl.api que já existe no ciclo); a leitura passa a existir também no processo da API, com a mesma regra de cálculo, em transação própria só de leitura, fora da transação do comando e com orçamento de 1 s; o realexecution.api declara CloseQuantitySource.available(tenantId, botId, mint), implementada no bots com a mesma leitura; assim o realexecution não importa o pnl e o pnl continua dependendo do realexecution como hoje; o resultado é Available ou Unavailable
    violation: Unavailable = 503 POSITIONS_UNAVAILABLE no comando; no job, o item espera pela BR1.7 com o motivo POSITIONS_UNAVAILABLE
    source: C9, Q2, revisão 1
  - id: BR2.2
    statement: Uma posição REAL do bot está aberta quando a quantidade própria tem pelo menos 1 unidade base.
    category: calculation
    applies_to: BotRealHolding
    trigger: qualquer decisão sobre posição aberta
    logic: aberta = ownTokenBaseUnits >= 1; não existe limite de poeira; um resto de 1 unidade base também é posição aberta
    violation: não se aplica
    source: FR6.5, Q2, Q3

  # Grupo 3 — Travas do REAL no encerramento (exceção ao kill switch)
  - id: BR3.1
    statement: A barreira do REAL trata a venda CLOSE_REQUEST como a liquidação, sem o kill switch e sem exigir a liberação.
    category: policy
    applies_to: RealRiskPolicy e conferência antes do envio
    trigger: venda com origin CLOSE_REQUEST
    logic: a recusa NOT_RELEASED não vale para CLOSE_REQUEST; o conjunto de pausas que para a venda é o da liquidação sem o KILL_SWITCH, ou seja DIVERGENCE, RESTORE e RESTORE_CHECK_PENDING; as demais pausas da carteira (USER, DAILY_LOSS, UPSTREAM e as outras) não param a venda, como na liquidação; a conferência antes do envio usa o mesmo conjunto; compras e vendas de origin BOT seguem como hoje
    violation: pausa do conjunto = ordem FAILED com PAUSED; posição FAILED com o motivo
    source: ADR-004, Q1
  - id: BR3.2
    statement: Cada caminho que cancela ordens não enviadas decide de forma explícita o que faz com a venda CLOSE_REQUEST.
    category: policy
    applies_to: RealKillSwitchService, ReleaseService, LiquidationService, RealModeService
    trigger: acionamento do kill switch e o job de 1 minuto enquanto ele está acionado; revogação da liberação; início do "vender tudo e sacar"; rebaixamento do modo da carteira
    logic: kill switch (no acionamento e no job) - poupa CLOSE_REQUEST; revogação da liberação - poupa CLOSE_REQUEST; "vender tudo e sacar" - cancela CLOSE_REQUEST não enviada com LIQUIDATION, porque a liquidação vende a carteira inteira; rebaixamento do modo - cancela CLOSE_REQUEST não enviada com MODE_LOWERED, porque a venda foi preparada para outro modo de assinatura; toda ordem cancelada deixa a posição FAILED com o código
    violation: não se aplica
    source: ADR-004, Q1, revisão 1
  - id: BR3.3
    statement: A venda de encerramento passa pelos controles atuais de saída e pela política atual do TxSigner, sem mudança na política.
    category: policy
    applies_to: barreira do REAL, PositionExitGuard e TxSigner
    trigger: envio de venda CLOSE_REQUEST
    logic: saída mínima pela cotação menos a derrapagem, programas e destinos permitidos, origem na conta do token da carteira do bot e saída em WSOL; o PositionExitGuard decide antes da ordem (READY, WAIT ou NOTHING_TO_SELL, tratados na BR1.7)
    violation: recusa da política = ordem FAILED com SIGNING_REFUSED e o motivo registrado
    source: ADR-004, AC2.3.3, team.md (política de conteúdo do TxSigner)
  - id: BR3.4
    statement: A assinatura segue o modo de operação da carteira do bot da pessoa.
    category: policy
    applies_to: venda CLOSE_REQUEST
    trigger: venda pronta para assinar
    logic: o modo de assinatura vem do modo de operação da carteira, como nas vendas do bot hoje; no modo automático completo o TxSigner assina sozinho; nos modos em que a carteira principal assina, a pessoa assina cada venda no navegador pelo fluxo existente e o servidor monta, envia e acompanha; uma assinatura que expira ou é recusada leva a ordem a FAILED (SIGNING_DEADLINE_EXPIRED ou USER_REJECTED) e a posição a FAILED
    violation: não se aplica
    source: Q4, project.md (o navegador só assina)

  # Grupo 4 — Exclusão do bot REAL
  - id: BR4.1
    statement: Um bot REAL só é excluído em DRAFT, VALIDATED ou STOPPED, sem posição aberta, sem pedido aberto e sem ordem REAL em andamento.
    category: validation
    applies_to: DELETE /api/v1/bots/{botId}
    trigger: exclusão de bot REAL
    logic: SE o estado é ACTIVE, PAUSED ou CLOSING_PENDING ENTÃO recusar com o motivo de estado da U2 (STATE_ACTIVE, STATE_PAUSED, STATE_CLOSING_PENDING); SE o estado é STOPPED ou VALIDATED ENTÃO guardar a versão do bot e ler as posições (BR2.1) fora da transação; SE a leitura falha ENTÃO 503; SE alguma posição está aberta (BR2.2) ENTÃO recusar com OPEN_POSITION; na transação da marca, sob a trava do bot: SE há pedido OPEN ENTÃO recusar com CLOSE_PENDING; SE há ordem REAL do bot em PROPOSED, QUOTED, SIGNED, SENT ou AMBIGUOUS ENTÃO recusar com ORDER_IN_PROGRESS; SE a versão mudou ENTÃO 409 BOT_CONFLICT; SENÃO marcar como excluído (U2); a regra de apagar de verdade o rascunho sem limites e sem ordem continua a da U2
    violation: 409 BOT_DELETE_NOT_ALLOWED com o reason (valores da U2 e os novos CLOSE_PENDING e ORDER_IN_PROGRESS), auditado; 409 BOT_CONFLICT; 503 POSITIONS_UNAVAILABLE
    source: FR6.4, FR6.5, AC4.3.1, AC4.3.2, AC2.3.1, revisão 1
  - id: BR4.2
    statement: A recusa da U2 para bot REAL deixa de existir.
    category: policy
    applies_to: BotDeletionPolicy
    trigger: exclusão de bot REAL
    logic: o bot REAL passa pela BR4.1; o código REAL_DELETE_NOT_AVAILABLE e o reason REAL_NOT_AVAILABLE continuam documentados no contrato como não mais devolvidos
    violation: não se aplica
    source: C4, unit-of-work (fronteira U2/U4)
  - id: BR4.3
    statement: Toda recusa de domínio do encerramento e da exclusão REAL é auditada pelo caminho de recusas.
    category: policy
    applies_to: BotRefusalAuditExecutor
    trigger: resposta 409 de BR1.1, BR1.2, BR1.3, BR1.5 ou BR4.1
    logic: a recusa é entregue depois do rollback ao executor de recusas, com a operação CLOSE_REQUEST ou DELETE, limitada como as recusas da U2; a resposta não muda se a auditoria falha
    violation: não se aplica
    source: FR6.5, AC2.3.1, team.md (erros de domínio auditados)
  - id: BR4.4
    statement: Um bot com pedido de encerramento aberto não pode ser ativado nem editado.
    category: constraint
    applies_to: start, resume, edição de limites e da seleção
    trigger: comando sobre bot REAL STOPPED com pedido OPEN
    logic: SE há pedido OPEN ENTÃO recusar o comando; como todo item termina (BR1.7), a trava dura no máximo o tempo das vendas e das esperas
    violation: 409 BOT_CONFLICT com o motivo CLOSE_PENDING
    source: ADR-004 (uma ordem em andamento por bot), FR6.5
  - id: BR4.5
    statement: Excluir um bot REAL nunca muda o ledger REAL, e o bot excluído segue no P&L REAL em SOL com a marca "Excluído".
    category: constraint
    applies_to: ledger REAL e P&L por bot
    trigger: exclusão de bot REAL
    logic: a exclusão só grava a marca do bot; as ordens, os lançamentos e a atribuição por ordem ficam como estão; a linha do bot no P&L REAL mostra deletedAt e linkable false, em SOL, separada do PAPER (comportamento da U2 valendo para o REAL)
    violation: não se aplica
    source: FR6.4, FR8.1, FR8.3, AC4.3.1, AC4.3.3, team.md (exclusão nunca altera o ledger)

  # Grupo 5 — Telas
  - id: BR5.1
    statement: O diálogo de exclusão de um bot REAL recusado leva a encerrar as posições.
    category: policy
    applies_to: M5 (bot REAL)
    trigger: recusa BOT_DELETE_NOT_ALLOWED de bot REAL
    logic: STATE_ACTIVE, STATE_PAUSED ou STATE_CLOSING_PENDING - o diálogo manda parar o bot (texto da U2); OPEN_POSITION - mostra "Encerrar posições"; CLOSE_PENDING - mostra "Ver encerramento"; ORDER_IN_PROGRESS - "O bot ainda tem uma ordem em andamento. Tente em alguns minutos."
    violation: não se aplica
    source: AC2.3.2, AC4.3.2, FR6.10
  - id: BR5.2
    statement: A tela de encerramento REAL mostra cada posição com a situação e o motivo.
    category: policy
    applies_to: M6 (REAL)
    trigger: bot REAL parado com posição ou pedido
    logic: antes de pedir, lista cada mint com a quantidade disponível e avisa que as vendas saem da carteira do bot e o SOL fica nela, com saída mínima; depois de pedir, atualiza a situação lendo GET do pedido; mostra "Vendida", "Vendendo", "Sem rota de venda" ou "Falhou" com o motivo em texto (tradução na tela do failureReason), sempre com texto além da cor; "Tentar de novo" aparece quando o pedido terminou com falha; com REAL_DISABLED a tela aponta para o saque
    violation: não se aplica
    source: AC2.3.3, Q3, project.md (acessibilidade básica, 360 px)
```

## Resumo

| Grupo | Regras | O que decidem |
|---|---|---|
| Pedido de encerramento | BR1.1 a BR1.11 | Só para bot REAL `STOPPED` da própria conta e com o REAL ligado, com um pedido aberto por bot, que muda a versão do bot. É idempotente e não aceita ordem em andamento. Cada mint tem uma ordem com chave `requestId:mint`, limitada à posição do próprio bot. Todo item termina, com espera de até 10 minutos. As vendas saem uma de cada vez e a situação é calculada. "Tentar de novo" cria um pedido novo. Nenhuma ordem nova sai antes de todas as instâncias conhecerem a origem. |
| Posições REAL | BR2.1, BR2.2 | A fonte é a leitura do P&L REAL. O `bots` a lê, e o `realexecution` recebe a quantidade por interface própria, sem ciclo. Uma posição está aberta a partir de 1 unidade base. |
| Travas | BR3.1 a BR3.4 | A venda é tratada como a liquidação, sem o kill switch e sem a liberação. Cada caminho de cancelamento tem decisão explícita. A política do TxSigner não muda. A assinatura segue o modo da carteira. |
| Exclusão REAL | BR4.1 a BR4.5 | A exclusão exige bot parado, sem posição, sem pedido aberto e sem ordem em andamento, com os motivos da U2 mais os novos. A recusa da U2 sai, as recusas são auditadas e um pedido aberto trava ativar e editar. O ledger não muda. |
| Telas | BR5.1, BR5.2 | O diálogo M5 leva ao encerramento. A M6 REAL mostra a situação de cada posição. |
