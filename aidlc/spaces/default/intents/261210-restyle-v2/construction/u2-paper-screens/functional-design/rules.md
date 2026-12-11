# Regras — U2 `u2-paper-screens`

Base: `inception/user-stories/stories.md` (US2.1 a US2.3), `inception/requirements-analysis/requirements.md` (FR5, FR7.2, FR9, FR10, NFR5, NFR7, NFR8, NFR10, NFR12), `inception/refined-mockups/mockups.md` (seções 3, 5 e 6), `inception/contract-design/contract-summary.md` (C1 a C3), `functional-design-questions.md` (Q1 a Q3) e as regras da U1 sobre o sentido das variantes do selo.

A U2 não tem entidade de domínio nem dado novo: as regras são de apresentação. Nenhuma cria rota, contrato, texto lido por spec ou regra de negócio.

```yaml
rules:
  - id: BR1.1
    statement: O estado do bot aparece num selo com o texto de hoje e o mesmo data-testid de hoje.
    category: policy
    applies_to: lista dos bots (W4) e detalhe do bot (W7)
    trigger: a tela mostra o estado de um bot
    logic: IF o bot tem estado THEN o texto de stateText(estado), e só ele (sem prefixo, ícone nem motivo), fica dentro de um Badge que leva o data-testid de hoje - bots-state-<id> na lista (W4) e bot-state no detalhe (W7); no W7, o rótulo "Estado:" e o bot-header ficam como hoje, e os motivos de pausa continuam fora do selo, em bot-reasons; os specs que leem bot-state (u5-bots-decision, u9-dashboard, zz-bot-deletion, com toHaveText exato e toHaveCount(0)) não mudam
    violation: o spec ou o teste Jest que lê o estado pelo data-testid falha
    source: AC2.1.3, FR5, NFR5 [Q1]
  - id: BR1.4
    statement: O estado do pedido de dados (W9) aparece num selo com o texto de hoje e o data-testid de hoje, numa variante fixa por estado.
    category: calculation
    applies_to: a lista e o detalhe dos pedidos de dados na conta (W9)
    trigger: a tela mostra o estado de um pedido
    logic: IF RECEIVED (Recebido) ou AWAITING_VERIFICATION (Aguardando verificação) THEN neutral; IF IN_PROGRESS (Em andamento) THEN warning; IF DONE (Concluído) THEN success; IF REFUSED (Recusado) THEN error; o selo leva o data-testid de hoje (data-requests-row-status na lista) e só o texto de hoje
    violation: o teste Jest do mapa de variantes do pedido ou o spec data-requests falha
    source: AC2.2.1, FR5, NFR5 [U1 Q2]
  - id: BR1.2
    statement: Cada estado do bot usa uma variante fixa do selo.
    category: calculation
    applies_to: o selo do estado do bot
    trigger: o selo do estado é desenhado
    logic: IF DRAFT ou VALIDATED THEN neutral; IF ACTIVE THEN success; IF PAUSED ou CLOSING_PENDING THEN warning; IF STOPPED THEN neutral; IF o bot está excluído THEN neutral
    violation: o teste Jest do mapa de variantes falha
    source: AC2.1.3, FR5 [Q1; U1 Q2]
  - id: BR1.3
    statement: Os atributos data-status e data-deleted não mudam de valor nem de elemento lido pelos specs.
    category: constraint
    applies_to: W4 (data-status="UNKNOWN" em BotList) e W8 (data-status="UNKNOWN" em PnlModeBlock e SignedValue; data-deleted em PnlDeletedRow)
    trigger: qualquer troca de marcação nesses elementos
    logic: IF um elemento leva data-status ou data-deleted hoje THEN o elemento que o spec encontra leva o mesmo atributo com o mesmo valor; nenhum desses atributos é criado em outro elemento
    violation: o spec de exclusão ou de dado unknown falha
    source: AC2.1.3, NFR5
  - id: BR2.1
    statement: Cada tela segue a prancheta dela nos dois temas e mantém o h1, as seções e a ordem de hoje.
    category: policy
    applies_to: W4, W5, W7 (WebBots, WebBotNovo, WebBot), W8 (WebPnl), W9 (WebConta), W10 (WebConvite), W12 (WebNovoAceite), W13 (WebTermos)
    trigger: a tela é aberta em qualquer tema
    logic: IF a tela tem prancheta THEN ela usa as cores do tema, os raios, a tipografia e os componentes da prancheta; o h1 é o da coluna h1 do wireframes.md, não o título da prancheta
    violation: a captura da parte mostra a tela fora da prancheta, ou um spec que lê o h1 falha
    source: AC2.1.1, AC2.2.1, AC2.3.1, FR7.2, FR9
  - id: BR2.2
    statement: As telas sem prancheta própria usam a base da tela irmã e o guia de estilo, sem leiaute novo.
    category: policy
    applies_to: W6 (base de WebBotNovo), W11 (leiaute de W10), W14 (leiaute de W13)
    trigger: a tela é aberta
    logic: IF a tela não tem prancheta THEN ela usa o leiaute da tela irmã; no W6, cada etapa num cartão e a lista "Etapa N de 5" como hoje
    violation: a captura mostra leiaute diferente da tela irmã
    source: AC2.1.2, AC2.3.1, FR10
  - id: BR2.3
    statement: O que a prancheta mostra e pede dado ou função que a tela de hoje não tem fica de fora e vai para a lista de um intent futuro.
    category: constraint
    applies_to: W4 a W14, em especial a caixa "Comparar com o período anterior" e o cartão "Ordens PAPER" de WebPnl
    trigger: a prancheta tem um elemento sem dado na API de hoje ou sem função na tela de hoje
    logic: IF o elemento pede rota, campo de contrato ou comportamento novo THEN ele não entra e fica listado no resumo da Unit
    violation: a revisão do código encontra chamada nova à API ou comportamento novo
    source: FR7.2, NFR5 [Q2]
  - id: BR2.4
    statement: Textos e rótulos que os specs ou os testes Jest leem continuam os de hoje, mesmo quando a prancheta usa outro.
    category: constraint
    applies_to: W4 a W14 (por exemplo, "Desde o início" no lugar do "Tudo" da prancheta, e "Meus bots" no lugar de "Bots PAPER")
    trigger: a prancheta tem um texto diferente do de hoje
    logic: IF o texto de hoje é lido por um spec ou por um teste Jest THEN fica o texto de hoje
    violation: um spec ou um teste Jest falha por texto
    source: AC2.1.4, AC2.2.3, AC2.3.4, NFR5 [Q2]
  - id: BR3.1
    statement: No resultado (W8), o Simulado e o Real ficam em cartões separados, um abaixo do outro, sem nenhuma soma entre os modos.
    category: constraint
    applies_to: W8 e o bloco de comparação de bots
    trigger: a tela mostra os dois modos
    logic: IF os dois blocos aparecem THEN cada um é um cartão próprio com o próprio selo (paper ou REAL) e nenhum valor da tela soma os dois
    violation: o spec zz-paper-real-unico ou o teste Jest de separação dos modos falha
    source: AC2.2.2 [Q3]
  - id: BR3.2
    statement: Cada valor fica na própria unidade, US$ no Simulado e SOL no Real, e o Real é formatado só pelo money.ts.
    category: constraint
    applies_to: W8, W4 e W7 (valores do REAL)
    trigger: um valor do REAL aparece
    logic: IF o valor é do REAL THEN vem formatado pelo features/real/money.ts, em SOL; o kit nunca formata valor
    violation: o real-lint.test.ts ou o teste de unidade da tela falha
    source: AC2.2.2, NFR11
  - id: BR3.3
    statement: O aviso "Simulado: não é dinheiro real." continua no cartão Simulado e nunca no cartão Real.
    category: policy
    applies_to: W8
    trigger: o cartão Simulado aparece
    logic: IF o cartão é do Simulado THEN o aviso de hoje fica nele, com o data-testid de hoje
    violation: o spec que procura o aviso só no PAPER falha
    source: AC2.2.2, NFR5
  - id: BR4.1
    statement: O dado unknown aparece no selo neutro com o texto de hoje, nunca como zero.
    category: policy
    applies_to: W4 e W8 (valores com data-status="UNKNOWN" em BotList, PnlModeBlock e SignedValue) e W7 (LastCycleTokens)
    trigger: um valor de mercado ou de P&L é unknown
    logic: IF o valor é unknown THEN um Badge neutral mostra o texto de hoje, inclusive o motivo e o "?" de LastCycleTokens; onde o elemento de hoje leva data-testid e data-status="UNKNOWN", o selo os leva; em LastCycleTokens o data-testid continua na célula e nenhum data-status é criado; o selo com motivo quebra linha (whitespace-normal) para não passar de 360 px; o itálico de hoje sai
    violation: o spec que lê o unknown pelo data-testid falha, ou um teste Jest encontra zero
    source: FR5, FR10
  - id: BR5.1
    statement: As telas sem sessão da U2 têm o cabeçalho com a marca e o botão "Tema escuro" antes do h1.
    category: policy
    applies_to: W12, W13, W14 ganham o cabeçalho; W10 e W11 (InviteScreen) já o têm desde a U1 e só ganham o cartão central
    trigger: a tela é aberta sem sessão
    logic: IF a tela é sem sessão e ainda não tem o cabeçalho THEN o cabeçalho ganha o Logo e o ThemeToggle, antes do h1, para a ordem do Tab a partir do título não mudar
    violation: o teste Jest da tela não acha o botão, ou um spec de foco falha
    source: AC2.3.1, FR2
  - id: BR5.2
    statement: O texto legal, os avisos obrigatórios e o índice "Nesta página" dos termos e da privacidade não mudam.
    category: constraint
    applies_to: W12, W13, W14
    trigger: a tela de documento aparece
    logic: IF o conteúdo vem do catálogo de documentos THEN só a classe visual muda; o texto, a ordem das seções e as âncoras continuam
    violation: o spec legal-documents ou o teste do LegalDocument falha
    source: AC2.3.2
  - id: BR5.3
    statement: Os estados de erro e de versão não encontrada dos termos seguem o guia de estilo com o h1 de hoje.
    category: policy
    applies_to: W13, W14
    trigger: a versão pedida não existe ou a leitura falha
    logic: IF erro THEN selo de erro com o texto de hoje; IF versão não encontrada THEN o h1 de hoje no leiaute da tela
    violation: o spec de versão não encontrada falha
    source: AC2.3.3, FR10
  - id: BR6.1
    statement: Os estados carregando, vazio e erro das telas da U2 seguem a seção 5 do mockups.md nos dois temas, com o texto, a estrutura e o data-testid de hoje.
    category: policy
    applies_to: W4 a W14
    trigger: a tela está carregando, vazia ou com erro
    logic: IF carregando THEN o status de hoje no texto de apoio dentro do cartão; IF vazio THEN o texto e a ação de hoje no cartão; IF erro THEN selo de erro, texto e ação de recuperação de hoje
    violation: um spec de estado falha ou a captura mostra o estado fora do guia
    source: FR10
  - id: BR6.2
    statement: Em 360 px nenhuma tela da U2 rola para o lado, nos dois temas; tabelas largas rolam dentro da própria região.
    category: constraint
    applies_to: W4 a W14
    trigger: a tela é aberta em 360 px
    logic: IF a tela tem tabela larga THEN ela fica no TableScroll de hoje; a página nunca passa da largura da janela
    violation: os specs de 360 px (zz-u2-screen-width, zz-paper-real-unico) ou a captura de 360 px mostram rolagem lateral
    source: AC2.1.4, AC2.2.3, AC2.3.4, NFR7
  - id: BR6.3
    statement: Todos os specs do verify.sh continuam verdes sem mudança.
    category: constraint
    applies_to: a U2 inteira
    trigger: o verify.sh roda no ponto de controle da U2
    logic: IF uma troca de marcação mexe em texto, data-testid, id, papel, rótulo ou estrutura lida por um spec THEN a troca é desfeita
    violation: o verify.sh falha
    source: AC2.1.4, AC2.2.3, AC2.3.4, NFR5
  - id: BR6.4
    statement: Nenhum componente da U2 usa style nem cor fora do tema; os sinônimos antigos do selo saem dos arquivos que a U2 toca.
    category: constraint
    applies_to: features/bots, features/pnl, features/account, features/data-requests, features/legal, features/reacceptance, features/auth/InviteScreen
    trigger: um arquivo da U2 é alterado
    logic: IF o arquivo usa variant="state" ou "simulated" THEN passa para a variante do sentido (paper para o rótulo do modo, a variante de BR1.2 para estado); nenhum style= nem cor solta
    violation: o ESLint de estilo inline ou o teste de cores do tema falha
    source: FR5, NFR10
  - id: BR7.1
    statement: A parte B2 termina com o run do captures nos dois temas e a aprovação do fundador.
    category: policy
    applies_to: fim da U2
    trigger: a U2 termina
    logic: IF a U2 terminou THEN o fundador dispara o captures e aprova as telas antes da U3
    violation: a U3 começa sem a aprovação
    source: NFR12, US1.7
```

## Resumo

| Grupo | Regras | O que cobre |
|---|---|---|
| Estados do bot e do pedido | BR1.1 a BR1.4 | selo com o texto de hoje e as variantes por estado do bot e do pedido de dados; atributos sem mudança |
| Prancheta | BR2.1 a BR2.4 | cada tela pela prancheta ou pela tela irmã; o que não tem dado fica de fora; textos de hoje |
| Resultado | BR3.1 a BR3.3 | Simulado e Real em cartões separados, sem soma, cada um na própria unidade |
| `unknown` | BR4.1 | selo neutro, nunca zero |
| Telas sem sessão | BR5.1 a BR5.3 | cabeçalho com o botão; texto legal e índice sem mudança; erros dos termos |
| Qualidade | BR6.1 a BR6.4 | estados, 360 px, specs sem mudança, sem estilo inline nem sinônimos |
| Prova | BR7.1 | captures da parte e aprovação do fundador |
