# Regras de negócio: U7 `u7-account-block`

Fontes: `requirements.md`, `stories.md`, `contract-summary.md`, `decisions.md`, `interaction-spec.md`, `unit-of-work.md` e as respostas de `functional-design-questions.md` ([Q1] a [Q7]).

"Trava da conta" é a trava exclusiva da U4, na linha da conta. "Ações de saída" são as do FR4.8.

```yaml
rules:
  # BR1 Bloquear
  - id: BR1.1
    statement: Só o administrador bloqueia e desbloqueia.
    category: authorization
    applies_to: AccountBlock
    trigger: bloquear ou desbloquear
    logic: O papel é conferido na entrada, na operação e no módulo de identidade, como na U6.
    violation: 401 ou 403 FORBIDDEN_ROLE, auditado como as demais rotas do admin; nada muda
    source: [FR6.7, AC5.1.4]
  - id: BR1.2
    statement: Só uma conta de convidado em uso pode ser bloqueada.
    category: constraint
    applies_to: AccountBlock
    trigger: bloquear
    logic: >
      Com a trava da conta: SE é de administrador, ENTÃO recusa própria, inclusive a do próprio admin. SE não existe ou foi
      excluída, ENTÃO é como se não existisse. O desbloqueio de uma conta de administrador também é 404.
    violation: 409 ADMIN_ACCOUNT_NOT_BLOCKABLE ou 404; nada muda
    source: [FR7.1, AC6.1.3]
  - id: BR1.3
    statement: Bloquear e desbloquear exigem um motivo escrito, de uso interno, sem CPF.
    category: validation
    applies_to: [AccountBlock, AdminActionReason]
    trigger: bloquear ou desbloquear
    logic: >
      A mesma conferência de motivo da U6: 1 a 500 caracteres depois de cortar as pontas, sem um CPF válido dentro. O
      motivo é conferido mesmo quando a conta já está na situação pedida. A tela pede a confirmação num diálogo; a API não
      tem como ser chamada sem o motivo.
    violation: 422 VALIDATION_FAILED no campo motivo; nada muda
    source: [FR7.1, AC6.1.5]
  - id: BR1.4
    statement: Bloquear de novo não muda nada.
    category: policy
    applies_to: AccountBlock
    trigger: bloquear uma conta já bloqueada
    logic: O primeiro motivo, quem bloqueou e a hora ficam. Não há evento novo [Q2].
    violation: nenhuma; a resposta é 204
    source: [FR7.8, AC6.1.4]
  - id: BR1.5
    statement: O bloqueio, o evento e a resposta guardada são gravados juntos, e o bloqueio vale quando a resposta chega.
    category: constraint
    applies_to: AccountBlock
    trigger: bloqueio válido
    logic: >
      Numa transação só, com a trava da conta: gravar o bloqueio, gravar ACCOUNT_BLOCKED com quem, quando e qual conta,
      sem o motivo, e guardar a resposta vazia. Nada é guardado em memória, então a próxima leitura já vê o bloqueio. O
      bloqueio não para nem pausa bot.
    violation: Trava não obtida em 2 s é 503 LOCK_TIMEOUT; outra falha é 503. Nos dois casos nada muda
    source: [FR7.2, FR7.8, AC6.1.1, AC6.1.7]
  - id: BR1.6
    statement: Repetir o mesmo envio não bloqueia nem desbloqueia duas vezes.
    category: constraint
    applies_to: bloqueio e desbloqueio
    trigger: mesma chave de repetição
    logic: >
      A marca do corpo usa a chave própria (ADR-009), que existe com o cadastro ligado ou
      desligado. O id da conta faz parte da marca.
      Mesma chave e mesmo corpo: a mesma resposta 204, sem olhar a situação de agora. Uma recusa não fica guardada.
    violation: Mesma chave com outro corpo é 409 IDEMPOTENCY_CONFLICT
    source: [NFR2, ADR-009]

  # BR2 Desbloquear
  - id: BR2.1
    statement: Desbloquear devolve a conta à situação que o cadastro dela tem agora.
    category: policy
    applies_to: AccountStanding
    trigger: desbloqueio válido
    logic: >
      O bloqueio é apagado e a situação é calculada como antes: ativa, pendente ou recusada. Se a chave do cadastro mudou
      durante o bloqueio, ou se o admin corrigiu os dados, vale o de agora.
    violation: nenhuma
    source: [AC6.1.6]
  - id: BR2.2
    statement: O desbloqueio, a pausa dos bots, o motivo, o evento e a resposta guardada são gravados juntos.
    category: constraint
    applies_to: [AccountBlock, Bot, AdminActionReason]
    trigger: desbloqueio válido
    logic: >
      Numa transação só e nesta ordem de travas: conta, dono dos bots, bots. Quem nunca criou um bot não
      tem a linha de dono, e o desbloqueio segue sem ela. Apagar o bloqueio; pausar os bots (BR2.4);
      guardar o motivo; gravar ACCOUNT_UNBLOCKED sem o motivo; guardar a resposta vazia. Assim, nenhum bot compra entre o
      desbloqueio e a pausa.
    violation: Trava não obtida em 2 s é 503 LOCK_TIMEOUT; qualquer falha desfaz tudo, e a conta continua bloqueada
    source: [FR7.7, FR7.8, AC6.1.7]
  - id: BR2.3
    statement: Desbloquear uma conta que não está bloqueada não muda nada.
    category: policy
    applies_to: AccountBlock
    trigger: desbloquear uma conta livre
    logic: Nenhum bot é pausado, nenhum motivo é guardado e não há evento. O motivo do bloqueio sai com o bloqueio; só o do desbloqueio fica.
    violation: nenhuma; a resposta é 204
    source: [FR7.8, AC6.1.6]
  - id: BR2.4
    statement: O desbloqueio pausa todo bot ativo e marca todo bot já pausado, em PAPER e em REAL.
    category: policy
    applies_to: Bot
    trigger: desbloqueio válido
    logic: >
      SE o bot está ACTIVE ou PAUSED, ENTÃO ganha ADMIN_RELEASED, e os outros motivos ficam [Q7]. Os demais estados não
      mudam. Cada bot que mudou ganha um evento BOT_PAUSED com esse motivo; um que já o tinha não ganha outro.
    violation: nenhuma
    source: [FR7.7, AC6.3.2]
  - id: BR2.5
    statement: Só a própria pessoa retoma cada bot, pelas regras de hoje.
    category: policy
    applies_to: Bot
    trigger: retomar
    logic: >
      Com ADMIN_RELEASED, nem a virada do dia nem o desligamento do kill switch ativa o bot. Retomar confere o que já
      confere: kill switch, perda do dia e três bots ativos.
    violation: as recusas de hoje
    source: [FR7.7, AC6.3.2]

  # BR3 A situação bloqueada
  - id: BR3.1
    statement: Bloqueada vale antes de pendente, recusada e ativa.
    category: policy
    applies_to: AccountStanding
    trigger: calcular a situação
    logic: >
      SE a conta é de convidado e tem bloqueio, ENTÃO BLOCKED. SENÃO a regra da U4. A tela de completar o cadastro e a
      trava dele não se aplicam enquanto bloqueada. Há uma cópia só desta regra.
    violation: nenhuma
    source: [FR7.6, AC6.2.6]
  - id: BR3.2
    statement: O bloqueio vale com o cadastro ligado ou desligado.
    category: constraint
    applies_to: AccountStanding
    trigger: toda leitura da situação
    logic: >
      A situação passa a ser lida do banco também com o cadastro desligado. Com ele desligado, quem não está bloqueado é
      ACTIVE, com ou sem cadastro. A trava de quem compra também passa a existir com ele desligado. Desligar o cadastro
      não apaga bloqueio nenhum.
    violation: Falha ao ler segue a U4, com o cadastro ligado ou desligado - rota fechada é 503 e nada é comprado; saídas e saque continuam [Q1]
    source: [FR10.3, AC6.1.9, AC8.2.1, AC8.2.4]
  - id: BR3.3
    statement: Com a conta bloqueada, nenhum bot compra, em PAPER nem em REAL.
    category: policy
    applies_to: ordens de compra
    trigger: decisão, entrega, assinatura ou envio de uma compra
    logic: >
      Vale nos pontos da U4, sem ponto novo: barreira do PAPER, avaliação e entrega do REAL, antes de assinar e na
      transação que marca o envio. A compra é recusada ou cancelada com ACCOUNT_RESTRICTED. Quem compra lê a conta com a
      trava compartilhada, e quem bloqueia usa a exclusiva: confirmado o bloqueio, nenhuma compra é aprovada nem marcada
      como enviada, e nenhuma assinatura nova começa. Uma assinatura que já estava em andamento pode terminar, mas a compra
      é cancelada antes do envio. Uma ordem já enviada segue até o fim.
    violation: compra recusada; nenhuma venda é afetada
    source: [FR7.2, FR7.3, AC6.1.1, AC6.2.1]
  - id: BR3.4
    statement: As saídas automáticas continuam.
    category: policy
    applies_to: ordens de venda
    trigger: stop, alvo ou decisão de vender
    logic: >
      O bloqueio não pausa bot, e nenhuma venda pergunta a situação da conta. Stop e alvo do REAL e a venda decidida por um
      bot ativo seguem como hoje, nos modos que já vendem sozinhos.
    violation: nenhuma
    source: [FR7.3, AC6.2.2]
  - id: BR3.5
    statement: A pessoa sabe que está bloqueada, mas não o motivo.
    category: policy
    applies_to: AccountStanding
    trigger: qualquer resposta ao convidado
    logic: >
      A situação responde BLOCKED, sem motivo. Nenhuma rota do convidado, recusa, log, auditoria ou cópia dos dados traz o
      texto do motivo [Q6].
    violation: nenhuma
    source: [FR7.5, AC6.3.1]
  - id: BR3.6
    statement: O painel ao vivo de uma conta bloqueada fecha.
    category: policy
    applies_to: canal ao vivo
    trigger: próximo envio do canal depois do bloqueio
    logic: A regra da U4, que fecha o canal de toda conta que não está ativa, passa a ver o bloqueio. Vale com o cadastro desligado.
    violation: nenhuma
    source: [FR7.2, FR7.4]

  # BR4 O que a pessoa bloqueada pode fazer
  - id: BR4.1
    statement: A pessoa bloqueada entra e usa só a lista do FR7.4; o resto é recusado com um código próprio.
    category: authorization
    applies_to: rotas do convidado
    trigger: toda requisição de uma conta bloqueada
    logic: >
      Abertas: as rotas que a U4 abriu, menos enviar o cadastro. Fechada é toda outra, inclusive uma rota nova. O teste
      percorre o registro de rotas. Antes do novo aceite dos termos, vale a trava dele, com só a carteira e o saque.
    violation: 403 ACCOUNT_BLOCKED, antes do limite por pessoa, do corpo e da chave de repetição
    source: [FR7.4, FR7.6, AC6.2.6]
  - id: BR4.2
    statement: Uma conta bloqueada não completa nem muda o cadastro.
    category: policy
    applies_to: UserRegistration
    trigger: completar ou mudar o cadastro
    logic: >
      As duas rotas são recusadas na entrada, e a situação é conferida de novo com a trava da conta, no envio e na
      mudança: se o bloqueio chegou primeiro, nada é gravado, nem o cadastro, nem uma recusa. A correção pelo admin continua [Q4].
    violation: 403 ACCOUNT_BLOCKED
    source: [FR7.4, FR7.6]
  - id: BR4.3
    statement: O saque e a leitura da carteira do bot funcionam com a conta bloqueada, em qualquer combinação.
    category: policy
    applies_to: saque
    trigger: sacar ou ler a carteira
    logic: >
      Não perguntam a situação. Funcionam bloqueada com o kill switch acionado, com o REAL desligado, com o cadastro
      pendente, recusado ou desligado e com o novo aceite pendente, e com tudo isso junto. O destino continua sendo só a
      carteira principal registrada.
    violation: as recusas de hoje, nunca por causa do bloqueio
    source: [FR7.4, NFR5, AC6.2.7]
  - id: BR4.4
    statement: A pessoa bloqueada encerra as posições REAL nos três modos.
    category: policy
    applies_to: ações de saída
    trigger: parar o bot, fechar a posição, vender tudo e sacar, assinar venda, cancelar saída automática
    logic: >
      As ações da U4 e as telas da U5, sem regra nova. No modo Assinada, a venda que espera é assinada pela pessoa; a compra
      que espera é recusada com ACCOUNT_BLOCKED. Com o REAL desligado ou o kill switch acionado, valem os limites do FR4.8.
    violation: assinar compra é 403 ACCOUNT_BLOCKED
    source: [FR4.8, FR7.3, AC6.2.3, AC6.2.4]
  - id: BR4.5
    statement: No PAPER, a pessoa bloqueada vê e para o bot; não há fechamento manual.
    category: policy
    applies_to: Bot
    trigger: abrir ou parar um bot PAPER
    logic: As regras e as telas da U4 e da U5, sem mudança.
    violation: as recusas de hoje
    source: [FR4.8, AC6.2.5]

  # BR5 Exclusão
  - id: BR5.1
    statement: A exclusão da conta apaga o bloqueio e os motivos.
    category: policy
    applies_to: [AccountBlock, AdminActionReason]
    trigger: exclusão da conta
    logic: >
      O bloqueio sai junto com o cadastro, na transação da exclusão, com o cadastro ligado ou desligado. Os motivos já saem
      desde a U6. Repetir a exclusão apaga de novo. A exclusão usa a trava da conta: um bloqueio simultâneo vem antes e é
      apagado, ou vem depois e não acha a conta. Uma conta bloqueada pode pedir a exclusão e ser excluída pelas regras de
      hoje. O catálogo de prazos já tem as duas linhas e não muda.
    violation: falha desfaz a exclusão inteira
    source: [FR8.1, AC7.1.1]
  - id: BR5.2
    statement: Quem foi excluído bloqueado pode voltar com um convite novo e o mesmo CPF.
    category: policy
    applies_to: UserRegistration
    trigger: entrada por convite depois da exclusão
    logic: Nada do bloqueio, do CPF ou da marca dele sobra, e a conta nova nasce ativa.
    violation: nenhuma
    source: [FR8.2, AC7.1.2]

  # BR6 Admin e acompanhamento
  - id: BR6.1
    statement: A tela Usuários mostra e filtra as contas bloqueadas.
    category: policy
    applies_to: lista de usuários
    trigger: listar e buscar
    logic: >
      A linha de uma conta bloqueada tem o estado BLOCKED e os dados do cadastro, se há e se ele está ligado [Q3]. O filtro
      usa a mesma prioridade da BR3.1: uma bloqueada não aparece em pendente, recusada ou ativa. Tudo funciona com o cadastro
      desligado. A lista não traz o motivo nem quem bloqueou.
    violation: nenhuma
    source: [FR6.1, FR10.3, AC5.1.1]
  - id: BR6.2
    statement: Bloquear e desbloquear são confirmados num diálogo que diz o que acontece.
    category: policy
    applies_to: telas do admin
    trigger: apertar Bloquear ou Desbloquear
    logic: >
      O diálogo de bloqueio diz que o saque continua; o de desbloqueio, que os bots ficam pausados. Motivo vazio não é
      enviado. Falha deixa o diálogo e o texto. Depois, a linha mostra a situação nova. Uma linha tem um botão só dos dois.
    violation: erro no campo ou no diálogo
    source: [AC6.1.2, AC6.1.5]
  - id: BR6.3
    statement: As contas bloqueadas são contadas, sem dado pessoal.
    category: policy
    applies_to: métrica memetrade_accounts
    trigger: cada minuto
    logic: >
      O estado blocked conta as contas de convidado em uso com bloqueio, com o cadastro ligado ou desligado. Uma conta
      bloqueada deixa de contar em pending e refused.
    violation: Falha mantém o último número e deixa no log só a classe do erro
    source: [NFR10, AC8.3.1]

  # BR7 Telas da pessoa
  - id: BR7.1
    statement: A pessoa bloqueada vê uma página própria com o que ainda pode fazer.
    category: policy
    applies_to: telas do convidado
    trigger: entrar ou abrir uma tela fechada com a conta bloqueada
    logic: >
      A página diz que a conta está bloqueada, que o saque continua e como falar com o suporte, e lista as saídas da U5. As
      telas de saída mostram "Conta bloqueada: só saídas" e levam a essa página. Uma conta que não está bloqueada não fica
      nela. Um bloqueio com a sessão aberta aparece na próxima recusa ou leitura, como na U5.
    violation: situação ilegível segue a U5
    source: [FR7.5, AC6.3.1]
  - id: BR7.2
    statement: As telas novas funcionam pelo teclado, nos dois temas e em 360 px.
    category: constraint
    applies_to: telas novas
    trigger: uso das telas
    logic: >
      No diálogo, o foco começa no motivo, fica nele, Esc cancela e volta ao botão que abriu ou, se ele sumiu, ao botão que
      o substituiu na mesma linha. Na página da pessoa, o foco vai ao título. Contraste de 4,5 para 1. A página não rola
      para o lado, e a tabela do admin rola na própria região.
    violation: nenhuma
    source: [NFR9, AC6.1.8, AC6.3.3]

  # BR8 Entrega
  - id: BR8.1
    statement: A parte só fecha com os testes obrigatórios por risco e sem perder teste.
    category: constraint
    applies_to: entrega
    trigger: fechamento da Unit
    logic: >
      Testes antes do código para situação, trava, bloqueio, desbloqueio, pausa, saque e exclusão. Só pessoas inventadas,
      cobertura de 80% ou mais e nenhum caso do verify.sh a menos.
    violation: a parte não fecha
    source: [NFR7, NFR11, AC8.3.3, AC8.3.4, AC8.3.5]
```
