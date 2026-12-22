# Regras de negócio: U3 `u3-admin-waitlist`

Fontes: `requirements.md` (FR3.2, FR3.3, FR4.1 a FR4.9, NFR3, NFR6, NFR9), `stories.md` (US4.1 a US4.3), `contract-summary.md` (C3, C5, C6) e as regras da U1.

```yaml
rules:
  # BR1 Lista
  - id: BR1.1
    statement: Só o papel ADMIN vê e muda a lista de espera.
    category: authorization
    applies_to: InviteRequest
    trigger: qualquer chamada às três rotas; abertura da tela
    logic: SE não há sessão, ENTÃO recusa. SE o papel não é ADMIN, ENTÃO recusa e audita como as outras rotas do admin. O papel é conferido na regra das rotas do admin e de novo em cada operação. As rotas funcionam com a trava do pedido público ligada ou desligada, para o fundador sempre conseguir apagar.
    violation: 401 UNAUTHENTICATED ou 403 FORBIDDEN_ROLE, sem dado da lista
    source: [FR4.1]
  - id: BR1.2
    statement: A lista mostra os pedidos do mais antigo para o mais novo, em páginas.
    category: policy
    applies_to: WaitlistItem
    trigger: leitura da lista
    logic: Usar a consulta que a U1 já oferece à administração, com 50 pedidos por página se nada for pedido e no máximo 100. A tela junta as páginas com "Carregar mais", como as outras listas do admin. A resposta nunca fica em cache.
    violation: limite fora da faixa ou cursor inválido é 400 VALIDATION_FAILED
    source: [FR4.2]
  - id: BR1.3
    statement: O "Apagado em" é a data do pedido mais o prazo de guarda.
    category: calculation
    applies_to: WaitlistItem
    trigger: montagem de um item
    logic: deleteBy = requestedAt + o mesmo prazo que a limpeza aplica (90 dias), calculado no servidor em UTC. A tela mostra "até" e o dia, o mês e o ano no fuso do navegador, e o dia do pedido no mesmo formato.
    violation: não se aplica
    source: [FR4.2, FR3.1]
  - id: BR1.4
    statement: Cada situação da lista tem um texto próprio.
    category: policy
    applies_to: WaitlistItem
    trigger: abertura da tela, "Carregar mais", atualização
    logic: >
      SE carrega pela primeira vez, ENTÃO mostra o carregamento. SE a primeira página falha, ENTÃO mostra "Não foi
      possível carregar a lista." e "Tentar de novo", que lê desde o começo. SE "Carregar mais" ou uma atualização
      falha, ENTÃO mostra o mesmo erro e mantém as linhas já carregadas; "Tentar de novo" repete a leitura que falhou.
      SE não há pedido, ENTÃO mostra "Nenhum pedido na lista de espera. Os pedidos feitos no site aparecem aqui."
    violation: não se aplica
    source: [FR4.3, FR4.6]
  - id: BR1.5
    statement: O e-mail aparece como texto e nunca é interpretado.
    category: constraint
    applies_to: WaitlistItem
    trigger: e-mail na tabela, nos diálogos e nos nomes acessíveis
    logic: Mostrar os caracteres como texto. SE houver caractere de controle ou de direção invisível, ENTÃO a tela o mostra como "�", para um e-mail não se passar por outro. O e-mail não vira link. "Copiar e-mail" copia o valor guardado.
    violation: teste com marcação e com caractere de controle falha
    source: [FR4.9]
  - id: BR1.6
    statement: Em 360 px, a tabela rola na própria região e a página não rola para o lado.
    category: constraint
    applies_to: WaitlistItem
    trigger: medida em 360 px e 1280 px, nos dois temas
    logic: A tabela fica numa região com o nome "Pedidos de convite". A tela usa só peças do kit do admin que já existem, sem mudar nenhuma.
    violation: teste ou comparação das capturas falha
    source: [FR4.7, NFR9]

  # BR2 Emissão
  - id: BR2.1
    statement: Emitir o convite e apagar o pedido acontecem juntos ou não acontecem.
    category: constraint
    applies_to: InviteRequest
    trigger: confirmação de "Emitir convite"
    logic: >
      Numa só transação, apagar o pedido, emitir o convite pela interface do Identity, registrar a auditoria e
      guardar a resposta da chave de repetição. SE qualquer passo falha, ENTÃO nada muda: o pedido fica, com a mesma
      data, e nenhum convite existe.
    violation: a do passo que falhou
    source: [FR3.2, FR4.4]
  - id: BR2.2
    statement: Um pedido vira no máximo um convite.
    category: constraint
    applies_to: InviteRequest
    trigger: duas ações sobre o mesmo pedido ao mesmo tempo (duas abas, apagar e emitir, limpeza)
    logic: O pedido é apagado antes de o convite ser emitido, então a segunda ação espera a primeira. SE a primeira concluiu, ENTÃO a segunda não acha o pedido e não emite nada. SE a primeira foi desfeita, ENTÃO a segunda segue.
    violation: 404 WAITLIST_REQUEST_NOT_FOUND
    source: [FR3.2, FR4.6]
  - id: BR2.3
    statement: Não se emite convite para um pedido que não está mais na lista.
    category: validation
    applies_to: InviteRequest
    trigger: emissão
    logic: SE o pedido não existe ou já completou o prazo, mesmo antes da limpeza, ENTÃO recusa, antes de olhar o tenant e a validade.
    violation: 404 WAITLIST_REQUEST_NOT_FOUND
    source: [FR4.6, FR3.1]
  - id: BR2.4
    statement: O convite segue as regras de hoje.
    category: validation
    applies_to: Invite
    trigger: emissão
    logic: SE o tenant não existe ou não está ativo, ou a validade está fora de 1 hora a 30 dias, ENTÃO recusa, e o pedido fica. O código sai só na primeira resposta. O convite não guarda o e-mail.
    violation: 422 VALIDATION_FAILED com o campo
    source: [FR4.4]
  - id: BR2.5
    statement: Repetir a mesma emissão nunca cria outro convite.
    category: constraint
    applies_to: Invite
    trigger: segunda chamada com a mesma chave de repetição
    logic: >
      SE a chave, o pedido, o tenant e a validade são os mesmos e a primeira concluiu, ENTÃO devolve o mesmo convite
      sem o código. SE algo mudou, ENTÃO recusa. Uma recusa ou falha não fica guardada: a mesma chave pode tentar de
      novo. A resposta guardada não tem o código nem o e-mail.
    violation: 409 IDEMPOTENCY_CONFLICT; chave ausente ou fora do formato é 400
    source: [FR3.2, FR4.6]
  - id: BR2.6
    statement: O diálogo de convite mostra o e-mail do pedido e avisa que ele sai da lista.
    category: policy
    applies_to: WaitlistItem
    trigger: clique em "Emitir convite"
    logic: >
      É o diálogo de hoje (tenant ativo, validade em horas, 7 dias por padrão), com o e-mail, "Copiar e-mail" e o
      aviso "Ao emitir, o pedido sai da lista. Copie o e-mail antes, se precisar.". Depois de emitir, mostra o link
      uma vez com "Copiar link", repete o e-mail com "Copiar e-mail" e diz para mandar o link a esse e-mail. SE a
      cópia falha, ENTÃO diz para selecionar e copiar à mão. Na tela "Convites", o diálogo continua como hoje.
    violation: não se aplica
    source: [FR4.4]
  - id: BR2.7
    statement: Se o convite saiu e o link se perdeu, a tela diz isso.
    category: policy
    applies_to: Invite
    trigger: resposta de repetição sem o código, ou 409 IDEMPOTENCY_CONFLICT depois de uma tentativa sem resposta
    logic: >
      Mostrar "O convite foi emitido, mas o link não pode mais ser mostrado. Revogue esse convite em Convites e emita
      outro para este e-mail.", com o e-mail e "Copiar e-mail". O pedido já não está na lista. Nunca mostrar um link
      vazio ou incompleto.
    violation: teste falha
    source: [FR4.4, FR4.6]

  # BR3 Apagar à mão
  - id: BR3.1
    statement: Apagar um pedido exige confirmação.
    category: policy
    applies_to: InviteRequest
    trigger: clique em "Apagar"
    logic: O diálogo pergunta "Apagar o pedido de {e-mail}?" e avisa "O e-mail sai da lista e não volta.". SE o fundador cancela ou aperta Esc, ENTÃO nada muda. SE confirma, ENTÃO o pedido é apagado. O total diário de pedidos não diminui, e a mesma pessoa pode pedir de novo.
    violation: não se aplica
    source: [FR3.3, FR4.5]
  - id: BR3.2
    statement: Apagar e auditar acontecem juntos, e repetir não falha.
    category: constraint
    applies_to: InviteRequest
    trigger: apagamento confirmado
    logic: Numa só transação, apagar, auditar e guardar a resposta da chave. SE a mesma chave volta para o mesmo pedido, ENTÃO responde de novo que apagou, sem novo registro. SE o pedido não existe, ENTÃO recusa e nada é auditado. Um pedido com o prazo completo e ainda não limpo pode ser apagado.
    violation: 404 WAITLIST_REQUEST_NOT_FOUND; mesma chave para outro pedido é 409 IDEMPOTENCY_CONFLICT
    source: [FR3.3, FR4.6, FR4.8]

  # BR4 Comportamento comum das ações
  - id: BR4.1
    statement: Uma ação por vez, e o diálogo espera o resultado.
    category: constraint
    applies_to: InviteRequest
    trigger: confirmação de um diálogo
    logic: >
      Enquanto a ação roda, o botão mostra "Emitindo…" ou "Apagando…" e fica desativado, e cancelar, Esc e um segundo
      clique não fazem nada, para o link não se perder. Depois de 30 segundos sem resposta, a ação conta como falha
      sem resposta.
    violation: não se aplica
    source: [FR4.6]
  - id: BR4.2
    statement: Uma falha diz o que houve e não tira a linha.
    category: policy
    applies_to: InviteRequest
    trigger: recusa ou falha de uma ação, menos o 404
    logic: >
      A mensagem aparece em texto no diálogo, que continua aberto com as escolhas feitas. SE a recusa é do tenant ou
      da validade, ENTÃO diz qual, em português. SE não houve resposta, ENTÃO diz que não foi possível confirmar e
      que é seguro tentar de novo; a nova tentativa sem mudar as escolhas usa a mesma chave e o mesmo conteúdo,
      inclusive o mesmo instante de validade. SE o fundador fecha o diálogo depois de uma falha sem resposta, ENTÃO a
      lista é lida de novo, porque a ação pode ter concluído.
    violation: não se aplica
    source: [FR4.6]
  - id: BR4.3
    statement: Um pedido que já saiu é avisado, e a lista é atualizada.
    category: policy
    applies_to: InviteRequest
    trigger: 404 WAITLIST_REQUEST_NOT_FOUND
    logic: O diálogo fecha, a tela anuncia "Este pedido já não está na lista.", a linha sai e a lista é lida de novo desde o começo, sem esconder as linhas enquanto carrega. O aviso fica até a próxima ação.
    violation: não se aplica
    source: [FR4.6]
  - id: BR4.4
    statement: Depois que uma linha sai, o foco vai para um lugar previsível.
    category: policy
    applies_to: WaitlistItem
    trigger: fechamento do diálogo depois de a linha sair
    logic: >
      SE há linha seguinte, ENTÃO o foco vai ao primeiro botão dela. SE a que saiu era a última e há outra antes,
      ENTÃO vai ao primeiro botão da anterior. SE a lista ficou vazia, ENTÃO vai ao título da tela. SE a tela ficou
      sem linhas mas há mais páginas, ENTÃO a lista é lida desde o começo antes de decidir. SE uma atualização tira a
      linha com foco, ENTÃO vale a mesma regra. Fechar sem mudar nada devolve o foco ao botão que abriu.
    violation: teste de foco falha
    source: [FR4.6]
  - id: BR4.5
    statement: Emissão e apagamento são auditados sem o e-mail.
    category: policy
    applies_to: AuditEvent
    trigger: ação concluída
    logic: >
      A emissão registra WAITLIST_REQUEST_INVITED com o identificador do pedido e o do convite, além do INVITE_ISSUED
      de hoje. O apagamento registra WAITLIST_REQUEST_DELETED com o identificador do pedido. Nenhum registro sai de
      uma ação desfeita, recusada ou repetida.
    violation: falha ao auditar desfaz a ação
    source: [FR4.8]
  - id: BR4.6
    statement: O e-mail só aparece na resposta da lista e na tela.
    category: constraint
    applies_to: InviteRequest
    trigger: qualquer resultado das três rotas
    logic: O log tem só o modelo da rota e o resultado. Nenhum log, métrica, erro, auditoria, endereço ou resposta guardada leva o e-mail. A tela não guarda o e-mail no navegador fora da memória da página.
    violation: teste que procura o e-mail nas saídas falha
    source: [NFR3, FR4.8]
  - id: BR4.7
    statement: As rotas novas entram no contrato e nas listas fechadas.
    category: constraint
    applies_to: WaitlistItem
    trigger: testes da API e do admin
    logic: As três rotas estão no contrato do admin e nas listas fechadas de rotas, e os tipos da tela são gerados do contrato.
    violation: os testes de contrato e de rotas falham
    source: [NFR6]
  - id: BR4.8
    statement: A tela tem endereço, item de menu e textos próprios.
    category: policy
    applies_to: WaitlistItem
    trigger: abertura do admin
    logic: O item "Lista de espera" fica logo depois de "Convites", com ícone ao lado do texto, e é separado de "Pedidos", que trata de titulares. Todo texto, inclusive os nomes acessíveis, vem do catálogo do admin. O nome de cada botão da linha inclui o e-mail.
    violation: teste de menu, de título ou de termos falha
    source: [FR4.1]
```

## Resumo

| Grupo | Regras | O que garantem |
|---|---|---|
| BR1 Lista | BR1.1 a BR1.6 | Só o ADMIN vê; mais antigos primeiro; prazo certo; e-mail como texto |
| BR2 Emissão | BR2.1 a BR2.7 | Convite e apagamento juntos; no máximo um convite por pedido; link perdido é avisado |
| BR3 Apagar à mão | BR3.1, BR3.2 | Confirmação; apagamento auditado; repetir não falha |
| BR4 Comum | BR4.1 a BR4.8 | Uma ação por vez; falha em texto; foco previsível; nada de e-mail fora da tela |

Os testes de BR2.1 a BR2.3, BR2.5 e BR3.2 são escritos antes do código, por serem lógica de dado pessoal.
