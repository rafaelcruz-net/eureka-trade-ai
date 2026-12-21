# Regras da U4 (u4-real)

Entradas:
- `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US4.1 a US4.6);
- `inception/requirements-analysis/requirements.md` (FR7, FR8, FR10, NFR1 a NFR7, NFR10);
- `inception/domain-design/components.md` (WebReal e CapturesSuite);
- `inception/contract-design/contract-summary.md`: nenhum contrato novo nesta Unit;
- as pranchetas WebReal, WebRealAtivacao, WebRealSaque, WebRealModo e WebRealOrdens;
- as respostas de `functional-design-questions.md` (Q1 a Q12).

A U4 não muda a API, o TxSigner, o banco nem o contrato. Todas as regras são de interface, conferidas por testes Jest e pelos specs de ponta a ponta. A exceção é a BR4.16, que fecha o intent com o run completo do `captures` e a comparação final.

```yaml
rules:
  - id: BR4.1
    statement: O saque continua disponível nos mesmos casos de hoje e só para a carteira principal registrada; a troca de visual não muda nenhuma condição do saque.
    category: policy
    applies_to: /real/deposito-saque (DepositWithdrawScreen, RealArea com withdrawal)
    trigger: abrir a tela de depósito e saque em qualquer estado do REAL
    logic: IF a carteira do bot foi lida THEN o cartão "Sacar" é sempre desenhado e "Sacar", "Sacar tudo" e "Vender tudo e sacar" nunca ficam desabilitados, com kill switch acionado, REAL pausado, REAL desligado, sem liberação vigente ou com termos novos pendentes; a tela não lê a liberação antes da carteira, usa a API que não redireciona ao novo aceite, valida só o valor (positivo, até 9 casas, até o saldo livre) e manda o pedido sem destino, que é sempre a carteira principal vinda do servidor
    violation: teste Jest ou spec de ponta a ponta do saque vermelho; mudança recusada na revisão
    source: AC4.3.2, FR7.3, Mandated (saque sempre disponível)
  - id: BR4.2
    statement: '"Sacar" usa a cor principal (variante primary do botão do canvas), nunca a variante money do guia Estilo.'
    category: policy
    applies_to: botão real-withdraw-submit
    trigger: desenho do cartão "Sacar"
    logic: IF o botão "Sacar" é desenhado THEN usa canvasButtonVariants primary, peso 700, 15 px, padding 22 px; "Sacar tudo" e "Vender tudo e sacar" usam secondary; com o kill switch acionado o botão continua na cor principal e habilitado
    violation: teste Jest de classes vermelho
    source: AC4.3.1, FR7.3, DV-02, Q6
  - id: BR4.3
    statement: Os valores em SOL continuam com 9 casas decimais, formatados só por features/real/money.ts, sem arredondar nem truncar.
    category: constraint
    applies_to: todos os valores do REAL nas cinco telas
    trigger: exibição de um valor em lamports
    logic: IF um valor do REAL é exibido THEN passa por money.ts com as 9 casas de hoje; nenhuma regra nova de apresentação de dinheiro entra nesta Unit; valor ausente continua "sem dado" e valor sem preço continua "sem preço", nunca zero
    violation: ESLint das pastas do REAL, teste de money.ts ou spec com "0,030000000 SOL" vermelho
    source: Q1, Forbidden (ponto flutuante em dinheiro), Mandated (unknown nunca zero)
  - id: BR4.4
    statement: Botões e links-pílula das telas do REAL usam o botão do canvas, e o kit compartilhado com o admin não muda.
    category: constraint
    applies_to: features/real (telas e componentes)
    trigger: desenho de um botão ou de um link com aparência de botão
    logic: IF o controle é a ação principal da prancheta THEN canvasButtonVariants primary (700, 15 px) ELSE secondary (borda btn-border sobre bg-card, 600); altura 44 px (40 px em "Trocar modo", 48 px na ativação); nenhum link com aparência de botão é sublinhado; button.tsx, card.tsx, dialog.tsx, alert-dialog.tsx, input.tsx e label.tsx do kit compartilhado ficam iguais
    violation: teste de paridade do admin ou teste Jest de classes vermelho
    source: AC4.1.1, AC4.2.1, AC4.3.1, AC4.4.1, AC4.5.1, FR1.3, NFR2
  - id: BR4.5
    statement: A visão geral segue WebReal, com três partes de hoje mantidas como desvio e a nota fixa do teto da prancheta.
    category: validation
    applies_to: /real (OverviewScreen, RealPnlCard) e /real/carteira
    trigger: abrir /real ou /real/carteira
    logic: IF /real/carteira THEN redireciona para /real; o cartão "Saldo" tem padding 28, o total 44/700 e os quatro blocos bg-muted com rótulo 12 px e valor Mono sem peso 500; Modo, Teto e P&L REAL são cartões com padding 24 e h2 17/700; ficam "Saldo conferido em …", a linha "Teto: X (máximo Y)" com "Ajustado pelo administrador" e as posições com "Definir stop e alvo"; a nota do teto mostra as duas frases fixas abaixo do formulário, cada uma num elemento próprio; o campo do teto é o campo do canvas e o botão alinha pela base do campo
    violation: teste Jest da tela ou spec real-ui vermelho
    source: AC4.1.1, FR7.1, Q2
  - id: BR4.6
    statement: A ativação segue WebRealAtivacao, com o "Pronto" tracejado só depois da ativação e o endereço inteiro com "Copiar".
    category: validation
    applies_to: /real/ativacao (ActivationScreen, ActivationSteps)
    trigger: abrir /real/ativacao sem carteira do bot
    logic: o trilho de pílulas continua (sem número em bolinha, sucesso, REAL e neutro); o consentimento é um cartão de 28 px com h2 22/700, o aviso da assinatura no CanvasNotice com o escudo simples, o campo do canvas e "Assinar na carteira" e "Cancelar" com 48 px; IF a ativação terminou THEN o "Pronto" aparece com borda tracejada btn-border, raio 20 e padding 24, sem o sobretítulo da prancheta, com o endereço inteiro, "Copiar" e "Ir para Depósito e saque"; o passo dos Termos do REAL tem o mesmo visual, com a caixa nativa e a ordem do Tab de hoje
    violation: teste Jest da tela ou spec real-bot-wallet vermelho
    source: AC4.2.1, FR7.2, Q3, Q4
  - id: BR4.7
    statement: O depósito e saque segue WebRealSaque, com o endereço do depósito inteiro e os dois rótulos do valor livre.
    category: validation
    applies_to: /real/deposito-saque
    trigger: abrir a tela com a carteira lida
    logic: grade de dois cartões de 28 px com h2 22/700; "Depositar" com o endereço inteiro no bloco de raio 12 e "Copiar" secundário; "Sacar" com o destino abreviado em Mono, blocos em duas colunas fixas com padding 12 e rótulo 12 px, campo na largura do cartão, três botões (BR4.2) e a nota final; IF a pausa é DIVERGENCE, RESTORE ou RESTORE_CHECK_PENDING THEN o rótulo é "Disponível para saque agora" ELSE "Disponível para saque"
    violation: teste Jest da tela ou spec real-bot-wallet e real-ui vermelho
    source: AC4.3.1, FR7.3, Q5
  - id: BR4.8
    statement: O modo segue WebRealModo, com os cartões de opção do canvas sobre rádios nativos e o nome acessível de hoje.
    category: validation
    applies_to: /real/modo (ModeScreen, ModeSelector)
    trigger: abrir /real/modo
    logic: o formulário é um cartão de 28 px com a legenda 20/700; cada opção usa optionCardClasses (raio 16, padding 16, gap 14; escolhida com borda primary e bg-option-selected), o rádio nativo de 18 px, o rótulo só com o nome (e "(atual)") e a descrição por aria-describedby; "Salvar modo" é primary com padding 24; IF nada mudou THEN o botão fica desabilitado com "Escolha um modo diferente do atual."; IF as saídas não estão ligadas THEN "Automática nas saídas" fica desabilitada com "Em breve" no lugar da descrição e opacidade 60%
    violation: teste Jest da tela ou specs real-ui, real-v2-exits e u3-real-csp vermelhos
    source: AC4.4.1, FR7.4, Q7
  - id: BR4.9
    statement: Os diálogos de confirmação do REAL continuam alertdialog, no visual do diálogo do canvas.
    category: constraint
    applies_to: MoneyConfirmDialog e ModalDialog (teto, ativação, saque, modo, cancelar saída)
    trigger: abrir uma confirmação
    logic: o diálogo usa o mesmo primitivo de hoje, com as classes de canvas-dialog.tsx (raio 24, padding 28, --shadow-dialog, bg-card, título 20/700, texto text-text-secondary, botões à direita com gap 10, "Cancelar" secundário e "Confirmar" primary) e o <style> com o nonce da requisição; o foco inicial continua em "Cancelar"; ficam os pares Valor, Destino e Efeito dos diálogos de dinheiro
    violation: teste base.test.tsx, spec real-ui ou u3-real-csp vermelho; violação de CSP
    source: AC4.4.1, FR8.2, Q8, NFR1
  - id: BR4.10
    statement: As ordens seguem WebRealOrdens no visual, com as oito colunas de hoje, Lado antes de Token, o mint abreviado e a data de hoje.
    category: validation
    applies_to: /real/ordens (OrdersScreen, OrderStateBadge, FiscalExportPanel)
    trigger: abrir /real/ordens
    logic: as abas continuam role="tab" com aria-selected, no trilho segmentedGroupClasses, com 40 px, padding 18, texto inativo text-text-secondary e a selecionada em bg-segment-active sem borda; o painel é o cartão de raio 20 com padding 8×12 e a região de rolagem "Tabela de ordens REAL"; o cabeçalho é em caixa alta 12 px 600 muted; as colunas são Data e hora (seu fuso), Lado, Token, Quantidade, Saída, Taxa, Estado e Transação; o token é o mint 4+4; o estado é o selo do kit; IF largura < 768 px THEN cartões ELSE tabela; "Carregar mais" e a exportação CSV ficam no visual do canvas
    violation: teste Jest da tela ou specs real-ui, real-v1-exports e u3-real-csp vermelhos
    source: AC4.5.1, FR7.5, Q9, Q10
  - id: BR4.11
    statement: A aba "Condicionais" segue a mesma tabela das ordens e mostra o estado num selo.
    category: validation
    applies_to: ConditionalsTab
    trigger: abrir a aba "Condicionais"
    logic: mesmo cartão, mesmo cabeçalho e linhas da tabela das ordens; estado no selo do kit, OPEN, PENDING_SIGNATURE e CANCELLING em atenção, FILLED em sucesso, FAILED em erro, CANCELLED e EXPIRED no neutro, com o texto de hoje ("Aberta", "Cancelada") dentro do selo; ficam as colunas, "Cancelar saída" e os testids
    violation: teste Jest da aba ou spec real-v2-exits vermelho
    source: AC4.5.1, Q11
  - id: BR4.12
    statement: Os avisos de estado do REAL (pausa, kill switch, termos novos pendentes, liberação não vigente) ficam no aviso do canvas, com ícone e texto.
    category: constraint
    applies_to: PauseBanner, ReleaseStatus, aviso do kill switch e de termos pendentes
    trigger: estado do REAL diferente do normal
    logic: o aviso usa o CanvasNotice de atenção; o "⛔" em texto vira o ícone do lucide-react com aria-hidden, sempre ao lado do texto; a frase "O saque continua disponível." fica nos avisos de pausa
    violation: teste Jest de classes ou da tela vermelho
    source: FR8.1, Q12, NFR3
  - id: BR4.13
    statement: Os estados que as pranchetas não desenham continuam, no visual da própria tela.
    category: validation
    applies_to: as cinco telas do REAL
    trigger: carregando, erro, vazio, REAL indisponível, sem carteira, sem carteira compatível, carteira recusou, consentimento vencido, acompanhamento do saque, venda total, paginação
    logic: cada estado de hoje continua com o mesmo comportamento, os mesmos testids e o mesmo texto, em cartões, avisos, selos e botões do canvas; "Tentar de novo" é botão secundário
    violation: teste Jest das telas vermelho
    source: FR8.1, AC4.1.1 a AC4.5.1
  - id: BR4.14
    statement: A U4 não muda a API, o TxSigner, o banco, o contrato nem o visual do admin.
    category: constraint
    applies_to: apps/api, apps/txsigner, openapi-guest.yaml, apps/admin
    trigger: geração de código da U4
    logic: IF um elemento da prancheta precisa de dado que a API não manda THEN vira desvio (DV-04), nunca leitura nova; IF um arquivo novo só do web entra no kit THEN entra na lista fechada do parity.test.ts do admin; nenhuma variável do tema que o admin usa muda de valor
    violation: check:api, teste de paridade ou theme.test.ts vermelho
    source: unit-of-work U4 (Fronteira), NFR2, DV-04
  - id: BR4.15
    statement: Os specs e os testes das telas do REAL continuam com os mesmos testids, papéis, rótulos e estrutura, e nenhum caso é apagado nesta Unit.
    category: constraint
    applies_to: apps/web/e2e (real-bot-wallet, real-ui, real-v2-exits, real-v1-exports, u3-real-csp) e os testes Jest de features/real
    trigger: geração de código da U4
    logic: os testids, os papéis (alertdialog, tab, tabpanel, region, radio), os rótulos lidos por getByLabel exato e a ordem do Tab ficam; cada toHaveClass que muda com o canvas muda junto, confere o mesmo comportamento e é listado no resumo da Unit; o OrdersScreen.test.tsx muda só a ordem das colunas; nenhum caso sai
    violation: contagem de casos menor que a do commit de partida da U4
    source: NFR5, Testing Posture (troca de visual com canvas)
  - id: BR4.16
    statement: O intent fecha com um run completo do captures (todas as telas do app e o apps/admin, nos dois temas) e a comparação lado a lado de cada tela com a sua prancheta, aprovada pelo fundador.
    category: policy
    applies_to: apps/web/e2e-captures e o resumo da Unit
    trigger: fim da U4 com a CI verde
    logic: o run completo serve também como o run das telas do REAL da parte B4 (e das partes B2 e B3, adiadas para o fim por decisão do fundador); o resumo da Unit traz o tempo, as telas, o SHA e uma tabela por tela com captura, prancheta e desvios, pela lista de conferência da FR10.4; os casos do verify.sh são contados contra a referência da B1, com os casos apagados por decisão do fundador nas U2 e U3 listados à parte
    violation: comparação não entregue ou não aprovada; o intent não fecha
    source: AC4.6.1, AC4.6.2, FR10.2, FR10.3, FR10.4
```

## Resumo das regras

| Grupo | Regras |
|---|---|
| Dinheiro e saque | BR4.1 (saque disponível), BR4.2 ("Sacar" na cor principal), BR4.3 (9 casas por `money.ts`) |
| Telas do REAL | BR4.5 (visão geral), BR4.6 (ativação), BR4.7 (depósito e saque), BR4.8 (modo), BR4.10 (ordens), BR4.11 (condicionais) |
| Comuns | BR4.4 (botões do canvas e kit compartilhado), BR4.9 (diálogos), BR4.12 (avisos), BR4.13 (estados) |
| Fronteira e testes | BR4.14 (sem API nem admin), BR4.15 (testes sem perda) |
| Fechamento do intent | BR4.16 (run completo e comparação final) |
