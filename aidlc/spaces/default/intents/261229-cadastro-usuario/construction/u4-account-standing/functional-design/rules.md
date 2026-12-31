# Regras de negócio: U4 `u4-account-standing`

Fontes: `requirements.md`, `stories.md`, `contract-summary.md`, `decisions.md`, `unit-of-work.md` e as respostas de `functional-design-questions.md` ([Q1] a [Q6]).

"Trava da conta" é a trava curta na linha da conta: compartilhada para quem compra, exclusiva para quem grava ou apaga a recusa. "Vende" inclui toda saída: stop, alvo, fechamento e "vender tudo e sacar".

```yaml
rules:
  # BR1 Completar o cadastro
  - id: BR1.1
    statement: Só a própria pessoa, com sessão e sem cadastro, completa o próprio cadastro.
    category: authorization
    applies_to: UserRegistration
    trigger: envio do cadastro por quem já tem conta
    logic: >
      A conta e o tenant vêm só da sessão. A ordem das conferências é a de F1, em functional-spec.md.
    violation: Desligado é 404, sem ler o corpo. Administrador é 403, como nas demais rotas do convidado. Já existe é 409 REGISTRATION_ALREADY_COMPLETE, e nada muda
    source: [FR4.1, FR4.7, NFR4]
  - id: BR1.2
    statement: Valem as regras dos campos, da idade e do CPF da entrada por convite; o e-mail não é comparado com nada.
    category: validation
    applies_to: RegistrationInput
    trigger: BR1.1
    logic: As mesmas peças da U1 conferem os campos, a idade e o CPF único. Não existe outra cópia dessas regras.
    violation: Campo errado é 422 VALIDATION_FAILED, com todos os campos de uma vez; a situação da conta não muda e nada vai para a auditoria
    source: [FR4.3]
  - id: BR1.3
    statement: O cadastro aceito, o fim da recusa, a auditoria e a resposta guardada são gravados juntos.
    category: constraint
    applies_to: UserRegistration, RegistrationRefusal
    trigger: cadastro válido
    logic: >
      Numa transação só: trava exclusiva da conta, conferir de novo que ela existe, está em uso e não tem cadastro,
      gravar o cadastro com o CPF cifrado, apagar a recusa, gravar o evento e a resposta 204.
    violation: Qualquer falha desfaz tudo; a conta continua como estava
    source: [FR4.1, FR4.6]
  - id: BR1.4
    statement: Repetir o mesmo envio não cria outro cadastro nem guarda o que foi digitado.
    category: constraint
    applies_to: envio do cadastro
    trigger: mesma chave de repetição
    logic: >
      A marca do corpo é calculada com a chave própria (ADR-009) e a resposta guardada é vazia. Mesma chave e mesmo
      corpo depois do sucesso: a mesma resposta 204. Mesma chave com outro corpo: 409, como hoje. Uma recusa não fica
      guardada: repetir é uma tentativa nova, que conta no limite.
    violation: 409 IDEMPOTENCY_CONFLICT
    source: [NFR2]
  - id: BR1.5
    statement: Cada conta tem 5 tentativas por hora, e cada endereço de rede, 10 por minuto.
    category: constraint
    applies_to: envio do cadastro
    trigger: BR1.1
    logic: >
      Na conta conta a tentativa com os campos certos, aceita ou recusada, inclusive por idade [Q3]. Campo errado e
      cadastro que já existe não contam. No endereço de rede conta todo envio. O contador da conta é o mesmo que a
      mudança dos próprios dados usará na U6.
    violation: 429 RATE_LIMITED com Retry-After; nada é gravado nem recusado
    source: [NFR6]

  # BR2 Recusa
  - id: BR2.1
    statement: Quem informa menos de 18 anos fica com o cadastro recusado.
    category: policy
    applies_to: RegistrationRefusal
    trigger: campos certos e idade menor que 18 no dia de hoje em São Paulo
    logic: Gravar a recusa com UNDERAGE. O CPF não é consultado.
    violation: 422 UNDERAGE
    source: [FR4.6]
  - id: BR2.2
    statement: Quem informa um CPF de outra conta fica com o cadastro recusado.
    category: policy
    applies_to: RegistrationRefusal
    trigger: o armazenamento recusa a marca do CPF
    logic: Gravar a recusa com CPF_IN_USE. Com dois envios ao mesmo tempo, o segundo espera o primeiro e só então sabe o resultado.
    violation: 409 REGISTRATION_NOT_ACCEPTED com a mensagem neutra de FR3.3
    source: [FR4.6, FR3.3]
  - id: BR2.3
    statement: A recusa é gravada à parte, depois de desfeita a tentativa.
    category: constraint
    applies_to: RegistrationRefusal
    trigger: BR2.1 ou BR2.2
    logic: >
      Desfazer a primeira transação. Numa segunda, com a trava exclusiva da conta: SE já existe um cadastro, gravado
      por outra aba nesse meio-tempo, ENTÃO nada é gravado e a resposta é REGISTRATION_ALREADY_COMPLETE. SE a conta foi
      excluída, nada é gravado. SENÃO gravar ou trocar a recusa e gravar o evento, juntos.
    violation: Se a segunda transação falha, a resposta é 503, sem dizer o motivo, e a conta continua como estava
    source: [FR4.6]
  - id: BR2.4
    statement: Quem foi recusado pode tentar de novo, e um cadastro válido apaga a recusa.
    category: policy
    applies_to: RegistrationRefusal
    trigger: novo envio
    logic: Valem os limites de BR1.5. Vale o motivo da última recusa [Q2]. Com o cadastro gravado, a conta fica ativa, e os bots voltam a poder comprar no ciclo seguinte, sem a pessoa retomá-los.
    violation: não se aplica
    source: [FR4.6]
  - id: BR2.5
    statement: A auditoria registra o cadastro concluído e o recusado, só com o código do motivo.
    category: constraint
    applies_to: evento de auditoria
    trigger: BR1.3 e BR2.3
    logic: REGISTRATION_COMPLETED sem detalhe e REGISTRATION_REFUSED com o motivo. Quem agiu é a pessoa; o alvo é a conta. Campo errado e limite não geram evento.
    violation: o validador da auditoria recusa o evento com dado do cadastro
    source: [FR4.6, NFR2]

  # BR3 Situação da conta
  - id: BR3.1
    statement: Uma única regra diz a situação da conta, e todos a usam.
    category: policy
    applies_to: AccountStanding
    trigger: toda leitura da situação
    logic: >
      Conta de administrador é ACTIVE. SE o cadastro está desligado, ENTÃO ACTIVE, sem ler nada. SE há cadastro, ENTÃO
      ACTIVE. SE há recusa, ENTÃO REGISTRATION_REFUSED. SENÃO REGISTRATION_PENDING. Nada fica em memória entre uma
      leitura e outra.
    violation: Falha ao ler, ou conta não encontrada, nunca vira ACTIVE; quem perguntou recusa (BR4.5, BR5.7)
    source: [FR4.1, FR4.6, FR4.7]
  - id: BR3.2
    statement: Uma conta criada pela versão anterior da API completa o cadastro depois.
    category: policy
    applies_to: AccountStanding
    trigger: conta sem cadastro e sem recusa
    logic: É REGISTRATION_PENDING, como qualquer conta antiga. Nenhuma data de criação é olhada.
    violation: não se aplica
    source: [AC2.4.7, NFR8]
  - id: BR3.3
    statement: A pessoa lê a própria situação em qualquer estado, também com o cadastro desligado.
    category: policy
    applies_to: AccountStanding
    trigger: leitura da própria situação
    logic: Devolver o estado e, na recusa, UNDERAGE ou NOT_ACCEPTED. NOT_ACCEPTED nunca diz que o CPF existe em outra conta.
    violation: Sem o novo aceite, 403 TERMS_REACCEPTANCE_REQUIRED; falha ao ler, 503
    source: [FR4.2, FR3.3]

  # BR4 Trava de rotas
  - id: BR4.1
    statement: A trava do cadastro vem depois da trava do novo aceite.
    category: policy
    applies_to: rotas do convidado
    trigger: toda requisição de convidado com sessão
    logic: >
      Sem o aceite vigente, continua fechado tudo o que a trava do aceite fecha hoje, inclusive a leitura da própria
      situação. O que ela deixa passar segue para esta trava, que aplica a própria lista. Por isso a tela Conta fica
      fechada para quem está pendente, mesmo antes do aceite. Rota pública e rota do admin não passam por aqui.
    violation: 403 TERMS_REACCEPTANCE_REQUIRED antes de qualquer resposta desta trava
    source: [FR4.2]
  - id: BR4.2
    statement: A leitura da carteira do bot e os saques nunca passam pela leitura da situação.
    category: policy
    applies_to: leitura da carteira do bot e saques
    trigger: BR4.1
    logic: Responder como hoje, mesmo que a situação não possa ser lida, com o kill switch acionado e com o REAL desligado.
    violation: teste falha
    source: [FR4.4, NFR5]
  - id: BR4.3
    statement: Com o cadastro pendente ou recusado, só passa uma lista fechada; todo o resto é recusado.
    category: authorization
    applies_to: rotas do convidado
    trigger: BR4.1
    logic: >
      A lista é a de "Rotas liberadas" em functional-spec.md, por método e caminho. Um caminho escrito de outro jeito
      vale pelo caminho normalizado. Uma rota nova nasce fechada.
    violation: 403 REGISTRATION_REQUIRED ou REGISTRATION_REFUSED; nada é executado, e nenhuma chave de repetição é gasta
    source: [FR4.4, FR4.8]
  - id: BR4.4
    statement: Um teste percorre todas as rotas registradas.
    category: constraint
    applies_to: testes
    trigger: CI
    logic: Para cada rota do registro, nos dois estados, conferir que está na lista e responde, ou que está fora e é recusada. Uma rota do convidado sem classificação faz o teste falhar.
    violation: CI vermelha
    source: [AC3.2.2]
  - id: BR4.5
    statement: Se a situação não pode ser lida, a rota fechada responde 503; a liberada responde como hoje.
    category: constraint
    applies_to: rotas do convidado
    trigger: falha em BR3.1
    logic: Vale só para o que BR4.3 fecha. As rotas liberadas respondem igual em qualquer situação, então a trava não a lê, e uma falha não prende ninguém. A leitura da própria situação responde 503, porque não há o que mostrar.
    violation: 503 SERVICE_UNAVAILABLE; nada é executado
    source: [NFR5]
  - id: BR4.6
    statement: As ações de saída seguem as travas que o REAL já tem.
    category: policy
    applies_to: ações de saída
    trigger: ação liberada por BR4.3
    logic: Com o REAL desligado, toda venda é recusada com mensagem. Com o kill switch, só passa o fechamento de um bot parado. No PAPER, a pessoa só para o bot. Esta parte não muda nenhuma dessas travas.
    violation: as recusas de hoje
    source: [FR4.8]
  - id: BR4.7
    statement: O painel ao vivo fecha quando a conta deixa de estar ativa.
    category: policy
    applies_to: canal ao vivo
    trigger: abertura e cada envio, inclusive o sinal de vida
    logic: Conferir a situação antes de enviar. SE não é ACTIVE, ou não pode ser lida [Q4], ENTÃO fechar sem enviar mais nada. Ao tentar abrir de novo, a pessoa recebe a recusa de BR4.3 ou BR4.5.
    violation: teste falha se algo sai depois da mudança
    source: [FR4.4]

  # BR5 Compras e assinaturas
  - id: BR5.1
    statement: Nenhum bot de uma conta recusada compra.
    category: policy
    applies_to: decisão de compra de um bot
    trigger: barreira de risco, em PAPER e em REAL
    logic: >
      SE a decisão já foi avaliada, ENTÃO a resposta de repetição de hoje [Q5]. SE a conta é REGISTRATION_REFUSED, ENTÃO
      recusar com ACCOUNT_RESTRICTED, só com esse motivo, sem pausar o bot. A recusa fica registrada como as demais.
    violation: ordem recusada com ACCOUNT_RESTRICTED
    source: [FR4.6]
  - id: BR5.2
    statement: Com o cadastro pendente, os bots continuam como estavam.
    category: policy
    applies_to: decisão de compra de um bot
    trigger: BR5.1
    logic: REGISTRATION_PENDING não impede compra decidida e assinada pelo próprio sistema. Nenhum bot é parado nem pausado.
    violation: não se aplica
    source: [FR4.5]
  - id: BR5.3
    statement: No REAL, a compra é conferida de novo antes de reservar o dinheiro, antes de assinar e antes de enviar.
    category: policy
    applies_to: RealOrder de compra
    trigger: cada um dos três passos
    logic: >
      Antes de reservar: recusar, devolver a reserva e fechar a decisão na fila com ACCOUNT_RESTRICTED. Antes de assinar e antes de enviar: cancelar com
      ACCOUNT_RESTRICTED e devolver a reserva. Repetir uma assinatura que falhou é assinar: confere de novo. A marca de
      "enviada" é gravada na mesma transação que confere a conta, antes da chamada à rede.
    violation: compra cancelada com ACCOUNT_RESTRICTED
    source: [FR4.6]
  - id: BR5.4
    statement: Uma compra já marcada como enviada segue até o fim.
    category: policy
    applies_to: RealOrder de compra
    trigger: recusa gravada depois da marca de enviada
    logic: A rede pode tê-la recebido. O acompanhamento e o reenvio da mesma transação são os de hoje.
    violation: não se aplica
    source: [FR4.6]
  - id: BR5.5
    statement: A pessoa só assina uma compra com a conta ativa; a venda ela sempre pode assinar.
    category: authorization
    applies_to: assinatura pela pessoa
    trigger: abrir e enviar a assinatura
    logic: >
      Primeiro achar a ordem na própria conta; a de outra conta é 404. SE é compra e a conta está pendente ou recusada,
      ENTÃO recusar, nos dois passos. A compra continua esperando e vence no prazo de hoje; recusá-la continua
      possível [Q1]. SE é venda, seguir como hoje, sem ler a situação aqui.
    violation: 403 REGISTRATION_REQUIRED ou REGISTRATION_REFUSED; a ordem não muda
    source: [FR4.8]
  - id: BR5.6
    statement: Nenhuma venda passa por conferência nova da situação.
    category: policy
    applies_to: vendas, saídas automáticas, saques
    trigger: barreira, reserva, assinatura e envio de venda
    logic: Stop, alvo, fechamento e "vender tudo e sacar" não leem a situação. Se a leitura está fora do ar, a venda decidida pelo bot continua.
    violation: teste falha
    source: [FR4.8, NFR5]
  - id: BR5.7
    statement: Sem conseguir ler a situação, ninguém compra.
    category: constraint
    applies_to: compras
    trigger: falha em BR3.1 ou espera longa pela trava da conta
    logic: No PAPER, o ciclo inteiro é desfeito e o próximo tenta de novo. No REAL, a compra sem assinatura espera e vence; a assinada e não enviada não é enviada enquanto a falha durar.
    violation: nenhuma ordem nova; a falha é contada como hoje
    source: [FR4.6]
  - id: BR5.8
    statement: Confirmada a recusa, nenhuma compra nova é aprovada nem marcada como enviada.
    category: constraint
    applies_to: compras e gravação da recusa
    trigger: compra e recusa ao mesmo tempo
    logic: >
      Quem aprova ou envia uma compra segura a trava compartilhada da conta até terminar o passo; a recusa pede a
      exclusiva e espera. O pedido de assinatura sai sem trava, porque depende de outro serviço: uma assinatura já
      pedida pode chegar depois da recusa, e a compra é cancelada antes de ser enviada. A ordem das travas é conta,
      carteira do bot, pausa do sistema, dono, bot. A trava da pessoa no REAL pode vir antes ou depois da conta: ela
      desiste em 1 segundo, e quem grava a recusa nunca a pede. O ciclo trava a conta no começo, só com o cadastro
      ligado. A exclusão, que hoje trava a carteira e os bots antes da conta, passa a travar a conta primeiro. A trava
      exclusiva não impede que outra operação grave uma linha que só aponta para a conta, como um saque.
    violation: espera além do limite de hoje desfaz a operação que esperava
    source: [FR4.6]

  # BR6 Ver as posições
  - id: BR6.1
    statement: A pessoa vê as posições de um bot, no modo dele.
    category: policy
    applies_to: Position
    trigger: leitura das posições de um bot próprio
    logic: Devolver o modo e os tokens com quantidade maior que zero. No REAL, a quantidade é a mesma que o fechamento usaria. Bot de outra conta ou excluído é 404.
    violation: 404
    source: [FR4.8, NFR4]
  - id: BR6.2
    statement: A pessoa vê as posições REAL da carteira do bot, somadas por token.
    category: policy
    applies_to: Position
    trigger: leitura das posições REAL
    logic: Ler o ledger REAL da carteira da pessoa, mesmo com o REAL desligado. Sem carteira do bot, a lista é vazia. PAPER nunca entra nesta lista.
    violation: não se aplica
    source: [FR4.8]
  - id: BR6.3
    statement: Uma falha ao ler posições nunca aparece como lista vazia.
    category: constraint
    applies_to: Position
    trigger: falha em BR6.1 ou BR6.2
    logic: Responder que não foi possível ler.
    violation: 503 POSITIONS_UNAVAILABLE
    source: [FR4.8]

  # BR7 Exclusão, chave e contagem
  - id: BR7.1
    statement: A exclusão da conta apaga a recusa.
    category: constraint
    applies_to: RegistrationRefusal
    trigger: exclusão da conta, também quando repetida
    logic: Apagar junto com o cadastro, com a chave ligada ou desligada. Um envio que chega durante a exclusão espera a trava e não grava nada depois dela. A pessoa pode voltar com um convite novo e o mesmo CPF.
    violation: a exclusão inteira é desfeita
    source: [FR8.1, FR8.2]
  - id: BR7.2
    statement: Com o cadastro desligado, tudo funciona como hoje, na API e no worker.
    category: policy
    applies_to: chave do cadastro
    trigger: chave desligada
    logic: Nenhuma leitura nova da situação, nenhuma trava nova e nenhuma recusa. Recusas e cadastros gravados ficam guardados. Ao ligar de novo, voltam a valer. A API e o worker recebem a mesma chave.
    violation: teste falha
    source: [AC8.2.1, AC8.2.4]
  - id: BR7.3
    statement: O sistema conta cadastros concluídos, recusas e contas pendentes e recusadas.
    category: constraint
    applies_to: métricas
    trigger: BR1.3, BR2.3 e a contagem a cada minuto [Q6]
    logic: Concluídos por quem já tinha conta ficam separados dos de convite. Recusas por motivo. Contas de convidado em uso, por situação; zero com o cadastro desligado. Nenhum dado pessoal. Se a contagem falha, fica o último número e o erro vai para o log.
    violation: não se aplica
    source: [NFR10]

  # BR8 Entrega
  - id: BR8.1
    statement: As contas de teste e de carga têm cadastro inventado; só o teste da trava cria conta sem ele.
    category: constraint
    applies_to: testes
    trigger: fechamento da Unit
    logic: A trava nunca é desligada para um teste passar. O cenário charts cria contas direto no banco e passa a gravar o cadastro delas. Os cenários u3 e real são conferidos. Nenhum caso do verify.sh some.
    violation: CI vermelha
    source: [AC8.3.4, NFR11]
  - id: BR8.2
    statement: As conferências novas mantêm os limites de tempo de hoje.
    category: constraint
    applies_to: rotas do convidado e compras
    trigger: cenários charts e real
    logic: A trava faz no máximo uma leitura a mais por requisição. Os cenários rodam no SHA final do intent.
    violation: a publicação espera
    source: [NFR7]
  - id: BR8.3
    statement: Os testes obrigatórios por risco desta parte existem e passam.
    category: constraint
    applies_to: testes
    trigger: CI
    logic: >
      São os da trava, da recusa, da compra em PAPER e em REAL, da exclusão, dos logs e da separação entre contas, listados
      em "Cadastro do usuário" de team-practices.md. As regras BR1 a BR5 e BR7.1 têm o teste escrito antes do código. A
      cobertura fica em 80% ou mais, só com pessoas inventadas.
    violation: CI vermelha
    source: [AC8.3.3, NFR11]
```

## Resumo

| Grupo | O que cobre |
|---|---|
| BR1 | Completar o cadastro de quem já tem conta |
| BR2 | Recusa por idade ou CPF repetido |
| BR3 | Uma resposta só para a situação da conta |
| BR4 | O que abre e o que fecha, e o painel ao vivo |
| BR5 | Quem pode comprar e assinar |
| BR6 | Ver as posições |
| BR7 | Exclusão, chave desligada e contagens |
| BR8 | Testes e carga |
