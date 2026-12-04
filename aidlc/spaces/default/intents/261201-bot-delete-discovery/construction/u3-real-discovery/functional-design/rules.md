# Regras de Negócio — U3 u3-real-discovery

Base: `inception/requirements-analysis/requirements.md` (FR1.5, FR2.1 a FR2.5, FR5, NFR3, NFR5), `inception/user-stories/stories.md` (US4.1, US4.2), `inception/contract-design/contract-summary.md` (C1, C3), `inception/refined-mockups/` (M3, M10) e `functional-design-questions.md` (Q1 a Q4).

```yaml
rules:
  - id: BR1.1
    statement: A validação de um rascunho REAL em descoberta exige o aceite; é ela que conclui a criação.
    category: validation
    applies_to: PUT /api/v1/bots/{botId}/draft, etapa 3 (validação)
    trigger: validar um rascunho com market = REAL e seleção DISCOVERY
    logic: SE os parâmetros e a seleção do rascunho são válidos (as violações atuais vêm antes) E realDiscoveryAccepted não é true ENTÃO recusar sem mudar o rascunho; SENÃO validar como hoje (DRAFT para VALIDATED, registro da criação) e gravar o aceite com origin WIZARD_VALIDATE (BR1.3)
    violation: 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED, auditado (BR1.8)
    source: FR5.2, AC4.1.2, C3
  - id: BR1.2
    statement: Toda gravação pela edição da seleção que deixa um bot REAL em descoberta exige o aceite, mesmo que o bot já estivesse em descoberta.
    category: validation
    applies_to: PUT /api/v1/bots/{botId}/selection
    trigger: edição da seleção de bot REAL com kind DISCOVERY (declarado ou derivado)
    logic: SE realDiscoveryAccepted não é true ENTÃO recusar sem mudar o bot; SENÃO gravar a seleção (quando mudou) e o aceite na mesma transação (Q2, BR1.4)
    violation: 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED, auditado (BR1.8)
    source: FR5.3, AC4.1.3, AC4.1.4, Q2
  - id: BR1.3
    statement: Cada aceite vira um registro novo com o horário, a pessoa e a origem.
    category: policy
    applies_to: RealDiscoveryAcceptance
    trigger: validação aceita pela BR1.1 ou edição aceita pela BR1.2
    logic: gravar acceptanceId, botId, tenantId e userId do contexto de autenticação, acceptedAt do relógio injetável em UTC e origin, na transação do comando; um rollback não deixa registro; a resposta repetida pela mesma Idempotency-Key não grava de novo; validar de novo um bot já VALIDATED devolve o bot sem novo aceite, como hoje
    violation: não se aplica
    source: FR5.2, AC4.1.5
  - id: BR1.4
    statement: Salvar de novo a descoberta sem mudar a seleção grava só o aceite.
    category: policy
    applies_to: PUT /api/v1/bots/{botId}/selection
    trigger: bot REAL já em DISCOVERY, edição com DISCOVERY e o aceite
    logic: a versão enviada continua conferida (409 BOT_CONFLICT se diferente); a seleção não é regravada e a versão do bot não muda; o aceite é gravado com origin EDIT_SELECTION e auditado; a resposta é 200 com o bot como está. O atalho atual de seleção igual deixa de pular a gravação do aceite nesse caso
    violation: não se aplica
    source: Q2
  - id: BR1.5
    statement: O aceite é append-only.
    category: constraint
    applies_to: RealDiscoveryAcceptance
    trigger: qualquer escrita depois da gravação
    logic: nenhum caminho altera um aceite; sair da descoberta não apaga os aceites anteriores; o registro só sai pela cascata do apagamento de verdade do bot (U2 BR1.3)
    violation: não se aplica (não existe rota de alteração)
    source: FR5.2, Q2
  - id: BR1.6
    statement: O campo realDiscoveryAccepted só vale para bot REAL em descoberta, e no rascunho só na etapa 3.
    category: validation
    applies_to: PUT /api/v1/bots/{botId}/draft, PUT /api/v1/bots/{botId}/selection
    trigger: corpo com realDiscoveryAccepted em bot PAPER, em seleção CUSTOM_RULES ou TOKENS, ou nas etapas 1, 2 e 4 do rascunho
    logic: SE market = PAPER OU kind ≠ DISCOVERY OU etapa ≠ 3 ENTÃO ignorar o campo e não gravar aceite; ausente ou false conta como não aceito
    violation: não se aplica
    source: C3
  - id: BR1.7
    statement: A recusa da U1 para bot REAL em descoberta deixa de existir; o rascunho pode guardar a descoberta.
    category: constraint
    applies_to: SelectionValidator, etapa 1 do rascunho, validação de rascunho REAL
    trigger: bot REAL com seleção DISCOVERY
    logic: a seleção DISCOVERY de bot REAL passa a ser válida; a etapa 1 do rascunho a grava sem aceite, porque um rascunho não roda ciclo nem pode ser ativado; a exigência fica na validação (BR1.1) e na edição (BR1.2); editar um bot VALIDATED pelo assistente o devolve a DRAFT, como hoje, e a nova validação pede o aceite de novo
    violation: não se aplica
    source: FR1.5, FR5.2, unit-of-work U3 (fronteira com a U1)
  - id: BR1.8
    statement: A recusa por falta do aceite é auditada; o aceite também.
    category: policy
    applies_to: BR1.1, BR1.2, BR1.9
    trigger: recusa ou gravação do aceite
    logic: o aceite gera o evento REAL_DISCOVERY_ACCEPTED na transação do comando; a recusa gera REAL_DISCOVERY_ACCEPTANCE_MISSING depois do rollback, como as recusas atuais do REAL; os eventos levam só ids, a origem e o instante
    violation: falha da auditoria da recusa responde 503 e nada é gravado
    source: team.md (erros de domínio auditados), NFR3
  - id: BR1.9
    statement: Um bot REAL em descoberta sem aceite não é ativado.
    category: constraint
    applies_to: POST /api/v1/bots/{botId}/commands/start (ativar a partir de VALIDATED) e resume
    trigger: ativar um bot REAL com seleção DISCOVERY
    logic: SE o bot não tem nenhum RealDiscoveryAcceptance ENTÃO recusar; SENÃO seguir com as regras atuais do REAL. É uma defesa da invariante, já que BR1.1 e BR1.2 impedem o caso
    violation: 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED, auditado (BR1.8)
    source: FR5.2
  - id: BR1.10
    statement: A Idempotency-Key cobre o aceite.
    category: validation
    applies_to: PUT /api/v1/bots/{botId}/draft, PUT /api/v1/bots/{botId}/selection
    trigger: repetição com a mesma Idempotency-Key
    logic: o campo vive em DraftInput e em RawSelection; quando a BR1.6 o ignora, ele é normalizado para false antes do conteúdo comparado pela idempotência, então mandar ou não o campo irrelevante não muda a comparação; o conteúdo comparado inclui o valor normalizado; mesma chave com o mesmo conteúdo devolve a resposta gravada sem novo aceite; mesma chave com conteúdo diferente segue o conflito atual
    violation: o erro atual de conflito de idempotência
    source: FR2.4, team.md (deduplicação por chave de idempotência)

  - id: BR2.1
    statement: O ciclo de um bot REAL em descoberta lê a lista de bloqueio antes da transação do ciclo.
    category: policy
    applies_to: leitura da seleção (DiscoverySelectionReader)
    trigger: ciclo de bot com market = REAL e seleção DISCOVERY
    logic: ler a lista pela interface pública do riskcontrol, como dono, dentro da transação só de leitura da U1 e depois do mesmo prazo de 1 s (a interface exige uma transação ativa); casar só por chain = solana e mint
    violation: BR2.4
    source: FR2.5, components.md (Bots → RiskControl), Q1
  - id: BR2.2
    statement: Os mints bloqueados saem antes da ordenação e do corte.
    category: calculation
    applies_to: candidatos de bot REAL em DISCOVERY
    trigger: leitura dos candidatos do ciclo
    logic: os mints bloqueados vão no pedido de seleção do marketdata e saem na própria consulta no banco, antes da ordenação por liquidez e do limite de 11, e nunca ocupam uma das 10 vagas (Q1); a mesma consulta, sob o mesmo prazo, conta quantos tokens que passam nas regras do filtro estão bloqueados (blockedRemoved)
    violation: uma falha da leitura ou da contagem dá LISTING_UNAVAILABLE, como hoje
    source: FR2.5, AC4.2.2, Q1, Q4
  - id: BR2.3
    statement: Posição aberta em token bloqueado continua avaliada para saída.
    category: policy
    applies_to: seleção de bot REAL
    trigger: token bloqueado com posição aberta do bot
    logic: o token entra como posição aberta só para a avaliação de saída, sem compra nova; a venda continua passando pela barreira (BR2.2 do intent 261113-trading-real-bot)
    violation: não se aplica
    source: FR2.5, ADR-003 (posições abertas para saída)
  - id: BR2.4
    statement: Sem a lista de bloqueio lida, o ciclo de um bot REAL em descoberta só avalia saídas.
    category: policy
    applies_to: ciclo de bot REAL em DISCOVERY
    trigger: falha ou prazo de 1 s na leitura da lista
    logic: a leitura para no primeiro passo que falha, na ordem filtro padrão, lista de bloqueio, candidatos, e o estado é o desse passo (FILTER_UNAVAILABLE, BLOCKLIST_UNAVAILABLE ou LISTING_UNAVAILABLE); com BLOCKLIST_UNAVAILABLE o ciclo segue sem candidato para compra, avaliando só as posições abertas; nenhuma compra sai sem a lista lida (Q3)
    violation: não se aplica
    source: Q3, NFR5
  - id: BR2.5
    statement: Só o bot REAL em descoberta lê a lista no ciclo; os demais bots não mudam.
    category: constraint
    applies_to: ciclo de bot PAPER e de bot REAL em CUSTOM_RULES ou TOKENS
    trigger: ciclo
    logic: a leitura da seleção continua a da U1; blockedRemoved é 0 e BLOCKLIST_UNAVAILABLE nunca aparece; num bot REAL desses, a barreira do REAL continua recusando a compra de token bloqueado, como hoje
    violation: não se aplica
    source: FR2.5, Q1 a Q3, team.md (separação entre REAL e PAPER)
  - id: BR2.6
    statement: O estado e a contagem chegam ao registro do ciclo, não à tela.
    category: policy
    applies_to: SelectionStatus, CycleSelectionHistory.NewRecord, CycleSelectionRecord, GET /api/v1/bots/{botId}/selection/last-cycle
    trigger: gravação do registro do ciclo
    logic: o estado BLOCKLIST_UNAVAILABLE chega ao decision pelo status da entrada da seleção, como as outras falhas; o ciclo leva blockedRemoved da leitura ao registro, sem passar pela decisão; o registro guarda os dois, com o mesmo expurgo de 30 dias, e o log do ciclo leva a contagem; a rota do último ciclo e a tela M4 mostram só os tokens selecionados (Q4)
    violation: não se aplica
    source: Q3, Q4
  - id: BR2.7
    statement: A compra REAL de um token descoberto passa por todos os controles atuais do REAL.
    category: policy
    applies_to: ordem REAL de bot em descoberta
    trigger: decisão de compra
    logic: barreira do REAL (lista de bloqueio de novo, avaliação de risco, limites da conta e teto autorizado), deduplicação pela chave da decisão e política do TxSigner, sem nenhum caminho novo nem exceção
    violation: as recusas atuais do REAL
    source: FR2.4, AC4.2.3
  - id: BR2.8
    statement: A descoberta no REAL usa as mesmas regras de seleção do PAPER.
    category: calculation
    applies_to: seleção DISCOVERY de bot REAL
    trigger: ciclo
    logic: versão vigente do filtro padrão, unknown fora nos cinco campos e sem avaliação de risco, ordenação por liquidez e no máximo 10 por ciclo, como na U1; a única diferença é a BR2.2
    violation: não se aplica
    source: FR1.5, FR2.1, FR2.2, FR2.3, AC4.2.1
  - id: BR2.9
    statement: Com o REAL desligado, a descoberta no REAL não assina nem envia transação.
    category: constraint
    applies_to: ciclo de bot REAL em descoberta
    trigger: configuração padrão (flags do REAL desligadas)
    logic: o caminho REAL do ciclo continua pulando com REAL_UNAVAILABLE, como hoje; nenhuma ordem, assinatura ou pedido ao KMS acontece
    violation: não se aplica
    source: AC4.2.4, project.md (REAL desligado por padrão)

  - id: BR3.1
    statement: A confirmação do assistente de um bot REAL em descoberta mostra o aviso e a caixa obrigatória.
    category: validation
    applies_to: M3 (confirmação do assistente, que pede a etapa 3 do rascunho)
    trigger: assistente com REAL e "Descoberta automática"
    logic: mostrar o aviso fixo na caixa de alerta atual e a caixa "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL", desmarcada; o botão que conclui fica desativado, com o motivo ligado ao botão para o leitor de tela, até a caixa ser marcada; a etapa 3 envia realDiscoveryAccepted = true
    violation: o botão não envia; uma recusa 422 da API mostra a mensagem da BR3.2
    source: FR5.1, FR5.2, AC4.1.1, AC4.1.2
  - id: BR3.2
    statement: A edição da seleção de um bot REAL para o filtro padrão pede o mesmo aceite a cada gravação.
    category: validation
    applies_to: M10
    trigger: bot REAL com "Filtro padrão" escolhido
    logic: mostrar o aviso e a caixa da M3, desmarcada a cada abertura, antes de "Salvar"; "Salvar" fica desativado até a caixa ser marcada; uma recusa 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED mostra "Confirme que entende que o bot escolhe sozinho os tokens antes de salvar."
    violation: a gravação não acontece
    source: FR5.3, AC4.1.3, Q2
  - id: BR3.3
    statement: A caixa nunca vem marcada e se desmarca quando a escolha muda.
    category: validation
    applies_to: M3, M10
    trigger: abrir a etapa, voltar no assistente ou trocar o tipo de seleção ou o modo
    logic: a caixa começa desmarcada; voltar a uma etapa anterior, trocar o modo ou trocar o tipo de seleção desmarca a caixa
    violation: não se aplica
    source: FR5.1, Q2
  - id: BR3.4
    statement: Bot PAPER nunca mostra o aviso do REAL.
    category: constraint
    applies_to: M3, M10
    trigger: assistente ou edição de bot PAPER
    logic: o aviso e a caixa aparecem só com market = REAL e "Filtro padrão"
    violation: não se aplica
    source: FR5.1, team.md (separação entre REAL e PAPER)
  - id: BR3.5
    statement: A confirmação e a edição da seleção não rolam para o lado em 360 px.
    category: constraint
    applies_to: M3, M10
    trigger: tela de 360 px
    logic: o aviso e a caixa quebram linha; a página nunca rola para o lado; o spec de ponta a ponta confere a largura
    violation: não se aplica
    source: project.md (Code Style, 360 px)
```

## Resumo das regras

| Grupo | Regras | O que garantem |
|---|---|---|
| Aceite | BR1.1 a BR1.10 | O rascunho REAL pode guardar a descoberta, mas só é validado, ativado ou editado em descoberta com o aceite. Cada gravação aceita gera um registro, inclusive o "Salvar" sem mudança. As recusas são auditadas, e a idempotência cobre o aceite |
| Lista de bloqueio | BR2.1 a BR2.9 | Só o bot REAL em descoberta lê a lista no ciclo. Um bloqueado nunca ocupa vaga, e sem a lista o ciclo faz só saídas. O estado e a contagem vão ao registro. Os demais bots e os controles do REAL não mudam, e o REAL desligado não assina |
| Telas | BR3.1 a BR3.5 | Aviso e caixa obrigatória na confirmação do assistente e em cada edição para o filtro padrão, nunca no PAPER, em 360 px sem rolagem lateral |
