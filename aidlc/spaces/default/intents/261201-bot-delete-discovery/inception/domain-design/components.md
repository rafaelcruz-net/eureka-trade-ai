# Componentes — Excluir bot e descoberta automática

Base: `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `codekb/eureka-trader-ai/architecture.md` e `component-inventory.md`, `inception/practices-discovery/team-practices.md` e `domain-design-questions.md` (Q1 a Q4).

O sistema já existe (monólito modular com fronteiras verificadas por ArchUnit). O catálogo lista só os componentes que este trabalho cria ou muda e os que eles chamam, com as dependências reais do código. Um componente é um módulo de código; banco, filas e serviços de terceiros são dependências externas.

```yaml
components:
  - name: Bots
    summary: Ciclo de vida dos bots, exclusão com desfazer, seleção e ciclo do worker
    behaviour: >
      Cria bots com seleção vazia (descoberta), filtros próprios ou tokens; grava o modo de seleção na criação.
      Exige o aceite do REAL na criação e em toda edição que deixe um bot REAL em descoberta. Exclui por marcação
      (BotDeletion, a única fonte da marca) só em DRAFT, VALIDATED ou STOPPED sem posição aberta (lê as posições PAPER
      no Ledger e as REAL no RealExecution); apaga de verdade só o DRAFT sem versão de limites e sem ordem. Desfazer
      apaga a marcação dentro da janela. Excluir, ativar, editar e iniciar ciclo do mesmo bot são mutuamente
      exclusivos por atualização condicional com a versão do bot: a primeira gravação vence, a API devolve 409 a quem
      perde e o ciclo que perde é pulado e registrado. Bot excluído não roda ciclo. Tenant sempre do contexto de
      autenticação; bot de outra conta responde 404, e a tentativa é auditada pela consulta de dono (só sim ou não),
      agora em bots.api e restrita por ArchUnit aos caminhos do 404. No ciclo, lê a versão vigente do filtro padrão
      e a lista de bloqueio do REAL e as passa ao Decision. Encerrar posições de bot parado: PAPER pelo fechamento do
      Ledger, REAL por ordens de venda do próprio bot no RealExecution.
    responsibilities:
      - Comandos excluir, apagar rascunho, desfazer, editar seleção e encerrar posições
      - Marcação de exclusão (BotDeletion) e aceite do REAL em descoberta
      - Leituras da lista e das contagens sem bots excluídos; 404 do bot excluído
      - Consulta de dono para os 404 auditados (bots.api), usada também pelo Pnl
      - Ciclo do worker com a versão do filtro e a lista de bloqueio
      - Interfaces de leitura para o Administration (bots por seleção e criação)
      - Implementação do diretório de bots do P&L com a marca de exclusão
    depends_on:
      - component: Decision
        interaction: pedir a seleção de tokens e a decisão de cada ciclo
        style: sync
      - component: Discovery
        interaction: ler a versão vigente do filtro padrão no ciclo e na tela do bot
        style: sync
      - component: RiskControl
        interaction: ler a lista de bloqueio do REAL no ciclo
        style: sync
      - component: Ledger
        interaction: ler posições PAPER e fechar as posições de um bot PAPER parado
        style: sync
      - component: RealExecution
        interaction: ler posições REAL do bot e pedir ordens de venda de encerramento
        style: sync
      - component: Audit
        interaction: registrar exclusão, apagamento, desfazer, recusas e divergência de conta
        style: sync
    dependents:
      - component: Pnl
        interaction: diretório de bots com a marca de excluído e consulta de dono no 404
      - component: RealExecution
        interaction: dono do bot REAL (RealBotOwnership), já existente
      - component: Administration
        interaction: contagem de bots afetados e dados de criação para as metas
      - component: WebApp
        interaction: rotas de bots, exclusão, desfazer, seleção e encerrar posições
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: bots, marcação de exclusão e aceites
    entities:
      - name: Bot
        identifier: botId
        attributes: [tenantId, market, state, selectionKind, createdAt, version]
      - name: BotDeletion
        identifier: botId
        attributes: [deletedAt, stateBeforeDeletion, undoDeadline, actor]
        references:
          - entity: Bot
            owned_by: Bots
            relationship: cada marcação pertence a um bot; é a única fonte da marca de exclusão
      - name: RealDiscoveryAcceptance
        identifier: acceptanceId
        attributes: [botId, tenantId, acceptedAt]
        references:
          - entity: Bot
            owned_by: Bots
            relationship: cada aceite pertence a um bot REAL
      - name: PositionCloseRequest
        identifier: requestId
        attributes: [botId, market, requestedAt]
        references:
          - entity: Bot
            owned_by: Bots
            relationship: cada pedido encerra as posições de um bot parado; a situação é calculada das ordens

  - name: Decision
    summary: Seleção de tokens por ciclo e decisão explicada (função pura)
    behaviour: >
      Recebe do ciclo a versão do filtro padrão e a lista de bloqueio. Com seleção vazia, aplica a versão; com
      filtros próprios, as regras do bot. Em descoberta, tira o token com unknown em qualquer um dos cinco campos ou
      sem avaliação de risco e, em bot REAL, o token da lista de bloqueio. Ordena por liquidez, no máximo 10, e
      acrescenta as posições abertas para avaliar saída sem compra nova. Grava o registro de seleção do ciclo junto da
      decisão, na transação do ciclo, e expurga depois de 30 dias.
    responsibilities:
      - Seleção da descoberta automática
      - Registro de seleção do ciclo e seu expurgo
    depends_on:
      - component: MarketData
        interaction: ler a listagem do scanner com os cinco campos
        style: sync
      - component: RiskAssessment
        interaction: ler a avaliação de risco dos tokens (já existente)
        style: sync
    dependents:
      - component: Bots
        interaction: seleção e decisão de cada ciclo
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: decisões e registros de seleção
    entities:
      - name: CycleSelectionRecord
        identifier: recordId
        attributes: [botId, cycleAt, filterKind, filterVersion, riskScoreMax, selectedMints]
        references:
          - entity: Bot
            owned_by: Bots
            relationship: cada registro pertence a um ciclo de um bot
          - entity: DefaultFilterVersion
            owned_by: Discovery
            relationship: o registro cita a versão do filtro padrão usada, quando houver

  - name: Discovery
    summary: Filtro padrão da descoberta, versionado
    behaviour: >
      Guarda versões imutáveis do filtro padrão (cinco campos em decimal exato); a versão 1 nasce com os valores
      decididos. Cria versão nova só acima dos mínimos fixos, com o limite de risco como número copiado do conjunto
      de pesos vigente na criação, e só se a versão base ainda for a vigente (senão, conflito). Audita cada versão.
      Não tem rota própria: a rota de administração é do Administration.
    responsibilities:
      - Versões do filtro padrão e versão vigente
      - Validação dos mínimos e conflito de versão
    depends_on:
      - component: RiskAssessment
        interaction: ler o limite da faixa MÉDIA do conjunto de pesos vigente
        style: sync
      - component: Audit
        interaction: registrar cada versão nova
        style: sync
    dependents:
      - component: Bots
        interaction: versão vigente para o ciclo e a tela do bot
      - component: Administration
        interaction: criar versão e ler o histórico
      - component: WebApp
        interaction: mostrar o filtro padrão no assistente
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: versões do filtro padrão
    entities:
      - name: DefaultFilterVersion
        identifier: version
        attributes: [liquidityMin, volume24hMin, holdersMin, ageMinutesMin, riskScoreMax, riskWeightSetVersion, createdBy, createdAt]

  - name: Administration
    summary: Rotas do administrador (existente), com o filtro padrão e as metas do beta
    behaviour: >
      Rota do filtro padrão: só o papel ADMIN; ao salvar, recalcula no servidor a contagem de bots PAPER e REAL que
      usam o filtro padrão (pelo Bots) e cria a versão (pelo Discovery). Se a mudança afrouxa algum campo e a
      contagem confirmada difere da recalculada, responde 409 com a contagem nova. Consulta das metas do beta a
      partir do modo de seleção na criação (Bots), do primeiro login (Identity) e da primeira ordem PAPER (Ledger).
    responsibilities:
      - Rota de administração do filtro padrão com a confirmação ao afrouxar
      - Consulta das metas do beta
    depends_on:
      - component: Discovery
        interaction: criar versão e ler o histórico
        style: sync
      - component: Bots
        interaction: contar bots afetados e ler dados de criação
        style: sync
      - component: Identity
        interaction: ler o primeiro login da conta
        style: sync
      - component: Ledger
        interaction: ler a primeira ordem PAPER do bot
        style: sync
      - component: Audit
        interaction: registrar a confirmação de afrouxamento
        style: sync
    dependents:
      - component: AdminApp
        interaction: rotas de administração
    external_dependencies: []
    entities: []

  - name: Identity
    summary: Contas e sessões (existente)
    behaviour: >
      Expõe o horário do primeiro login de uma conta, em UTC.
    responsibilities:
      - Leitura do primeiro login
    depends_on: []
    dependents:
      - component: Administration
        interaction: metas do beta
    external_dependencies: []
    entities: []

  - name: MarketData
    summary: Listagem do scanner com fonte, horário e unknown (existente, sem mudança de regra)
    behaviour: >
      Entrega por token os cinco campos com fonte e horário; campo ausente é unknown, nunca zero.
    responsibilities:
      - Listagem do scanner para a seleção
    depends_on: []
    dependents:
      - component: Decision
        interaction: listagem para a seleção
    external_dependencies:
      - name: CoinGecko
        kind: third-party-api
        purpose: fonte real de mercado na mainnet
    entities: []

  - name: RiskControl
    summary: Barreira de ordens e lista de bloqueio do REAL (existente)
    behaviour: >
      Sem regra nova: a consulta da lista de bloqueio já existe e passa a ser lida pelo ciclo; a barreira de saída
      continua valendo para as vendas de encerramento.
    responsibilities:
      - Lista de bloqueio do REAL
      - Barreira de saída
    depends_on: []
    dependents:
      - component: Bots
        interaction: lista de bloqueio no ciclo
      - component: RealExecution
        interaction: barreira das vendas de encerramento
    external_dependencies: []
    entities: []

  - name: RiskAssessment
    summary: Pontuação de risco e conjuntos de pesos (existente)
    behaviour: >
      Expõe a avaliação por token e o limite da faixa MÉDIA do conjunto de pesos vigente.
    responsibilities:
      - Avaliação de risco e limite da faixa MÉDIA
    depends_on: []
    dependents:
      - component: Decision
        interaction: avaliação de risco dos tokens
      - component: Discovery
        interaction: limite de risco da versão nova
    external_dependencies: []
    entities: []

  - name: Ledger
    summary: Execução, posições e fechamento PAPER (existente)
    behaviour: >
      Expõe as posições PAPER de um bot e fecha as posições de um bot PAPER parado pelo fechamento existente, com
      idempotência e append-only; expõe a primeira ordem PAPER de um bot.
    responsibilities:
      - Posições PAPER e fechamento pedido pela pessoa
      - Primeira ordem PAPER de um bot
    depends_on: []
    dependents:
      - component: Bots
        interaction: posições e encerramento PAPER
      - component: Administration
        interaction: primeira ordem PAPER
    external_dependencies: []
    entities: []

  - name: RealExecution
    summary: Ordens REAL (existente), com origem nova de encerramento pedido pela pessoa
    behaviour: >
      Cria uma ordem de venda por posição (mint) do bot, com origem CLOSE_REQUEST, o requestId do pedido e a chave de
      idempotência derivada de requestId e mint: repetir o pedido, reprocessar ou repetir depois de ordem ambígua
      nunca gera segunda transação. Confere o dono do bot pelo RealBotOwnership. Passa pela barreira de saída e pela
      política atual do TxSigner, sem mudança nela: a venda é uma troca de token por SOL que fica na carteira do bot.
      Permitida com o kill switch acionado e sem a liberação vigente; exige as flags do REAL ligadas (com o REAL
      desligado, nenhum caminho assina, e a saída do usuário é o saque). Falhas de RPC ou da Jupiter repetem com a
      mesma chave; depois das tentativas, a posição fica "sem rota de venda".
    responsibilities:
      - Ordens de venda de encerramento de um bot REAL
      - Leitura das posições REAL de um bot
    depends_on:
      - component: Bots
        interaction: conferir o dono do bot REAL (RealBotOwnership, já existente)
        style: sync
      - component: RiskControl
        interaction: barreira de saída
        style: sync
      - component: Audit
        interaction: registrar o pedido e o resultado
        style: sync
    dependents:
      - component: Bots
        interaction: posições REAL e encerramento
    external_dependencies:
      - name: TxSigner
        kind: other
        purpose: assinatura das vendas dentro da política de conteúdo atual
      - name: Jupiter
        kind: third-party-api
        purpose: cotação e troca
    entities:
      - name: RealOrder
        identifier: orderId
        attributes: [botId, origin, closeRequestId, mint, state, idempotencyKey]
        references:
          - entity: Bot
            owned_by: Bots
            relationship: a ordem de encerramento pertence a um bot
          - entity: PositionCloseRequest
            owned_by: Bots
            relationship: cada ordem de encerramento pertence a um pedido; a situação do pedido é calculada das ordens

  - name: Pnl
    summary: P&L por bot e por modo (existente)
    behaviour: >
      Mostra o bot excluído com a marca e a data da exclusão, sem link; bot excluído sem ordem não aparece; os modos
      nunca são somados. O 404 auditado passa a usar a consulta de dono de bots.api.
    responsibilities:
      - Linha "Excluído" no P&L do modo
    depends_on:
      - component: Bots
        interaction: diretório de bots com a marca de exclusão e consulta de dono
        style: sync
    dependents:
      - component: WebApp
        interaction: P&L por modo
    external_dependencies: []
    entities: []

  - name: Audit
    summary: Registro de auditoria (existente)
    behaviour: >
      Grava os eventos novos de exclusão, desfazer, recusa, divergência de conta, versão do filtro, afrouxamento
      confirmado e encerramento.
    responsibilities:
      - Eventos de auditoria deste trabalho
    depends_on: []
    dependents:
      - component: Bots
        interaction: eventos de bots
      - component: Discovery
        interaction: eventos do filtro padrão
      - component: Administration
        interaction: afrouxamento confirmado
      - component: RealExecution
        interaction: eventos de encerramento
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: eventos de auditoria
    entities:
      - name: AuditEvent
        identifier: eventId
        attributes: [type, tenantId, actor, at, details]

  - name: WebApp
    summary: App web do usuário (apps/web)
    behaviour: >
      Assistente com descoberta por padrão, editor de filtros, confirmação do REAL, tela do bot, editar seleção,
      diálogos de exclusão, aviso Desfazer, encerrar posições, P&L e tela de bot não encontrado; tipos gerados do
      contrato.
    responsibilities:
      - Telas M1 a M8, M10 e M11
    depends_on:
      - component: Bots
        interaction: bots, exclusão, desfazer, seleção e encerrar posições
        style: sync
      - component: Discovery
        interaction: filtro padrão vigente
        style: sync
      - component: Pnl
        interaction: P&L por modo
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: AdminApp
    summary: App de administração (apps/admin)
    behaviour: >
      Tela do filtro padrão com mínimos, confirmação ao afrouxar com a contagem vinda do servidor, histórico e
      consulta das metas do beta.
    responsibilities:
      - Tela M9 e consulta das metas
    depends_on:
      - component: Administration
        interaction: filtro padrão e metas
        style: sync
    dependents: []
    external_dependencies: []
    entities: []
```

## Component Diagram

```mermaid
graph TD
  WebApp -->|bots, exclusão, seleção| Bots
  WebApp -->|filtro vigente| Discovery
  WebApp -->|P&L| Pnl
  AdminApp -->|filtro e metas| Administration
  Administration -->|versões| Discovery
  Administration -->|afetados e criação| Bots
  Administration -->|primeiro login| Identity
  Administration -->|primeira ordem| Ledger
  Administration -->|eventos| Audit
  Pnl -->|diretório e dono| Bots
  Bots -->|seleção e decisão| Decision
  Bots -->|versão vigente| Discovery
  Bots -->|lista de bloqueio| RiskControl
  Bots -->|posições e fechamento PAPER| Ledger
  Bots -->|posições e vendas REAL| RealExecution
  Bots -->|eventos| Audit
  RealExecution -->|dono do bot| Bots
  RealExecution -->|barreira de saída| RiskControl
  RealExecution -->|eventos| Audit
  Decision -->|listagem| MarketData
  Decision -->|avaliação| RiskAssessment
  Discovery -->|faixa MÉDIA| RiskAssessment
  Discovery -->|eventos| Audit
```

Texto alternativo: o app web chama Bots, Discovery e Pnl; o app admin chama só o Administration, que chama Discovery, Bots, Identity, Ledger e Audit. Pnl lê o diretório e a consulta de dono do Bots. Bots chama Decision, Discovery, RiskControl, Ledger, RealExecution e Audit. Decision chama MarketData e RiskAssessment, e Discovery chama RiskAssessment e Audit. Há um ciclo deliberado entre Bots e RealExecution, só por interfaces (ver Rationale).

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| Bots | ciclo de vida, exclusão, seleção, ciclo | Decision, Discovery, RiskControl, Ledger, RealExecution, Audit | Pnl, RealExecution, Administration, WebApp | Bot, BotDeletion, RealDiscoveryAcceptance, PositionCloseRequest |
| Decision | seleção da descoberta e registro do ciclo | MarketData, RiskAssessment | Bots | CycleSelectionRecord |
| Discovery (novo) | filtro padrão versionado | RiskAssessment, Audit | Bots, Administration, WebApp | DefaultFilterVersion |
| Administration | rota do filtro e metas do beta | Discovery, Bots, Identity, Ledger, Audit | AdminApp | — |
| Identity | primeiro login | — | Administration | — |
| MarketData | listagem do scanner | — | Decision | — |
| RiskControl | lista de bloqueio e barreira | — | Bots, RealExecution | — |
| RiskAssessment | avaliação e faixa MÉDIA | — | Decision, Discovery | — |
| Ledger | posições e fechamento PAPER | — | Bots, Administration | — |
| RealExecution | vendas de encerramento REAL | Bots, RiskControl, Audit | Bots | RealOrder |
| Pnl | linha "Excluído" | Bots | WebApp | — |
| Audit | eventos | — | Bots, Discovery, Administration, RealExecution | AuditEvent |
| WebApp | telas do usuário | Bots, Discovery, Pnl | — | — |
| AdminApp | telas do admin | Administration | — | — |

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| Bot | Bots | botId | tenantId, market, state, selectionKind, createdAt, version | — |
| BotDeletion | Bots | botId | deletedAt, stateBeforeDeletion, undoDeadline, actor | Bot |
| RealDiscoveryAcceptance | Bots | acceptanceId | botId, tenantId, acceptedAt | Bot |
| PositionCloseRequest | Bots | requestId | botId, market, requestedAt | Bot |
| CycleSelectionRecord | Decision | recordId | botId, cycleAt, filterKind, filterVersion, riskScoreMax, selectedMints | Bot, DefaultFilterVersion |
| DefaultFilterVersion | Discovery | version | liquidityMin, volume24hMin, holdersMin, ageMinutesMin, riskScoreMax, riskWeightSetVersion, createdBy, createdAt | — |
| RealOrder | RealExecution | orderId | botId, origin, closeRequestId, mint, state, idempotencyKey | Bot, PositionCloseRequest |
| AuditEvent | Audit | eventId | type, tenantId, actor, at, details | — |

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| Bots | PostgreSQL | database | bots, marcação e aceites |
| Decision | PostgreSQL | database | decisões e registros de seleção |
| Discovery | PostgreSQL | database | versões do filtro |
| MarketData | CoinGecko | third-party-api | fonte real de mercado |
| RealExecution | TxSigner | other | assinatura dentro da política atual |
| RealExecution | Jupiter | third-party-api | cotação e troca |
| Audit | PostgreSQL | database | eventos |

## Rationale

| Component | Por que é um bloco separado |
|---|---|
| Bots | dono do ciclo de vida e da exclusão; a marcação fica com o dono do bot, numa única tabela (ADR-002) |
| Decision | lógica pura de seleção, testada antes do código; recebe por parâmetro tudo o que vem de fora (ADR-005) |
| Discovery | dado próprio (versões) e regra própria (mínimos, conflito); sem rota, para não depender do Bots (ADR-001, ADR-005) |
| Administration | já concentra o que é do administrador; orquestra filtro e contagem no servidor e as metas (ADR-005, ADR-007) |
| RealExecution | dono das ordens REAL; a origem nova mantém idempotência e a política atual do TxSigner (ADR-004) |
| Pnl, Ledger, RiskControl, RiskAssessment, MarketData, Identity, Audit | existentes; recebem só extensões pequenas na interface pública |
| WebApp, AdminApp | interfaces de usuário separadas por público, como hoje |

**Ciclo deliberado:** Bots e RealExecution se chamam só por interfaces públicas (`bots.api.RealBotOwnership`, já existente, e a porta de encerramento e de posições do `realexecution.api`). As duas direções são leituras ou comandos sem retorno de chamada; a regra ArchUnit continua proibindo acesso a domínio e infraestrutura do outro módulo (ADR-004).

**Alternatives Rejected:** filtro padrão dentro do `decision` ou da `administration` (ADR-001); estado `DELETED` na máquina de estados (ADR-002); registro do ciclo no `bots` (ADR-003); liquidação da carteira inteira para encerrar posições (ADR-004); `Discovery` chamando `Bots` para contar afetados (ADR-005); metas do beta no `bots` (ADR-007).

## Assumptions & Open Questions

- A seleção já acrescenta as posições abertas para avaliar saída (`TokenSelectionResolver`), o que cobre o FR2.8 sem bloco novo. [assumption]
- O que o usuário faz com uma posição "sem rota de venda" (que impede excluir o bot) é decidido no Functional Design. [assumption]
