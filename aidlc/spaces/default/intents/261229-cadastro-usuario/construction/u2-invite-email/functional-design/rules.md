# Regras de negócio: U2 `u2-invite-email`

Fontes: `requirements.md`, `stories.md`, `contract-summary.md`, `unit-of-work.md` e as respostas de `functional-design-questions.md` ([Q1] a [Q4]).

"Ligado" e "desligado" se referem à chave do cadastro. "Convite aberto" é o que não foi usado nem revogado e ainda não venceu.

```yaml
rules:
  # BR1 Emissão direta
  - id: BR1.1
    statement: Com o cadastro ligado, a emissão direta exige um e-mail válido.
    category: validation
    applies_to: IssueInviteInput
    trigger: emissão direta
    logic: >
      SE ligado e o e-mail falta, é vazio, está fora do formato ou passa de 254 caracteres depois de normalizado pela
      regra única da U1, ENTÃO nada é emitido. O e-mail é conferido antes do tenant e da validade.
    violation: 422 VALIDATION_FAILED no campo email, sem o valor
    source: [FR1.1, AC1.1.2]
  - id: BR1.2
    statement: O convite guarda o e-mail normalizado.
    category: calculation
    applies_to: Invite.email
    trigger: emissão com o cadastro ligado
    logic: O e-mail sem espaços nas pontas e em minúsculas é gravado na mesma transação do convite, do evento e do registro de repetição.
    violation: nada é gravado
    source: [FR1.1, FR2.4]
  - id: BR1.3
    statement: Dois convites abertos podem ter o mesmo e-mail.
    category: policy
    applies_to: Invite.email
    trigger: emissão
    logic: A emissão não procura outro convite nem conta com o mesmo e-mail e não avisa. O admin vê os abertos na lista e revoga o que sobrar.
    violation: não se aplica
    source: [FR1.1, FR3.2]
  - id: BR1.4
    statement: Com o cadastro desligado, nenhum e-mail é pedido nem gravado no convite.
    category: policy
    applies_to: emissão direta e pela lista de espera
    trigger: emissão com o cadastro desligado
    logic: >
      A emissão funciona como hoje. SE a emissão direta mandar um e-mail, ENTÃO ela é recusada, para o admin não achar
      que ele foi guardado. A emissão pela lista de espera segue, e o convite nasce sem e-mail.
    violation: 400 VALIDATION_FAILED no campo email, só na emissão direta
    source: [FR10.1, AC8.2.1, Q1]

  # BR2 Emissão pela lista de espera
  - id: BR2.1
    statement: O convite recebe o e-mail do pedido na mesma transação que apaga o pedido.
    category: constraint
    applies_to: WaitlistRequest, Invite
    trigger: emissão pela lista de espera com o cadastro ligado
    logic: >
      Ler o pedido, apagá-lo e emitir o convite com o e-mail lido. Qualquer falha desfaz tudo: o pedido fica com o
      e-mail, e nenhum convite existe.
    violation: os erros de hoje; o pedido fica na lista
    source: [FR1.1, AC1.1.1]
  - id: BR2.2
    statement: O e-mail do pedido não pode ser trocado na emissão.
    category: constraint
    applies_to: emissão pela lista de espera
    trigger: emissão
    logic: O corpo da emissão continua só com tenant e validade. A tela mostra o e-mail do pedido só para leitura.
    violation: um campo a mais é 400 VALIDATION_FAILED, como hoje
    source: [FR1.1]

  # BR3 Fim do e-mail
  - id: BR3.1
    statement: Revogar um convite apaga o e-mail dele na mesma transação.
    category: constraint
    applies_to: Invite.email
    trigger: revogação
    logic: Vale com o cadastro ligado ou desligado. Revogar de novo devolve o convite revogado, sem e-mail. O uso já apaga o e-mail desde a U1.
    violation: a revogação inteira é desfeita
    source: [FR1.3, AC1.1.4]
  - id: BR3.2
    statement: O e-mail de um convite vencido some em até 24 horas.
    category: temporal
    applies_to: Invite.email
    trigger: a cada hora, com o cadastro ligado ou desligado
    logic: >
      Apagar o e-mail de todo convite que não está aberto no instante da limpeza, pelo relógio injetável, em lotes. O
      convite continua. Um convite usado ou revogado que ainda tenha e-mail, deixado pela versão anterior, também é
      limpo. O convite que vence naquele instante exato ainda está aberto.
    violation: a rodada falha, os lotes já feitos ficam, a falha é contada e a hora seguinte tenta de novo
    source: [FR1.3, AC1.1.4, Q2]
  - id: BR3.3
    statement: O e-mail só aparece enquanto o convite está aberto.
    category: authorization
    applies_to: respostas do admin
    trigger: lista, emissão, revogação e repetição
    logic: SE o convite está aberto no instante da resposta, ENTÃO o e-mail vai na resposta. SENÃO vai vazio, mesmo antes da limpeza. Só o papel ADMIN recebe essas respostas, e a página pública do convite nunca o mostra.
    violation: 403 FORBIDDEN_ROLE para outro papel, como hoje
    source: [FR1.2, FR1.5, AC1.1.3, AC1.1.4]

  # BR4 Cópias do e-mail
  - id: BR4.1
    statement: A resposta guardada contra envio repetido não leva o e-mail.
    category: constraint
    applies_to: emissão direta, emissão pela lista de espera e revogação
    trigger: gravação e repetição
    logic: >
      A resposta é guardada sem código, como hoje, e sem e-mail. Na repetição, a situação e o e-mail são lidos do
      convite naquele momento, segundo BR3.3. SE o convite já terminou, ENTÃO a resposta diz a situação atual, com o
      e-mail vazio, e a tela não o confunde com um aberto sem e-mail.
    violation: teste falha
    source: [NFR2, AC1.1.4]
  - id: BR4.2
    statement: A marca do corpo da emissão direta é calculada com chave.
    category: constraint
    applies_to: emissão direta
    trigger: toda emissão direta, com o cadastro ligado ou desligado
    logic: Usar a marca com chave que a U1 deixou pronta. O mesmo corpo com a mesma chave de repetição devolve o mesmo convite; outro corpo é conflito, como hoje.
    violation: 409 IDEMPOTENCY_CONFLICT para outro corpo
    source: [NFR2, Q4]
  - id: BR4.3
    statement: Nenhum log, métrica, auditoria, erro ou endereço leva o e-mail do convite.
    category: constraint
    applies_to: todas as rotas de convite e a limpeza
    trigger: qualquer resultado
    logic: Os eventos INVITE_ISSUED, INVITE_REVOKED e WAITLIST_REQUEST_INVITED ficam como hoje. A limpeza registra só contagens e não gera evento de auditoria.
    violation: teste falha
    source: [NFR2]

  # BR5 Telas do admin
  - id: BR5.1
    statement: O diálogo de emissão direta pede o e-mail só com o cadastro ligado.
    category: policy
    applies_to: tela 16, "Emitir convite"
    trigger: abrir e enviar
    logic: >
      O e-mail é o primeiro campo e recebe o foco. Ao enviar com ele vazio ou sem formato de e-mail, o campo mostra o
      erro e nada é enviado. O servidor decide o resto. O e-mail digitado fica só na memória e some ao fechar.
      SE a lista ainda carrega ou falhou, ENTÃO o diálogo abre sem o campo, e BR5.2 o faz aparecer.
    violation: '"E-mail inválido. Confira o endereço." ligado ao campo'
    source: [AC1.1.2, Q3]
  - id: BR5.2
    statement: Se a chave mudar com a tela aberta, o diálogo se corrige sem emitir convite errado.
    category: policy
    applies_to: tela 16, "Emitir convite"
    trigger: recusa da emissão no campo email
    logic: >
      SE a recusa é 422 e o campo não aparecia, ENTÃO o campo aparece com o erro. SE a recusa é 400, ENTÃO o campo some,
      e a tela diz que o cadastro está desligado e pede para emitir de novo. Nos dois casos, a lista é lida de novo.
    violation: não se aplica
    source: [AC8.2.1, Q3]
  - id: BR5.3
    statement: A lista de convites diz para quem é cada convite aberto.
    category: policy
    applies_to: tela 17
    trigger: abrir a lista com o cadastro ligado
    logic: >
      Aberto com e-mail: o e-mail, como texto. Aberto sem e-mail: selo "NÃO VALE MAIS" e "sem e-mail: emita outro", com
      "Revogar". Usado: "apagado após o uso". Vencido ou revogado: "apagado". Esses textos valem também
      para um convite encerrado que nunca teve e-mail, porque nada guarda essa diferença. Desligado: a lista de hoje, sem
      a coluna.
    violation: não se aplica
    source: [FR1.2, FR1.4, AC1.1.3, AC1.1.4]
  - id: BR5.4
    statement: O diálogo da lista de espera diz que o e-mail vem do pedido.
    category: policy
    applies_to: tela 16, "Emitir convite" aberto da lista de espera
    trigger: abrir
    logic: O e-mail do pedido aparece só para leitura, com "O e-mail vem do pedido e não pode ser mudado aqui." O texto vale com o cadastro ligado ou desligado.
    violation: não se aplica
    source: [AC1.1.1]

  # BR6 Entrega
  - id: BR6.1
    statement: A limpeza conta as rodadas, os e-mails apagados e a hora do último sucesso.
    category: constraint
    applies_to: limpeza
    trigger: cada rodada
    logic: SE passam 3 horas sem uma rodada certa, ENTÃO um alerta de gravidade média avisa o fundador, muito antes das 24 horas.
      O alerta existe nos dois lugares, como o da limpeza da lista de espera: na regra local e no alarme da AWS. Esta
      parte escreve os dois; o da AWS fica no código da infraestrutura, sem ser aplicado.
    violation: alerta
    source: [FR1.3, NFR10]
  - id: BR6.3
    statement: As telas mudadas entram na suíte de capturas.
    category: constraint
    applies_to: testes
    trigger: fechamento da Unit
    logic: A lista com a coluna do e-mail e o diálogo de emissão são fotografados nos dois temas e nas duas larguras, com e-mail inventado em example.test. O run fica para o fim do intent.
    violation: o run do fim do intent falha
    source: [NFR9, NFR11]
  - id: BR6.2
    statement: Os specs que emitem convite pelo admin passam a informar um e-mail inventado.
    category: constraint
    applies_to: testes
    trigger: fechamento da Unit
    logic: Os casos novos entram nos specs que o verify.sh já roda, e o verify.sh não muda. Nenhum caso some. Os e-mails de teste ficam em example.test.
    violation: CI vermelha
    source: [NFR11]
```

## Resumo

| Grupo | O que cobre |
|---|---|
| BR1 | O e-mail na emissão direta |
| BR2 | O e-mail que vem da lista de espera |
| BR3 | Quando o e-mail some e quem o vê |
| BR4 | Nada do e-mail em cópias, logs e auditoria |
| BR5 | Telas do admin |
| BR6 | Alerta da limpeza, testes e capturas |
