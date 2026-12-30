# Histórias de usuário do cadastro

Fontes: `requirements.md`, `personas.md`, `business-overview.md`, `component-inventory.md` e `team-practices.md`. Toda história vale com o cadastro ligado, menos onde o texto diz o contrário.

## Visão geral

| Área | Histórias | Persona | Prioridade |
|---|---|---|---|
| 1. Convite | US1.1, US1.2 | Fundador, Convidado novo | Must |
| 2. Entrada | US2.1 a US2.5 | Convidado novo | Must |
| 3. Quem já tem conta | US3.1 a US3.3 | Pessoa com conta | Must |
| 4. Meus dados | US4.1, US4.2 | Pessoa com conta | Must |
| 5. Usuários no admin | US5.1 a US5.3 | Fundador | Must (US5.1, US5.3), Should (US5.2) |
| 6. Bloqueio | US6.1 a US6.3 | Fundador, Pessoa com conta | Must |
| 7. Exclusão e cópia | US7.1, US7.2 | Pessoa com conta | Must |
| 8. Textos, chave e acompanhamento | US8.1 a US8.3 | Fundador, Pessoa com conta | Must |

**Primeira fatia** (`team-practices.md`): a abertura do convite (US1.2), a entrada (US2.1 a US2.5), a exclusão dos dados (US7.1) e a chave que mantém o cadastro desligado por padrão (AC8.2.1, AC8.2.2 e AC8.2.3). O convite com e-mail vem do semeador de teste até US1.1 ficar pronta. Como a chave fica ligada no ambiente de teste, a fatia inclui também AC8.3.4. Dois critérios são conferidos só quando a parte de que dependem ficar pronta: AC2.4.7, na parte em que a conta antiga completa o cadastro (US3.1), e AC7.1.2, no caso da conta bloqueada (US6.1).

## Pontos em aberto dos requisitos

O fundador aprovou os requisitos em 2026-12-29 com sete pontos em aberto. No mesmo dia, ao revisar as histórias, decidiu dois deles, os que mexem com dinheiro real: R-01 (a pessoa bloqueada pode parar bots, fechar posições, vender tudo, assinar vendas e cancelar saídas) e R-02 (o mesmo com o cadastro pendente ou recusado; no recusado, os bots deixam de comprar). A decisão está em FR4.6, FR4.8, FR7.3 e FR7.4. Os outros cinco continuam em aberto:

| Ponto | Onde pesa | O que falta decidir |
|---|---|---|
| R-03 | US1.1, US8.2 | Se o convite guarda o e-mail com o cadastro desligado. |
| R-04 | US5.1, US6.1, US8.2 | Se a tela "Usuários" e o bloqueio funcionam com o cadastro desligado; o requisito e a prática dizem coisas diferentes. |
| R-05 | US5.3, US6.1, US7.1 | Prazo e exclusão do motivo do bloqueio e do motivo da correção. |
| R-06 | US5.3 | CPF obrigatório quando o admin muda o país para Brasil. |
| R-07 | US2.1 | A regra das duas palavras recusa quem tem um nome só. |

Cada um é decidido no desenho da parte que afeta, antes do código dela.

## 1. Convite

### US1.1 Emitir o convite para um e-mail

Como Fundador, quero que cada convite valha para um e-mail, para que só a pessoa que eu escolhi consiga entrar.

- **Prioridade**: Must · **Requisitos**: FR1.1, FR1.2, FR1.3 · **Depende de**: nenhuma.
- **AC1.1.1** Dado um pedido na lista de espera, quando o Fundador emite o convite, então o convite guarda o e-mail do pedido e o pedido é apagado.
- **AC1.1.2** Dado o formulário de emissão direta, quando o e-mail falta ou está fora do formato, então nada é emitido e o campo mostra o erro.
- **AC1.1.3** Dado um convite aberto, quando o Fundador abre a lista de convites, então vê o e-mail dele.
- **AC1.1.4** Dado um convite usado ou revogado, quando a lista é aberta, então o e-mail não existe mais no convite; num convite vencido, ele some em até 24 horas.

### US1.2 Abrir o convite

Como Convidado novo, quero saber logo se o meu convite vale, para não preencher dados à toa.

- **Prioridade**: Must · **Requisitos**: FR1.4, FR1.5, FR2.8 · **Depende de**: US1.1.
- **AC1.2.1** Dado um convite válido, quando a página abre, então ela diz que será preciso ter a Phantom ou a Solflare instalada, antes de pedir qualquer dado.
- **AC1.2.2** Dado um convite sem e-mail, quando a página abre, então ela diz que o convite não vale mais e que é preciso pedir outro, sem mostrar o formulário.
- **AC1.2.3** Dado qualquer convite, quando a página ou a resposta da API é lida, então o e-mail do convite não aparece.

## 2. Entrada

### US2.1 Preencher os meus dados

Como Convidado novo, quero preencher um formulário curto que diga para que serve cada dado, para entrar sabendo o que estou entregando.

- **Prioridade**: Must · **Requisitos**: FR2.1, FR2.2, FR2.3, FR2.9, NFR9 · **Depende de**: US1.2.
- **AC2.1.1** Dado o formulário, quando ele abre, então pede nome completo, e-mail, país e data de nascimento, diz em uma frase para que serve cada dado e tem o link da política de privacidade.
- **AC2.1.2** Dado o país Brasil, quando ele é escolhido, então o CPF aparece e é obrigatório; para outro país, o campo some e o que foi digitado nele não é enviado.
- **AC2.1.3** Dado um valor inválido (os casos de FR2.3), quando a pessoa envia, então o servidor recusa com o nome do campo e como corrigir, sem repetir o valor, e o que foi digitado continua na tela.
- **AC2.1.4** Dado um CPF com ou sem pontuação e um nome com acento, hífen ou apóstrofo, quando são válidos, então são aceitos.
- **AC2.1.5** Dado o uso só pelo teclado, nos dois temas e em 360 px, quando há erro, então o foco vai ao primeiro campo com erro, o erro está ligado ao campo, o contraste é de pelo menos 4,5:1 e a página não rola para o lado.

### US2.2 Conferir que o convite é meu

Como Fundador, quero que o e-mail do cadastro seja o do convite, para que um link repassado não sirva a outra pessoa.

- **Prioridade**: Must · **Requisitos**: FR2.4, FR2.6, NFR6 · **Depende de**: US2.1.
- **AC2.2.1** Dado o mesmo e-mail com maiúsculas ou espaços nas pontas, quando é enviado, então é aceito.
- **AC2.2.2** Dado um e-mail diferente, quando é enviado, então a pessoa lê que deve usar o e-mail que recebeu o convite, sem ver qual é, antes de assinar e sem nada gravado.
- **AC2.2.3** Dadas mais de 10 tentativas por minuto do mesmo IP, quando chega outra, então a resposta é `429` com `Retry-After`.

### US2.3 Impedir a entrada de menores de idade

Como Fundador, quero que só maiores de 18 anos entrem, para cumprir os termos do produto.

- **Prioridade**: Must · **Requisitos**: FR2.5, FR2.6 · **Depende de**: US2.1.
- **AC2.3.1** Dado quem faz 18 anos hoje no fuso de São Paulo, quando envia, então segue.
- **AC2.3.2** Dado quem faz 18 anos amanhã, quando envia, então lê o motivo da recusa, nada do que digitou é gravado nem auditado e o convite continua aberto.

### US2.4 Entrar com a carteira

Como Convidado novo, quero assinar com a minha carteira e chegar ao painel, para começar a testar no modo simulado.

- **Prioridade**: Must · **Requisitos**: FR3.1, FR3.4, FR3.5, NFR1, NFR7, NFR8 · **Depende de**: US2.1.
- **AC2.4.1** Dados o cadastro e os aceites válidos, quando a assinatura é conferida, então conta, carteira, aceites, cadastro e uso do convite são gravados juntos e a pessoa chega ao painel no modo simulado.
- **AC2.4.2** Dada uma falha em qualquer dessas gravações, quando ela acontece, então nada fica gravado e o convite continua aberto.
- **AC2.4.3** Dada uma recusa na carteira, quando a pessoa tenta de novo na mesma página, então não precisa preencher outra vez, e nada foi gravado.
- **AC2.4.4** Dado um CPF gravado, quando todas as colunas do banco são lidas, então ele não aparece legível; o mesmo CPF cifrado duas vezes dá valores diferentes, e um valor adulterado falha com erro.
- **AC2.4.5** Dadas 20 pessoas entrando ao mesmo tempo, quando o cenário de carga `u3` roda, então o p95 fica em até 500 ms.
- **AC2.4.6** Dada uma criação de conta chamada direto, com assinatura válida e com e-mail diferente do convite, idade menor que 18 anos, campo inválido ou convite sem e-mail, quando o servidor confere, então recusa, nada é gravado e o convite continua aberto.
- **AC2.4.7** Dado o banco já atualizado, quando a versão anterior da API cria uma conta, então ela funciona, e essa conta completa o cadastro depois.

### US2.5 Proteger o que digitei

Como Convidado novo, quero que os meus dados não fiquem espalhados, para não me arrepender de ter informado o CPF.

- **Prioridade**: Must · **Requisitos**: FR2.7, FR3.2, FR3.3, NFR2, NFR3 · **Depende de**: US2.1.
- **AC2.5.1** Dado o formulário preenchido, quando a pessoa volta um passo, então os dados continuam; quando recarrega, somem, e a tela avisou isso antes.
- **AC2.5.2** Dado o fluxo inteiro, quando o navegador é inspecionado, então nenhum dado do cadastro está em `localStorage`, `sessionStorage`, cookie, cache ou endereço da página.
- **AC2.5.3** Dado o fluxo inteiro, quando logs, auditoria, erros e respostas guardadas são lidos, então nenhum contém CPF, nome, e-mail ou data de nascimento.
- **AC2.5.4** Dado um CPF que já está em outra conta, quando a pessoa conclui, então lê "Não foi possível concluir o cadastro com estes dados. Fale com o suporte." com o contato, nenhuma conta é criada e a auditoria guarda o motivo sem o CPF.
- **AC2.5.5** Dadas duas entradas simultâneas com o mesmo CPF, quando terminam, então existe uma conta só, e o convite de quem perdeu continua aberto.

## 3. Quem já tem conta

### US3.1 Completar o cadastro no próximo login

Como Pessoa com conta, quero completar o meu cadastro ao entrar, para continuar usando o produto com os meus bots e o meu histórico.

- **Prioridade**: Must · **Requisitos**: FR4.1, FR4.2, FR4.3, FR4.7 · **Depende de**: US2.1, US8.1.
- **AC3.1.1** Dada uma conta sem cadastro, quando a pessoa entra, então passa pelo novo aceite, depois pelo cadastro e então usa o produto.
- **AC3.1.2** Dado o formulário, quando ela envia, então valem as regras de US2.1 e US2.3 e a de um CPF por conta; o e-mail não é comparado com nenhum convite.
- **AC3.1.3** Dado o formulário para quem já tem conta, quando é usado só pelo teclado, nos dois temas e em 360 px, então vale AC2.1.5.
- **AC3.1.4** Dada uma conta que só entra pelo admin, quando entra, então o cadastro não é pedido.

### US3.2 Sair das posições e sacar com o cadastro pendente

Como Pessoa com conta, quero parar os meus bots, vender e sacar antes de completar o cadastro, para nunca depender de um formulário para ter o meu dinheiro.

- **Prioridade**: Must · **Requisitos**: FR4.4, FR4.5, FR4.8, NFR5 · **Depende de**: US3.1.
- **AC3.2.1** Dado o cadastro pendente, quando a pessoa usa uma das ações de FR4.4, então ela funciona. O saque e a leitura da carteira do bot funcionam também com o kill switch acionado e com o REAL desligado; nesses dois casos, a venda segue as regras atuais do REAL: com o REAL desligado toda venda é recusada com uma mensagem, e com o kill switch só passa o fechamento de um bot parado.
- **AC3.2.2** Dado o cadastro pendente, quando qualquer outra rota é chamada, então é recusada com um motivo próprio; o teste percorre todas as rotas registradas.
- **AC3.2.3** Dado um bot ativo, quando o cadastro fica pendente, então o bot continua como estava, até a pessoa pará-lo.
- **AC3.2.4** Dado um bot REAL ativo com posição aberta, quando a pessoa com cadastro pendente para o bot e fecha a posição, ou usa "vender tudo e sacar", então o token vira SOL e chega à carteira principal.
- **AC3.2.5** Dada uma ordem que espera assinatura, quando a pessoa com cadastro pendente tenta assinar, então a venda é aceita e a compra é recusada.
- **AC3.2.6** Dada uma pessoa que ainda não aceitou a política v6, quando tenta parar um bot ou vender, então vale a regra de hoje: só a leitura da carteira do bot e o saque passam, e as ações de saída ficam disponíveis assim que ela aceita, mesmo sem o cadastro.

### US3.3 Entender por que fui recusado

Como Pessoa com conta, quero saber o que fazer se o meu cadastro não for aceito, para não ficar sem saída.

- **Prioridade**: Must · **Requisitos**: FR4.6 · **Depende de**: US3.1.
- **AC3.3.1** Dada uma data de menor de 18 anos, quando a pessoa envia, então o cadastro não é gravado, ela lê o motivo e o contato do suporte, e o saque e as ações de saída continuam, como em AC3.2.4.
- **AC3.3.2** Dado um CPF de outra conta, quando ela envia, então lê a mensagem neutra de AC2.5.4, e o saque e as ações de saída continuam, como em AC3.2.4.
- **AC3.3.3** Dada uma recusa, quando o Fundador consulta a auditoria, então vê o motivo sem os dados.
- **AC3.3.4** Dado um cadastro recusado, quando qualquer bot da conta decide comprar, em PAPER ou em REAL, então a compra é recusada; as saídas automáticas continuam.
- **AC3.3.5** Dado um cadastro recusado, quando a pessoa grava depois um cadastro válido, então a marca de recusa some e os bots voltam a poder comprar.

## 4. Meus dados

### US4.1 Ver o que guardam sobre mim

Como Pessoa com conta, quero ver o meu cadastro na tela Conta, para conferir se está certo.

- **Prioridade**: Must · **Requisitos**: FR5.1, FR5.4, NFR4 · **Depende de**: US2.4.
- **AC4.1.1** Dado o cadastro completo, quando a tela Conta abre, então mostra nome, e-mail, país, data de nascimento e CPF mascarado.
- **AC4.1.2** Dados o CPF e a data de nascimento, quando a pessoa quer corrigi-los, então a tela leva ao pedido de correção que já existe.
- **AC4.1.3** Dada outra conta, quando alguém tenta ler ou mudar o cadastro dela, então recebe 404.

### US4.2 Corrigir nome, e-mail e país

Como Pessoa com conta, quero mudar o meu nome, o meu e-mail e o meu país, para manter o cadastro certo sem pedir a ninguém.

- **Prioridade**: Must · **Requisitos**: FR5.2, FR5.3, FR5.5, FR5.6 · **Depende de**: US4.1.
- **AC4.2.1** Dada uma mudança válida, quando é salva, então a tela mostra o valor novo e a auditoria guarda quem, quando e quais campos, sem os valores.
- **AC4.2.2** Dada uma pessoa sem CPF, quando muda o país para Brasil, então só salva se informar um CPF válido que não esteja em outra conta.
- **AC4.2.3** Dado um nome, e-mail ou país inválido, quando a pessoa salva, então a mudança é recusada com o nome do campo e como corrigir, e nada muda.
- **AC4.2.4** Dado um CPF de outra conta nessa mudança, quando ela salva, então lê a mensagem neutra de AC2.5.4, nada muda e a auditoria guarda o motivo sem o CPF.
- **AC4.2.5** Dada uma pessoa com CPF, quando muda para outro país, então o CPF continua guardado.
- **AC4.2.6** Dado um cadastro mudado em outra aba ou pelo admin, quando a tela aberta antes salva, então a gravação é recusada e a tela mostra os dados atuais.
- **AC4.2.7** Dada a tela Conta, quando é usada só pelo teclado, nos dois temas e em 360 px, então vale AC2.1.5.

## 5. Usuários no admin

### US5.1 Ver quem usa o produto

Como Fundador, quero uma lista de usuários com os dados do cadastro ao lado da carteira, para saber quem está na plataforma.

- **Prioridade**: Must · **Requisitos**: FR6.1, FR6.2, FR6.4, FR6.5, FR6.7, NFR9 · **Depende de**: US2.4. **Ponto em aberto**: R-04.
- **AC5.1.1** Dada a tela "Usuários", quando abre, então mostra nome, e-mail, país, idade, CPF mascarado, carteira, data de entrada e situação, das contas mais novas para as mais antigas, em páginas e com filtro por situação.
- **AC5.1.2** Dada uma pessoa que mora fora, quando aparece, então lê-se "sem CPF (mora fora)"; uma conta pendente aparece como "cadastro pendente", e uma recusada, como "cadastro recusado".
- **AC5.1.3** Dada qualquer resposta da API, quando é lida, então o CPF vem só mascarado.
- **AC5.1.4** Dado quem não é administrador, quando tenta listar, corrigir, bloquear ou desbloquear, então é recusado, e nada muda.
- **AC5.1.5** Dada a lista vazia, carregando ou com erro, quando é exibida, então cada caso tem a própria mensagem; em 360 px só a tabela rola.

### US5.2 Achar uma pessoa

Como Fundador, quero buscar por nome, e-mail ou carteira, para atender um pedido de suporte rápido.

- **Prioridade**: Should · **Requisitos**: FR6.3 · **Depende de**: US5.1.
- **AC5.2.1** Dado parte de um nome ou e-mail, quando a busca roda, então a lista mostra só quem combina, sem diferença de maiúsculas.
- **AC5.2.2** Dado o endereço completo de uma carteira, quando a busca roda, então mostra só a conta dela.
- **AC5.2.3** Dado um termo sem resultado, quando a busca roda, então a tela diz que ninguém foi encontrado e oferece limpar a busca; o termo não fica no endereço da página nem nos logs.

### US5.3 Corrigir um cadastro

Como Fundador, quero corrigir um dado errado a pedido da pessoa, para cumprir o direito de correção da LGPD.

- **Prioridade**: Must · **Requisitos**: FR6.6, FR6.7 · **Depende de**: US5.1. **Pontos em aberto**: R-05, R-06.
- **AC5.3.1** Dada uma correção válida com motivo, quando é salva, então o cadastro muda e a auditoria guarda quem, quando e quais campos, sem os valores.
- **AC5.3.2** Dada uma correção sem motivo, com data de menor de 18 anos, com CPF inválido ou de outra conta, quando é enviada, então é recusada com o motivo, e nada muda.
- **AC5.3.3** Dado o diálogo de correção, quando é usado só pelo teclado, nos dois temas e em 360 px, então vale AC2.1.5.

## 6. Bloqueio

### US6.1 Bloquear e desbloquear uma conta

Como Fundador, quero bloquear uma conta, para impedir que alguém continue operando.

- **Prioridade**: Must · **Requisitos**: FR7.1, FR7.2, FR7.8, FR10.3 · **Depende de**: US5.1. **Pontos em aberto**: R-04, R-05.
- **AC6.1.1** Dada uma conta ativa, quando o Fundador confirma o bloqueio com um motivo, então ele vale na próxima ação da pessoa, mesmo com a sessão aberta, e antes da próxima compra de qualquer bot.
- **AC6.1.2** Dada a confirmação, quando é exibida, então diz que o saque continua disponível.
- **AC6.1.3** Dada uma conta de administrador, quando se tenta bloqueá-la, então é recusado.
- **AC6.1.4** Dada uma conta já bloqueada, quando é bloqueada de novo, então nada muda e não há erro.
- **AC6.1.5** Dado um bloqueio sem motivo ou sem confirmação, quando é enviado, então é recusado, e nada muda.
- **AC6.1.6** Dada uma conta bloqueada, quando o Fundador confirma o desbloqueio com um motivo, então ela volta à situação anterior; desbloquear uma conta ativa não muda nada nem dá erro.
- **AC6.1.7** Dado um bloqueio ou desbloqueio, quando acontece, então a auditoria guarda quem, quando e em qual conta.
- **AC6.1.8** Dados os diálogos de bloqueio e desbloqueio, quando são usados só pelo teclado, nos dois temas e em 360 px, então o foco fica no diálogo e volta ao botão ao fechar, o contraste é de pelo menos 4,5:1 e a página não rola para o lado.
- **AC6.1.9** Dado o cadastro desligado, quando uma conta está bloqueada, então ela continua bloqueada.

### US6.2 Tirar o meu dinheiro com a conta bloqueada

Como Pessoa com conta, quero encerrar as minhas posições e sacar mesmo bloqueada, para não perder o acesso ao que é meu.

- **Prioridade**: Must · **Requisitos**: FR7.3, FR7.4, FR7.6, FR4.8, NFR5 · **Depende de**: US6.1.
- **AC6.2.1** Dada uma conta bloqueada, quando qualquer bot decide comprar, em PAPER ou em REAL, então a compra é recusada; uma ordem já enviada segue até o fim.
- **AC6.2.2** Dada uma posição REAL aberta com stop ou alvo, num modo com saídas automáticas (só saídas ou automático total), quando o preço chega lá, então a venda acontece sozinha.
- **AC6.2.3** Dado o modo Assinada com a conta bloqueada, quando uma venda espera assinatura, então a pessoa consegue assiná-la e a venda acontece; uma compra que espera assinatura é recusada.
- **AC6.2.4** Dado um bot REAL ativo com posição aberta e a conta bloqueada, em qualquer um dos três modos, quando a pessoa para o bot e fecha a posição, ou usa "vender tudo e sacar", então o token vira SOL e chega à carteira principal.
- **AC6.2.5** Dado um bot PAPER com posição aberta e a conta bloqueada, quando a pessoa abre o bot, então consegue vê-lo e pará-lo, e não existe fechamento manual.
- **AC6.2.6** Dada uma conta bloqueada, quando a pessoa entra, então consegue usar as ações de FR7.4, e todas as demais são recusadas com um motivo próprio.
- **AC6.2.7** Dada uma conta bloqueada, quando ela saca para a carteira principal, então o saque funciona, inclusive com o kill switch acionado, com o REAL desligado e com o cadastro pendente.

### US6.3 Entender o bloqueio e voltar

Como Pessoa com conta, quero saber que fui bloqueada e o que ainda posso fazer, para procurar o suporte e retomar quando for liberada.

- **Prioridade**: Must · **Requisitos**: FR7.5, FR7.7 · **Depende de**: US6.1.
- **AC6.3.1** Dada uma conta bloqueada, quando a pessoa entra, então lê que a conta está bloqueada, que o saque continua e como falar com o suporte, sem ver o motivo interno.
- **AC6.3.2** Dada uma conta desbloqueada, quando a pessoa volta, então os bots estão pausados e só rodam depois que ela retomar cada um.
- **AC6.3.3** Dada a tela de conta bloqueada, quando é usada só pelo teclado, nos dois temas e em 360 px, então todas as ações liberadas são alcançadas, o contraste é de pelo menos 4,5:1 e a página não rola para o lado.

## 7. Exclusão e cópia

### US7.1 Apagar os meus dados

Como Pessoa com conta, quero que a exclusão da conta apague todo o meu cadastro, para sair sem deixar o meu CPF para trás.

- **Prioridade**: Must · **Requisitos**: FR8.1, FR8.2 · **Depende de**: US2.4. **Ponto em aberto**: R-05.
- **AC7.1.1** Dada a exclusão concluída, quando todas as tabelas são lidas, então não há nome, e-mail, país, data de nascimento, CPF nem a marca do CPF.
- **AC7.1.2** Dada a conta excluída, mesmo que estivesse bloqueada, quando a pessoa usa um convite novo com o mesmo CPF, então consegue entrar.

### US7.2 Receber uma cópia dos meus dados

Como Pessoa com conta, quero que a cópia dos meus dados traga o cadastro, para saber tudo o que guardam sobre mim.

- **Prioridade**: Must · **Requisitos**: FR8.3 · **Depende de**: US2.4.
- **AC7.2.1** Dado um pedido de acesso atendido, quando a cópia é aberta, então traz nome, e-mail, país, data de nascimento e CPF mascarado.
- **AC7.2.2** Dada uma conta sem cadastro, quando a cópia é gerada, então diz que não há cadastro.

## 8. Textos, chave e acompanhamento

### US8.1 Ler a política nova

Como Pessoa com conta, quero que a política diga o que é feito com os meus dados, para decidir antes de entregá-los.

- **Prioridade**: Must · **Requisitos**: FR8.4, FR9.1, FR9.2 · **Depende de**: aprovação do advogado, para entrar em vigor.
- **AC8.1.1** Dada a v6, quando é lida, então diz quais dados são pedidos, para quê, por quanto tempo, quem os vê e como corrigir ou excluir.
- **AC8.1.2** Dada a tabela de prazos, quando é comparada com o sistema, então as linhas do cadastro e do e-mail do convite são iguais nos dois lugares.
- **AC8.1.3** Dada a v5, quando a v6 é entregue, então a v5 não muda; sem a aprovação do advogado registrada, a v6 não entra em vigor.

### US8.2 Ligar o cadastro na hora certa

Como Fundador, quero publicar o código com o cadastro desligado e ligar depois, para nunca pedir dados antes de a política permitir.

- **Prioridade**: Must · **Requisitos**: FR10.1, FR10.2, NFR8 · **Depende de**: nenhuma para a chave; US8.1 para ligar fora do teste. **Pontos em aberto**: R-03, R-04.
- **AC8.2.1** Dado o cadastro desligado, quando alguém entra por convite ou faz login, então tudo funciona como hoje, e nenhum dado do cadastro é pedido nem gravado.
- **AC8.2.2** Dado o cadastro ligado com a v5 vigente, quando a API sobe fora do ambiente de teste, então ela não sobe e diz o motivo.
- **AC8.2.3** Dada uma chave do CPF ausente ou curta com o cadastro ligado, quando a API sobe, então ela não sobe e diz qual falta, sem mostrar valor.
- **AC8.2.4** Dados cadastros já gravados, quando a chave é desligada ou a imagem anterior volta, então entrada, login e saque funcionam, e nenhum cadastro nem chave do CPF é apagado; ao ligar de novo, os CPFs gravados continuam legíveis para o sistema.

### US8.3 Acompanhar o cadastro

Como Fundador, quero ver quantas pessoas concluem e por que outras são recusadas, para perceber problemas sem olhar dados pessoais.

- **Prioridade**: Must · **Requisitos**: NFR10, NFR11, NFR7 · **Depende de**: US2.4.
- **AC8.3.1** Dados cadastros concluídos e recusados, quando as métricas são lidas, então há contagem de concluídos, de recusas por motivo e de contas pendentes e bloqueadas, sem dado pessoal.
- **AC8.3.2** Dada uma falha ao ler um CPF cifrado, quando acontece, então um alarme dispara.
- **AC8.3.3** Dado o código de cada parte, quando a CI roda, então os testes obrigatórios por risco passam, só com pessoas inventadas, e a cobertura fica em 80% ou mais.
- **AC8.3.4** Dado o cadastro ligado no ambiente de teste, quando a CI roda os testes de ponta a ponta de hoje, com contas e convites de teste que têm cadastro e e-mail inventados, então todos passam, sem nenhum caso a menos; os cenários de carga que criam conta também criam o cadastro.
- **AC8.3.5** Dadas as novas conferências, quando os cenários `charts` e `real` rodam, então mantêm os limites de hoje.

## Ordem e dependências

US1.1 → US1.2 → US2.1 → US2.2, US2.3, US2.4 e US2.5 → US4.1 → US4.2. US5.1 → US5.2, US5.3 e US6.1 → US6.2 e US6.3. US3.1 depende de US2.1 e de US8.1; US3.2 e US3.3 vêm depois dela. US7.1, US7.2 e US8.3 dependem de US2.4. A chave de US8.2 entra na primeira fatia; ligar o cadastro fora do teste é o último passo.

## INVEST

- **Independentes**: cada área se entrega depois das dependências acima; na fatia, o semeador de teste substitui US1.1.
- **Negociáveis**: o texto e o desenho das telas saem nas pranchetas aprovadas.
- **Valiosas**: cada história diz o ganho de uma persona.
- **Estimáveis e pequenas**: a maior é US2.4; se não couber numa entrega, a carga (AC2.4.5) e a compatibilidade (AC2.4.7) saem primeiro.
- **Testáveis**: todo critério tem resultado observável. US1.1, US5.1, US5.3, US6.1, US7.1 e US8.2 ainda dependem dos pontos em aberto listados acima.
