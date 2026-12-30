# Regras de negócio: U1 `u1-registration-skeleton`

Fontes: `requirements.md`, `stories.md`, `contract-summary.md`, `unit-of-work.md` e as respostas de `functional-design-questions.md` ([Q1] a [Q4]).

"Conferência" é o passo antes da assinatura. "Criação" é o passo depois dela, que cria a conta.

```yaml
rules:
  # BR1 Campos
  - id: BR1.1
    statement: O servidor confere todos os campos e devolve todos os erros de uma vez.
    category: validation
    applies_to: RegistrationInput
    trigger: conferência e criação
    logic: >
      SE o corpo não é o formato combinado (não é objeto, tem campo desconhecido, tipo errado ou, na conferência, mais
      de 4 KiB), ENTÃO é corpo inválido. SENÃO conferir BR1.2 a BR1.6 e juntar os erros na ordem da tela: nome,
      e-mail, país, data, CPF. Campo obrigatório ausente ou vazio é erro daquele campo.
    violation: Corpo inválido é 400 VALIDATION_FAILED. Campo errado é 422 VALIDATION_FAILED com o nome de cada campo e como corrigir, sem o valor. Na criação o nome leva o prefixo "registration.".
    source: [FR2.3, FR2.6]
  - id: BR1.2
    statement: O nome tem pelo menos duas palavras e no máximo 120 caracteres.
    category: validation
    applies_to: fullName
    trigger: BR1.1
    logic: >
      Tirar os espaços das pontas. Uma palavra é um trecho entre espaços com pelo menos uma letra. SE há duas ou mais
      palavras, de 1 a 120 unidades UTF-16 e nenhum caractere de controle, formato, quebra de linha, substituto solto,
      uso privado ou não atribuído, ENTÃO é válido e fica como digitado. Letras de qualquer alfabeto, acento, hífen e
      apóstrofo passam. Uma palavra só é recusada [Q1].
    violation: Erro no campo fullName
    source: [FR2.3]
  - id: BR1.3
    statement: O e-mail é normalizado e conferido por uma regra única, a da lista de espera.
    category: validation
    applies_to: email
    trigger: BR1.1; e-mail do convite
    logic: Tirar os espaços das pontas, passar para minúsculas e conferir formato e tamanho (até 254) com a regra que a lista de espera já usa, que passa a ser comum. O resultado para a lista de espera não muda.
    violation: Erro no campo email
    source: [FR2.3, FR2.4]
  - id: BR1.4
    statement: O país é um código da lista ISO 3166-1.
    category: validation
    applies_to: country
    trigger: BR1.1
    logic: SE o código de duas letras maiúsculas está na lista do projeto, ENTÃO é válido. A lista do app e a da API são iguais, e um teste confere.
    violation: Erro no campo country
    source: [FR2.3]
  - id: BR1.5
    statement: A data de nascimento existe, não é futura e não tem mais de 120 anos.
    category: validation
    applies_to: birthDate
    trigger: BR1.1
    logic: >
      Hoje é o dia em São Paulo, do relógio injetável. SE o texto é ano-mês-dia de um dia que existe no calendário, não
      é depois de hoje e não é antes do mesmo dia 120 anos atrás, ENTÃO é válida.
    violation: Erro no campo birthDate
    source: [FR2.3, FR2.5]
  - id: BR1.6
    statement: O CPF é obrigatório para quem mora no Brasil e recusado para outro país.
    category: validation
    applies_to: cpf
    trigger: BR1.1
    logic: >
      SE country é BR: tirar pontos, hífen e espaços; exigir 11 dígitos de 0 a 9, não todos iguais, com os dois
      dígitos verificadores certos. SE country é outro país válido e cpf veio preenchido, ENTÃO é erro. SE country é
      inválido, só o erro do país aparece. Nada é consultado fora do sistema.
    violation: Erro no campo cpf
    source: [FR2.2, FR2.3]

  # BR2 Quem pode entrar
  - id: BR2.1
    statement: Só entra quem já tem 18 anos no dia de hoje em São Paulo.
    category: policy
    applies_to: birthDate
    trigger: conferência e criação, com todos os campos válidos
    logic: SE o aniversário de 18 anos é hoje ou antes, ENTÃO segue. Quem nasceu em 29 de fevereiro completa 18 anos em 1º de março quando o ano não tem o dia 29.
    violation: 422 UNDERAGE; nada do que foi digitado é gravado, e o convite continua aberto
    source: [FR2.5]
  - id: BR2.2
    statement: O e-mail do cadastro é igual ao do convite.
    category: policy
    applies_to: email
    trigger: conferência e criação, depois de BR2.1
    logic: Comparar os dois e-mails já normalizados. SE são diferentes, ENTÃO recusar.
    violation: 422 INVITE_EMAIL_MISMATCH, sem dizer qual é o e-mail do convite
    source: [FR2.4]
  - id: BR2.3
    statement: Com o cadastro ligado, um convite aberto sem e-mail não vale.
    category: policy
    applies_to: Invite
    trigger: abertura do convite, conferência e criação
    logic: SE o convite está aberto, o cadastro está ligado e não há e-mail, ENTÃO a situação é EMAIL_MISSING. Convite usado, vencido ou revogado mantém a própria situação.
    violation: Na abertura, a situação EMAIL_MISSING. Nas outras, 422 INVITE_INVALID com o motivo EMAIL_MISSING
    source: [FR1.4]
  - id: BR2.4
    statement: Nenhuma resposta mostra o e-mail do convite.
    category: constraint
    applies_to: Invite
    trigger: toda resposta pública
    logic: A resposta leva só situação, validade, termos e se o cadastro é pedido.
    violation: teste da resposta falha
    source: [FR1.5]
  - id: BR2.5
    statement: Um CPF tem uma conta só, e quem decide é o armazenamento.
    category: constraint
    applies_to: UserRegistration
    trigger: gravação do cadastro na criação
    logic: >
      Gravar o cadastro. SE a marca do CPF já existe em outro cadastro, nada é gravado e o resultado é CPF repetido.
      Com dois envios ao mesmo tempo, o segundo espera o primeiro terminar e só então sabe o resultado.
    violation: 409 REGISTRATION_NOT_ACCEPTED com a mensagem neutra de FR3.3; a criação inteira é desfeita e o convite continua aberto
    source: [FR3.2, FR3.3]
  - id: BR2.6
    statement: A conferência nunca diz se um CPF já tem conta.
    category: policy
    applies_to: conferência
    trigger: conferência antes da assinatura
    logic: A conferência olha só os dígitos do CPF e não consulta cadastros.
    violation: teste falha se a resposta muda por causa de um CPF já usado
    source: [FR3.3]

  # BR3 Proteção do CPF e dos dados
  - id: BR3.1
    statement: O CPF é guardado cifrado, com autenticação, preso à conta e com a versão da chave.
    category: constraint
    applies_to: cpfEncrypted
    trigger: gravação do cadastro
    logic: Cada cifra usa um valor aleatório novo, então o mesmo CPF dá resultados diferentes. O identificador da conta entra na autenticação, então copiar o valor para outra conta também falha.
    violation: Valor adulterado, de outra conta, de chave errada ou de versão desconhecida falha com erro e conta na métrica de BR6.3; nunca devolve um CPF errado
    source: [NFR1]
  - id: BR3.2
    statement: A marca do CPF é calculada com uma chave própria sobre os 11 dígitos.
    category: calculation
    applies_to: cpfFingerprint
    trigger: gravação do cadastro
    logic: O mesmo CPF, com ou sem pontuação, dá sempre a mesma marca. A chave é diferente das outras.
    violation: não se aplica
    source: [NFR1, FR3.2]
  - id: BR3.3
    statement: O CPF só sai da cifra como texto mascarado.
    category: constraint
    applies_to: cpfEncrypted
    trigger: leitura do CPF
    logic: Mostrar só os seis dígitos do meio, no formato ***.123.456-**. Nenhuma operação pública devolve os 11 dígitos. Nesta parte nenhuma rota mostra o CPF; a leitura existe e é testada para as partes seguintes.
    violation: teste de estrutura falha se outra peça lê os dígitos
    source: [NFR1]
  - id: BR3.4
    statement: Nenhum valor do cadastro aparece em log, erro, auditoria, métrica ou endereço.
    category: constraint
    applies_to: RegistrationInput, UserRegistration, Invite
    trigger: todo o fluxo
    logic: Os objetos com dado pessoal escondem os valores no texto padrão. Erros dizem o nome do campo. A rota da conferência aparece em log e métrica sem o código do convite.
    violation: a busca pelos valores do cadastro de teste nos logs acha algum e o teste falha
    source: [NFR2]
  - id: BR3.5
    statement: O validador da auditoria recusa dado do cadastro.
    category: constraint
    applies_to: evento de auditoria
    trigger: gravação de qualquer evento
    logic: >
      Em qualquer evento, recusar as chaves de detalhe cpf, email, fullName, birthDate e as variações sem diferença de
      maiúsculas, e recusar valor com forma de e-mail ou de CPF pontuado. Nas ações do cadastro, aceitar só as chaves
      reason e fields, com valores de uma lista fechada. Onze dígitos sem pontuação não são recusados nas demais ações,
      porque um valor em lamports pode ter essa forma.
    violation: O evento é recusado com o nome do campo e a operação falha
    source: [NFR2]
  - id: BR3.6
    statement: A entrada não guarda nada para repetição.
    category: constraint
    applies_to: conferência, criação
    trigger: chamada das duas rotas
    logic: >
      A chave de repetição é exigida e conferida no formato, mas não é guardada, nem marca do corpo, nem resposta. Na
      criação, a mensagem de login vale uma vez só. A peça que calcula a marca do corpo com chave fica pronta e
      testada, e a U4 é a primeira a usá-la [Q2].
    violation: teste falha se aparece registro de repetição dessas rotas
    source: [NFR2]
  - id: BR3.7
    statement: Nada do formulário fica no navegador.
    category: constraint
    applies_to: RegistrationForm
    trigger: todo o fluxo na tela
    logic: Os dados vivem só na memória da página. Os campos pedem ao navegador que não os complete nem guarde. A página sai sem cache. As marcas dos aceites continuam guardadas na sessão, como hoje, sem dado pessoal.
    violation: teste acha valor em armazenamento, cookie ou endereço
    source: [FR2.7, NFR3]

  # BR4 Conferência e criação
  - id: BR4.1
    statement: A conferência não grava nada.
    category: policy
    applies_to: conferência
    trigger: envio do formulário
    logic: >
      Nesta ordem, parar na primeira recusa: cadastro desligado (404), limite por IP (BR4.3), tamanho e forma do corpo,
      convite desconhecido (404), convite que não vale (BR2.3 e os motivos de hoje), campos (BR1), idade (BR2.1),
      e-mail (BR2.2). Uma recusa só conta na métrica; não gera auditoria.
    violation: a resposta da etapa que recusou
    source: [FR2.6]
  - id: BR4.2
    statement: A criação repete todas as conferências, porque pode ser chamada direto.
    category: policy
    applies_to: criação
    trigger: verificação da assinatura com convite
    logic: >
      Com o cadastro ligado e um convite, o cadastro é obrigatório. Os campos (BR1) são conferidos antes de tocar na
      mensagem de login; uma recusa ali não a gasta e não gera auditoria. Depois valem a mensagem, a assinatura e as
      conferências de hoje, na ordem de hoje, com BR2.3 logo depois da situação do convite. Por fim idade, e-mail,
      limite por convite (BR4.4) e gravação (BR4.5).
    violation: A recusa da etapa; depois da mensagem de login gasta, a pessoa assina de novo para tentar outra vez
    source: [FR2.6, FR3.1]
  - id: BR4.3
    statement: Um IP faz no máximo 10 conferências por minuto.
    category: policy
    applies_to: conferência
    trigger: chegada da chamada, antes de ler o corpo
    logic: Contar toda chamada, inclusive a recusada, numa contagem separada da abertura do convite. A criação continua com o limite por IP do login de hoje.
    violation: 429 RATE_LIMITED com Retry-After
    source: [NFR6]
  - id: BR4.4
    statement: Um convite faz no máximo 5 tentativas de criação por hora que chegam à conferência do CPF.
    category: policy
    applies_to: criação
    trigger: depois de idade e e-mail aceitos, antes da gravação
    logic: SE já houve 5 na última hora, ENTÃO recusar sem consultar o CPF. Impede descobrir quem tem conta testando CPFs. A tentativa conta mesmo quando a gravação é desfeita. A mensagem de login fica gasta e não há auditoria.
    violation: 429 RATE_LIMITED com Retry-After
    source: [NFR6, FR3.3]
  - id: BR4.5
    statement: Conta, carteira, aceites, cadastro e uso do convite são gravados juntos ou nenhum é gravado.
    category: constraint
    applies_to: criação
    trigger: todas as conferências aceitas
    logic: Uma transação só, a mesma da verificação da assinatura. Qualquer falha desfaz tudo, inclusive a auditoria de sucesso e a sessão.
    violation: Falha técnica é 5xx e o convite continua aberto
    source: [FR3.1]
  - id: BR4.6
    statement: Uma recusa que desfaz a transação ainda gasta a mensagem de login e deixa um evento.
    category: constraint
    applies_to: criação
    trigger: CPF repetido ou carteira vinculada por outra criação ao mesmo tempo
    logic: Desfazer tudo e, numa transação nova, gastar a mensagem e gravar um evento de login recusado com o motivo. É o que o código já faz com a carteira.
    violation: não se aplica
    source: [FR3.3]
  - id: BR4.7
    statement: O e-mail sai do convite no momento do uso.
    category: policy
    applies_to: Invite
    trigger: BR4.5
    logic: Na mesma gravação que marca o convite como usado, apagar o e-mail, com o cadastro ligado ou desligado.
    violation: teste falha se um convite usado tem e-mail
    source: [FR1.3]
  - id: BR4.8
    statement: Mandar cadastro quando ele não é pedido é erro.
    category: validation
    applies_to: criação
    trigger: verificação da assinatura
    logic: SE o cadastro está desligado, ou não há convite, e o cadastro veio, ENTÃO recusar antes de qualquer outra conferência, sem guardar nem registrar os valores. SE o cadastro é obrigatório e não veio, ENTÃO é erro do campo registration.
    violation: 400 VALIDATION_FAILED no primeiro caso e 422 no segundo, no campo registration
    source: [FR10.1]
  - id: BR4.9
    statement: Depois da criação a pessoa entra no painel, no modo simulado.
    category: policy
    applies_to: criação
    trigger: BR4.5 concluída
    logic: Abrir a sessão como hoje. Nenhuma permissão nova é dada.
    violation: não se aplica
    source: [FR3.5]

  # BR5 Chave do cadastro e exclusão
  - id: BR5.1
    statement: Com o cadastro desligado, a entrada e o login funcionam como hoje.
    category: policy
    applies_to: RegistrationSettings
    trigger: toda chamada
    logic: >
      Desligado: registrationRequired é falso, EMAIL_MISSING não existe, a conferência responde 404, nenhum limite novo
      conta e nada do cadastro é lido ou gravado. O e-mail de um convite é ignorado. Desligar não apaga cadastro nem
      chave; ao ligar de novo, os CPFs gravados continuam legíveis para o sistema.
    violation: teste dos dois estados falha
    source: [FR10.1, NFR8]
  - id: BR5.2
    statement: A API só sobe com a configuração completa.
    category: constraint
    applies_to: RegistrationSettings
    trigger: subida da API
    logic: >
      Sempre: a chave da marca do corpo existe e tem o tamanho certo. Com o cadastro ligado: as duas chaves do CPF
      existem, têm o tamanho certo, e as três são diferentes entre si e das demais chaves da API; fora do ambiente de teste, a política
      vigente é a v6 ou mais nova. O worker não confere nada nesta parte.
    violation: A API não sobe e diz o nome do que falta ou está errado, sem o valor
    source: [FR10.2, NFR1]
  - id: BR5.3
    statement: A exclusão da conta apaga o cadastro e os textos livres dos pedidos da pessoa.
    category: policy
    applies_to: UserRegistration, Invite, DataSubjectRequest
    trigger: anonimização da conta
    logic: >
      Na transação da exclusão: apagar a linha do cadastro, com a marca do CPF; apagar o e-mail do convite usado, se
      ainda houver; trocar por um texto fixo a descrição, a resposta e o motivo de recusa de todos os pedidos ligados à
      conta. A resposta padrão do próprio pedido de exclusão fica. Tipo, situação e datas ficam. Funciona com o
      cadastro ligado ou desligado e com conta sem cadastro. Repetir a exclusão de uma conta já excluída apaga o que ainda houver, por exemplo depois de uma exclusão feita pela versão anterior da API, e não muda mais nada. Num pedido ainda aberto de conta excluída, a resposta e o motivo de recusa dados depois são gravados como o texto fixo. Um pedido por e-mail registrado depois da exclusão e ligado à conta já nasce com a descrição no texto fixo; o contato fica até a resposta ser enviada (BR5.4) [decisão do fundador, 2026-12-29].
    violation: Uma falha desfaz a exclusão inteira
    source: [FR8.1]
  - id: BR5.4
    statement: O e-mail de contato do pedido sai depois da última resposta.
    category: policy
    applies_to: DataSubjectRequest
    trigger: exclusão da conta; envio da resposta marcado num pedido de conta excluída
    logic: SE a resposta já foi enviada, ENTÃO trocar o contato pelo texto fixo na exclusão. SENÃO trocar quando o envio for marcado [Q3].
    violation: teste falha se o contato continua depois do envio
    source: [FR8.1]
  - id: BR5.5
    statement: Depois da exclusão, o mesmo CPF pode entrar com um convite novo.
    category: policy
    applies_to: criação
    trigger: BR2.5
    logic: A marca do CPF saiu com o cadastro, então a criação nasce como conta nova. A U7 confere o caso da conta que estava bloqueada.
    violation: não se aplica
    source: [FR8.2]
  - id: BR5.6
    statement: A mudança do banco só acrescenta.
    category: constraint
    applies_to: migração
    trigger: atualização e volta da API
    logic: Tabela nova e atributo opcional no convite. A versão anterior da API cria convite e conta sem eles. A volta do banco desfaz só o que foi acrescentado e não faz parte da volta em produção.
    violation: teste de compatibilidade falha
    source: [NFR8]

  # BR6 Registro e medição
  - id: BR6.1
    statement: Cada criação aceita deixa os eventos de conta criada e de cadastro concluído.
    category: policy
    applies_to: criação
    trigger: BR4.5
    logic: O evento de conta criada é o de hoje. O de cadastro concluído leva só a pessoa e a conta. Os dois saem na mesma transação.
    violation: Sem o evento, nada é gravado
    source: [NFR2, FR3.1]
  - id: BR6.2
    statement: Cada recusa depois da assinatura deixa um evento de login recusado só com o motivo.
    category: policy
    applies_to: criação
    trigger: BR2.1, BR2.2, BR2.3, BR2.5
    logic: Motivos novos - UNDERAGE, INVITE_EMAIL_MISMATCH, INVITE_EMAIL_MISSING e CPF_IN_USE. Erro de campo e limite não geram evento.
    violation: não se aplica
    source: [FR3.3, NFR2]
  - id: BR6.3
    statement: O sistema conta cadastros concluídos, recusas por motivo e falhas ao decifrar.
    category: policy
    applies_to: conferência, criação, leitura do CPF
    trigger: resultado de cada uma
    logic: Concluídos só depois de gravar. Levam o caminho (path), que nesta parte é sempre invite. Recusas levam o motivo - validation, underage, email_mismatch ou cpf_in_use -, na conferência e na criação. Nenhum rótulo além desses. Contas pendentes entram na U4 e bloqueadas na U7; o alarme entra na U3.
    violation: não se aplica
    source: [NFR10]

  # BR7 Tela
  - id: BR7.1
    statement: A tela avisa o que será preciso antes de pedir qualquer dado.
    category: policy
    applies_to: tela do convite
    trigger: convite válido com cadastro pedido
    logic: Antes dos campos, dizer que é preciso ter a Phantom ou a Solflare instalada e que recarregar ou sair apaga o que foi digitado.
    violation: teste da tela falha
    source: [FR2.8, FR2.7]
  - id: BR7.2
    statement: Cada campo tem rótulo e uma frase que diz para que serve.
    category: policy
    applies_to: RegistrationForm
    trigger: formulário aberto
    logic: Textos de interaction-spec.md e o link da política de privacidade, em outra aba. O país começa em Brasil.
    violation: teste da tela falha
    source: [FR2.1, FR2.9]
  - id: BR7.3
    statement: O campo CPF só existe com o país Brasil.
    category: policy
    applies_to: RegistrationForm
    trigger: mudança do país
    logic: SE o país deixa de ser Brasil, ENTÃO o campo some, o valor é descartado e não é enviado.
    violation: teste da tela falha
    source: [FR2.2]
  - id: BR7.4
    statement: Um erro nunca apaga o que foi digitado.
    category: policy
    applies_to: RegistrationForm
    trigger: qualquer recusa de campo, de limite ou técnica, e recusa na carteira
    logic: Manter os valores, mostrar o resumo e o erro em cada campo. A conferência no navegador ajuda; quem decide é o servidor. Depois de recusar na carteira, a pessoa tenta de novo na mesma página.
    violation: teste da tela falha
    source: [FR2.3, FR3.4]
  - id: BR7.5
    statement: A tela funciona por teclado, nos dois temas e em 360 px.
    category: constraint
    applies_to: tela do convite
    trigger: sempre
    logic: No erro, o foco vai ao primeiro campo errado; ao mudar de passo, ao título. O erro está ligado ao campo. Contraste de pelo menos 4,5:1. A página não rola para o lado.
    violation: teste automático falha
    source: [NFR9]
  - id: BR7.6
    statement: Uma recusa por CPF repetido mostra só a mensagem neutra e o contato do suporte.
    category: policy
    applies_to: tela do convite
    trigger: resposta REGISTRATION_NOT_ACCEPTED
    logic: Mostrar a tela 6 com o texto de FR3.3. Não dizer o motivo.
    violation: teste da tela falha
    source: [FR3.3]

  # BR8 Entrega
  - id: BR8.1
    statement: Os testes de hoje continuam passando com o cadastro obrigatório.
    category: constraint
    applies_to: testes
    trigger: fechamento da Unit
    logic: O ambiente de teste liga o cadastro. Os semeadores dão cadastro à conta do smoke e e-mail aos convites, sem repetir ao rodar de novo. O cadastro da conta do smoke é de quem mora em Portugal, sem CPF. Todos os convites semeados levam o mesmo e-mail inventado, que vem da configuração do ambiente de teste e que os specs e os cenários de carga leem do mesmo lugar. O spec novo usa um convite próprio, semeado a partir de um código que o verify.sh gera. As ajudas dos testes da API, os specs que entram por convite e os cenários de carga que criam conta mandam cadastro. Nenhum caso some.
    violation: CI vermelha
    source: [NFR11]
  - id: BR8.2
    statement: Só pessoas inventadas aparecem em testes.
    category: constraint
    applies_to: testes
    trigger: todo dado de teste
    logic: CPF gerado por um ajudante do código de teste, com semente fixa; e-mail em example.test; nome que diz ser de teste. O gerador não entra no código de produção.
    violation: revisão e teste falham
    source: [NFR11]
  - id: BR8.3
    statement: A entrada com cadastro mantém o tempo de resposta de hoje.
    category: constraint
    applies_to: criação
    trigger: cenário de carga u3 com 20 pessoas
    logic: O p95 fica em até 500 ms. A prova é o run do SHA final, antes da publicação.
    violation: publicação bloqueada
    source: [NFR7]
  - id: BR8.4
    statement: As mudanças da CI saem como texto pronto.
    category: policy
    applies_to: entrega
    trigger: fechamento da Unit
    logic: Os textos do ci.yml e do verify.sh trazem as chaves novas, o spec novo e a busca dos valores de teste nos logs. O responsável os aplica no mesmo commit.
    violation: CI vermelha
    source: [NFR11]
```

## Resumo

| Grupo | O que cobre |
|---|---|
| BR1 | O que cada campo aceita |
| BR2 | Quem pode entrar: idade, e-mail do convite, um CPF por conta |
| BR3 | Cifra, marca, máscara e nada pessoal fora do cadastro |
| BR4 | Conferência antes da assinatura, limites e criação de tudo junto |
| BR5 | Chave que liga o cadastro, subida da API e exclusão |
| BR6 | Auditoria e métricas |
| BR7 | Comportamento da tela |
| BR8 | Testes, carga e textos da CI |
