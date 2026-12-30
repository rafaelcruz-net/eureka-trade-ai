# Requisitos: cadastro do usuário na entrada pelo convite

Registro `261229-cadastro-usuario`, 2026-12-29. As origens aparecem entre colchetes: `[desc]` é o pedido inicial, `[fluxo]` é a jornada aprovada pelo fundador na conversa ("Pode seguir"), `[Qn]` é uma resposta de `requirements-analysis-questions.md`, `[prat]` é uma prática ou regra afirmada (`team-practices.md` e `project.md`) e `[código]` é o que a leitura do código mostrou (`business-overview.md`, `architecture.md` e `code-structure.md`).

## Análise da intenção

Hoje uma conta do MemeTrade guarda só a carteira. O fundador não sabe quem é a pessoa, não confere a idade além de uma declaração nos termos e não tem como impedir alguém de continuar usando. Este trabalho resolve três coisas:

1. **Saber quem usa.** Cada conta de convidado passa a ter nome, e-mail, país, data de nascimento e, para quem mora no Brasil, CPF.
2. **Controlar quem entra e quem fica.** O convite vale só para o e-mail a que foi emitido, menores de 18 anos não entram, um CPF tem uma conta só e o admin pode bloquear uma conta.
3. **Proteger esses dados.** São os dados pessoais mais sensíveis do produto. Eles ficam cifrados ou mascarados onde importa e entram na exclusão, na cópia dos dados e nos prazos de guarda.

A carteira continua sendo o login, sem senha [desc].

**Tipo**: melhoria de um produto existente. **Alcance**: API, app do convidado, admin, textos legais e infraestrutura (segredos). **Complexidade**: alta, porque toca entrada, dinheiro REAL e dados pessoais.

**Como saberemos que deu certo**

- 100% das contas de convidado que usam o produto com o cadastro ligado têm cadastro completo.
- Zero CPF legível no banco, nos logs, na auditoria e nas respostas da API.
- Nenhuma pessoa perde o acesso ao saque por causa do cadastro ou do bloqueio.

**Quem participa**: a pessoa convidada (nova ou com conta), o fundador como administrador e o advogado, que aprova a política v6.

## Requisitos funcionais

Prioridade: **M** é obrigatório e **S** é desejável.

### FR1. Convite ligado a um e-mail

- **FR1.1** (M) Todo convite novo é emitido para um e-mail. Na emissão direta, o admin informa o e-mail. Na emissão pela "Lista de espera", o e-mail vem do pedido, sem ser digitado de novo. [fluxo, código]
  - Dado um pedido na lista de espera, quando o admin emite o convite, então o convite guarda o e-mail do pedido, e o pedido é apagado como hoje.
  - Dado o formulário de emissão direta, quando o e-mail falta ou está fora do formato, então o convite não é emitido e o campo mostra o erro.
- **FR1.2** (M) A lista de convites do admin mostra o e-mail enquanto o convite está aberto. [fluxo]
- **FR1.3** (M) O e-mail sai do convite quando ele é usado, revogado ou vence. Para o convite vencido, a limpeza acontece em até 24 horas. [Q6]
- **FR1.4** (M) Com o cadastro ligado, um convite sem e-mail não abre a entrada. A pessoa lê que o convite não vale mais e que deve pedir outro. [Q5]
- **FR1.5** (M) A página pública do convite nunca mostra o e-mail a que ele foi emitido. [fluxo]

### FR2. Formulário do cadastro na entrada por convite

- **FR2.1** (M) Depois de abrir um convite válido e antes dos aceites, a pessoa preenche nome completo, e-mail, país onde mora, data de nascimento e CPF. [desc, fluxo]
- **FR2.2** (M) O CPF só é pedido, e então é obrigatório, quando o país é Brasil. Para outro país o campo some, e nada que foi digitado nele é enviado. [Q1]
- **FR2.3** (M) O servidor recusa, com o nome do campo e como corrigir:
  - nome com menos de duas palavras ou com mais de 120 caracteres;
  - e-mail fora do formato ou com mais de 254 caracteres;
  - país fora da lista ISO 3166-1;
  - data impossível, futura ou de mais de 120 anos atrás;
  - CPF com dígitos verificadores errados ou com os onze dígitos iguais.

  O CPF é aceito com ou sem pontuação. Acentos, hífens e apóstrofos no nome são aceitos e guardados como digitados, sem os espaços das pontas.
- **FR2.4** (M) O e-mail precisa ser igual ao do convite, comparado sem diferença entre maiúsculas e minúsculas e sem espaços nas pontas. Se for diferente, a entrada é recusada com um texto que pede o e-mail que recebeu o convite, sem mostrar qual é. [fluxo]
- **FR2.5** (M) Quem tem menos de 18 anos não entra. A idade é contada pelo dia no fuso de São Paulo. [fluxo, prat]
  - Dado quem faz 18 anos hoje, quando envia o formulário, então segue.
  - Dado quem faz 18 anos amanhã, quando envia o formulário, então é recusado com o motivo, nada do que digitou é guardado e o convite continua aberto.
- **FR2.6** (M) O e-mail do convite, a idade e o formato dos campos são conferidos pelo servidor antes de a pessoa assinar com a carteira, sem guardar nada. [fluxo]
- **FR2.7** (M) O que foi digitado fica só na memória da página. Voltar um passo mantém os dados; recarregar ou sair apaga, e a tela avisa isso antes. [fluxo, prat]
- **FR2.8** (M) Antes do formulário, a tela diz que será preciso ter a Phantom ou a Solflare instalada, para a pessoa não perder os dados ao sair para instalar. [código]
- **FR2.9** (M) A tela diz, em uma frase por dado, para que cada um é pedido, com o link para a política de privacidade. [prat]

### FR3. Criação da conta com o cadastro

- **FR3.1** (M) A conta, a carteira, os aceites, o cadastro e o uso do convite são gravados juntos, depois da assinatura válida. Se qualquer parte falhar, nada fica gravado e o convite continua aberto. [fluxo, código]
- **FR3.2** (M) Um CPF tem uma conta só. Duas pessoas que enviam o mesmo CPF ao mesmo tempo resultam em uma conta. [fluxo]
- **FR3.3** (M) Quando o CPF já está em outra conta, a pessoa lê: "Não foi possível concluir o cadastro com estes dados. Fale com o suporte." com o contato do suporte. O motivo verdadeiro fica só na auditoria, sem o CPF. [Q4]
- **FR3.4** (M) Se a pessoa desiste antes de assinar, ou recusa a assinatura, nada é gravado. Depois de uma recusa na carteira, ela pode tentar de novo sem preencher outra vez. [fluxo]
- **FR3.5** (M) Ao concluir, a pessoa chega ao painel no modo simulado, como hoje. [fluxo]

### FR4. Quem já tem conta

- **FR4.1** (M) Com o cadastro ligado, uma conta de convidado sem cadastro só usa o produto depois de completá-lo. [desc]
- **FR4.2** (M) A ordem é: login, novo aceite da política v6, cadastro, produto. [Q7]
- **FR4.3** (M) As mesmas conferências de FR2.2, FR2.3 e FR2.5 e a regra de um CPF por conta valem aqui. Como não há convite, o e-mail não é comparado com nada. [fluxo]
- **FR4.4** (M) Com o cadastro pendente continuam disponíveis: a leitura da carteira do bot, os saques para a carteira principal, sair, renovar a sessão, os textos legais, o novo aceite, os pedidos sobre os próprios dados, o envio do próprio cadastro e as ações de saída de FR4.8. Todo o resto é recusado com um motivo próprio. [prat, decisão do fundador, 2026-12-29]
- **FR4.5** (M) Os bots de quem está com o cadastro pendente continuam como estavam, menos no caso de FR4.6. [Q8]
- **FR4.6** (M) Quem já tem conta e informa menos de 18 anos, ou um CPF que já está em outra conta, não completa o cadastro. A conta fica marcada como "cadastro recusado", só com o código do motivo, e os bots dela deixam de comprar até um cadastro válido ser gravado. O saque e as ações de saída continuam, a pessoa lê como falar com o suporte e o admin vê a recusa na auditoria, sem os dados. [fluxo, prat, decisão do fundador, 2026-12-29]
- **FR4.7** (M) Uma conta que só entra pelo admin não passa pelo cadastro. [Q9]
- **FR4.8** (M) **Ações de saída**, sempre liberadas com o cadastro pendente, com o cadastro recusado e com a conta bloqueada: ver os próprios bots, posições e ordens; parar um bot; fechar as posições de um bot REAL parado; usar "vender tudo e sacar"; assinar uma venda; e cancelar uma saída automática. Nenhuma delas permite comprar: assinar uma compra é recusado. No PAPER não existe fechamento manual, e a pessoa só para o bot. Estas ações seguem as travas atuais do REAL: com o REAL desligado toda venda é recusada, e com o kill switch só passa o fechamento de um bot parado. Antes do novo aceite da política, vale a regra de hoje: só o saque e a leitura da carteira do bot. [decisão do fundador, 2026-12-29, código]

### FR5. A pessoa vê e corrige os próprios dados

- **FR5.1** (M) A tela Conta mostra nome, e-mail, país, data de nascimento e CPF mascarado. [Q3]
- **FR5.2** (M) A pessoa muda sozinha o nome, o país e o e-mail, com as conferências de FR2.3. [Q3]
- **FR5.3** (M) Quem muda o país para Brasil e ainda não tem CPF informa o CPF na mesma mudança, com as regras de FR2.3, FR3.2 e FR3.3. Quem muda de Brasil para outro país continua com o CPF já guardado. [Q1, Q3]
- **FR5.4** (M) CPF já gravado e data de nascimento só mudam pelo admin. A tela leva ao pedido de correção que já existe. [Q3, código]
- **FR5.5** (M) Cada mudança fica na auditoria com quem mudou, quando e quais campos, sem os valores. [prat]
- **FR5.6** (M) Se o cadastro foi mudado em outra aba ou pelo admin depois de a tela abrir, a gravação antiga é recusada, e a tela mostra os dados atuais.

### FR6. Usuários no admin

- **FR6.1** (M) O admin ganha a tela "Usuários", com nome, e-mail, país, idade, CPF mascarado, carteira, data de entrada e situação: ativa, cadastro pendente, cadastro recusado ou bloqueada. [desc, fluxo, decisão do fundador, 2026-12-29]
- **FR6.2** (M) A lista é paginada, das contas mais novas para as mais antigas, com filtro por situação. Vazia, com erro e carregando são telas diferentes.
- **FR6.3** (S) O admin busca por nome, por e-mail ou pelo endereço exato da carteira.
- **FR6.4** (M) Quem mora fora do Brasil aparece como "sem CPF (mora fora)"; quem está pendente aparece como "cadastro pendente", nunca com campos em branco. [Q1]
- **FR6.5** (M) O CPF aparece só mascarado, com os três primeiros e os dois últimos dígitos escondidos, e a API nunca o devolve inteiro. [fluxo, prat]
- **FR6.6** (M) O admin corrige qualquer dado do cadastro de um convidado, com as conferências de FR2.3, FR2.5 e FR3.2, informando o motivo. A mudança fica na auditoria com os nomes dos campos, sem os valores. [Q3]
- **FR6.7** (M) Só o papel de administrador lê a lista, corrige, bloqueia e desbloqueia. [prat]

### FR7. Bloqueio de conta

- **FR7.1** (M) O admin bloqueia e desbloqueia uma conta de convidado, com confirmação e um motivo obrigatório de uso interno. Uma conta de administrador não pode ser bloqueada por esta tela. [fluxo]
- **FR7.2** (M) O bloqueio vale já na próxima ação da pessoa, inclusive em uma sessão aberta, e antes da próxima compra de qualquer bot. Uma ordem já enviada segue até o fim. [Q2]
- **FR7.3** (M) Com a conta bloqueada, nenhum bot compra, em PAPER nem em REAL. As saídas automáticas (stop e alvo) das posições abertas continuam. No modo Assinada, em que cada venda depende da assinatura da pessoa, ela continua podendo assinar as vendas. [Q2, decisão do fundador, 2026-12-29]
- **FR7.4** (M) A pessoa bloqueada consegue entrar e só pode: usar as ações de saída de FR4.8, ler a carteira do bot, sacar para a carteira principal, ler os textos legais e aceitar uma versão nova, fazer pedidos sobre os próprios dados e sair. Todo o resto é recusado com um motivo próprio. [Q2, prat, decisão do fundador, 2026-12-29]
- **FR7.5** (M) A pessoa bloqueada vê uma tela que diz que a conta está bloqueada, que o saque continua disponível e como falar com o suporte. O motivo interno não aparece. [fluxo]
- **FR7.6** (M) A trava do cadastro pendente não se aplica a uma conta bloqueada: vale só a lista de FR7.4. [Q2]
- **FR7.7** (M) Depois do desbloqueio, os bots ficam pausados até a própria pessoa retomar cada um. [Q2]
- **FR7.8** (M) Bloquear uma conta já bloqueada, ou desbloquear uma ativa, não muda nada nem dá erro. Cada bloqueio e desbloqueio fica na auditoria.

### FR8. Exclusão, cópia dos dados e prazos

- **FR8.1** (M) A exclusão da conta apaga nome, e-mail, país, data de nascimento e CPF, inclusive a marca usada para achar CPF repetido. Nada do cadastro fica em outra tabela. [Q10, prat]
- **FR8.2** (M) Depois da exclusão, a mesma pessoa pode entrar de novo com um convite novo, mesmo que a conta excluída estivesse bloqueada. [Q10]
- **FR8.3** (M) A cópia dos dados entregue à pessoa traz o cadastro, com o CPF mascarado. [prat]
- **FR8.4** (M) O catálogo de prazos e a tabela da política ganham uma linha para o cadastro (enquanto a conta existir; apagar) e uma para o e-mail do convite (até o convite ser usado, revogado ou vencer; apagar), iguais nos dois lugares. [Q6, prat]

### FR9. Política de privacidade v6

- **FR9.1** (M) Existe uma versão v6 dos textos que diz quais dados são pedidos, para quê, por quanto tempo ficam, quem os vê e como corrigir ou excluir. A v5 não muda. [fluxo, prat]
- **FR9.2** (M) A v6 só entra em vigor depois da aprovação do advogado registrada, em um commit próprio, e então todos fazem o novo aceite. [prat]

### FR10. Ligar e desligar o cadastro

- **FR10.1** (M) O cadastro fica atrás de uma chave de configuração desligada por padrão. Desligada, a entrada, o login e os convites funcionam como hoje, e nenhum dado do cadastro é pedido nem gravado. [prat]
- **FR10.2** (M) Fora do ambiente de teste, a API não sobe com a chave ligada se a política vigente for anterior à v6. [prat]
- **FR10.3** (M) O bloqueio de conta (FR7) funciona com a chave ligada ou desligada. Desligar a chave não desbloqueia ninguém.

## Requisitos não funcionais

- **NFR1. Proteção do CPF.** O CPF fica cifrado no banco, e o mesmo CPF cifrado duas vezes dá valores diferentes. A marca de unicidade usa outra chave. Um valor adulterado falha com erro, nunca com um dado errado. Sem as chaves, a API não sobe com o cadastro ligado. Verificação: teste que procura o CPF de teste em todas as colunas do banco. [prat]
- **NFR2. Nada pessoal em log, auditoria, erro ou endereço de página.** CPF, nome, e-mail e data de nascimento não aparecem em nenhum desses lugares, nem na resposta guardada por 24 horas para evitar repetição. Verificação: o `verify.sh` procura os valores de teste nos logs e acha zero. [prat]
- **NFR3. Nada no navegador.** Nenhum dado do formulário vai para `localStorage`, `sessionStorage`, cookie ou cache; as páginas saem com `no-store`. Verificação: teste automático na página. [prat]
- **NFR4. Separação entre contas.** Nenhuma rota do convidado lê ou muda o cadastro de outra conta: a resposta é 404. [prat]
- **NFR5. Saque sempre disponível.** O saque e a leitura da carteira do bot respondem com o cadastro pendente, com a conta bloqueada, com o kill switch acionado e com o REAL desligado, nas quatro situações isoladas e combinadas. As ações de saída de FR4.8 respondem com o cadastro pendente, com o cadastro recusado e com a conta bloqueada. [prat, decisão do fundador, 2026-12-29]
- **NFR6. Tentativas limitadas.** A conferência do formulário e a criação da conta têm limite por IP e respondem `429` com `Retry-After`. O valor é o das rotas públicas de convite de hoje (10 por minuto) e pode ser ajustado no desenho. [código]
- **NFR7. Desempenho.** Com 20 pessoas ao mesmo tempo, a entrada por convite mantém p95 de até 500 ms; o painel, o scanner e as rotas do REAL mantêm os limites atuais dos cenários `charts` e `real` com as novas conferências. [prat]
- **NFR8. Atualização segura.** A mudança do banco só acrescenta. A versão anterior da API continua funcionando com o banco novo, e a volta não apaga dado nem chave. [prat]
- **NFR9. Acessibilidade e tela pequena.** Todos os fluxos novos funcionam por teclado, com rótulo visível, erro ligado ao campo, foco no primeiro erro e contraste mínimo de 4,5:1 nos dois temas. Em 360 px nenhuma página rola para o lado. [prat]
- **NFR10. Observabilidade.** Há contagem de cadastros concluídos, de recusas por motivo e de contas pendentes e bloqueadas, sem dado pessoal, e um alarme quando a leitura de um CPF cifrado falha. [prat]
- **NFR11. Testes.** Os testes obrigatórios por risco de `team-practices.md` ("Cadastro do usuário") existem e passam, e a cobertura fica em 80% ou mais em cada app e na API. Os testes usam só pessoas inventadas. [prat]

## Restrições

- **Lei e textos**: LGPD. A coleta só começa com a v6 aprovada e em vigor. [prat]
- **Tecnologia**: sem pacote novo de produção no navegador; a cifra usa o que o Java já oferece; a API continua sem acesso ao KMS. [prat]
- **Visual**: as pranchetas das telas novas são aprovadas pelo fundador antes do código; as capturas rodam uma vez, no fim. O visual das telas atuais do admin não muda. [prat]
- **Operação**: este trabalho não publica nada. Os arquivos de `.github/workflows/` e o `verify.sh` são do fundador, que recebe os textos prontos. [prat]
- **Dinheiro**: PAPER e REAL continuam separados, e o bloqueio não cria caminho novo de saque. [prat]

## Premissas

- Nenhum convite foi enviado a convidados ainda, então invalidar os convites sem e-mail não afeta ninguém. Base: a mainnet não foi publicada. Quem confirma: o fundador.
- O e-mail não é único entre contas: o CPF é que impede a conta repetida. Para quem mora fora, o controle é o convite.
- O e-mail digitado por quem já tem conta, ou mudado depois na tela Conta, não é provado, porque não existe envio de e-mail.
- "Bloquear" não é "encerrar": a conta de um menor descoberta depois é bloqueada e, em seguida, excluída pelo pedido de exclusão que já existe.
- O suporte é o e-mail de contato que já está na política de privacidade.
- Os backups do banco guardam dados apagados por até 30 dias, como hoje; a v6 diz isso.
- O nome da tela nova não será "Seus dados", porque a tela Conta já usa esse título para outra coisa. O nome final sai nas pranchetas.

## Fora do escopo

- Senha, login por e-mail e envio automático de e-mail.
- Consulta à Receita Federal ou a serviço pago de identidade: só os dígitos do CPF são conferidos.
- Foto de documento, selfie, telefone e endereço.
- Exportar a lista de usuários.
- Impedir a volta de uma pessoa bloqueada que excluiu a conta (Q10).
- Troca automática das chaves do CPF.
- Publicar na AWS.

## Questões em aberto

1. **Advogado, antes de ligar**: aprovar a v6, com os prazos de FR8.4, o CPF mascarado na cópia dos dados (FR8.3) e a base legal de cada dado.
2. **Desenho**: como a linha nova de prazos convive com a v5, que não pode mudar, enquanto a v6 não está em vigor.
3. **Desenho**: o que já existe hoje para pausar bots e como o bloqueio se soma a isso sem interromper as saídas automáticas.
