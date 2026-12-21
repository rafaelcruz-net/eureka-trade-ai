# Regras da U3 (u3-resto-paper)

Entradas:
- `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US3.1 a US3.10);
- `inception/requirements-analysis/requirements.md` (FR6, FR8, FR9, FR10);
- `inception/domain-design/components.md`;
- `inception/contract-design/contract-summary.md` (C2);
- as pranchetas WebBots, WebBotNovo, WebBot, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos e WebRealModo (diálogo);
- as respostas de `functional-design-questions.md` (Q1 a Q14).

A U3 tem três mudanças na API, todas aditivas e de leitura:
- a comparação com o período anterior no P&L (C2);
- a contagem de ordens PAPER do período (Q5);
- o símbolo do token nos lançamentos do ledger (Q6) e a data de criação da conta (Q9).

A coluna "Decisão" dos tokens do último ciclo sai da tela (Q13): o sistema grava uma só decisão por ciclo, só no PAPER, e não existe decisão por token.

As demais regras são de interface, conferidas por testes Jest e pelos specs de ponta a ponta.

```yaml
rules:
  - id: BR3.1
    statement: O total de uma janela na comparação é o P&L PAPER total da conta no fim da janela menos o do início, os dois lidos dos retratos horários, em decimal exato. Só PAPER.
    category: calculation
    applies_to: comparison.current e comparison.previous em GET /api/v1/pnl
    trigger: leitura do P&L com previousFrom e previousTo
    logic: IF uma ponta da janela não cai em hora cheia THEN usa o retrato da hora cheia anterior a ela (arredondamento para baixo em UTC), nas duas janelas igualmente; total = retrato(fim) − retrato(início); a janela atual é from e to da própria leitura, e a anterior é previousFrom e previousTo; por isso o valor da comparação vai até a última hora cheia e a tela diz isso ("até a última hora cheia"), ao lado do total do ledger, que vai até o instante
    violation: teste de resultado conhecido vermelho
    source: FR9.1, C2, AC3.5.1
  - id: BR3.2
    statement: Um total da comparação é desconhecido, nunca zero, quando falta o retrato de uma ponta, quando o retrato de uma ponta é unknown ou quando a janela começa antes do primeiro retrato da conta.
    category: policy
    applies_to: PnlSnapshotTotal
    trigger: leitura do P&L com previousFrom e previousTo
    logic: IF retrato(início) ou retrato(fim) ausente ou unknown, ou início < primeiro retrato da conta THEN o total é UNKNOWN com o motivo; ELSE KNOWN com o valor em texto decimal
    violation: teste de resultado conhecido com lacuna vermelho
    source: C2, AC3.5.3, Mandated unknown
  - id: BR3.3
    statement: A janela anterior só é aceita inteira e válida. Só um dos dois parâmetros, janela invertida, futura, maior que 7 dias ou fora dos 31 dias de retratos responde 400 em ProblemDetail, sem nenhum valor de P&L.
    category: validation
    applies_to: parâmetros previousFrom e previousTo de GET /api/v1/pnl
    trigger: leitura do P&L
    logic: IF só um parâmetro, previousFrom >= previousTo, previousTo > agora, previousTo − previousFrom > 7 dias ou previousFrom < agora − 31 dias THEN 400 VALIDATION_FAILED com o motivo; a lista fechada de parâmetros aceitos ganha os dois nomes
    violation: teste da rota com cada caso inválido vermelho
    source: C2
  - id: BR3.4
    statement: O app calcula as janelas no fuso da pessoa e só pede a comparação quando a caixa está marcada. Hoje compara com o mesmo trecho de ontem; 7 dias compara com as 168 horas anteriores. Em 30 dias e Tudo, a caixa fica desligada, com a explicação ao lado.
    category: policy
    applies_to: tela /pnl
    trigger: troca de período ou da caixa
    logic: IF período é Hoje THEN anterior = [meia-noite de ontem no fuso da pessoa, agora − 24 h]; num dia de mudança de horário, a janela de ontem pode ter 23 ou 25 horas e o teste de resultado conhecido cobre esse caso; IF 7 dias THEN anterior = [início − 168 h, início]; IF 30 dias ou Tudo THEN a caixa fica desabilitada, desmarcada, e nada é pedido; a escolha fica no endereço (comparar=1)
    violation: teste Jest das janelas vermelho
    source: C2, AC3.5.1, AC3.5.2
  - id: BR3.5
    statement: As leituras novas do P&L são só PAPER, filtradas pelo tenant e pela pessoa do contexto de autenticação, e nunca somam PAPER e REAL.
    category: authorization
    applies_to: comparação, contagem de ordens PAPER e símbolo do token no ledger
    trigger: toda leitura
    logic: IF a leitura alcança outra conta THEN o dado não aparece (teste de isolamento); PnlPeriodComparison, PnlSnapshotTotal e a contagem paperOrders entram nas listas PAPER do NeverSumModesArchitectureTest, por decisão do fundador registrada na Q14 deste estágio; nenhum outro tipo entra nessas listas sem nova decisão dele
    violation: teste de isolamento ou de arquitetura vermelho
    source: AC3.5.4, Mandated REAL e PAPER separados
  - id: BR3.6
    statement: O bloco PAPER do P&L por modo traz a contagem das execuções PAPER da conta no período, lida pelo LedgerReadModel. O cartão "Ordens PAPER" mostra essa contagem; as taxas continuam dentro do total.
    category: calculation
    applies_to: bloco PAPER de GET /api/v1/pnl/by-mode
    trigger: leitura do P&L por modo
    logic: IF o período é ALL THEN conta todas as execuções PAPER da conta; IF RANGE THEN só as com hora de execução em [from, to); IF a leitura falha THEN o bloco PAPER fica indisponível como hoje, nunca zero
    violation: teste de resultado conhecido da contagem vermelho
    source: FR9.1, Q5
  - id: BR3.7
    statement: A tabela "Tokens do último ciclo" mostra Token, Liquidez e Holders, sem a coluna "Decisão" da prancheta, porque não existe decisão por token (uma decisão por ciclo, só PAPER). A rota do último ciclo não muda.
    category: constraint
    applies_to: tela /bots/[botId] e GET /api/v1/bots/{botId}/selection/last-cycle
    trigger: abertura do detalhe
    logic: IF a tela mostrar uma decisão por token ou a rota ganhar um campo de decisão THEN o teste Jest do detalhe e o teste de contrato falham; IF Liquidez ou Holders forem unknown THEN "desconhecido" no selo neutro
    violation: teste Jest do detalhe ou teste de contrato vermelho
    source: Q3, Q13, AC3.3.1
  - id: BR3.8
    statement: Os lançamentos do ledger trazem o símbolo do token quando o ativo é um token conhecido da fonte de mercado; quando não é, o campo vem desconhecido, nunca vazio nem o mint no lugar do símbolo.
    category: policy
    applies_to: campo opcional tokenSymbol em LedgerEntry de GET /api/v1/ledger
    trigger: leitura do ledger
    logic: IF o ativo é USD THEN sem símbolo; IF o ativo é um token com símbolo conhecido THEN KNOWN com o símbolo; ELSE UNKNOWN
    violation: teste do ledger vermelho
    source: FR9.1, Q6
  - id: BR3.9
    statement: A conta traz a data de criação da pessoa, em UTC, mostrada no fuso da pessoa na caixa "Conta criada em".
    category: policy
    applies_to: campo createdAt em Account de GET /api/v1/account
    trigger: leitura da conta
    logic: IF a pessoa existe THEN createdAt é o instante de criação dela; o campo é obrigatório na resposta
    violation: teste da rota da conta vermelho
    source: FR9.1, Q9
  - id: BR3.10
    statement: A lista de bots segue WebBots e mostra os bots dos dois modos, com a coluna Modo e o filtro por modo. A linha só tem "Abrir", ou "Retomar" no rascunho; Pausar e Excluir ficam no detalhe. O "Desfazer" aparece na lista depois de excluir pelo detalhe.
    category: policy
    applies_to: tela /bots
    trigger: abertura da tela
    logic: IF a linha é de um rascunho THEN a ação é "Retomar" (leva ao assistente); ELSE "Abrir" (leva ao detalhe); IF a tela chega depois de uma exclusão THEN mostra o aviso com "Desfazer" enquanto ele valer
    violation: teste Jest da lista ou spec de exclusão vermelho
    source: FR6.1, AC3.1.1, Q1
  - id: BR3.11
    statement: O assistente de novo bot segue WebBotNovo nas cinco etapas. A primeira etapa tem o modo, a estratégia modelo e a forma de escolher os tokens como cartões de opção, e o nome. Rádios, caixas e selects que os specs dirigem continuam elementos nativos.
    category: constraint
    applies_to: telas /bots/new e /bots/new/[botId]
    trigger: abertura e troca de etapa
    logic: IF um controle é dirigido por check(), selectOption ou selectOptions THEN continua input ou select nativo com o visual do cartão; os data-testid de hoje (bot-create-*, wizard-*) continuam
    violation: spec de criação de bot vermelho
    source: FR6.2, AC3.2.1, AC3.2.2, Q2
  - id: BR3.12
    statement: O detalhe do bot segue WebBot (cartão de estado, quatro números, "Filtros em uso" com todas as regras do filtro e "Tokens do último ciclo" com Token, Liquidez e Holders). "Editar limites" e "Editar seleção" ficam no cartão de estado. Saem a linha do modo, as colunas Volume 24 h, Idade e Risco e os cartões Resultado, Limites e uso e Atividade.
    category: policy
    applies_to: tela /bots/[botId]
    trigger: abertura da tela
    logic: IF o bot está encerrado THEN o cartão de estado mostra só os botões permitidos hoje (Editar seleção bloqueado e Excluir); IF um campo do token é unknown THEN mostra "desconhecido" no selo neutro
    violation: teste Jest do detalhe vermelho
    source: FR6.3, AC3.3.1, Q4
  - id: BR3.13
    statement: Os diálogos de excluir e de encerrar o bot, e os demais diálogos sem prancheta da Unit, seguem o diálogo de WebRealModo (raio 24, 28 px de respiro, a sombra do tema, título 20/700 e botões à direita), numa variante só do app.
    category: constraint
    applies_to: diálogos do apps/web
    trigger: abertura de um diálogo
    logic: IF o visual pede mudar components/ui/dialog.tsx THEN a variante fica num arquivo só do web, na lista fechada do parity.test.ts do admin; a sombra vem de uma variável do tema, nunca do Tailwind padrão; o nome acessível dos diálogos não muda
    violation: teste de paridade, teste do kit ou spec de exclusão vermelho
    source: FR8.2, AC3.3.2
  - id: BR3.14
    statement: A tela de P&L segue WebPnl e é só PAPER (h1 "P&L PAPER"), com Hoje, 7 dias, 30 dias e Tudo, a caixa "Comparar com o período anterior", os quatro números (Realizado, Não realizado, Total do período e Ordens PAPER), "P&L por bot" e "Ledger e conciliação". Saem Intervalo, o bloco REAL, "Ver por token" e a comparação PAPER com REAL.
    category: policy
    applies_to: tela /pnl
    trigger: abertura da tela
    logic: IF a caixa está marcada e a comparação veio THEN só o cartão "Total do período" mostra "Período anterior:" com o valor ou "desconhecido"; os períodos são rádios nativos com o visual do controle segmentado; o endereço guarda o período e a caixa
    violation: teste Jest da tela ou spec do P&L vermelho
    source: FR6.4, AC3.4.1, Q7, Q8
  - id: BR3.15
    statement: "Ledger e conciliação" é uma lista "quando · o que · valor", com o nome do bot da lista de bots, o símbolo do token do ledger e "Ver mais" para a página seguinte. O selo mostra o estado da conciliação (Conciliado, Divergente ou desconhecido).
    category: policy
    applies_to: tela /pnl
    trigger: leitura do ledger e da conciliação
    logic: IF o bot do lançamento não está na lista THEN mostra "Bot excluído" ou o nome que a lista de bots excluídos devolve; IF a conciliação não respondeu THEN o selo é "desconhecido", nunca "Conciliado"
    violation: teste Jest do ledger vermelho
    source: FR6.4, Q6
  - id: BR3.16
    statement: A conta segue WebConta ("Seus dados" com Carteira, Conta criada em e Termos aceitos, a frase com os links e "Pedidos sobre os seus dados (LGPD)"). O contador de caracteres, "Abrir" e o detalhe do pedido ficam; o prazo passa para o detalhe.
    category: policy
    applies_to: tela /conta e detalhe do pedido
    trigger: abertura da tela
    logic: IF a pessoa abre um pedido THEN o detalhe mostra a situação, o prazo e a resposta; saem Provedor, Sessão, "ver/ocultar", a introdução e a ajuda
    violation: teste Jest ou spec de pedidos vermelho
    source: FR6.5, AC3.6.1, Q9
  - id: BR3.17
    statement: O convite segue WebConvite (cabeçalho simples, "Entrar com convite" e "Você foi convidado"), com os links e o resumo no lugar do texto inteiro e as duas caixas de hoje. A página não encontrada segue o cabeçalho simples e o cartão do convite.
    category: policy
    applies_to: telas /convite, /convite/[codigo] e a página não encontrada
    trigger: abertura da tela
    logic: IF as duas caixas não estão marcadas THEN "Conectar Phantom" fica bloqueado como hoje; o registro do aceite não muda; uma rota inexistente mostra a página não encontrada com um link para a entrada
    violation: spec do convite vermelho
    source: FR6.6, FR8.3, AC3.7.1, AC3.7.2, Q10, FR3.3
  - id: BR3.18
    statement: O novo aceite segue WebNovoAceite (coluna de 720 px, dois resumos com links e as caixas com "Aceitar e continuar"), com as duas caixas de hoje e a versão única.
    category: policy
    applies_to: tela /novo-aceite
    trigger: abertura da tela
    logic: IF as duas caixas não estão marcadas THEN "Aceitar e continuar" fica bloqueado e mostra "Marque as duas caixas para continuar."; o registro do aceite não muda
    violation: spec do novo aceite vermelho
    source: FR6.7, AC3.8.1, Q10
  - id: BR3.19
    statement: Termos e privacidade seguem WebTermos (cabeçalho com "Entrar", índice "Nesta página", artigo com h1 36/700, seções em caixas, aviso de risco logo depois do resumo e rodapé). Todo o conteúdo jurídico de hoje fica, cada bloco como seção em caixa listada no índice.
    category: constraint
    applies_to: telas /termos e /privacidade
    trigger: abertura da tela
    logic: IF a página mostra uma versão antiga ou não publicável THEN o aviso do canvas aparece antes do artigo; a retenção, o local e o encarregado, os pedidos e o histórico de versões continuam
    violation: spec dos documentos legais vermelho
    source: FR6.8, AC3.9.1, Q11
  - id: BR3.20
    statement: Carregando, vazio e erro de cada tela da Unit seguem os cartões, avisos e selos da prancheta da própria tela.
    category: constraint
    applies_to: telas da U3
    trigger: estado da leitura
    logic: IF a leitura está em andamento THEN o cartão da prancheta com "Carregando"; IF vazia THEN o cartão com o texto do vazio; IF erro THEN o aviso do canvas com "Tentar de novo"
    violation: teste Jest dos estados vermelho
    source: FR8.1, AC3.1.2
  - id: BR3.21
    statement: Os casos de teste das funções que saem (Q1, Q4, Q6, Q7 e Q9) são apagados por decisão do fundador. A contagem de casos do verify.sh antes e depois fica no resumo da Unit, com cada caso apagado e onde as regras obrigatórias por risco continuam cobertas.
    category: policy
    applies_to: specs de apps/web/e2e e testes Jest
    trigger: fim da geração de código
    logic: IF um caso confere uma função que sai THEN é apagado e listado; IF confere uma função que fica THEN é ajustado ao texto da prancheta, sem perder o que confere
    violation: resumo da Unit sem a lista ou com perda não listada
    source: Q12, FR10
  - id: BR3.23
    statement: Só o cartão "Total do período" mostra o valor do período anterior; Realizado, Não realizado e Ordens PAPER não mostram comparação. O critério AC3.5.1 ("cada número") fica coberto em parte, por decisão do fundador na Q8, porque o contrato C2 traz só o total.
    category: policy
    applies_to: tela /pnl
    trigger: caixa de comparação marcada
    logic: IF a comparação veio THEN só o cartão do total ganha a linha "Período anterior (até a última hora cheia):" com o valor ou "desconhecido"
    violation: teste Jest da tela vermelho
    source: Q8, C2, AC3.5.1
  - id: BR3.22
    statement: A rota do P&L com a comparação e a contagem de ordens PAPER são leituras pesadas do servidor e entram no cenário de carga do painel (u5) antes da publicação, com o seu teste node:test.
    category: constraint
    applies_to: scripts/load
    trigger: geração de código
    logic: IF a mudança toca leitura pesada THEN o cenário ganha as chamadas novas e o portão do load-test vale para a publicação
    violation: teste node:test do cenário vermelho
    source: AC3.5.4, Testing Posture (Desempenho)
```

## Resumo das regras

| Grupo | Regras |
|---|---|
| Comparação com o período anterior (C2) | BR3.1 a BR3.5 |
| Leituras novas pequenas da API | BR3.6 (ordens PAPER), BR3.8 (símbolo no ledger), BR3.9 (conta criada em) |
| Telas do PAPER | BR3.7 (último ciclo sem decisão), BR3.10 (bots), BR3.11 (novo bot), BR3.12 (detalhe), BR3.13 (diálogos), BR3.14, BR3.15 e BR3.23 (P&L) |
| Conta e telas sem login | BR3.16 (conta), BR3.17 (convite e não encontrada), BR3.18 (novo aceite), BR3.19 (termos e privacidade) |
| Comuns | BR3.20 (estados), BR3.21 (casos apagados), BR3.22 (carga) |
