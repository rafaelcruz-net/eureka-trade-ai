# Regras de Negócio — U1 u1-discovery-paper

Base: `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` (US1.1 a US1.5), `inception/contract-design/contract-summary.md` e `functional-design-questions.md` (Q1 a Q5).

```yaml
rules:
  - id: BR1.1
    statement: No assistente, "Descoberta automática" vem marcada na etapa de seleção.
    category: policy
    applies_to: assistente de criação
    trigger: abrir a etapa 2
    logic: SE é bot novo ENTÃO a seleção inicial tem kind DISCOVERY
    violation: não se aplica
    source: FR1.1
  - id: BR1.2
    statement: Um bot PAPER pode ter seleção DISCOVERY sem tokens nem regras, em todos os pontos que hoje validam a seleção.
    category: validation
    applies_to: passo 1 do PUT /draft (onde a seleção viaja junto com os parâmetros), o passo 3 (validate), o validador de configuração do bot e o PUT /selection
    trigger: gravar ou validar a seleção
    logic: SE kind = DISCOVERY E market = PAPER ENTÃO aceitar sem tokens nem regras, inclusive na validação que leva o bot de DRAFT a VALIDATED; SE DISCOVERY trouxer tokens ou regras ENTÃO recusar
    violation: 422 BOT_SELECTION_INVALID
    source: FR1.2, FR1.5
  - id: BR1.3
    statement: Até a U3, um bot REAL com seleção vazia continua recusado.
    category: validation
    applies_to: PUT /draft e PUT /selection
    trigger: gravar seleção DISCOVERY num bot REAL
    logic: SE market = REAL E kind = DISCOVERY ENTÃO recusar; outras edições de seleção de bot REAL (TOKENS, CUSTOM_RULES) seguem permitidas pela BR4.3
    violation: 422 BOT_SELECTION_INVALID, o mesmo código da recusa atual de seleção vazia; nenhum código temporário é criado (o REAL_DISCOVERY_NOT_AVAILABLE do contrato C1 é descartado)
    source: FR5.2, unit-of-work U1
  - id: BR1.4
    statement: A criação grava o modo de seleção para as metas.
    category: policy
    applies_to: BotCreationFact
    trigger: o bot sai do rascunho pela primeira vez com uma seleção
    logic: gravar selectionKindAtCreation uma única vez, com createdAt igual ao instante de criação do bot (POST /bots), não ao da validação; o registro vive enquanto a conta existir e é apagado junto com a conta pelo fluxo de exclusão de conta (não guarda dado pessoal além do tenant)
    violation: não se aplica
    source: NFR11
  - id: BR1.5
    statement: A tela do bot mostra o filtro em uso.
    category: policy
    applies_to: tela do bot
    trigger: abrir a tela
    logic: SE kind = DISCOVERY ENTÃO mostrar "Filtro padrão (versão N)" e as cinco regras da versão vigente; SENÃO mostrar as regras ou tokens do bot
    violation: não se aplica
    source: FR4.1
  - id: BR2.1
    statement: A seleção aplica todas as regras do filtro em uso, com fronteiras inclusivas.
    category: calculation
    applies_to: Decision, seleção do ciclo
    trigger: início do ciclo de um bot ativo
    logic: token entra SE passa em todas as regras (GTE é maior ou igual; LTE é menor ou igual)
    violation: token fica de fora
    source: FR2.1
  - id: BR2.2
    statement: No máximo 10 tokens por ciclo, por liquidez decrescente e mint como desempate.
    category: calculation
    applies_to: Decision
    trigger: depois de filtrar
    logic: ordenar por liquidez decrescente, depois mint crescente; manter os 10 primeiros
    violation: não se aplica
    source: FR2.2
  - id: BR2.3
    statement: Na descoberta, token com unknown, dado velho ou sem avaliação de risco fica de fora.
    category: validation
    applies_to: Decision, kind DISCOVERY ou CUSTOM_RULES
    trigger: filtrar
    logic: SE algum dos cinco campos é unknown OU está marcado stale pelo scanner (o scanner só marca; quem trata stale como unknown é esta regra da descoberta) OU não há avaliação de risco disponível ENTÃO excluir o token; bot TOKENS segue a regra atual
    violation: token fica de fora
    source: FR2.3
  - id: BR2.4
    statement: Toda compra de token selecionado passa pela barreira de risco e pela idempotência.
    category: constraint
    applies_to: ciclo
    trigger: decisão de compra
    logic: a ordem segue o caminho atual de decisão, barreira e execução PAPER, com a chave de idempotência atual
    violation: recusa registrada pela barreira
    source: FR2.4
  - id: BR2.5
    statement: Cada ciclo grava o registro de seleção, expurgado em 30 dias.
    category: policy
    applies_to: CycleSelectionRecord
    trigger: fim da seleção do ciclo
    logic: gravar na mesma transação da decisão; o registro entra no catálogo de retenção como regra nova CYCLE_SELECTION_RECORDS (30 dias), ao lado da HOLD_NO_TRADE_DECISIONS, e a tarefa diária de expurgo apaga os vencidos; a exclusão de conta apaga os registros do tenant; não guarda dado pessoal, então não entra na exportação de dados
    violation: não se aplica
    source: FR2.7
  - id: BR2.6
    statement: O ciclo publica métricas da descoberta.
    category: policy
    applies_to: worker
    trigger: fim do ciclo
    logic: publicar quantidade de tokens selecionados e se o ciclo teve zero tokens, por modo
    violation: não se aplica
    source: NFR5
  - id: BR2.7
    statement: Posição aberta continua avaliada para saída mesmo fora da seleção, sem compra nova.
    category: calculation
    applies_to: Decision
    trigger: ciclo de bot com posição aberta
    logic: o pedido ao motor de decisão marca cada mint como SELECTED ou EXIT_ONLY; mints com posição aberta que não estão entre os selecionados entram como EXIT_ONLY; para EXIT_ONLY o motor só pode devolver venda ou manter, nunca compra (a mesma marca vale para o REAL quando a U3 ligar a descoberta no REAL)
    violation: uma decisão de compra para mint EXIT_ONLY é descartada e registrada como erro
    source: FR2.8
  - id: BR2.9
    statement: A seleção considera todo o universo do scanner, não só os primeiros por liquidez.
    category: calculation
    applies_to: leitura do mercado no ciclo
    trigger: ciclo de bot DISCOVERY ou CUSTOM_RULES
    logic: a consulta da listagem recebe as regras do filtro e as aplica no banco, sobre todos os tokens listados, ordenando por liquidez decrescente e mint, e devolvendo no máximo 10 candidatos que já passaram (em vez de ler os 100 mais líquidos e filtrar em memória); a regra de unknown e stale da BR2.3 também é aplicada na consulta
    violation: não se aplica
    source: FR2.1, FR2.2, FR2.6
  - id: BR2.8
    statement: Ciclo sem token selecionado não gera ordem de compra.
    category: policy
    applies_to: ciclo
    trigger: seleção vazia
    logic: gravar o registro com lista vazia; a tela mostra "Nenhum token passou no filtro no último ciclo"
    violation: não se aplica
    source: FR2.6
  - id: BR3.1
    statement: A versão 1 do filtro padrão tem valores fixos.
    category: constraint
    applies_to: DefaultFilterVersion
    trigger: migração inicial
    logic: liquidez maior ou igual a 50000, volume 24 h maior ou igual a 100000, holders maior ou igual a 200, idade maior ou igual a 60 minutos, risco menor ou igual a 69 (pesos versão 1)
    violation: não se aplica
    source: FR3.1, FR3.4
  - id: BR3.2
    statement: O ciclo usa a versão vigente no seu início; filtros próprios não seguem o padrão.
    category: policy
    applies_to: ciclo do bots
    trigger: início do ciclo
    logic: SE kind = DISCOVERY ENTÃO ler a versão vigente e passar ao Decision; SE CUSTOM_RULES ENTÃO usar as regras do bot
    violation: não se aplica
    source: FR3.3
  - id: BR4.1
    statement: Filtros próprios têm até 5 regras, no máximo uma por campo.
    category: validation
    applies_to: seleção CUSTOM_RULES
    trigger: gravar a seleção
    logic: em toda gravação nova, SE mais de 5 regras OU campo repetido OU valor negativo ENTÃO recusar; bots existentes com regras repetidas continuam funcionando como hoje até a próxima edição
    violation: 422 BOT_SELECTION_INVALID
    source: FR1.3
  - id: BR4.4
    statement: Bots existentes mantêm a seleção atual, com kind derivado.
    category: policy
    applies_to: migração da seleção
    trigger: migração da U1
    logic: SE o bot tem mints ENTÃO kind TOKENS, mantendo as regras que já tem como complemento até 10 (comportamento atual do resolvedor); SE tem só regras ENTÃO kind CUSTOM_RULES; nenhuma regra é descartada. Mudança declarada: a exclusão de unknown e stale nos cinco campos (BR2.3) passa a valer também para os bots existentes em CUSTOM_RULES, como decidido nas histórias (Q5); um teste de migração cobre os três casos (só mints, mints com regras, só regras com campo repetido)
    violation: não se aplica
    source: FR1.3
  - id: BR4.2
    statement: O usuário pode voltar ao filtro padrão.
    category: policy
    applies_to: seleção
    trigger: escolher "Usar filtro padrão"
    logic: gravar kind DISCOVERY e apagar regras e mints da seleção
    violation: não se aplica
    source: FR1.4
  - id: BR4.3
    statement: A seleção fora do rascunho só é editada em VALIDATED, PAUSED ou STOPPED, sem mudar estado nem limites.
    category: authorization
    applies_to: PUT /selection
    trigger: editar seleção
    logic: SE estado em [VALIDATED, PAUSED, STOPPED] ENTÃO gravar com atualização condicional na versão do bot; SE ACTIVE OU CLOSING_PENDING ENTÃO recusar; SE DRAFT ENTÃO usar o PUT /draft; num bot REAL, kind DISCOVERY segue a BR1.3
    violation: 409 BOT_STATE_FORBIDS_EDIT ("Pause o bot para editar a seleção.") ou 409 BOT_CONFLICT
    source: FR1.3, FR1.4
  - id: BR5.1
    statement: Os cinco campos têm o mesmo nome, ordem e unidade em todas as telas.
    category: policy
    applies_to: app web
    trigger: exibir filtro
    logic: ordem fixa Liquidez, Volume 24 h, Holders, Idade, Risco
    violation: não se aplica
    source: FR4.3
  - id: BR5.2
    statement: Nenhum texto da descoberta promete lucro ou bons tokens.
    category: policy
    applies_to: app web
    trigger: textos
    logic: textos revisados contra a lista proibida
    violation: não se aplica
    source: FR4.4
  - id: BR5.3
    statement: Carregando, erro e unknown são estados visíveis distintos.
    category: policy
    applies_to: tela do bot e assistente
    trigger: exibir dados
    logic: unknown é escrito, nunca 0; erro tem "Tentar de novo"
    violation: não se aplica
    source: FR4.2
  - id: BR5.4
    statement: Telas novas funcionam no teclado e em 360 px sem rolagem lateral.
    category: policy
    applies_to: app web
    trigger: renderizar
    logic: rótulos visíveis, foco visível, tabela larga em TableScroll
    violation: não se aplica
    source: NFR6
```

## Resumo

| ID | Regra |
|---|---|
| BR1.1 a BR1.5 | criação e exibição da descoberta; REAL com seleção vazia recusado até a U3 |
| BR2.1 a BR2.9 | seleção do ciclo, `unknown` e stale fora, máximo 10, registro com retenção, métricas, saída de posições, universo inteiro do scanner |
| BR3.1, BR3.2 | filtro padrão v1 (risco 69) e versão usada no ciclo |
| BR4.1 a BR4.4 | filtros próprios, volta ao padrão, edição fora do rascunho e bots existentes |
| BR5.1 a BR5.4 | consistência, textos, estados e acessibilidade das telas |

## Assumptions & Open Questions

None.
