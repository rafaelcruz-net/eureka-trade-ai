# Componentes do cadastro do usuário

Este catálogo mostra os blocos novos e o que muda nos que já existem. Os blocos são peças de código; o que vira entrega separada é decidido na etapa seguinte. Os módulos que não mudam, como `botwallet` (saque), `realexits` (stop e alvo do REAL), `ledger` e `pnl`, ficam fora do catálogo. Bases: `requirements.md`, `stories.md`, `architecture.md`, `component-inventory.md` e `team-practices.md`.

**Novos** (6): CpfProtection, UserRegistration, AccountStanding, AccountAccessGate, AccountDirectory, UserAdministration.
**Existentes que mudam** (11): GuestEntry, LegalTexts, Waitlist, RiskControl, RealExecution, Bots, Privacy, RequestDeduplication, AuditTrail, GuestWebApp, AdminWebApp.

Todos os blocos novos ficam no módulo `identity`, menos `UserAdministration`, que fica em `administration`.

## Catálogo

```yaml
components:
  - name: CpfProtection
    summary: "Cifra o CPF, calcula a marca que acha um CPF repetido e devolve o texto mascarado."
    behaviour: >
      Cifra com autenticação: um valor adulterado ou uma chave errada falha com erro, nunca com um dado errado. O mesmo CPF cifrado duas vezes dá valores diferentes. A marca usa outra chave. Cada valor cifrado leva a versão da chave. Só este bloco vê o CPF inteiro depois da chegada da requisição. Com o cadastro ligado, a API não sobe sem as duas chaves. Uma falha ao decifrar conta numa métrica, que alimenta o alarme.
    responsibilities:
      - "Cifra e leitura do CPF"
      - "Marca de unicidade do CPF"
      - "Texto mascarado do CPF"
      - "Conferência das chaves na subida"
    depends_on: []
    dependents:
      - component: UserRegistration
        interaction: "cifrar, comparar e mascarar o CPF"
        style: sync
    external_dependencies:
      - name: AWS Secrets Manager
        kind: other
        purpose: "entregar as duas chaves ao contêiner como variável de ambiente"
    entities: []
  - name: UserRegistration
    summary: "Dono dos dados do cadastro, das suas regras e da chave que liga o cadastro."
    behaviour: >
      Aplica as regras de FR2.3, a idade mínima de 18 anos pelo dia em São Paulo, o CPF obrigatório só para quem mora no Brasil e um CPF por conta. Confere sem guardar nada, para o passo antes da assinatura. Grava na transação de quem chama, para a conta e o cadastro nascerem juntos. A disputa por um CPF é decidida pelo índice único do banco. Para uma conta que já existe, menor de 18 anos ou CPF repetido grava só o código da recusa, sem os dados; um cadastro válido apaga essa marca. Toda mudança confere a versão lida, para não gravar por cima de outra. Fora do teste, a API não sobe com a chave ligada antes da política v6. Nenhum valor vai para auditoria, log ou erro.
    responsibilities:
      - "Regras e gravação do cadastro"
      - "Mudança pela pessoa e correção pelo admin"
      - "Marca de cadastro recusado"
      - "Chave que liga e desliga o cadastro, igual na API e no worker"
      - "Apagar o cadastro e entregar a cópia dele"
      - "Contagem de concluídos e de recusas por motivo"
    depends_on:
      - component: RequestDeduplication
        interaction: "não repetir a mesma gravação"
        style: sync
      - component: CpfProtection
        interaction: "cifrar, comparar e mascarar o CPF"
        style: sync
      - component: LegalTexts
        interaction: "conferir na subida se a política vigente é a v6 ou mais nova"
        style: sync
      - component: AuditTrail
        interaction: "registrar quem mudou, quando e quais campos"
        style: event
    dependents:
      - component: AccountStanding
        interaction: "saber se há cadastro, recusa ou pendência"
        style: sync
      - component: AccountDirectory
        interaction: "dados do cadastro com CPF mascarado"
        style: sync
      - component: GuestEntry
        interaction: "conferir e gravar o cadastro na mesma transação"
        style: sync
      - component: UserAdministration
        interaction: "corrigir o cadastro"
        style: sync
      - component: Privacy
        interaction: "apagar e copiar o cadastro"
        style: sync
      - component: GuestWebApp
        interaction: "ler, completar e mudar o próprio cadastro"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: Registration
        identifier: accountId
        attributes: [fullName, email, country, birthDate, cpfEncrypted, cpfKeyVersion, cpfFingerprint, version, createdAt, updatedAt]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "cada cadastro é de uma conta"
      - name: RegistrationRefusal
        identifier: accountId
        attributes: [reasonCode, refusedAt]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "a marca de recusa é de uma conta"
  - name: AccountStanding
    summary: "Diz a situação da conta e o que ela permite; dono do bloqueio."
    behaviour: >
      Calcula uma situação, nesta ordem: bloqueada, cadastro recusado, cadastro pendente, ativa. Com o cadastro desligado, só o bloqueio conta. Conta que só entra pelo admin nunca fica pendente e nunca é bloqueada. Responde a duas perguntas diferentes: "os bots podem comprar?" (não, se bloqueada ou recusada) e "a pessoa pode assinar uma compra?" (só se ativa). Se não consegue ler a situação, responde que não pode comprar. Bloquear uma conta bloqueada, ou desbloquear uma ativa, não muda nada.
    responsibilities:
      - "Situação da conta"
      - "Bloqueio e desbloqueio, com motivo interno"
      - "Resposta única sobre compras para API e worker"
    depends_on:
      - component: UserRegistration
        interaction: "saber se há cadastro, recusa ou pendência"
        style: sync
      - component: AuditTrail
        interaction: "registrar bloqueio e desbloqueio"
        style: event
    dependents:
      - component: AccountAccessGate
        interaction: "ler a situação a cada requisição"
        style: sync
      - component: AccountDirectory
        interaction: "situação"
        style: sync
      - component: UserAdministration
        interaction: "bloquear e desbloquear"
        style: sync
      - component: RiskControl
        interaction: "os bots podem comprar?"
        style: sync
      - component: RealExecution
        interaction: "os bots podem comprar? a pessoa pode assinar?"
        style: sync
      - component: Bots
        interaction: "conferir a situação antes de cada envio do canal ao vivo"
        style: sync
      - component: Privacy
        interaction: "apagar o bloqueio"
        style: sync
      - component: GuestWebApp
        interaction: "ler a própria situação"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: AccountBlock
        identifier: accountId
        attributes: [reason, blockedBy, blockedAt]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "o bloqueio é de uma conta"
  - name: AccountAccessGate
    summary: "Trava das rotas do convidado por situação da conta."
    behaviour: >
      Roda em toda requisição do convidado, depois da trava do novo aceite, que continua valendo primeiro. Conta bloqueada usa a lista de FR7.4; cadastro pendente ou recusado usa a de FR4.4. As duas reusam uma só lista de ações de saída (FR4.8) e a exceção de hoje para o saque e a leitura da carteira do bot. Tudo o que não está na lista é recusado com um motivo próprio por situação. Se a situação não pode ser lida, recusa, menos as rotas de saque e de leitura da carteira do bot, que não dependem dessa leitura. O canal ao vivo do painel é uma requisição longa: depois de aberto, quem confere a situação é o bloco Bots.
    responsibilities:
      - "Listas de rotas liberadas por situação"
      - "Recusa com motivo próprio"
    depends_on:
      - component: AccountStanding
        interaction: "ler a situação a cada requisição"
        style: sync
    dependents: []
    entities: []
  - name: AccountDirectory
    summary: "Leitura da lista de usuários para o admin."
    behaviour: >
      Junta conta, carteira, cadastro e situação numa leitura paginada, das contas mais novas para as mais antigas, com filtro por situação e busca por nome, e-mail ou endereço exato. Calcula a idade no dia. O CPF sai só mascarado, com os três primeiros e os dois últimos dígitos escondidos. Não grava nada.
    responsibilities:
      - "Lista, filtro e busca de usuários"
      - "Contagem de contas pendentes e bloqueadas"
    depends_on:
      - component: GuestEntry
        interaction: "conta, carteira e data de entrada"
        style: sync
      - component: UserRegistration
        interaction: "dados do cadastro com CPF mascarado"
        style: sync
      - component: AccountStanding
        interaction: "situação"
        style: sync
    dependents:
      - component: UserAdministration
        interaction: "listar e buscar"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "consulta única com filtro e página"
    entities: []
  - name: GuestEntry
    summary: "Convite, criação da conta e login (parte existente do `identity`)."
    behaviour: >
      O convite passa a guardar o e-mail a que foi emitido, apagado quando ele é usado, revogado ou vence (limpeza em até 24 horas). Com o cadastro ligado, convite sem e-mail não abre a entrada. Compara o e-mail digitado com o do convite sem revelar qual é. Repete no fim todas as conferências do passo anterior à assinatura. Conta, carteira, aceites, cadastro e uso do convite são gravados numa transação só; qualquer falha desfaz tudo e o convite continua aberto. A versão anterior da API continua criando conta sem cadastro.
    responsibilities:
      - "Emissão, leitura, revogação e uso do convite"
      - "Conferência antes da assinatura, com limite por IP"
      - "Criação da conta em uma transação"
      - "Limpeza do e-mail do convite vencido"
    depends_on:
      - component: RequestDeduplication
        interaction: "não repetir a entrada nem a emissão"
        style: sync
      - component: UserRegistration
        interaction: "conferir e gravar o cadastro na mesma transação"
        style: sync
      - component: LegalTexts
        interaction: "textos e versão aceitos"
        style: sync
      - component: AuditTrail
        interaction: "registrar entrada e recusas pelo código do motivo"
        style: event
    dependents:
      - component: AccountDirectory
        interaction: "conta, carteira e data de entrada"
        style: sync
      - component: Waitlist
        interaction: "emitir o convite para o e-mail"
        style: sync
      - component: Privacy
        interaction: "anonimizar a conta e o convite"
        style: sync
      - component: GuestWebApp
        interaction: "convite, conferência e entrada"
        style: sync
      - component: AdminWebApp
        interaction: "emitir e listar convites"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: Invite
        identifier: inviteId
        attributes: [codeDigest, tenantId, email, expiresAt, status, usedByAccountId]
      - name: Account
        identifier: accountId
        attributes: [tenantId, role, status, createdAt, walletAddress]
  - name: LegalTexts
    summary: "Versões dos textos legais, versão vigente e aceite (parte existente do `identity`)."
    behaviour: >
      Ganha a versão v6, com os dados do cadastro. A v5 não muda. A v6 só entra em vigor num commit próprio, depois da aprovação do advogado, junto com a versão que o REAL exige. A trava do novo aceite não muda.
    responsibilities:
      - "Textos v6 e tabela de prazos"
      - "Versão vigente e novo aceite"
    depends_on: []
    dependents:
      - component: UserRegistration
        interaction: "conferir na subida se a política vigente é a v6 ou mais nova"
        style: sync
      - component: GuestEntry
        interaction: "textos e versão aceitos"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: TermsAcceptance
        identifier: acceptanceId
        attributes: [accountId, version, acceptedAt]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "cada aceite é de uma conta"
  - name: Waitlist
    summary: "Pedidos de convite feitos no site (módulo existente)."
    behaviour: >
      Ao emitir o convite de um pedido, passa o e-mail para o convite na mesma transação em que apaga o pedido. O e-mail não é digitado de novo. A regra de normalizar e-mail sai daqui para o `shared`, para o convite e o cadastro usarem a mesma.
    responsibilities:
      - "Emissão do convite com o e-mail do pedido"
    depends_on:
      - component: GuestEntry
        interaction: "emitir o convite para o e-mail"
        style: sync
      - component: RequestDeduplication
        interaction: "não repetir a emissão"
        style: sync
      - component: AuditTrail
        interaction: "registrar a emissão"
        style: event
    dependents:
      - component: AdminWebApp
        interaction: "emitir a partir de um pedido"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: WaitlistRequest
        identifier: requestId
        attributes: [email, requestedAt]
  - name: UserAdministration
    summary: "Ações do admin sobre usuários (no módulo existente `administration`)."
    behaviour: >
      Só o papel de administrador. Correção, bloqueio e desbloqueio exigem motivo, confirmação e proteção contra envio repetido. No desbloqueio, pausa os bots e tira o bloqueio numa transação só; se a pausa falhar, a conta continua bloqueada. Uma conta de administrador não pode ser bloqueada. Guarda o motivo da correção e o do desbloqueio, fora da auditoria; o motivo do bloqueio fica em `AccountBlock`. O prazo de guarda e o que a exclusão faz com esses motivos são o ponto R-05 das histórias, ainda em aberto.
    responsibilities:
      - "Rotas da tela Usuários"
      - "Correção do cadastro"
      - "Bloqueio e desbloqueio coordenados"
      - "Motivo da correção e do desbloqueio"
    depends_on:
      - component: AccountDirectory
        interaction: "listar e buscar"
        style: sync
      - component: UserRegistration
        interaction: "corrigir o cadastro"
        style: sync
      - component: AccountStanding
        interaction: "bloquear e desbloquear"
        style: sync
      - component: Bots
        interaction: "pausar os bots da conta ao desbloquear"
        style: sync
      - component: RequestDeduplication
        interaction: "não repetir a mesma ação"
        style: sync
    dependents:
      - component: AdminWebApp
        interaction: "listar, corrigir, bloquear e desbloquear"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: AdminActionReason
        identifier: reasonId
        attributes: [accountId, action, reason, adminId, recordedAt]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "cada motivo é de uma ação sobre uma conta"
  - name: RiskControl
    summary: "Barreira obrigatória de toda ordem, PAPER e REAL (módulo existente)."
    behaviour: >
      Antes de aprovar uma compra, pergunta se os bots da conta podem comprar; se não, recusa com motivo próprio, nos dois modos. Vendas nunca passam por essa pergunta. Uma compra REAL aprovada antes do bloqueio é conferida de novo quando a execução assume a reserva.
    responsibilities:
      - "Recusa de compra de conta bloqueada ou com cadastro recusado"
    depends_on:
      - component: AccountStanding
        interaction: "os bots podem comprar?"
        style: sync
      - component: AuditTrail
        interaction: "registrar a recusa"
        style: event
    dependents:
      - component: RealExecution
        interaction: "aprovação e reserva"
        style: sync
      - component: Bots
        interaction: "avaliar cada ordem"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities: []
  - name: RealExecution
    summary: "Ordens REAL, assinatura da pessoa e \"vender tudo e sacar\" (módulo existente)."
    behaviour: >
      Confere a situação de novo antes de pedir a assinatura de uma compra ao serviço de assinatura e outra vez antes de enviá-la à rede. Uma compra assinada e ainda não enviada é cancelada, e a reserva é devolvida. No modo Assinada, aceitar uma compra exige conta ativa; a venda é aceita em qualquer situação. Uma ordem já enviada segue até o fim. Venda, fechamento de bot parado e saque seguem as travas atuais do REAL.
    responsibilities:
      - "Conferência antes de assinar e antes de enviar uma compra"
      - "Recusa da assinatura de compra pela pessoa"
    depends_on:
      - component: RiskControl
        interaction: "aprovação e reserva"
        style: sync
      - component: AccountStanding
        interaction: "os bots podem comprar? a pessoa pode assinar?"
        style: sync
      - component: AuditTrail
        interaction: "registrar a recusa"
        style: event
    dependents:
      - component: Bots
        interaction: "entregar a decisão REAL"
        style: sync
      - component: GuestWebApp
        interaction: "ordens, assinatura de venda e venda total"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
      - name: TxSigner
        kind: other
        purpose: "assinar as transações (não muda)"
    entities: []
  - name: Bots
    summary: "Ciclo e comandos dos bots (módulo existente)."
    behaviour: >
      O ciclo continua rodando com a conta bloqueada ou recusada: as saídas automáticas do simulado são avaliadas ali. Só a compra é recusada, pela barreira. No desbloqueio, todo bot ativo ou pausado da conta recebe o motivo "liberado pela administração", mesmo que já esteja pausado por outro. Assim, o fim da perda diária à meia-noite UTC não o reativa, e só a pessoa retoma. O motivo já existe, mas a transição é nova: hoje ele só nasce quando o kill switch é desligado. Bot em rascunho, validado, fechando ou encerrado não muda. O canal ao vivo do painel confere a situação da conta antes de cada envio e se fecha quando ela deixa de estar ativa.
    responsibilities:
      - "Pausa de todos os bots de uma conta"
      - "Fechamento do canal ao vivo de uma conta que deixa de estar ativa"
      - "Leitura dos próprios bots e posições no modo só saídas"
    depends_on:
      - component: AccountStanding
        interaction: "conferir a situação antes de cada envio do canal ao vivo"
        style: sync
      - component: RiskControl
        interaction: "avaliar cada ordem"
        style: sync
      - component: RealExecution
        interaction: "entregar a decisão REAL"
        style: sync
      - component: AuditTrail
        interaction: "registrar a pausa"
        style: event
    dependents:
      - component: UserAdministration
        interaction: "pausar os bots da conta ao desbloquear"
        style: sync
      - component: GuestWebApp
        interaction: "ver e encerrar bots"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: Bot
        identifier: botId
        attributes: [accountId, market, state, pauseReasons]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "cada bot é de uma conta"
  - name: Privacy
    summary: "Exclusão, cópia dos dados e prazos (módulo existente)."
    behaviour: >
      A exclusão apaga, na transação de hoje, o cadastro com a marca do CPF, a recusa, o bloqueio e o e-mail que ainda estiver no convite. Também tira o cadastro das cópias de dados já guardadas nos pedidos da pessoa e apaga o texto livre desses pedidos (o que ela escreveu, a resposta e o motivo da recusa). Ficam só o tipo, a situação e as datas, como prova do atendimento. Nada impede a volta com um convite novo. A cópia traz o cadastro com o CPF mascarado, ou diz que não há cadastro. O catálogo de prazos ganha as linhas do cadastro e do e-mail do convite, iguais às da v6.
    responsibilities:
      - "Exclusão do cadastro, das cópias guardadas e do texto dos pedidos"
      - "Cópia com o cadastro"
      - "Linhas novas do catálogo de prazos"
    depends_on:
      - component: UserRegistration
        interaction: "apagar e copiar o cadastro"
        style: sync
      - component: AccountStanding
        interaction: "apagar o bloqueio"
        style: sync
      - component: GuestEntry
        interaction: "anonimizar a conta e o convite"
        style: sync
      - component: AuditTrail
        interaction: "registrar a exclusão"
        style: event
    dependents:
      - component: GuestWebApp
        interaction: "pedidos sobre os dados"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: DataSubjectRequest
        identifier: requestId
        attributes: [accountId, type, status, details, response, refusalReason, accessCopy]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "cada pedido é de uma conta"
  - name: RequestDeduplication
    summary: "Registro que impede a mesma requisição de valer duas vezes (parte existente do `identity`)."
    behaviour: >
      Nas rotas que recebem dados do cadastro (entrada, cadastro próprio e correção do admin), a marca do corpo passa a ser calculada com uma chave, porque um resumo simples permite adivinhar o CPF. A resposta guardada por 24 horas nunca leva dado do cadastro nem o e-mail do convite, inclusive na emissão e na revogação de convites e na emissão pela lista de espera.
    responsibilities:
      - "Marca do corpo que não permite adivinhar os dados"
      - "Resposta guardada sem dado pessoal"
    depends_on: []
    dependents:
      - component: UserRegistration
        interaction: "não repetir a mesma gravação"
        style: sync
      - component: GuestEntry
        interaction: "não repetir a entrada nem a emissão"
        style: sync
      - component: Waitlist
        interaction: "não repetir a emissão"
        style: sync
      - component: UserAdministration
        interaction: "não repetir a mesma ação"
        style: sync
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: IdempotencyRecord
        identifier: idempotencyKey
        attributes: [accountId, route, bodyMark, storedResponse, createdAt]
        references:
          - entity: Account
            owned_by: GuestEntry
            relationship: "o registro de uma pessoa com conta"
  - name: AuditTrail
    summary: "Trilha de auditoria (módulo existente)."
    behaviour: >
      Ganha as ações de cadastro concluído, mudado e recusado, bloqueio e desbloqueio. O validador passa a recusar um evento que leve CPF, e-mail, nome ou data de nascimento; os eventos levam só códigos e nomes de campos.
    responsibilities:
      - "Ações novas"
      - "Recusa de dado pessoal num evento"
    depends_on: []
    dependents:
      - component: UserRegistration
        interaction: "registrar quem mudou, quando e quais campos"
        style: event
      - component: AccountStanding
        interaction: "registrar bloqueio e desbloqueio"
        style: event
      - component: GuestEntry
        interaction: "registrar entrada e recusas pelo código do motivo"
        style: event
      - component: Waitlist
        interaction: "registrar a emissão"
        style: event
      - component: RiskControl
        interaction: "registrar a recusa"
        style: event
      - component: RealExecution
        interaction: "registrar a recusa"
        style: event
      - component: Bots
        interaction: "registrar a pausa"
        style: event
      - component: Privacy
        interaction: "registrar a exclusão"
        style: event
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: "guardar os próprios dados"
    entities:
      - name: AuditEvent
        identifier: eventId
        attributes: [action, actorId, subjectId, occurredAt, details]
  - name: GuestWebApp
    summary: "App do convidado (`apps/web`)."
    behaviour: >
      O que a pessoa digita fica só na memória da página. Uma escolha única de tela por situação leva a completar o cadastro, cadastro recusado ou conta bloqueada, sem repetir a regra do servidor: a tela mostra, o servidor decide. No modo só saídas, bots, saque, ordens e Conta usam as mesmas telas com menos partes.
    responsibilities:
      - "Formulário do cadastro na entrada e para quem já tem conta"
      - "Telas de situação e modo só saídas"
      - "Seu cadastro na Conta"
    depends_on:
      - component: GuestEntry
        interaction: "convite, conferência e entrada"
        style: sync
      - component: UserRegistration
        interaction: "ler, completar e mudar o próprio cadastro"
        style: sync
      - component: AccountStanding
        interaction: "ler a própria situação"
        style: sync
      - component: Bots
        interaction: "ver e encerrar bots"
        style: sync
      - component: RealExecution
        interaction: "ordens, assinatura de venda e venda total"
        style: sync
      - component: Privacy
        interaction: "pedidos sobre os dados"
        style: sync
    dependents: []
    entities: []
  - name: AdminWebApp
    summary: "App do administrador (`apps/admin`)."
    behaviour: >
      Ganha a tela Usuários, com lista, busca, correção, bloqueio e desbloqueio, e o e-mail nos convites. O CPF já chega mascarado. O termo da busca não vai para o endereço da página.
    responsibilities:
      - "Tela Usuários"
      - "E-mail na emissão e na lista de convites"
    depends_on:
      - component: UserAdministration
        interaction: "listar, corrigir, bloquear e desbloquear"
        style: sync
      - component: GuestEntry
        interaction: "emitir e listar convites"
        style: sync
      - component: Waitlist
        interaction: "emitir a partir de um pedido"
        style: sync
    dependents: []
    entities: []
```

## Component Diagram

```mermaid
flowchart LR
  CpfProtection["CpfProtection"]
  UserRegistration["UserRegistration"]
  AccountStanding["AccountStanding"]
  AccountAccessGate["AccountAccessGate"]
  AccountDirectory["AccountDirectory"]
  GuestEntry["GuestEntry"]
  LegalTexts["LegalTexts"]
  Waitlist["Waitlist"]
  UserAdministration["UserAdministration"]
  RiskControl["RiskControl"]
  RealExecution["RealExecution"]
  Bots["Bots"]
  Privacy["Privacy"]
  RequestDeduplication["RequestDeduplication"]
  AuditTrail["AuditTrail"]
  GuestWebApp["GuestWebApp"]
  AdminWebApp["AdminWebApp"]
  UserRegistration -->|"não repetir a mesma gravação"| RequestDeduplication
  UserRegistration -->|"cifrar, comparar e mascarar o CPF"| CpfProtection
  UserRegistration -->|"conferir na subida se a política vigente é a v6 ou mais nova"| LegalTexts
  UserRegistration -->|"registrar quem mudou, quando e quais campos"| AuditTrail
  AccountStanding -->|"saber se há cadastro, recusa ou pendência"| UserRegistration
  AccountStanding -->|"registrar bloqueio e desbloqueio"| AuditTrail
  AccountAccessGate -->|"ler a situação a cada requisição"| AccountStanding
  AccountDirectory -->|"conta, carteira e data de entrada"| GuestEntry
  AccountDirectory -->|"dados do cadastro com CPF mascarado"| UserRegistration
  AccountDirectory -->|"situação"| AccountStanding
  GuestEntry -->|"não repetir a entrada nem a emissão"| RequestDeduplication
  GuestEntry -->|"conferir e gravar o cadastro na mesma transação"| UserRegistration
  GuestEntry -->|"textos e versão aceitos"| LegalTexts
  GuestEntry -->|"registrar entrada e recusas pelo código do motivo"| AuditTrail
  Waitlist -->|"emitir o convite para o e-mail"| GuestEntry
  Waitlist -->|"não repetir a emissão"| RequestDeduplication
  Waitlist -->|"registrar a emissão"| AuditTrail
  UserAdministration -->|"listar e buscar"| AccountDirectory
  UserAdministration -->|"corrigir o cadastro"| UserRegistration
  UserAdministration -->|"bloquear e desbloquear"| AccountStanding
  UserAdministration -->|"pausar os bots da conta ao desbloquear"| Bots
  UserAdministration -->|"não repetir a mesma ação"| RequestDeduplication
  RiskControl -->|"os bots podem comprar"| AccountStanding
  RiskControl -->|"registrar a recusa"| AuditTrail
  RealExecution -->|"aprovação e reserva"| RiskControl
  RealExecution -->|"os bots podem comprar a pessoa pode assinar"| AccountStanding
  RealExecution -->|"registrar a recusa"| AuditTrail
  Bots -->|"conferir a situação antes de cada envio do canal ao vivo"| AccountStanding
  Bots -->|"avaliar cada ordem"| RiskControl
  Bots -->|"entregar a decisão REAL"| RealExecution
  Bots -->|"registrar a pausa"| AuditTrail
  Privacy -->|"apagar e copiar o cadastro"| UserRegistration
  Privacy -->|"apagar o bloqueio"| AccountStanding
  Privacy -->|"anonimizar a conta e o convite"| GuestEntry
  Privacy -->|"registrar a exclusão"| AuditTrail
  GuestWebApp -->|"convite, conferência e entrada"| GuestEntry
  GuestWebApp -->|"ler, completar e mudar o próprio cadastro"| UserRegistration
  GuestWebApp -->|"ler a própria situação"| AccountStanding
  GuestWebApp -->|"ver e encerrar bots"| Bots
  GuestWebApp -->|"ordens, assinatura de venda e venda total"| RealExecution
  GuestWebApp -->|"pedidos sobre os dados"| Privacy
  AdminWebApp -->|"listar, corrigir, bloquear e desbloquear"| UserAdministration
  AdminWebApp -->|"emitir e listar convites"| GuestEntry
  AdminWebApp -->|"emitir a partir de um pedido"| Waitlist
```

Texto alternativo: os dois apps chamam a API. A entrada pelo convite grava o cadastro na mesma transação da conta. A situação da conta lê o cadastro e o bloqueio e responde à trava das rotas, à barreira de ordens e à execução REAL. A administração coordena o bloqueio e pausa os bots no desbloqueio. A privacidade apaga e copia o cadastro. O registro contra envio repetido atende as escritas da entrada, do cadastro, da lista de espera e do admin.

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| CpfProtection | Cifra o CPF, calcula a marca que acha um CPF repetido e devolve o texto mascarado. | nenhum | UserRegistration | nenhum |
| UserRegistration | Dono dos dados do cadastro, das suas regras e da chave que liga o cadastro. | RequestDeduplication, CpfProtection, LegalTexts, AuditTrail | AccountStanding, AccountDirectory, GuestEntry, UserAdministration, Privacy, GuestWebApp | Registration, RegistrationRefusal |
| AccountStanding | Diz a situação da conta e o que ela permite; dono do bloqueio. | UserRegistration, AuditTrail | AccountAccessGate, AccountDirectory, UserAdministration, RiskControl, RealExecution, Bots, Privacy, GuestWebApp | AccountBlock |
| AccountAccessGate | Trava das rotas do convidado por situação da conta. | AccountStanding | nenhum | nenhum |
| AccountDirectory | Leitura da lista de usuários para o admin. | GuestEntry, UserRegistration, AccountStanding | UserAdministration | nenhum |
| GuestEntry | Convite, criação da conta e login (parte existente do `identity`). | RequestDeduplication, UserRegistration, LegalTexts, AuditTrail | AccountDirectory, Waitlist, Privacy, GuestWebApp, AdminWebApp | Invite, Account |
| LegalTexts | Versões dos textos legais, versão vigente e aceite (parte existente do `identity`). | nenhum | UserRegistration, GuestEntry | TermsAcceptance |
| Waitlist | Pedidos de convite feitos no site (módulo existente). | GuestEntry, RequestDeduplication, AuditTrail | AdminWebApp | WaitlistRequest |
| UserAdministration | Ações do admin sobre usuários (no módulo existente `administration`). | AccountDirectory, UserRegistration, AccountStanding, Bots, RequestDeduplication | AdminWebApp | AdminActionReason |
| RiskControl | Barreira obrigatória de toda ordem, PAPER e REAL (módulo existente). | AccountStanding, AuditTrail | RealExecution, Bots | nenhum |
| RealExecution | Ordens REAL, assinatura da pessoa e "vender tudo e sacar" (módulo existente). | RiskControl, AccountStanding, AuditTrail | Bots, GuestWebApp | nenhum |
| Bots | Ciclo e comandos dos bots (módulo existente). | AccountStanding, RiskControl, RealExecution, AuditTrail | UserAdministration, GuestWebApp | Bot |
| Privacy | Exclusão, cópia dos dados e prazos (módulo existente). | UserRegistration, AccountStanding, GuestEntry, AuditTrail | GuestWebApp | DataSubjectRequest |
| RequestDeduplication | Registro que impede a mesma requisição de valer duas vezes (parte existente do `identity`). | nenhum | UserRegistration, GuestEntry, Waitlist, UserAdministration | IdempotencyRecord |
| AuditTrail | Trilha de auditoria (módulo existente). | nenhum | UserRegistration, AccountStanding, GuestEntry, Waitlist, RiskControl, RealExecution, Bots, Privacy | AuditEvent |
| GuestWebApp | App do convidado (`apps/web`). | GuestEntry, UserRegistration, AccountStanding, Bots, RealExecution, Privacy | nenhum | nenhum |
| AdminWebApp | App do administrador (`apps/admin`). | UserAdministration, GuestEntry, Waitlist | nenhum | nenhum |

`AccountAccessGate` não tem dependentes porque roda sozinha antes de cada rota do convidado.

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| Registration | UserRegistration | accountId | fullName, email, country, birthDate, cpfEncrypted, cpfKeyVersion, cpfFingerprint, version, createdAt, updatedAt | Account (GuestEntry) |
| RegistrationRefusal | UserRegistration | accountId | reasonCode, refusedAt | Account (GuestEntry) |
| AccountBlock | AccountStanding | accountId | reason, blockedBy, blockedAt | Account (GuestEntry) |
| Invite | GuestEntry | inviteId | codeDigest, tenantId, email, expiresAt, status, usedByAccountId | nenhum |
| Account | GuestEntry | accountId | tenantId, role, status, createdAt, walletAddress | nenhum |
| TermsAcceptance | LegalTexts | acceptanceId | accountId, version, acceptedAt | Account (GuestEntry) |
| WaitlistRequest | Waitlist | requestId | email, requestedAt | nenhum |
| AdminActionReason | UserAdministration | reasonId | accountId, action, reason, adminId, recordedAt | Account (GuestEntry) |
| Bot | Bots | botId | accountId, market, state, pauseReasons | Account (GuestEntry) |
| DataSubjectRequest | Privacy | requestId | accountId, type, status, details, response, refusalReason, accessCopy | Account (GuestEntry) |
| IdempotencyRecord | RequestDeduplication | idempotencyKey | accountId, route, bodyMark, storedResponse, createdAt | Account (GuestEntry) |
| AuditEvent | AuditTrail | eventId | action, actorId, subjectId, occurredAt, details | nenhum |

Só `Registration`, `RegistrationRefusal`, `AccountBlock` e `AdminActionReason` são novas. `Invite` ganha `email`. Das demais, a tabela mostra só os atributos que importam aqui.

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| CpfProtection | AWS Secrets Manager | other | entregar as duas chaves ao contêiner como variável de ambiente |
| UserRegistration | PostgreSQL | database | guardar os próprios dados |
| AccountStanding | PostgreSQL | database | guardar os próprios dados |
| AccountDirectory | PostgreSQL | database | consulta única com filtro e página |
| GuestEntry | PostgreSQL | database | guardar os próprios dados |
| LegalTexts | PostgreSQL | database | guardar os próprios dados |
| Waitlist | PostgreSQL | database | guardar os próprios dados |
| UserAdministration | PostgreSQL | database | guardar os próprios dados |
| RiskControl | PostgreSQL | database | guardar os próprios dados |
| RealExecution | PostgreSQL | database | guardar os próprios dados |
| RealExecution | TxSigner | other | assinar as transações (não muda) |
| Bots | PostgreSQL | database | guardar os próprios dados |
| Privacy | PostgreSQL | database | guardar os próprios dados |
| RequestDeduplication | PostgreSQL | database | guardar os próprios dados |
| AuditTrail | PostgreSQL | database | guardar os próprios dados |

## Rationale

| Component | Por que é um bloco separado |
|---|---|
| CpfProtection | Segurança própria: poucas linhas, as únicas com acesso às chaves e ao CPF inteiro. |
| UserRegistration | Dado, regra e ciclo de vida próprios; muda quando mudam os campos ou a lei. |
| AccountStanding | O bloqueio existe sem o cadastro (FR10.3), e cinco blocos precisam da mesma resposta. |
| AccountAccessGate | Regra de acesso à web, separada da regra de negócio; uma rota nova nasce recusada. |
| AccountDirectory | Leitura que cruza três donos; separada para nenhum deles depender dos outros. |
| GuestEntry | Já existe; continua dono da conta e do convite. |
| LegalTexts | Já existe; muda por aprovação jurídica, em ritmo próprio. |
| Waitlist | Já existe. |
| UserAdministration | É o único lugar que já pode falar com contas e bots sem criar dependência circular. |
| RiskControl | Já existe; nenhuma ordem passa fora dela. |
| RealExecution | Já existe; é o último ponto antes do dinheiro. |
| Bots | Já existe. |
| Privacy | Já existe. |
| RequestDeduplication | Já existe; é usado por todas as escritas. |
| AuditTrail | Já existe. |
| GuestWebApp | Interface própria, com ritmo de mudança próprio. |
| AdminWebApp | Interface própria, com outro público e outra origem. |

### Escolhas com mais de uma opção

| Escolha | Opções | Escolhida | Volta atrás? |
|---|---|---|---|
| Onde mora o cadastro | A: bloco próprio no `identity`. B: colunas da conta. C: módulo novo | A, porque a conta e o cadastro nascem na mesma transação, e uma tabela própria isola os dados pessoais | Difícil depois de haver dados |
| Como parar as compras | A: recusar na barreira. B: pausar os bots | A, porque a pausa pararia o stop e o alvo do simulado | Fácil |
| Situação da conta | A: resposta única. B: cada módulo calcula | A, para uma regra nova não ficar de fora em um deles | Fácil |
| Travas de rota | A: uma. B: duas | A, porque a conta bloqueada não passa pela trava do cadastro (FR7.6) | Fácil |

**Alternatives Rejected**: as opções não escolhidas estão explicadas em `decisions.md`.

### Dependência circular que já existe

Hoje `bots` chama `realexecution`, e `realexecution` confere a posse do bot por uma interface pública de `bots`. Este trabalho não muda isso, e o catálogo mostra só o primeiro sentido. Nenhum bloco novo cria ciclo.

### Pontos que ficam para as próximas etapas

- A leitura das posições no modo só saídas: liberar a rota de P&L ou criar uma só com token e quantidade (desenho dos contratos).
- R-03 a R-07 das histórias, cada um na parte que afeta. O R-04 já tem uma direção: o bloqueio funciona com o cadastro desligado (FR10.3), e `AccountDirectory` lista contas sem cadastro.
