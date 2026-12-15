# Regras — U4 `u4-real-web`

Base: `functional-design-questions.md` desta pasta (Q1 a Q4 com a recomendada, a Q1 confirmada pelo fundador; Q5 a Q14 com A, decisão do fundador em 2026-12-15) [Q1] [Q2] [Q3], `inception/requirements-analysis/requirements.md` (FR1, FR2, FR4.4, FR19; NFR1, NFR2, NFR9 a NFR15), `inception/user-stories/stories.md` (US4.1 e US1.6), `inception/domain-design/components.md` (`WebRealScreens`), `inception/contract-design/contract-summary.md` (C3, C5), `ideation/rough-mockups/wireframes.md` (W15 a W20), as pranchetas `WebReal*`, a lista fechada de desvios e `team.md` e `project.md` (Testing Posture, Code Style, Mandated e Forbidden), conferidos no código do commit `9d501a0` [desc] [scope].

É uma Unit `ui`: as regras são de layout, texto e prova das cinco telas do REAL do `apps/web`, sem entidade de domínio nova e sem mudança no servidor, no TxSigner, nas chamadas ou nas regras do REAL. Não há `entities.md`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta; as Q4 a Q14 são citadas como "Q4" a "Q14".

## Regras

```yaml
rules:
  # BR1 — Visão geral (W15, /real, WebReal)
  - id: BR1.1
    statement: 'O h1 da visão geral é "Carteira do bot · Visão geral" (overview.title, como hoje), desenhado pela moldura com o RealBadge dentro (testId real-overview-title-badge, como hoje); o main da área do REAL vai até 1180 px, como na prancheta (hoje 1080 px).'
    category: constraint
    applies_to: OverviewScreen, RealArea, real-classes (realMainClasses)
    trigger: abertura de /real com a carteira do bot ativa
    logic: 'SE a visão geral abre ENTÃO o título vem do catálogo e é o único h1, e o conteúdo ocupa até 1180 px'
    violation: 'o u3-real-csp (real-overview-title-badge) e a comparação lado a lado reprovam'
    source: FR19, AC4.1.1
  - id: BR1.2
    statement: 'O cartão do saldo segue a prancheta: section com o nome acessível "Saldo" (texto novo do catálogo; hoje "Saldo total"); à esquerda "Saldo total" (14 px, cor discreta) e o total que o servidor manda, em 44 px, peso 700, espaçamento −0,03em e dígitos de largura igual, na fonte do texto (a prancheta não usa a JetBrains Mono no total); à direita "Depósito e saque" (pílula primária) e "Ordens" (pílula de contorno), com os href e os data-testid de hoje; abaixo, a lista dl com Saldo livre, Reservado em ordens, Reserva para taxas e Acima do teto, cada parte num bloco da superfície discreta, com o valor na JetBrains Mono de 15 px, tantas por linha quantas couberem com 180 px de base.'
    category: constraint
    applies_to: OverviewScreen (BalanceGrid), realMessages.overview
    trigger: visão geral carregada
    logic: 'SE o saldo chega ENTÃO cada valor vem de formatSolAmount do money.ts e o total é o do servidor, nunca uma soma feita na tela; SE uma parte falta ENTÃO "sem dado", nunca zero'
    violation: 'o OverviewScreen.test.tsx, o real-look.test.tsx e o real-bot-wallet (real-overview-fee-reserve) reprovam'
    source: FR19, AC4.1.1, AC4.1.2
  - id: BR1.3
    statement: 'Pela Q5 (A, decisão do fundador em 2026-12-15), a linha "Saldo conferido em <hora>" (real-overview-as-of) fica abaixo das quatro partes, no texto de 13 px da cor discreta, como desvio nº 34.'
    category: constraint
    applies_to: OverviewScreen (BalanceGrid)
    trigger: visão geral carregada com balance.asOf
    logic: 'SE o saldo traz asOf ENTÃO a linha mostra a hora no fuso da pessoa; SENÃO a linha não aparece, como hoje'
    violation: 'o real-ui (caso 1) e o OverviewScreen.test.tsx reprovam'
    source: AC4.1.1, AC1.6.2, Q5, desvio nº 34
  - id: BR1.4
    statement: 'O cartão do modo segue a prancheta: h2 "Modo" (17 px, 700; hoje o rótulo "Modo:" num span), o nome do modo em 22 px e 700 (no elemento real-overview-mode), a descrição do modo do catálogo e "Trocar modo" como pílula de contorno de 40 px, com o href /real/modo e o data-testid de hoje. Os cartões do modo e do teto ficam lado a lado quando cabem, com 320 px de base, e um abaixo do outro em 360 px.'
    category: constraint
    applies_to: OverviewScreen (ModeCard)
    trigger: visão geral carregada
    logic: 'SE o modo da carteira é conhecido ENTÃO o nome e a descrição vêm de realMessages.mode.options; SENÃO o código do modo, como hoje'
    violation: 'o real-ui (real-overview-mode contém "Automática total") e o OverviewScreen.test.tsx reprovam'
    source: FR19, AC4.1.1
  - id: BR1.5
    statement: 'O cartão "Teto de operação" tem o h2 da prancheta e o formulário em linha, com "Novo teto em SOL" (campo vazio, 160 px de base, JetBrains Mono) e "Salvar teto" (pílula primária de 44 px) lado a lado, quebrando em 360 px. Pela Q6 (A, decisão do fundador em 2026-12-15), ficam a linha do teto atual com o máximo (real-cap-current), o "· Ajustado pelo administrador" quando vale e a frase do caminho que o valor digitado vai seguir ("Baixar o teto vale na hora, sem assinatura." ou "Subir o teto pede uma assinatura de consentimento na sua carteira."), como desvio nº 35. O comportamento não muda: o valor vira lamports só no money.ts, baixar vai direto, subir abre a confirmação e pede o consentimento RAISE_CAP, e as recusas e erros são os de hoje.'
    category: constraint
    applies_to: OverviewScreen (CapSection), SolAmountInput
    trigger: visão geral carregada; digitação e envio do teto
    logic: 'SE o valor é válido e maior que o teto ENTÃO a frase de subir aparece e "Salvar teto" abre a confirmação e o consentimento; SE é menor ou igual ENTÃO a frase de baixar aparece e o PATCH vai direto; nenhuma condição do teto muda'
    violation: 'o real-ui (caso 1), o OverviewScreen.test.tsx e os testes de violação de limites reprovam'
    source: FR19, AC4.1.1, AC1.6.2, Q6, desvio nº 35
  - id: BR1.6
    statement: 'Pela Q7 (A, decisão do fundador em 2026-12-15, que substitui a decisão "sem seta" da Q2 da U3 do intent 261210-restyle-v2), o cartão "P&L REAL (com taxas)" (real-pnl-card) tem o h2 sem selo (o real-pnl-badge sai; o h2 e o h1 dizem REAL), a frase "Separado do PAPER; os valores nunca são somados." na mesma linha à direita a partir de 1280 px, e os três valores Realizado, Não realizado e Taxas em blocos da superfície discreta, na JetBrains Mono; o realizado e o não realizado levam a seta ▲ (acima de zero) ou ▼ (abaixo de zero) antes do valor, escondida do leitor de tela, na cor do sinal, e o sinal escrito pelo money.ts continua; zero e "sem preço" ficam sem seta, na cor do texto.'
    category: constraint
    applies_to: RealPnlCard, realPnlColorClasses
    trigger: leitura do P&L REAL
    logic: 'SE o valor é conhecido e diferente de zero ENTÃO a seta do sinal (signOfLamports do money.ts), o valor de formatSignedSol e a cor do sinal; SE é desconhecido ENTÃO "sem preço" sem seta; o cartão recebe só o P&L REAL e nada o soma ao PAPER; um erro aparece só no cartão, com "Tentar de novo"'
    violation: 'o real-look.test.tsx, o OverviewScreen.test.tsx e os testes de separação dos modos reprovam'
    source: FR19, AC4.1.1, AC4.1.2, Q7
  - id: BR1.7
    statement: 'Pela Q8 (A, decisão do fundador em 2026-12-15), a lista das posições REAL com "Definir stop e alvo" (real-pnl-positions, real-exits-define-<mint>) e o "Nenhuma posição REAL." ficam abaixo dos três valores, no visual de Estilo, como desvio nº 36. O comportamento das saídas automáticas (o botão só habilitado no modo Automática nas saídas com as saídas ligadas, o motivo em texto quando desabilitado, o diálogo e o aviso "Saída automática criada.") não muda.'
    category: constraint
    applies_to: RealPnlCard, OverviewScreen (PnlPart), ConditionalDialog
    trigger: P&L REAL lido
    logic: 'SE há posições ENTÃO cada uma mostra quantidade, custo e valor atual (ou "sem preço") pelo money.ts e o botão; SENÃO "Nenhuma posição REAL."'
    violation: 'o real-v2-exits (caso 2) e o OverviewScreen.test.tsx reprovam'
    source: AC4.1.1, AC1.6.2, Q8, desvio nº 36
  - id: BR1.8
    statement: 'Os estados que a prancheta não desenha mantêm os textos e a estrutura de hoje no visual de Estilo: "O REAL ainda não está disponível" (real-unavailable), o carregando, os erros com o código para o suporte e "Tentar de novo", a faixa de pausa com o motivo e "O saque continua disponível." (PauseBanner), o estado da liberação (ReleaseStatus) e o aviso das saídas.'
    category: constraint
    applies_to: RealArea, PauseBanner, ReleaseStatus, RealErrorNotice
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está na prancheta ENTÃO o texto e os data-testid de hoje ficam e só o visual muda'
    violation: 'o OverviewScreen.test.tsx e o real-look.test.tsx reprovam'
    source: FR2, AC1.6.3

  # BR2 — Ativação (W16, /real/ativacao, WebRealAtivacao)
  - id: BR2.1
    statement: 'O h1 da ativação é "Carteira do bot" (activation.title, como hoje), com o RealBadge dentro (real-activation-badge); o main da ativação vai até 880 px, como na prancheta.'
    category: constraint
    applies_to: ActivationScreen
    trigger: abertura de /real/ativacao
    logic: 'SE a ativação abre ENTÃO o título vem do catálogo e é o único h1; com a carteira já ativa, a tela vai para /real, como hoje'
    violation: 'o ActivationScreen.test.tsx e o u3-real-csp (W16 vai para /real) reprovam'
    source: FR19, AC4.1.1
  - id: BR2.2
    statement: 'Pela Q2 (A), o trilho "Etapas da ativação" (ol com aria-label do catálogo) fica no alto da tela nos três passos, com os itens em pílula de 13 px e 600: o passo atual "N · nome" no par do REAL com aria-current="step"; os futuros "N · nome" na superfície discreta; o concluído só com o nome, no par de sucesso, com "concluído" só para leitores de tela, do catálogo. No passo 1 os itens são "1 · Termos do REAL", "2 · Consentimento", "3 · Pronto". O "Passo N de 3" de cada cartão sai. O trilho não aparece nos estados sem passo (carregando, indisponível, liberação, erro).'
    category: constraint
    applies_to: ActivationScreen, um componente ActivationSteps, realMessages.activation
    trigger: abertura de cada passo
    logic: 'SE o passo N está aberto ENTÃO o item N tem aria-current="step", os anteriores aparecem concluídos e os seguintes neutros; a cor nunca é o único sinal (o número e o texto "concluído" dizem o estado)'
    violation: 'o ActivationScreen.test.tsx (casos de "Passo N de 3" ajustados) e a comparação lado a lado reprovam'
    source: FR19, AC4.1.1, AC1.6.8, Q2
  - id: BR2.3
    statement: 'O passo 1 "Termos do REAL" não tem prancheta e mantém o conteúdo de hoje (o texto dos termos vigentes numa caixa rolável alcançável pelo teclado, a caixa "Li e aceito os termos do REAL (posso perder todo o valor depositado)", "Marque a caixa para continuar." e "Continuar"), no cartão e com o h2 de 22 px do passo 2 da prancheta. O texto da caixa de aceite, o aceite pela rota de hoje e o bloqueio da ativação sem ele não mudam.'
    category: constraint
    applies_to: ActivationScreen (TermsStep)
    trigger: release com TERMS_REACCEPTANCE_REQUIRED
    logic: 'SE o aceite dos termos do REAL falta ENTÃO o passo 1 aparece com os textos de hoje; "Continuar" fica desabilitado com o motivo em texto até a caixa ser marcada'
    violation: 'o real-bot-wallet (real-terms-box, real-terms-continue) e o ActivationScreen.test.tsx reprovam'
    source: FR2, AC1.6.3, AC4.1.1
  - id: BR2.4
    statement: 'O passo 2 segue a prancheta: cartão com h2 "Consentimento" (22 px, 700), "Você vai assinar na sua carteira uma mensagem que autoriza a carteira do bot.", a nota "Esta assinatura não é a do login e não movimenta fundos." com o escudo na superfície discreta, o campo "Teto inicial em SOL (máximo 10)" até 320 px (1 por padrão), "Assinar na carteira" em pílula primária de 48 px e, pela Q9 (A, decisão do fundador em 2026-12-15), "Cancelar" ao lado, como link em pílula de contorno que leva ao painel (/), sem chamada ao servidor. O comportamento não muda: a confirmação com o valor, o desafio ACTIVATE assinado pela carteira principal com signMessage, a ativação com a Idempotency-Key do corpo e as recusas de hoje.'
    category: constraint
    applies_to: ActivationScreen (ConsentStep), MoneyConfirmDialog, realMessages.cancel
    trigger: liberação ACTIVE e carteira do bot inexistente (404)
    logic: 'SE o teto inicial é válido (até 10 SOL, até 9 casas) ENTÃO "Assinar na carteira" abre a confirmação; SENÃO o erro do campo, como hoje; "Cancelar" só navega, e o teto digitado se perde'
    violation: 'o real-bot-wallet (ativação pelo teclado) e o ActivationScreen.test.tsx reprovam'
    source: FR19, AC4.1.1, Q9
  - id: BR2.5
    statement: 'O passo 3 troca o cartão do consentimento depois da ativação, com borda cheia (a borda tracejada e a anotação "Etapa 3, depois da assinatura" são da prancheta, não da tela): h2 "Pronto" (20 px, 700), "Endereço da carteira do bot" (sem os dois-pontos de hoje), o endereço inteiro na JetBrains Mono numa caixa da superfície discreta que quebra a linha, "Próximo: defina o teto e deposite." e "Ir para Depósito e saque" em pílula primária, com o href e o data-testid de hoje. Pela Q10 (A, decisão do fundador em 2026-12-15), o "Copiar" (real-activation-copy) fica ao lado do endereço, como desvio nº 37.'
    category: constraint
    applies_to: ActivationScreen (DoneStep)
    trigger: ativação concluída
    logic: 'SE a ativação devolve a carteira ENTÃO o endereço aparece inteiro, como texto, com "Copiar", e a sessão passa a ter o REAL disponível, como hoje'
    violation: 'o real-bot-wallet (real-activation-address, real-activation-copy, real-activation-deposit-link) reprova'
    source: FR19, AC4.1.1, AC1.6.2, Q10, desvio nº 37
  - id: BR2.6
    statement: 'Os estados da ativação sem prancheta (carregando, "O REAL ainda não está disponível", o estado da liberação, os erros com "Tentar de novo", "Nenhuma carteira compatível encontrada no navegador.", "Você recusou na carteira. Nada foi ativado.") mantêm os textos e os data-testid de hoje.'
    category: constraint
    applies_to: ActivationScreen
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está na prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'o ActivationScreen.test.tsx reprova'
    source: FR2, AC1.6.3

  # BR3 — Depósito e saque (W18, /real/deposito-saque, WebRealSaque)
  - id: BR3.1
    statement: 'O h1 é "Depósito e saque" (depositWithdraw.title, como hoje), com o RealBadge dentro; os cartões "Depositar" e "Sacar" ficam lado a lado com 340 px de base, como hoje, e um abaixo do outro em 360 px, cada um com h2 de 22 px e 700 e padding de 28 px.'
    category: constraint
    applies_to: DepositWithdrawScreen
    trigger: abertura de /real/deposito-saque
    logic: 'SE a tela abre ENTÃO ela usa o caminho de hoje do RealArea com withdrawal, que não lê a liberação'
    violation: 'o real-ui (casos 4 e 6) e o real-look.test.tsx reprovam'
    source: FR19, AC4.1.1
  - id: BR3.2
    statement: 'Pela Q11 (A, decisão do fundador em 2026-12-15), o cartão "Depositar" abre com "Envie SOL da sua carteira principal para o endereço da carteira do bot:" (texto novo do catálogo, da prancheta), seguido do endereço inteiro da carteira do bot na JetBrains Mono numa caixa da superfície discreta (real-deposit-address), "Copiar" em pílula de contorno de 44 px (real-deposit-copy) e "O bot opera até o teto; o que passar dele fica disponível só para saque." em 13 px.'
    category: constraint
    applies_to: DepositWithdrawScreen, realMessages.depositWithdraw
    trigger: tela carregada
    logic: 'SE a carteira do bot é lida ENTÃO o endereço aparece inteiro, como texto; a cópia diz "Endereço copiado" ou o texto da falha, como hoje'
    violation: 'o real-bot-wallet (real-deposit-address) e o DepositWithdrawScreen.test.tsx reprovam'
    source: FR19, AC4.1.1, Q11
  - id: BR3.3
    statement: 'O cartão "Sacar" mostra "Sacar para: <endereço abreviado> (sua carteira principal)" com as mesmas palavras de hoje e o endereço abreviado na JetBrains Mono (o texto do catálogo passa a ter as duas partes em volta do endereço, sem mudar a frase), a lista dl em duas colunas com o valor livre e "Reservado em ordens", o campo "Valor do saque em SOL" e os botões "Sacar" (primária), "Sacar tudo" e "Vender tudo e sacar" (contorno), com os data-testid de hoje. Pela Q12 (A, decisão do fundador em 2026-12-15), o rótulo do valor livre continua "Disponível para saque" e passa a "Disponível para saque agora" só com o saque limitado por divergência, como desvio nº 38, e o cartão termina com "O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado." (texto novo do catálogo, da prancheta), em 13 px.'
    category: constraint
    applies_to: DepositWithdrawScreen, realMessages.depositWithdraw (withdrawTo e a nota nova)
    trigger: tela carregada
    logic: 'SE a tela mostra o destino ENTÃO ele é só a carteira principal registrada, abreviada, sem campo de destino, e o endereço inteiro nunca aparece no cartão; SE a pausa é das que limitam o saque ENTÃO o rótulo leva "agora"'
    violation: 'o real-ui (caso 4: destino abreviado e sem o endereço inteiro), o real-bot-wallet e o DepositWithdrawScreen.test.tsx reprovam'
    source: FR19, AC4.1.1, AC4.1.2, AC1.6.2, Q12, desvio nº 38
  - id: BR3.4
    statement: 'O saque continua sempre à vista e habilitado, nas mesmas condições de hoje: com o kill switch acionado, com o REAL desligado, sem a liberação vigente e sem o novo aceite dos termos (a tela segue lendo pela API sem o bloqueio do novo aceite e sem ler a liberação). Nenhum elemento novo condiciona a exibição ou a habilitação de "Sacar", "Sacar tudo" ou "Vender tudo e sacar".'
    category: authorization
    applies_to: DepositWithdrawScreen, RealArea (withdrawal)
    trigger: qualquer estado da carteira do bot
    logic: 'SE a carteira do bot existe ENTÃO o cartão "Sacar" aparece com os botões habilitados pelas regras de hoje (valor válido, sem envio em curso), qualquer que seja o estado do REAL'
    violation: 'o real-look.test.tsx (W18 com o kill switch), o DepositWithdrawScreen.test.tsx e os testes de saque sempre disponível reprovam'
    source: FR19, AC4.1.1
  - id: BR3.5
    statement: 'Os avisos e estados sem prancheta mantêm os textos e os data-testid de hoje: o aviso do kill switch (real-kill-switch), o dos termos novos (real-terms-pending), a faixa de pausa, a confirmação com Valor, Destino e Efeito, o acompanhamento "Saque: <estado>", a venda total em andamento, concluída ou parcial e "Ainda processando; acompanhe em Ordens".'
    category: constraint
    applies_to: DepositWithdrawScreen, MoneyConfirmDialog
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está na prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'o DepositWithdrawScreen.test.tsx e o real-bot-wallet reprovam'
    source: FR2, AC1.6.3

  # BR4 — Modo (W19, /real/modo, WebRealModo)
  - id: BR4.1
    statement: 'O h1 do modo passa a "Modo do REAL" (texto novo do catálogo, da prancheta; hoje o h1 repete a pergunta), com o RealBadge dentro; a pergunta "Como o bot opera com dinheiro real?" continua como legend do fieldset, em 20 px e 700.'
    category: constraint
    applies_to: ModeScreen, ModeSelector, realMessages.mode
    trigger: abertura de /real/modo
    logic: 'SE a tela abre ENTÃO o h1 é "Modo do REAL" e o grupo dos rádios tem o nome da legend'
    violation: 'o ModeScreen.test.tsx e o real-look.test.tsx (o grupo pelo nome da legend) reprovam'
    source: FR19, AC4.1.1
  - id: BR4.2
    statement: 'Cada modo é um cartão de opção em volta do rádio nativo, como hoje: o nome em 700 e, dentro do mesmo label, " (atual)" em 400 na cor discreta (o nome acessível continua "Assinada (atual)"), a descrição ligada por aria-describedby e o cartão marcado com a borda e a superfície de opção escolhida do tema. "Automática nas saídas" continua desabilitado com "Em breve" quando as saídas estão desligadas, exceto para quem já está nesse modo.'
    category: constraint
    applies_to: ModeSelector, real-classes (realOptionCardClasses)
    trigger: tela carregada; escolha de um modo
    logic: 'SE o rádio é marcado ENTÃO o cartão mostra o realce do tema e o rádio diz o estado; os rádios mudam pelas setas, nativamente'
    violation: 'o real-ui (getByLabel "Assinada" e "Automática total"), o real-v2-exits e o ModeScreen.test.tsx reprovam'
    source: FR19, AC4.1.1, AC1.6.8
  - id: BR4.3
    statement: 'O botão passa a "Salvar modo" (texto da prancheta; hoje "Salvar"), em pílula primária de 44 px, com o data-testid real-mode-save; com a escolha igual ao modo atual, ele fica desabilitado com "Escolha um modo diferente do atual.", como hoje.'
    category: constraint
    applies_to: ModeScreen, realMessages.mode.save
    trigger: escolha de um modo
    logic: 'SE a escolha é igual ao modo atual ENTÃO o botão fica desabilitado com o motivo em texto; SENÃO ele abre a confirmação'
    violation: 'o ModeScreen.test.tsx e o real-ui reprovam'
    source: FR19, AC4.1.1
  - id: BR4.4
    statement: 'Pela Q4 (A), os diálogos de troca de modo ("Voltar para Assinada" e "Subir de modo") mostram a frase do efeito como parágrafo, sem o rótulo "Efeito", com o mesmo data-testid real-mode-confirm-effect; os diálogos com valor ou destino (ativação, teto, saque, "Vender tudo e sacar") continuam com os pares Valor, Destino e Efeito. A frase, o foco inicial em "Cancelar", "Confirmar", o "Enviando…", o erro com "Tentar de novo" e o caminho de cada troca (voltar a Assinada vale na hora; subir pede o consentimento RAISE_MODE e nova Idempotency-Key depois de CONSENT_EXPIRED) não mudam.'
    category: constraint
    applies_to: MoneyConfirmDialog, ModeScreen
    trigger: 'clique em "Salvar modo" com uma escolha diferente da atual'
    logic: 'SE o diálogo não recebe valor nem destino ENTÃO o efeito é um parágrafo; SENÃO a lista dl de hoje'
    violation: 'o real-ui (caso 2: alertdialog com "As ordens ainda não enviadas serão canceladas"), o ModeScreen.test.tsx e o u3-real-csp (diálogo com nonce) reprovam'
    source: FR19, AC4.1.1, Q4
  - id: BR4.5
    statement: 'Os estados do modo sem prancheta (a faixa de pausa, "Modo <nome> salvo.", a recusa da carteira, os erros do servidor) mantêm os textos e os data-testid de hoje.'
    category: constraint
    applies_to: ModeScreen
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está na prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'o ModeScreen.test.tsx e o real-ui reprovam'
    source: FR2, AC1.6.3

  # BR5 — Ordens (W20, /real/ordens, WebRealOrdens)
  - id: BR5.1
    statement: 'O h1 passa a "Ordens" (texto da prancheta; hoje "Ordens REAL"), com o RealBadge dentro; a tablist tem o nome "Ordens", e a região rolável da tabela tem o nome "Tabela de ordens REAL" (texto novo do catálogo; hoje as duas usam "Ordens REAL").'
    category: constraint
    applies_to: OrdersScreen, realMessages.orders
    trigger: abertura de /real/ordens
    logic: 'SE a tela abre ENTÃO o título, o nome da tablist e o nome da região vêm do catálogo'
    violation: 'o OrdersScreen.test.tsx e a comparação lado a lado reprovam'
    source: FR19, AC4.1.1
  - id: BR5.2
    statement: 'As abas "Ordens" e "Condicionais" continuam as abas próprias de hoje (tablist, tab com aria-selected, tabpanel, setas do teclado e os data-testid real-orders-tab-*), no trilho segmentado da prancheta; a aba "Condicionais" não tem prancheta e mantém o conteúdo de hoje.'
    category: constraint
    applies_to: OrdersScreen (OrdersTabs), ConditionalsTab
    trigger: troca de aba
    logic: 'SE a pessoa troca de aba ENTÃO só o painel escolhido é desenhado, e a aba escolhida diz o estado por aria-selected e pela borda, nunca só pela cor'
    violation: 'o u3-real-csp (setas entre as abas), o real-v2-exits e o real-look.test.tsx reprovam'
    source: FR19, FR2, AC4.1.1, AC1.6.3
  - id: BR5.3
    statement: 'Pela Q13 (A, decisão do fundador em 2026-12-15), a tabela mantém as oito colunas e os valores de hoje, na ordem de hoje, como desvio nº 39; só o cabeçalho da data passa a "Data e hora (seu fuso)". A tabela fica num cartão com a região rolável a partir de 768 px, com os cabeçalhos em caixa alta de 12 px e 600 na cor discreta, as linhas separadas por uma linha fina, os valores na JetBrains Mono de 13 px à direita e o estado no selo sem símbolo (BR6.2), com o valor reservado da ordem em conferência.'
    category: constraint
    applies_to: OrdersScreen (OrdersList, OrderCells), OrderStateBadge, realMessages.orders.columns
    trigger: lista de ordens com itens
    logic: 'SE uma ordem é listada ENTÃO cada valor em SOL vem do money.ts e a quantidade de token de formatToken; a taxa ausente é "sem dado", nunca zero; na rede local não há link, só a assinatura abreviada'
    violation: 'o real-ui (caso 3), o OrdersScreen.test.tsx e a comparação lado a lado reprovam'
    source: FR19, AC4.1.1, AC4.1.2, AC1.6.2, Q13, desvio nº 39
  - id: BR5.4
    statement: 'Abaixo de 768 px cada ordem continua um cartão (real-orders-cards), como hoje, porque 360 px não tem prancheta e confere só textos, ordem e cores (FR1.3); "Carregar mais", o carregando, o vazio "Nenhuma ordem real ainda" e os erros ficam com os textos de hoje.'
    category: constraint
    applies_to: OrdersScreen
    trigger: largura abaixo de 768 px; estados da lista
    logic: 'SE a largura é menor que 768 px ENTÃO só os cartões aparecem; SENÃO só a tabela'
    violation: 'o u3-real-csp (cartões em 360 px, tabela em 1280 px) e o real-ui (caso 6) reprovam'
    source: FR1.3, FR2, AC1.6.3, AC1.6.9
  - id: BR5.5
    statement: 'Pela Q14 (A, decisão do fundador em 2026-12-15), o painel "Exportar histórico (CSV)" (real-fiscal-*) fica abaixo das abas, no cartão da prancheta, como desvio nº 40. A exportação não muda (período até 1 ano, datas no fuso da pessoa, limite de 10 por hora, arquivo não guardado no servidor).'
    category: constraint
    applies_to: OrdersScreen, FiscalExportPanel
    trigger: abertura de /real/ordens
    logic: 'SE a tela abre ENTÃO o painel aparece abaixo das abas, com os textos de hoje'
    violation: 'o real-v1-exports (caso 3) e o FiscalExportPanel.test.tsx reprovam'
    source: AC4.1.1, AC1.6.2, Q14, desvio nº 40
  - id: BR5.6
    statement: 'A aba "Condicionais", os diálogos de cancelar saída e o painel de exportação, que não têm prancheta, mantêm os textos, os estados e os data-testid de hoje, no visual dos cartões e das tabelas de Estilo.'
    category: constraint
    applies_to: ConditionalsTab, ConditionalDialog, FiscalExportPanel
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está na prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'o ConditionalsTab.test.tsx, o FiscalExportPanel.test.tsx e o real-v2-exits reprovam'
    source: FR2, AC1.6.3

  # BR6 — Marcas e peças comuns do REAL
  - id: BR6.1
    statement: 'Pela Q1 (A, confirmada pelo fundador em 2026-12-15, que substitui a decisão do intent 261210-restyle-v2 de manter o símbolo), o RealBadge mostra só "REAL", sem o "◆", no par violeta do tema, em todos os lugares onde aparece (menu, topo, lista de bots, assistente, detalhe do bot, P&L e telas do REAL), com os data-testid de hoje; os testes que leem "◆ REAL" (base.test.tsx, real-look.test.tsx e o AppShell.test.tsx da U1) mudam junto, no mesmo commit.'
    category: constraint
    applies_to: RealBadge (features/real/components), PrimaryNav, TopBar, BotList, BotWizard, BotDetail, ModeStep, PnlModeBlock
    trigger: qualquer selo do REAL
    logic: 'SE o selo do REAL aparece ENTÃO o texto é "REAL" do catálogo e a cor vem da variante real do kit; nenhum símbolo escondido fica'
    violation: 'os testes de selo e a comparação lado a lado reprovam'
    source: FR19, FR4.4, AC4.1.1, Q1
  - id: BR6.2
    statement: 'Pela Q1 (A, confirmada pelo fundador em 2026-12-15), o OrderStateBadge mostra só o texto do estado (Proposta, Cotada, Assinada, Enviada, Confirmada, Falhou, Em conferência, Cancelada), sem o símbolo, na variante fixa de hoje (sucesso, erro, atenção, neutro); a ordem em conferência continua com "· Valor reservado: <valor>" quando a tela sabe o valor, formatado pelo money.ts.'
    category: constraint
    applies_to: OrderStateBadge
    trigger: qualquer ordem REAL listada
    logic: 'SE o estado está no catálogo ENTÃO o texto do catálogo; SENÃO o código, na variante neutra, como hoje'
    violation: 'o OrderStateBadge.test.tsx e o real-ui (caso 3: "Confirmada") reprovam'
    source: FR19, AC4.1.1, AC4.1.2, Q1
  - id: BR6.3
    statement: 'Pela Q1 (A, confirmada pelo fundador em 2026-12-15, que substitui a borda lateral mantida no intent 261210-restyle-v2), os cartões do REAL perdem a borda lateral violeta (realCardClasses e realTileClasses saem de real-classes.ts, e nenhum cartão do REAL usa border-l-real); os cartões seguem a prancheta, com a superfície e a linha do tema, raio de 20 px e padding de 28 px (saldo, consentimento, depósito, saque, formulário da W19) ou 24 px (modo e teto da visão geral, P&L, pronto), e os blocos internos com raio de 14 px na superfície discreta. A borda sai só dos cartões do REAL: os avisos ficam como estão, porque são avisos e não cartões — o tom real de noticeClasses (components/screen-classes.ts, usado pelo RealConfirmDialog do assistente de bot), a variante real de components/ui/alert.tsx e o caso dela no badge-alert.test.tsx continuam com border-l-real.'
    category: constraint
    applies_to: real-classes.ts, OverviewScreen, ActivationScreen, DepositWithdrawScreen, ModeScreen, OrdersScreen, RealPnlCard, FiscalExportPanel
    trigger: qualquer cartão do REAL
    logic: 'SE um cartão do REAL é desenhado ENTÃO ele usa as classes do tema, sem cor solta e sem a borda lateral; SE é um aviso (noticeClasses real ou Alert real) ENTÃO a borda lateral fica'
    violation: 'o real-look.test.tsx (casos da borda ajustados) e a comparação lado a lado reprovam'
    source: FR19, AC4.1.1, Q1
  - id: BR6.4
    statement: 'As cinco telas seguem as medidas das pranchetas dentro de ±4 px (FR1.1): main até 1180 px (880 px na ativação), 24 px entre as partes (20 px no depósito e saque e nas ordens), h2 de 17 px nos cartões da visão geral e de 22 px nos cartões de passo e de depósito e saque, pílulas de 44 px (48 px no consentimento, 40 px em "Trocar modo"), campos de 44 px com raio de 12 px e a JetBrains Mono nos valores digitados.'
    category: constraint
    applies_to: as cinco telas do REAL, real-classes.ts
    trigger: cada tela em 1280 px, nos dois temas
    logic: 'SE uma medida passa de ±4 px da prancheta ENTÃO ela é ajustada nas classes, nunca com style'
    violation: 'a comparação lado a lado do fim do intent reprova'
    source: FR1.1, AC4.1.1
  - id: BR6.5
    statement: 'A ordem do HTML de cada tela segue a ordem da prancheta (de cima para baixo e da esquerda para a direita), e o primeiro foco de cada tela é o de hoje (wireframes.md: "Depósito e saque" na W15, a ação do passo na W16, "Copiar" e depois "Valor do saque em SOL" na W18, o primeiro rádio na W19, a primeira aba na W20).'
    category: constraint
    applies_to: as cinco telas do REAL
    trigger: abertura de cada tela
    logic: 'SE a pessoa usa só o teclado ENTÃO o Tab segue a ordem da prancheta e toda ação funciona'
    violation: 'o real-bot-wallet (ativação pelo teclado), o real-ui (casos 2 e 6) e o u3-real-csp reprovam'
    source: FR1.1, AC4.1.1, AC1.6.8

  # BR7 — Invariantes do REAL que a Unit não toca
  - id: BR7.1
    statement: 'O REAL continua desligado por padrão: as telas continuam lendo a liberação e a carteira do bot como hoje, "O REAL ainda não está disponível" aparece com 403 REAL_DISABLED, e o item "Carteira do bot" com o selo REAL só aparece no menu com o REAL ligado no servidor (FR4.4, desvio nº 1).'
    category: policy
    applies_to: RealArea, ActivationScreen, PrimaryNav
    trigger: configuração padrão
    logic: 'SE o REAL está desligado ENTÃO nenhuma tela do REAL aparece no menu e as rotas mostram o estado indisponível, como hoje'
    violation: 'os testes de REAL desligado por padrão e o AppShell.test.tsx reprovam'
    source: FR19, FR4.4, AC4.1.3
  - id: BR7.2
    statement: 'Nenhum caminho do saque muda: o saque para a carteira principal registrada continua disponível a qualquer momento, inclusive com o kill switch, com o REAL desligado, sem a liberação vigente e sem o novo aceite dos termos (project.md, Mandated); a Unit não muda chamada, destino, valor máximo nem confirmação do saque.'
    category: policy
    applies_to: DepositWithdrawScreen, RealArea
    trigger: qualquer mudança desta Unit
    logic: 'SE uma mudança toca o cartão "Sacar" ENTÃO ela é só de visual ou de texto decidido pelo fundador (Q11, Q12), nunca de condição'
    violation: 'os testes de saque sempre disponível reprovam'
    source: FR19
  - id: BR7.3
    statement: 'Os valores do REAL continuam formatados só por features/real/money.ts (formatSolAmount, formatSignedSol, formatToken, parseSol), com as 9 casas decimais de hoje; nas pastas do REAL nenhum valor vira ponto flutuante (o ESLint do bloco REAL_FILES proíbe Number(, o + unário, toFixed, parseFloat, parseInt e Math.round, floor e ceil), e bigint como tipo continua permitido nelas (a proibição de BigInt( e de literal bigint vale só em features/pnl e app/pnl); as 6 casas e os valores das pranchetas são dado de exemplo (FR1.2). Os textos vêm do catálogo features/real/messages.ts, que recebe só os textos novos das pranchetas (contrato C5).'
    category: constraint
    applies_to: features/real/**, realMessages
    trigger: cada valor ou texto do REAL
    logic: 'SE uma tela mostra um valor do REAL ENTÃO ele passa por uma função do money.ts; SE mostra um texto ENTÃO ele vem do catálogo'
    violation: 'o ESLint das pastas do REAL (ponto flutuante), o money.test.ts, a revisão do diff (leitura e formatação fora do money.ts) e o prohibited-terms.test.ts reprovam'
    source: FR19, AC4.1.2
  - id: BR7.4
    statement: 'PAPER e REAL nunca são somados: o cartão do P&L REAL recebe só o P&L REAL, a frase "Separado do PAPER; os valores nunca são somados." fica, e nenhuma tela do REAL mostra total que junte os modos (project.md, Forbidden).'
    category: constraint
    applies_to: RealPnlCard, OverviewScreen
    trigger: cada leitura do P&L REAL
    logic: 'SE o P&L é mostrado ENTÃO só o do REAL, em SOL'
    violation: 'os testes de separação dos modos reprovam'
    source: FR19, AC4.1.2
  - id: BR7.5
    statement: 'A Unit não muda o servidor, o TxSigner, o contrato, as chamadas, as Idempotency-Key, os desafios assinados, os limites, os modos nem as flags do REAL; é mudança só de visual e texto nos apps web e não aciona o portão de carga da publicação (team.md, Testing Posture, "Desempenho").'
    category: policy
    applies_to: a Unit inteira, o resumo da Unit
    trigger: cada commit da Unit
    logic: 'SE o código gerado tocar um arquivo fora de apps/web (ou de apps/web/e2e-captures pela Q3) ENTÃO a mudança volta ao fundador antes do push'
    violation: 'a revisão do ponto de controle reprova'
    source: FR19, AC4.1.3
  - id: BR7.6
    statement: 'As regras do código do REAL continuam: o ESLint das pastas do REAL (sem localStorage, sessionStorage nem console, sem ponto flutuante, sem bibliotecas de transação), a lista fechada de dependências do real-lint.test.ts sem mudança, nenhum style nem atributo style, nenhum <style> sem o nonce, nenhum pacote novo de produção, a CSP sem mudança, os ícones do lucide-react com aria-hidden e os rádios, caixas e campos que os testes dirigem nativos.'
    category: constraint
    applies_to: features/real/**, app/real/**
    trigger: cada commit da Unit
    logic: 'SE um valor visual é calculado ENTÃO ele vira classe ou atributo data-*'
    violation: 'o ESLint, o real-lint.test.ts, o lint-rules.test.ts, o styles-guard.test.ts e a CSP no navegador reprovam'
    source: FR19, AC4.1.2, AC1.6.10, AC1.6.11, AC1.6.13

  # BR8 — Régua comum e provas da parte (US1.6)
  - id: BR8.1
    statement: 'Os textos e rótulos que specs e testes Jest leem mudam junto com o catálogo; cada ajuste confere o mesmo comportamento, nunca apaga caso, não baixa a cobertura e é listado no resumo da Unit; data-testid, data-status, data-state, data-deleted, os id procurados, os papéis e a estrutura (um h1 por tela, tabelas com tbody, tr e td, diálogos com nome, columnheader, listitem) ficam.'
    category: policy
    applies_to: specs do verify.sh e testes Jest das telas do REAL e dos lugares do RealBadge
    trigger: cada mudança de texto ou de layout
    logic: 'SE um teste lê um texto que muda ENTÃO o teste muda no mesmo commit e entra na tabela "Casos afetados"; SE um teste lê um elemento que sai por decisão do fundador ENTÃO o caso passa a conferir a ausência ou o lugar novo, sem sair'
    violation: 'a contagem de casos ou a revisão do fundador reprova'
    source: NFR1, AC1.6.4, AC4.1.1
  - id: BR8.2
    statement: 'No fim da parte, os casos do verify.sh, contados com playwright test --list sobre as pastas dele, são pelo menos 111, sem nenhum caso da base apagado; o Jest do apps/web fica com pelo menos 80% de linhas, com os componentes de src/components/ui contando.'
    category: policy
    applies_to: o resumo da Unit
    trigger: fim da parte
    logic: 'SE a contagem fica abaixo de 111 ou um caso some ENTÃO a parte não fecha'
    violation: 'a parte não fecha'
    source: NFR1.1, NFR2, AC1.6.4, AC1.6.5
  - id: BR8.3
    statement: 'Nenhuma tela desta Unit usa style nem gera o atributo style, nenhum <style> entra sem o nonce, a CSP não muda, nenhum pacote de produção entra, todo texto de interface (inclusive aria-label e o "concluído" do trilho) vem do catálogo features/real/messages.ts, que a varredura de termos proibidos lê, e real-lint.test.ts, lint-rules.test.ts e guest-bundle-test.mjs ficam verdes e sem mudança.'
    category: constraint
    applies_to: apps/web/src/features/real, apps/web/src/app/real
    trigger: cada commit
    logic: 'SE um texto novo entra ENTÃO ele vai ao catálogo do REAL; SE uma cor depende do estado ENTÃO vira classe do tema'
    violation: 'o ESLint, o prohibited-terms.test.ts, os testes de guarda e a CSP no navegador reprovam'
    source: NFR12, NFR13, NFR14, NFR15, AC1.6.10, AC1.6.11, AC1.6.12, AC1.6.13
  - id: BR8.4
    statement: 'A parte B4 começa sem desvio próprio (FR1.6). As diferenças fora da lista fechada foram ao fundador (Q5 a Q14, respondidas com A em 2026-12-15), e a lista ganha os desvios nº 34 (linha da conferência do saldo, Q5), nº 35 (linha do teto atual e frase do caminho, Q6), nº 36 (posições com "Definir stop e alvo", Q8), nº 37 ("Copiar" no "Pronto", Q10), nº 38 (rótulo do valor livre, Q12), nº 39 (oito colunas das ordens, Q13) e nº 40 (exportação do histórico, Q14); as Q1 a Q4, Q7, Q9 e Q11 seguem a prancheta e não abrem desvio. As Q1 e Q7 substituem decisões do intent 261210-restyle-v2 (as três marcas do REAL e "sem seta"). Por decisão do fundador de 2026-12-15, os desvios nº 34 a nº 40 passam a valer para a parte B4 e prevalecem sobre o "B4 nenhum" do AC1.6.1 (e do FR1.6) e o "sem desvio" do AC4.1.1. Uma diferença nova volta ao fundador antes do código, com o próximo número livre (nº 41).'
    category: policy
    applies_to: o plano da geração de código, a lista fechada de desvios e o resumo da Unit
    trigger: cada diferença encontrada
    logic: 'SE uma diferença não está na lista ENTÃO ela vira pergunta; SE a resposta aceita a diferença ENTÃO ela ganha o próximo número livre'
    violation: 'a comparação lado a lado do fim do intent encontra diferença sem decisão'
    source: FR1.4, FR1.5, FR1.6, AC1.6.1, AC1.6.2
  - id: BR8.5
    statement: 'Os estados que o canvas não desenha (carregando, vazio, erro, indisponível, pausado, kill switch, liberação, diálogos de dinheiro, acompanhamento do saque, o menu em painel e o aviso de 360 px) mantêm os textos e a estrutura de hoje, com os cartões, as tabelas e os avisos de Estilo, nos dois temas; nenhum estado novo é inventado.'
    category: constraint
    applies_to: as cinco telas do REAL
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está numa prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'um spec ou teste Jest de estado reprova'
    source: FR2, AC1.6.3
  - id: BR8.6
    statement: 'Toda ação funciona só pelo teclado, com foco visível, rótulos visíveis, cor sempre com texto e grupos de campos em fieldset com legend; em 320 e 360 px a página não rola para o lado, a tabela de ordens dá lugar aos cartões, e os endereços e valores longos quebram dentro do cartão; o contraste das duas paletas continua passando, inclusive o par de sucesso do passo concluído do trilho.'
    category: constraint
    applies_to: as cinco telas do REAL
    trigger: cada tela, nos dois temas
    logic: 'SE um texto é mais largo que o cartão ENTÃO ele quebra dentro do cartão'
    violation: 'o real-ui (caso 6), o u3-real-csp e o teste de contraste reprovam'
    source: NFR9, NFR10, NFR11, AC1.6.7, AC1.6.8, AC1.6.9
  - id: BR8.7
    statement: 'O ponto de controle da parte é o run verde do ci do commit e a aprovação do fundador; o run do captures nos dois temas e a comparação lado a lado das pranchetas WebReal, WebRealAtivacao, WebRealSaque, WebRealModo e WebRealOrdens acontecem uma vez só, no fim do intent (project.md, 2026-12-14). Pela Q3 (A), a captura da W16 responde por page.route a liberação ACTIVE e a carteira 404, só nesse teste da suíte e2e-captures, e fotografa o consentimento.'
    category: policy
    applies_to: o resumo da Unit, apps/web/e2e-captures/captures.spec.ts
    trigger: fim da parte
    logic: 'SE a parte fecha ENTÃO o resumo lista os ajustes de teste, a contagem de casos e os desvios aceitos, e a comparação fica para o fim do intent'
    violation: 'o ponto de controle não é aprovado, ou a W16 fica sem foto na comparação'
    source: AC1.6.1, AC1.6.6, NFR4, Q3
```

## Casos afetados (BR8.1)

Cada caso abaixo continua existindo e entra na lista do resumo da Unit. Com as respostas do fundador (Q1 a Q14, todas A), nenhum spec do `verify.sh` muda: os specs leem `data-testid`, rótulos e textos que ficam, e a referência continua em 111 casos ou mais. Mudam só testes Jest, mais um caso novo na suíte `e2e-captures`, fora do `verify.sh`.

### Specs de ponta a ponta (sem mudança)

| Spec | Por que não muda | Regra |
|---|---|---|
| `e2e/real-ui/real-ui.spec.ts` (casos 1 a 6) | `real-overview-as-of` fica (desvio nº 34); as frases do teto continuam conforme o valor (desvio nº 35); `real-pnl-card` contém "REAL" pelo h2; "Confirmada" e a assinatura abreviada na coluna Transação ficam (desvio nº 39); rádios por `getByLabel`, `real-mode-save`, a frase do efeito no `alertdialog`, o destino abreviado e os 320 px sem mudança | BR1.3, BR1.5, BR1.6, BR4.2 a BR4.4, BR5.3, BR3.3 |
| `e2e/real-bot-wallet/bot-wallet.spec.ts` | não lê "Passo N de 3"; `real-activation-copy` fica (desvio nº 37); os `data-testid` do depósito e do saque ficam | BR2.2 a BR2.5, BR3.2, BR3.3 |
| `e2e/real-v2-exits/real-exits.spec.ts` | "Definir stop e alvo" fica em `/real` (desvio nº 36); `real-mode-save` e o rótulo exato "Automática nas saídas" ficam | BR1.7, BR4.2, BR4.3 |
| `e2e/real-v1-exports/real-exports.spec.ts` | o painel de exportação fica em `/real/ordens` (desvio nº 40) | BR5.5 |
| `e2e/u3-real-csp/real-csp.spec.ts` | lê `real-overview-title-badge`, as abas, a tabela e os cartões pelo `data-testid` | BR1.1, BR5.2, BR5.4 |
| `e2e/real-swap`, `e2e/real-ops`, `e2e/zz-real-discovery`, `e2e/zz-real-close-delete`, `e2e/zz-paper-real-unico` | leem a API ou `data-testid` das telas de bots e P&L | BR8.1 |

### Testes Jest que mudam

| Arquivo e caso de hoje | O que muda na tela | Conferência equivalente depois da U4 | Regra |
|---|---|---|---|
| `components/shell/AppShell.test.tsx` (U1) — `app-nav-real-badge` com "◆ REAL" | o selo do menu perde o "◆" (Q1) | `app-nav-real-badge` com o texto exato "REAL" e sem filho `aria-hidden` | BR6.1 |
| `features/real/components/base.test.tsx` — `real-badge` com "◆ REAL" | o selo perde o "◆" | o selo tem o texto "REAL" e nenhum filho `aria-hidden` | BR6.1 |
| `features/real/components/base.test.tsx` (MoneyConfirmDialog) | diálogo sem valor nem destino sem "Efeito" (Q4) | caso novo: sem valor nem destino, o efeito é um parágrafo com `<testId>-effect` e não há `dt`; com valor, os três pares continuam | BR4.4 |
| `features/real/real-look.test.tsx` — RealBadge "◆ REAL" e o glifo do `OrderStateBadge` | selos sem símbolo (Q1) | o selo do REAL e o do estado sem filho `aria-hidden`, com o mesmo texto e a mesma variante | BR6.1, BR6.2 |
| `features/real/real-look.test.tsx` — casos da borda `border-l-real` (W15, W18, W20) | cartões sem a borda (Q1) | cada caso passa a conferir que nenhum cartão do REAL tem `border-l-real` e que o cartão tem a superfície e a linha do tema | BR6.3 |
| `features/real/real-look.test.tsx` — "a gain … no arrow (BR3.2)" | seta ▲ antes do ganho (Q7) | a seta ▲ escondida antes do valor, na cor de ganho, com o "+" escrito; casos novos: ▼ na perda e nenhuma seta em zero e em "sem preço" | BR1.6 |
| `features/real/real-look.test.tsx` — "W19: each mode is an option card around its native radio…" (`rounded-md`) | o cartão de opção passa ao raio de 16 px da prancheta | o caso confere a classe do raio de 16 px no lugar de `rounded-md`; as demais classes e o rádio nativo sem mudança | BR6.3, BR6.4 |
| `features/real/real-look.test.tsx` — "the total … in JetBrains Mono (BR2.1)" | o total vai à fonte do texto | o total com `tabular-nums` na fonte do texto; as partes e o P&L na Mono | BR1.2 |
| `features/real/screens/OrdersScreen.test.tsx` — "shows date in the time zone, token, side, amounts…" (`real-order-row-state-*` com "✔ Confirmada") e "an ambiguous order is \"Em conferência\" with its icon and the reserved amount" ("⟳ Em conferência · Valor reservado: 0,200000000 SOL") | estados sem símbolo (Q1) | os casos conferem "Confirmada" e "Em conferência · Valor reservado: 0,200000000 SOL", sem o glifo; o título do segundo caso troca "with its icon" por "with its text" | BR6.2 |
| `features/real/components/OrderStateBadge.test.tsx` — tabela de estados, "⟳ Em conferência · Valor reservado …", "✔ Confirmada" | estados sem símbolo (Q1) | só a variante e o texto ("Confirmada", "Em conferência · Valor reservado: 0,200000000 SOL"), na linha e no cartão | BR6.2 |
| `features/real/screens/ActivationScreen.test.tsx` — "Passo 1/2/3 de 3" | o trilho troca o "Passo N de 3" (Q2) | cada caso confere o item com `aria-current="step"` ("1 · Termos do REAL", "2 · Consentimento", "3 · Pronto") e o "concluído" dos anteriores; casos novos: trilho ausente nos estados sem passo, "Cancelar" com `href` "/" e sem chamada (Q9), rótulo "Endereço da carteira do bot" sem dois-pontos | BR2.2, BR2.4, BR2.5 |
| `features/real/screens/OverviewScreen.test.tsx` — "Modo: Assinada" | h2 "Modo" e o nome | `real-overview-mode` com "Assinada" e o h2 "Modo" no cartão; caso novo: a seção do saldo com o nome "Saldo" | BR1.2, BR1.4 |
| `features/real/screens/OverviewScreen.test.tsx` — "…in its own card with the REAL label (S31)" (`real-pnl-badge`) | o selo sai do h2 (Q7) | o cartão tem o h2 "P&L REAL (com taxas)", nenhum selo dentro dele e só o P&L REAL; `real-cap-current` sem mudança (desvio nº 35) | BR1.6 |
| `features/real/screens/ModeScreen.test.tsx` | h1 "Modo do REAL"; "Salvar modo"; "(atual)" num `span` | casos novos: o h1 e o texto do botão; o rótulo continua "Assinada (atual)" | BR4.1 a BR4.3 |
| `features/real/screens/OrdersScreen.test.tsx` | h1, tablist, região e cabeçalho da data | casos novos: o h1 "Ordens", a tablist "Ordens", a região "Tabela de ordens REAL" e "Data e hora (seu fuso)"; as oito colunas e os valores sem mudança (desvio nº 39) | BR5.1, BR5.3 |
| `features/real/screens/DepositWithdrawScreen.test.tsx` | frase do depósito (Q11); nota do saque (Q12) | caso novo da frase "…para o endereço da carteira do bot:" e da nota; o caso "Disponível para saque agora" sem mudança (desvio nº 38) | BR3.2, BR3.3 |
| `features/real/screens/ExitsScreens.test.tsx`, `FiscalExportPanel.test.tsx`, `ConditionalsTab.test.tsx` | só o visual | sem mudança | BR1.7, BR5.5, BR5.6 |
| `e2e-captures/captures.spec.ts` (fora do `verify.sh`) — W16 | captura via `page.route` (Q3) | caso novo da W16 no passo do consentimento, nos dois temas, em 1280 e 360 px | BR8.7 |

Ficam sem mudança, porque a borda lateral sai só dos cartões: `badge-alert.test.tsx` (variante `real` do `Alert` com `border-l-real`), `RealConfirmDialog.test.tsx` e `styles-guard.test.ts` (o literal de exemplo). Testes da U3 que leem o `RealBadge` só pelo `data-testid` ou por "REAL" (`BotDetail.test.tsx`, `BotScreens.test.tsx`, `PnlModeBlock*.test.tsx`) continuam passando; se algum ler "◆", ele muda no mesmo commit e entra na lista do resumo.

## Resumo

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.8 | visão geral: h1 e largura, cartão do saldo, linha da conferência (desvio nº 34), cartão do modo, teto com a linha atual e a frase do caminho (desvio nº 35), P&L REAL com setas e sem selo no h2 (Q7), posições e saídas (desvio nº 36), estados sem prancheta |
| BR2 | BR2.1 a BR2.6 | ativação: h1 e largura, trilho das etapas (Q2), passo dos termos sem prancheta, consentimento com "Cancelar" (Q9), "Pronto" com "Copiar" (desvio nº 37), estados |
| BR3 | BR3.1 a BR3.5 | depósito e saque: cartões lado a lado, frase da prancheta (Q11), cartão "Sacar" com os dois rótulos (desvio nº 38) e a nota (Q12), saque sempre disponível, avisos |
| BR4 | BR4.1 a BR4.5 | modo: h1 "Modo do REAL", cartões de opção nativos, "Salvar modo", diálogo sem "Efeito" (Q4), estados |
| BR5 | BR5.1 a BR5.6 | ordens: h1 "Ordens", abas, oito colunas (desvio nº 39), cartões abaixo de 768 px, exportação (desvio nº 40), aba e diálogos sem prancheta |
| BR6 | BR6.1 a BR6.5 | marcas comuns: selo REAL sem "◆", estados sem símbolo e cartões sem a borda lateral (Q1), medidas e ordem das pranchetas |
| BR7 | BR7.1 a BR7.6 | invariantes do REAL: desligado por padrão, saque sempre disponível, valores só por `money.ts`, modos nunca somados, nada no servidor, regras do código |
| BR8 | BR8.1 a BR8.7 | régua comum: ajustes de teste, 111 casos e 80%, CSP, catálogo e guardas, desvios nº 34 a nº 40 (próximo livre nº 41), estados sem prancheta, teclado e 360 px, ponto de controle com a W16 |

## Assumptions & Open Questions

None.
