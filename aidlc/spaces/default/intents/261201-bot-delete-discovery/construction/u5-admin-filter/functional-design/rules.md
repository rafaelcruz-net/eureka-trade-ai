# Regras de Negócio — U5 u5-admin-filter

Base: `inception/requirements-analysis/requirements.md` (FR3.2 a FR3.5, FR10.1 a FR10.6, NFR2, NFR3, NFR5, NFR6, NFR9, NFR11), `inception/user-stories/stories.md` (US5.1 a US5.4), `inception/units-generation/unit-of-work.md` (U5), `inception/domain-design/decisions.md` (ADR-005, ADR-007), `inception/contract-design/contract-summary.md` (C5, C6, C8, C10) e `functional-design-questions.md` (Q1 a Q5).

```yaml
rules:
  # Grupo 1 — Versão nova do filtro padrão
  - id: BR1.1
    statement: Só o papel ADMIN cria versão do filtro, lê o histórico, a contagem de afetados e as metas.
    category: authorization
    applies_to: todas as rotas /api/v1/admin/discovery/** e /api/v1/admin/beta-goals
    trigger: qualquer requisição a essas rotas
    logic: SE o principal não tem o papel ADMIN (AdminAccess.requireAdministrator, na regra da rota e de novo no controlador) ENTÃO recusar sem ler nem gravar nada
    violation: 401 sem sessão; 403 FORBIDDEN_ROLE com um REQUEST_FORBIDDEN auditado, como as rotas de admin de hoje
    source: FR10.2, AC5.2.1, CT-6
  - id: BR1.2
    statement: Uma versão nova tem exatamente os cinco campos, cada um com o seu operador fixo e em número exato.
    category: validation
    applies_to: DefaultFilterDraft
    trigger: POST /api/v1/admin/discovery/default-filter/versions
    logic: SE as regras não são exatamente cinco, uma por campo (LIQUIDITY, VOLUME_24H, HOLDERS, AGE_MINUTES, RISK_SCORE), OU o operador não é GTE nos quatro primeiros e LTE no risco, OU um valor não é número decimal exato (texto), OU holders, idade ou risco têm casas decimais, OU um valor é negativo ENTÃO recusar
    violation: 422 FILTER_INVALID com o campo de cada problema, auditado (BR3.2)
    source: FR10.2, AC5.2.1
  - id: BR1.3
    statement: Uma versão nova nunca fica abaixo dos mínimos fixos.
    category: constraint
    applies_to: DefaultFilterDraft
    trigger: POST de versão nova, depois da BR1.2
    logic: SE liquidez < 10000 OU volume 24 h < 10000 OU holders < 50 OU idade < 10 minutos OU risco > limite superior da faixa MÉDIA da versão de pesos ativa (RiskBandLimit.mediumMax) ENTÃO recusar, listando cada campo abaixo do mínimo e o mínimo
    violation: 422 FILTER_BELOW_MINIMUM com os campos e os mínimos, auditado (BR3.2)
    source: FR10.5, AC5.2.2
  - id: BR1.4
    statement: A versão guarda o limite de risco como número e a versão de pesos de onde ele veio.
    category: calculation
    applies_to: DefaultFilterVersion
    trigger: criação de versão nova
    logic: ler a versão de pesos ativa e o seu mediumMax uma vez, no início da criação; gravar riskScoreMax = valor enviado (já conferido pela BR1.3) e riskWeightSetVersion = versão ativa lida; uma mudança posterior dos pesos não altera nenhuma versão do filtro; SE a leitura dos pesos falha ou não há versão ativa ENTÃO não criar nada
    violation: 503 RISK_WEIGHTS_UNAVAILABLE, sem versão nova
    source: FR3.4, AC5.2.4
  - id: BR1.5
    statement: Só cria versão nova quem partiu da versão vigente.
    category: constraint
    applies_to: DefaultFilterVersion
    trigger: criação de versão nova
    logic: SE baseVersion é diferente da versão vigente ENTÃO recusar; SENÃO gravar com version = vigente + 1; SE outra criação gravou a mesma versão antes (chave primária), ENTÃO esta é recusada do mesmo jeito; nunca duas versões com o mesmo número
    violation: 409 FILTER_VERSION_CONFLICT com a versão vigente, auditado (BR3.2)
    source: FR3.2, ADR-005, C5
  - id: BR1.6
    statement: Salvar os mesmos cinco valores da versão vigente não cria versão.
    category: validation
    applies_to: DefaultFilterDraft
    trigger: POST de versão nova, depois da BR1.5
    logic: SE os cinco valores são numericamente iguais aos da versão vigente (comparação decimal, 50000 igual a 50000.00) ENTÃO recusar
    violation: 422 FILTER_UNCHANGED, auditado (BR3.2)
    source: Q4, FR3.2
  - id: BR1.7
    statement: Versões antigas nunca mudam nem são apagadas, e o histórico mostra todas.
    category: policy
    applies_to: DefaultFilterVersion
    trigger: qualquer escrita e GET /api/v1/admin/discovery/default-filter/versions
    logic: nenhum caminho faz UPDATE ou DELETE em default_filter_version; o histórico devolve todas as versões, da mais nova para a mais antiga, com os cinco valores, a versão de pesos, o autor e o horário, e marca a vigente
    violation: não se aplica
    source: FR3.2, FR10.1, AC5.1.1, AC5.1.2
  - id: BR1.8
    statement: Criar versão é idempotente pela Idempotency-Key.
    category: policy
    applies_to: POST de versão nova
    trigger: repetição com a mesma Idempotency-Key
    logic: usar o mecanismo comum de idempotência do identity; a mesma chave com o mesmo corpo devolve a mesma resposta 201 sem segunda versão nem segunda auditoria; a mesma chave com corpo diferente é recusada pelo mecanismo comum
    violation: 422 do mecanismo comum para chave reutilizada com outro corpo
    source: C5, contract-summary (regras de propriedade), team.md (deduplicação por chave de idempotência)

  # Grupo 2 — Afrouxamento e bots afetados
  - id: BR2.1
    statement: Uma mudança afrouxa quando qualquer campo fica menos exigente que na versão vigente.
    category: calculation
    applies_to: DefaultFilterDraft
    trigger: tela antes de salvar e servidor ao criar
    logic: afrouxa SE liquidez, volume 24 h, holders ou idade enviados são menores que os vigentes, OU o risco enviado é maior que o vigente; vale mesmo que outro campo aperte
    violation: não se aplica
    source: FR10.6, AC5.2.3
  - id: BR2.2
    statement: Os bots afetados são os que usam o filtro padrão, por modo, sem os excluídos.
    category: calculation
    applies_to: AffectedBotCount
    trigger: GET /api/v1/admin/discovery/affected-bots e criação de versão que afrouxa
    logic: contar, pelo bots.api.DiscoveryUsage.countUsingDefaultFilter, os bots com seleção DISCOVERY em qualquer estado (um rascunho em descoberta passa a usar a versão nova quando for ativado), sem os bots marcados como excluídos, separados em PAPER e REAL; nunca devolver a soma dos dois
    violation: SE a contagem não pode ser lida ENTÃO 503 AFFECTED_COUNT_UNAVAILABLE e nenhuma versão é criada
    source: FR10.6, AC5.2.3, NFR2, ADR-005, ADR-007
  - id: BR2.3
    statement: Uma mudança que afrouxa só é criada com a contagem que o administrador viu, e essa contagem é conferida no servidor.
    category: validation
    applies_to: POST de versão nova
    trigger: mudança que afrouxa (BR2.1), depois das BR1.2 a BR1.6
    logic: recalcular a contagem (BR2.2); SE confirmedAffected está ausente OU difere da recalculada em PAPER ou em REAL ENTÃO recusar devolvendo a contagem recalculada; SENÃO criar a versão
    violation: 409 AFFECTED_COUNT_CHANGED com { paper, real } recalculados, auditado (BR3.2)
    source: FR10.6, AC5.2.3, ADR-005
  - id: BR2.4
    statement: Uma mudança que só aperta não pede confirmação de contagem.
    category: policy
    applies_to: POST de versão nova
    trigger: mudança sem nenhum campo afrouxado
    logic: criar a versão sem recalcular a contagem; um confirmedAffected enviado é ignorado
    violation: não se aplica
    source: FR10.6, Q4
  - id: BR2.5
    statement: A versão nova vale a partir do próximo ciclo de todos os bots que usam o padrão, sem refazer o aceite do REAL.
    category: policy
    applies_to: ciclo do bots e RealDiscoveryAcceptance
    trigger: versão nova criada
    logic: nada é empurrado para os bots; cada ciclo lê a versão vigente no seu início (BR3.2 da U1), então o ciclo já começado termina com a versão que leu; nenhum aceite do REAL é apagado, exigido de novo ou alterado; bots com filtros próprios ou tokens não mudam
    violation: não se aplica
    source: FR3.3, FR10.4, FR10.6, AC5.2.3, AC5.2.5

  # Grupo 3 — Auditoria
  - id: BR3.1
    statement: Toda versão criada é auditada com a anterior, a nova e o autor.
    category: policy
    applies_to: DefaultFilterVersion
    trigger: versão nova gravada
    logic: na mesma transação da versão (pela saída de auditoria existente), registrar DEFAULT_FILTER_VERSION_CREATED com o autor (id do usuário ADMIN), a versão anterior e os seus cinco valores, a versão nova e os seus cinco valores, a versão de pesos, se afrouxou e, quando afrouxou, a contagem confirmada { paper, real }; se a auditoria falha, a versão não é criada
    violation: 503 sem versão nova quando a auditoria não pode ser gravada
    source: FR10.3, AC5.2.1, ADR-005
  - id: BR3.2
    statement: As recusas de versão nova são auditadas como erro de domínio.
    category: policy
    applies_to: POST de versão nova
    trigger: recusa por BR1.2, BR1.3, BR1.5, BR1.6 ou BR2.3
    logic: registrar DEFAULT_FILTER_VERSION_REFUSED com o autor, o código do erro, a versão base e a versão vigente; nunca registrar o corpo inteiro nem dado de outra pessoa
    violation: não se aplica
    source: FR10.3, team.md (erros de domínio são 4xx e auditados)

  # Grupo 4 — Metas do beta
  - id: BR4.1
    statement: A janela das metas são os 30 dias a partir do primeiro login do primeiro convidado.
    category: calculation
    applies_to: BetaGoalsReport
    trigger: GET /api/v1/admin/beta-goals
    logic: ler os primeiros logins das contas de convidado (identity.api.FirstLogin; só contas com usuário BETA_USER); windowStart = o menor deles; windowEnd = windowStart + 30 dias; SE não há convidado ENTÃO os três indicadores ficam NO_DATA e a lista fica vazia; a consulta usa o relógio injetável para "agora" e é feita em UTC
    violation: não se aplica
    source: NFR11, Q2, AC5.4.1
  - id: BR4.2
    statement: A parcela em descoberta é a dos bots dos convidados criados na janela com seleção DISCOVERY.
    category: calculation
    applies_to: GoalIndicator discoveryShare
    trigger: consulta das metas
    logic: denominador = bots (BotCreationFact) de contas de convidado com createdAt dentro da janela, PAPER e REAL; numerador = os desses com selectionKindAtCreation = DISCOVERY; limite 0.5; MET SE share >= 0.5, NOT_MET SE menor, NO_DATA com denominador zero
    violation: não se aplica
    source: NFR11, AC5.4.1, intenção (pelo menos 50% dos bots criados sem mint nem regra)
  - id: BR4.3
    statement: O tempo até o primeiro bot é contado por convidado, do primeiro login à criação do primeiro bot.
    category: calculation
    applies_to: GuestGoalRow e GoalIndicator firstBotWithinFiveMinutes
    trigger: consulta das metas
    logic: para cada convidado com primeiro login na janela, firstBotAt = o menor createdAt dos seus BotCreationFact; minutesToFirstBot = minutos inteiros (truncados) entre firstLoginAt e firstBotAt; o convidado cumpre a meta SE minutesToFirstBot <= 5; o indicador mostra quantos cumprem sobre todos os convidados da janela (quem ainda não criou bot conta como não cumprido); sem limite de parcela nos requisitos, o status é NO_THRESHOLD (ou NO_DATA sem convidado)
    violation: não se aplica
    source: NFR11, AC5.4.2, intenção (até 5 minutos a partir do primeiro login)
  - id: BR4.4
    statement: A primeira ordem no mesmo dia é contada nos bots PAPER criados em descoberta, até 24 horas depois da criação.
    category: calculation
    applies_to: GoalIndicator firstOrderWithin24h e GuestGoalRow
    trigger: consulta das metas
    logic: para cada bot PAPER de convidado criado na janela com seleção DISCOVERY, ler firstOrderAt (ledger.api.PaperFirstOrder); YES SE firstOrderAt <= createdAt + 24 horas; NO SE não houve ordem e já passaram 24 horas, ou a primeira ordem veio depois; PENDING SE não houve ordem e ainda não passaram 24 horas; o indicador conta YES sobre YES + NO e informa os PENDING à parte; bots REAL ficam fora; na linha do convidado vale o primeiro bot PAPER em descoberta dele, e NOT_APPLICABLE quando não tem; sem limite de parcela nos requisitos, o status é NO_THRESHOLD (ou NO_DATA sem bot)
    violation: não se aplica
    source: NFR11, AC5.4.2, Q2
  - id: BR4.5
    statement: A consulta das metas identifica cada convidado só pelo identificador curto da conta.
    category: policy
    applies_to: GuestGoalRow
    trigger: consulta das metas
    logic: accountRef = os 8 primeiros caracteres do tenantId; nunca devolver endereço de carteira, nome ou outro dado pessoal; a consulta é só de leitura
    violation: não se aplica
    source: NFR3, team.md (anonimização), Q3
  - id: BR4.6
    statement: Bots excluídos contam nas metas; rascunhos apagados de verdade não.
    category: policy
    applies_to: BetaGoalsReport
    trigger: consulta das metas
    logic: o BotCreationFact de um bot marcado como excluído continua e conta; o de um rascunho apagado de verdade some em cascata e não conta; a resposta traz essa nota fixa, que a tela mostra
    violation: não se aplica
    source: Q3, FR6.3, FR6.4

  # Grupo 5 — Fonte real
  - id: BR5.1
    statement: Antes dos convites, uma amostra gravada da CoinGecko precisa ter pelo menos 1 token que passa no filtro v1.
    category: validation
    applies_to: SourceSample
    trigger: teste da CI depois que a amostra é gravada; pendência antes dos convites
    logic: passar a amostra pelo leitor da CoinGecko (o mesmo que o coletor usa) e pela seleção da descoberta com a versão 1 e a mesma regra de unknown da descoberta; o teste falha SE nenhum token passa; o teste registra, para cada um dos cinco campos, quantos tokens da amostra têm o campo conhecido; SE um campo não tem cobertura, o fundador decide o ajuste antes dos convites; até a amostra existir, a pendência fica no relatório de validação e bloqueia os convites
    violation: teste vermelho na CI; convites bloqueados
    source: FR3.5, AC5.3.1, Q5, project.md (convites só com as pendências fechadas)
  - id: BR5.2
    statement: A amostra gravada só tem dados públicos de mercado.
    category: constraint
    applies_to: SourceSample
    trigger: gravação da amostra
    logic: o comando de gravação lê a chave da CoinGecko do .env de quem roda, nunca a escreve no arquivo, e grava só a resposta pública da listagem; nenhuma carteira de pessoa nem dado pessoal
    violation: a varredura de segredos (Gitleaks) bloqueia o commit
    source: team.md (proteção de segredos; fixtures nunca usam carteira ou dados pessoais reais)

  # Grupo 6 — Tela M9 do admin
  - id: BR6.1
    statement: A tela do filtro mostra a versão vigente, o formulário com os valores vigentes, o aviso fixo e o histórico.
    category: policy
    applies_to: tela M9 (apps/admin)
    trigger: abrir a tela
    logic: mostrar a versão vigente com as cinco regras na ordem fixa (BR5.1 da U1); o formulário vem preenchido com os valores vigentes; o aviso fixo diz que a mudança vale a partir do próximo ciclo para todos os bots que usam o filtro padrão, inclusive os REAL, e que o aceite do REAL não é refeito; o histórico é uma tabela com versão, data e hora no fuso do navegador, autor (identificador curto) e o que mudou em cada campo
    violation: não se aplica
    source: FR10.1, FR10.4, AC5.1.1, AC5.2.5
  - id: BR6.2
    statement: A tela confere os mínimos antes de enviar, e o servidor decide.
    category: validation
    applies_to: tela M9
    trigger: editar um campo e salvar
    logic: mostrar abaixo de cada campo a mensagem de número inválido ou abaixo do mínimo, com os mesmos mínimos da BR1.3 (o limite de risco vem do servidor na leitura da tela); as recusas do servidor (FILTER_INVALID, FILTER_BELOW_MINIMUM, FILTER_UNCHANGED, FILTER_VERSION_CONFLICT) aparecem no campo ou no topo do formulário; no conflito de versão, a tela recarrega a versão vigente e mantém os valores digitados
    violation: não se aplica
    source: FR10.5, AC5.2.2, wireframes T6
  - id: BR6.3
    statement: Ao afrouxar, a tela pede confirmação com as duas contagens.
    category: policy
    applies_to: tela M9
    trigger: salvar uma mudança que afrouxa (BR2.1)
    logic: buscar a contagem (GET affected-bots), mostrar um diálogo com "N bots PAPER" e "M bots REAL" em descoberta afetados, em linhas separadas e sem total, e o aviso do próximo ciclo; ao confirmar, enviar confirmedAffected; SE o servidor responde AFFECTED_COUNT_CHANGED ENTÃO mostrar o diálogo de novo com os números novos e a frase "A quantidade de bots mudou"; cancelar não grava nada
    violation: não se aplica
    source: FR10.6, AC5.2.3, NFR2
  - id: BR6.4
    statement: A tela das metas mostra os três indicadores, a nota sobre excluídos e a tabela por convidado.
    category: policy
    applies_to: tela das metas (apps/admin)
    trigger: abrir a tela
    logic: cada indicador com a parcela, o numerador e o denominador, o limite quando existe e o status em texto ("Atingida", "Não atingida", "Sem dados" ou "Sem limite definido"), nunca só por cor; o indicador de 24 horas mostra os pendentes; a janela em data do fuso do navegador; a nota fixa de BR4.6; a tabela por convidado com cabeçalhos
    violation: não se aplica
    source: NFR11, AC5.4.1, AC5.4.2, NFR6
  - id: BR6.5
    statement: As telas do admin da U5 seguem o padrão básico de acessibilidade do beta.
    category: policy
    applies_to: telas M9 e das metas
    trigger: sempre
    logic: h1 em cada tela; rótulo visível em cada campo; foco visível; diálogo com foco preso e Esc para cancelar; carregando, erro (com tentar de novo) e vazio são estados distintos; em 360 px as tabelas rolam dentro de uma região própria (TableScroll) e a página nunca rola para o lado
    violation: não se aplica
    source: NFR6, project.md (Code Style), team.md (estados visíveis distintos)
```

## Resumo das regras

| Regras | Assunto |
|---|---|
| BR1.1 | só ADMIN nas rotas novas do admin |
| BR1.2 a BR1.6 | versão nova: cinco campos exatos, mínimos fixos, risco como número com a versão de pesos, conflito de versão e valores iguais recusados |
| BR1.7, BR1.8 | versões imutáveis com histórico completo; criação idempotente |
| BR2.1 a BR2.5 | afrouxar, contar bots afetados por modo sem excluídos, conferir a contagem no servidor (409) e valer no próximo ciclo sem refazer o aceite do REAL |
| BR3.1, BR3.2 | auditoria da versão criada (anterior, nova, autor) e das recusas |
| BR4.1 a BR4.6 | metas do beta: janela de 30 dias, parcela em descoberta, tempo até o primeiro bot, primeira ordem em 24 horas, identificador curto, excluídos contam |
| BR5.1, BR5.2 | amostra gravada da CoinGecko pelo filtro v1, só com dados públicos |
| BR6.1 a BR6.5 | telas do admin: filtro, validação, confirmação ao afrouxar, metas e acessibilidade |
