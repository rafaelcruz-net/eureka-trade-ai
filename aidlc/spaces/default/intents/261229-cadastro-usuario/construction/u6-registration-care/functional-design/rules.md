# Regras de negócio: U6 `u6-registration-care`

Fontes: `requirements.md`, `stories.md`, `contract-summary.md`, `decisions.md`, `interaction-spec.md`, `unit-of-work.md` e as respostas de `functional-design-questions.md` ([Q1] a [Q7]).

"Mudança" é a que a própria pessoa faz. "Correção" é a que o admin faz. "Trava da conta" é a trava exclusiva da U4, na linha da conta.

```yaml
rules:
  # BR1 A pessoa vê e muda
  - id: BR1.1
    statement: A pessoa vê só o próprio cadastro, com o CPF mascarado.
    category: authorization
    applies_to: UserRegistration
    trigger: abrir a tela Conta
    logic: A conta e o tenant vêm só da sessão; nenhuma rota do convidado recebe o id de uma conta. A resposta traz os cinco dados e a versão. A rota só abre com a conta ativa e o aceite vigente, como as demais.
    violation: Sem cadastro ou com ele desligado é 404. Pendente ou recusada é a recusa da trava da U4. Administrador é 403
    source: [FR5.1, AC4.1.1, AC4.1.3]
  - id: BR1.2
    statement: A pessoa muda nome, e-mail e país. CPF guardado e data de nascimento só mudam pelo admin.
    category: policy
    applies_to: UserRegistration
    trigger: salvar a mudança
    logic: >
      Nome, e-mail e país seguem as regras de campo da U1, sem outra cópia delas. A data de nascimento não faz parte da
      mudança, e a idade não é conferida de novo. SE já há CPF e a mudança traz um, ENTÃO é erro no campo CPF. A tela
      leva ao pedido de correção que já existe.
    violation: 422 VALIDATION_FAILED com todos os campos de uma vez, dizendo como corrigir, nunca o valor; nada muda e nada vai para a auditoria
    source: [FR5.2, FR5.4, AC4.1.2, AC4.2.3]
  - id: BR1.3
    statement: Uma mudança ou correção só é gravada sobre os dados que a pessoa ou o admin estava vendo.
    category: constraint
    applies_to: UserRegistration
    trigger: salvar mudança ou correção
    logic: >
      A versão enviada é comparada com a gravada antes dos campos e de novo com a conta travada. Igual: grava e a versão
      sobe 1. Diferente: recusa.
    violation: 409 REGISTRATION_CHANGED; nada muda, e a tela mostra os dados atuais
    source: [FR5.6, AC4.2.6]
  - id: BR1.4
    statement: Quem passa a morar no Brasil sem ter CPF aqui informa o CPF na mesma mudança. Quem sai do Brasil mantém o CPF guardado.
    category: validation
    applies_to: UserRegistration
    trigger: país novo na mudança
    logic: >
      SE o país novo é Brasil e não há CPF, ENTÃO o CPF é obrigatório, com os dígitos conferidos. SE o país novo é outro e
      não há CPF, ENTÃO um CPF enviado é erro no campo. Nenhuma mudança apaga um CPF guardado.
    violation: 422 no campo CPF
    source: [FR5.3, AC4.2.2, AC4.2.5]
  - id: BR1.5
    statement: Um CPF de outra conta recusa a mudança sem marcar a conta como recusada.
    category: policy
    applies_to: UserRegistration
    trigger: o armazenamento recusa a marca do CPF
    logic: A mudança é desfeita. Numa transação à parte, só o evento REGISTRATION_CHANGE_REFUSED com CPF_IN_USE é gravado. O cadastro de antes continua valendo.
    violation: 409 REGISTRATION_NOT_ACCEPTED com a mensagem neutra de FR3.3. Se o evento não puder ser gravado, a resposta é 503, sem dizer o motivo
    source: [AC4.2.4, FR3.3]
  - id: BR1.6
    statement: A mudança aceita, o evento e a resposta guardada são gravados juntos.
    category: constraint
    applies_to: UserRegistration
    trigger: mudança válida
    logic: >
      Numa transação só, com a trava da conta: conferir que a conta está em uso, tem cadastro e a versão é a enviada;
      gravar; gravar REGISTRATION_CHANGED com os nomes dos campos que mudaram; guardar a resposta vazia.
    violation: Qualquer falha desfaz tudo e responde 503
    source: [FR5.5, AC4.2.1]
  - id: BR1.7
    statement: A mudança conta no mesmo limite de completar o cadastro.
    category: constraint
    applies_to: mudança pela pessoa
    trigger: envio da mudança
    logic: >
      5 por hora por conta, somadas às tentativas de completar, contando todo envio com os campos certos e a versão atual
      [Q4]. 10 por minuto por endereço de rede, contando todo envio e somado com as rotas do cadastro da U1 e da U4. Ler o
      cadastro não conta. O saque e as outras saídas nunca passam por este limite.
    violation: 429 RATE_LIMITED com Retry-After; nada muda
    source: [NFR6]

  # BR2 Regras comuns à mudança e à correção
  - id: BR2.1
    statement: Repetir o mesmo envio não grava duas vezes nem guarda o que foi digitado.
    category: constraint
    applies_to: mudança e correção
    trigger: mesma chave de repetição
    logic: >
      A marca do corpo usa a chave própria (ADR-009), e a resposta guardada é vazia. Mesma chave e mesmo corpo depois do
      sucesso: a mesma resposta 204, mesmo que a versão já tenha subido. Uma recusa não fica guardada.
    violation: Mesma chave com outro corpo é 409 IDEMPOTENCY_CONFLICT
    source: [NFR2]
  - id: BR2.2
    statement: Salvar sem mudar nada responde sucesso e não grava nada.
    category: policy
    applies_to: mudança e correção
    trigger: dados novos iguais aos guardados, depois de normalizados
    logic: O CPF é comparado pela marca, nunca pelo número. Sem versão nova, sem evento e sem motivo guardado [Q5]. Exceção: se o admin envia o mesmo CPF e o guardado não pode ser decifrado, ele é cifrado de novo e conta como mudança do CPF.
    violation: não se aplica
    source: [FR5.5]
  - id: BR2.3
    statement: A auditoria diz quem, quando e quais campos, nunca os valores.
    category: constraint
    applies_to: auditoria
    trigger: BR1.5, BR1.6, BR3.2, BR3.4 e BR3.5
    logic: Os campos são os que mudaram de verdade, com os nomes do contrato. Erro de campo, tela desatualizada e limite não geram evento. O motivo escrito pelo admin não vai para a auditoria. Nenhum log, erro ou métrica leva dado da pessoa.
    violation: o evento é recusado e a operação falha
    source: [FR5.5, FR6.6, NFR1]

  # BR3 O admin corrige
  - id: BR3.1
    statement: Só o papel de administrador corrige, e só o cadastro de um convidado.
    category: authorization
    applies_to: correção
    trigger: abrir ou salvar a correção
    logic: O papel é conferido na rota, no controlador e de novo no módulo de identidade. O tenant vem da conta achada, nunca do pedido.
    violation: Sem papel é 403, e nada muda. Conta excluída, inexistente, de administrador ou sem cadastro, e cadastro desligado, são 404
    source: [FR6.7, AC5.1.4]
  - id: BR3.2
    statement: O admin corrige qualquer dado, e a pessoa continua tendo de ter 18 anos ou mais.
    category: validation
    applies_to: correção
    trigger: salvar a correção
    logic: Valem as regras de campo da U1. A idade é conferida no dia, em São Paulo, só quando a data de nascimento muda.
    violation: Campo errado é 422 VALIDATION_FAILED, sem evento. Menos de 18 é 422 UNDERAGE, com o evento REGISTRATION_CORRECTION_REFUSED gravado à parte. Nada muda, e a conta não fica recusada
    source: [FR6.6, AC5.3.2]
  - id: BR3.3
    statement: Na correção, CPF em branco mantém o guardado. Quem fica morando no Brasil precisa ter um.
    category: validation
    applies_to: correção
    trigger: salvar a correção
    logic: >
      SE não há CPF guardado e o país é Brasil, ENTÃO o CPF é obrigatório [Q2]. SE não há CPF guardado e o país é outro,
      ENTÃO um CPF enviado é erro no campo [Q3]. SE já há um, ENTÃO um CPF enviado o troca, more a pessoa onde morar. O
      admin não apaga um CPF guardado.
    violation: 422 no campo CPF
    source: [FR6.6, AC5.3.2]
  - id: BR3.4
    statement: Um CPF de outra conta recusa a correção, e o admin é informado do motivo.
    category: policy
    applies_to: correção
    trigger: o armazenamento recusa a marca do CPF
    logic: A correção é desfeita, e o evento REGISTRATION_CORRECTION_REFUSED com CPF_IN_USE é gravado à parte. A resposta não diz de quem é o CPF.
    violation: 409 CPF_ALREADY_REGISTERED; nada muda
    source: [FR6.6, AC5.3.2]
  - id: BR3.5
    statement: Toda correção gravada leva um motivo, guardado junto com ela e fora da auditoria.
    category: constraint
    applies_to: AdminActionReason
    trigger: correção válida
    logic: >
      Numa transação só, com a trava da conta: gravar o cadastro, o evento REGISTRATION_CORRECTED, o motivo e a resposta
      vazia. O motivo tem de 1 a 500 caracteres. Um motivo com um CPF válido é recusado, porque ele fica legível no banco.
      Vale como CPF: 11 dígitos seguidos, ou no formato 000.000.000-00 com ponto, hífen, barra ou espaço entre os grupos,
      sem outro dígito encostado antes ou depois, e com os dígitos verificadores certos. Nenhuma tela mostra o motivo guardado nesta parte.
    violation: 422 no campo motivo; nada muda
    source: [FR6.6, AC5.3.1, AC5.3.2]

  # BR4 Usuários no admin
  - id: BR4.1
    statement: A lista mostra todo convidado com conta em uso, das contas mais novas para as mais antigas, em páginas.
    category: policy
    applies_to: UserRow
    trigger: abrir a tela, buscar, filtrar ou pedir mais
    logic: >
      50 por página, no máximo 100, pela data de entrada e depois pelo id. A página seguinte começa depois da última linha
      vista, sem repetir nem pular quando entra uma conta nova. Só o papel de administrador lê, conferido também no módulo
      de identidade.
    violation: Sem papel é 403. Filtro, termo, posição ou tamanho fora do formato é 400
    source: [FR6.1, FR6.2, FR6.7, AC5.1.1, AC5.1.4]
  - id: BR4.2
    statement: Cada linha diz a situação pela mesma regra da U4, e nunca deixa um dado em branco.
    category: policy
    applies_to: UserRow
    trigger: BR4.1
    logic: >
      A situação da consulta é igual à de StandingRule, com um teste que compara as duas. Sem CPF: "sem CPF (mora fora)".
      Pendente: "cadastro pendente". Recusada: "cadastro recusado", sem o motivo. A idade é a do dia, em São Paulo.
    violation: teste falha
    source: [FR6.1, FR6.4, AC5.1.2]
  - id: BR4.3
    statement: O CPF sai da API só mascarado.
    category: constraint
    applies_to: toda resposta
    trigger: leitura do cadastro
    logic: Só os seis dígitos do meio. Um CPF que não pode ser decifrado sai com a máscara inteira, conta na métrica da U1 e não derruba as outras linhas [Q6]. Nenhuma resposta tem campo com o número inteiro, a cifra ou a marca.
    violation: teste falha
    source: [FR6.5, AC5.1.3]
  - id: BR4.4
    statement: A busca acha por parte do nome ou do e-mail, ou pelo endereço inteiro da carteira.
    category: policy
    applies_to: busca
    trigger: botão Buscar ou Enter
    logic: >
      O termo tem de 2 a 254 caracteres depois de cortar os espaços das pontas. Nome e e-mail: sem diferença de maiúsculas,
      e "%" e "_" valem como letras comuns. Carteira: só o endereço completo e igual. O filtro por situação vale junto com
      o termo.
    violation: Termo curto ou longo demais é 400
    source: [FR6.3, AC5.2.1, AC5.2.2]
  - id: BR4.5
    statement: O termo buscado não fica guardado em lugar nenhum.
    category: constraint
    applies_to: busca
    trigger: BR4.4
    logic: Vai no corpo do pedido. Não aparece no endereço, em log, em erro, em métrica, na posição da página nem no registro contra repetição, que não guarda esta leitura.
    violation: teste falha
    source: [AC5.2.3, NFR1]
  - id: BR4.6
    statement: Com o cadastro desligado, a tela Usuários continua, sem nenhum dado do cadastro.
    category: policy
    applies_to: UserRow
    trigger: chave desligada
    logic: >
      Toda conta aparece ativa, com a carteira e a data de entrada. A busca só compara a carteira. Filtrar por pendente ou
      recusada não acha ninguém. Ler ou corrigir um cadastro é 404 [Q1].
    violation: teste falha
    source: [FR10.3, FR6.1]

  # BR5 Cópia e exclusão
  - id: BR5.1
    statement: A cópia dos dados traz o cadastro, ou diz que não há.
    category: policy
    applies_to: RegistrationCopy
    trigger: atender um pedido de acesso
    logic: >
      Com cadastro guardado, os cinco dados com o CPF mascarado, com o cadastro ligado ou desligado [Q7]. Desligado, a API
      continua usando a chave da cifra só para mascarar, se ela estiver configurada. Sem a chave, o CPF sai com a máscara
      inteira, o que não é falha e não conta na métrica do alarme. Sem cadastro: "Não há cadastro.". Uma cópia feita antes desta parte não fala do assunto. As duas telas, do convidado e do admin, mostram
      igual.
    violation: Falha ao ler o cadastro impede a cópia, em vez de dizer que não há
    source: [FR8.3, AC7.2.1, AC7.2.2]
  - id: BR5.2
    statement: A exclusão tira o cadastro das cópias já guardadas nos pedidos da pessoa.
    category: constraint
    applies_to: RegistrationCopy
    trigger: exclusão da conta, também quando repetida
    logic: Na transação da exclusão, só a parte do cadastro sai de todas as cópias da conta; o resto da cópia fica como hoje. Uma cópia gerada ao mesmo tempo que a exclusão não deixa o cadastro para trás.
    violation: a exclusão inteira é desfeita
    source: [FR8.1, AC7.1.1]
  - id: BR5.3
    statement: A exclusão apaga os motivos das ações do admin sobre a conta.
    category: constraint
    applies_to: AdminActionReason
    trigger: exclusão da conta, também quando repetida
    logic: >
      Apaga as duas ações, correção e desbloqueio, com o cadastro ligado ou desligado, por uma operação pública do módulo
      `administration` que a exclusão chama na própria transação. Não existe limpeza por tempo
      (R-05). Uma correção que chega durante a exclusão espera a trava e não grava nada depois dela. A pessoa pode voltar
      com um convite novo e o mesmo CPF.
    violation: a exclusão inteira é desfeita
    source: [FR8.1, AC7.1.1, AC7.1.2]

  # BR6 Telas
  - id: BR6.1
    statement: A tela Conta mostra o cadastro e deixa mudar no mesmo lugar.
    category: policy
    applies_to: seção "Seu cadastro"
    trigger: abrir a Conta
    logic: >
      A seção tem carga e erro próprios, sem derrubar "Seus dados". Com 404, não aparece. "Editar" troca a lista pelo
      formulário. Sucesso: volta à lista com o dado novo e avisa. Desatualizado: mostra os dados atuais e pede para
      conferir. Falha: o digitado fica. Limite: diz quando tentar. Nada do formulário vai para o armazenamento do
      navegador nem para o endereço.
    violation: teste falha
    source: [AC4.1.1, AC4.1.2, AC4.2.1, AC4.2.6]
  - id: BR6.2
    statement: A tela Usuários diz em palavras cada estado da lista.
    category: policy
    applies_to: tela Usuários
    trigger: carregar, buscar, filtrar ou falhar
    logic: >
      Carregando, sem ninguém, busca sem resultado (com "Limpar busca") e erro (com "Tentar de novo") têm textos próprios.
      Trocar a busca ou o filtro volta à primeira página, e só a resposta do último pedido vale. A quantidade mostrada é
      anunciada. "Corrigir" só existe na linha com cadastro. O filtro ainda não tem "Bloqueada", que chega com a U7.
    violation: teste falha
    source: [AC5.1.5, AC5.2.3]
  - id: BR6.3
    statement: O diálogo de correção mostra os dados atuais e nunca o CPF inteiro.
    category: policy
    applies_to: diálogo "Corrigir cadastro"
    trigger: botão Corrigir
    logic: >
      Ao abrir, lê o cadastro. O CPF atual aparece mascarado ao lado do campo vazio. Salvar exige o motivo. Desatualizado:
      mostra os dados atuais, limpa o campo do CPF, mantém o motivo e pede para conferir. Conta que sumiu: fecha, avisa e
      lê a lista de novo. Sucesso: fecha, a linha mostra o dado novo e o foco volta ao botão.
    violation: teste falha
    source: [AC5.3.1, AC5.3.2]
  - id: BR6.4
    statement: As telas novas funcionam só com o teclado, nos dois temas e em 360 px.
    category: constraint
    applies_to: telas desta parte
    trigger: teste no navegador
    logic: Rótulo visível, erro ligado ao campo, foco no primeiro erro, página sem rolagem para o lado e nenhuma violação da política de segurança do app. No admin, só a tabela rola. O kit do admin fica como está.
    violation: teste falha
    source: [AC4.2.7, AC5.1.5, AC5.3.3, NFR9]

  # BR7 Entrega
  - id: BR7.1
    statement: Os testes obrigatórios por risco desta parte existem e passam.
    category: constraint
    applies_to: testes
    trigger: CI
    logic: >
      São os de CPF, trava da rota, administração, isolamento entre contas, exclusão, cópia, logs, navegador e chave
      desligada, listados em "Cadastro do usuário" de team-practices.md. As regras BR1 a BR3 e BR5 têm o teste escrito
      antes do código. Cobertura de 80% ou mais, só com pessoas inventadas, e nenhum caso do verify.sh some.
    violation: CI vermelha
    source: [NFR11]
```

## Resumo

| Grupo | O que cobre |
|---|---|
| BR1 | A pessoa vê e muda o próprio cadastro |
| BR2 | Repetição, envio sem mudança e auditoria |
| BR3 | O admin corrige, com motivo |
| BR4 | Lista, filtro e busca de usuários |
| BR5 | Cópia dos dados e exclusão |
| BR6 | Telas Conta, Usuários e diálogo de correção |
| BR7 | Testes |
