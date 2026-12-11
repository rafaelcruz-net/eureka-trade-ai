# Regras — U3 `u3-real-screens`

Base:
- `inception/user-stories/stories.md` (US3.1);
- `inception/requirements-analysis/requirements.md` (FR5, FR8, FR10, NFR5, NFR7, NFR8, NFR10, NFR11, NFR12);
- `inception/refined-mockups/mockups.md` (seções 3 e 5);
- as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`;
- `functional-design-questions.md` (Q1 a Q3);
- as regras da U1 sobre o sentido das variantes do selo e a da U2 sobre o estado em andamento.

A U3 não tem entidade de domínio nem dado novo, e as regras são de apresentação. Nenhuma delas cria rota, contrato, texto lido por spec ou regra de negócio. Os casos do REAL que o `team.md` lista em "Testes obrigatórios por risco" (saque sempre disponível, REAL e PAPER separados, nenhuma soma) continuam sendo provados pelos testes de hoje, que não mudam.

```yaml
rules:
  - id: BR1.1
    statement: Cada estado de uma ordem REAL usa uma variante fixa do selo.
    category: calculation
    applies_to: OrderStateBadge, na tabela e nos cartões de W20 e onde mais o selo aparece
    trigger: o selo do estado da ordem é desenhado
    logic: IF CONFIRMED THEN success; IF FAILED THEN error; IF AMBIGUOUS THEN warning; IF PROPOSED, QUOTED, SIGNED ou SENT THEN warning; IF CANCELLED THEN neutral; IF o estado está fora do mapa THEN neutral, com o texto cru de hoje
    violation: o teste Jest do mapa de variantes das ordens falha
    source: AC3.1.1, FR5 [Q1; U1 Q2; U2 Q1]
  - id: BR1.2
    statement: O selo da ordem mantém o símbolo, o texto, o valor reservado e o data-testid de hoje.
    category: constraint
    applies_to: OrderStateBadge
    trigger: qualquer troca de marcação no selo
    logic: IF o selo é desenhado THEN leva o símbolo de hoje num span aria-hidden, o texto de realMessages.orderStates e, na ordem AMBIGUOUS com valor conhecido, o valor reservado formatado pelo money.ts, com o data-testid que a tela passa; os testes Jest que leem "✔ Confirmada", "⟳ Em conferência · Valor reservado …" e "✖ Falhou" não mudam
    violation: OrdersScreen.test.tsx ou real-look.test.tsx falha
    source: AC3.1.1, NFR5 [team.md, Selo de seis variantes]
  - id: BR1.3
    statement: O RealBadge mantém o texto "◆ REAL", o símbolo escondido e o data-testid de hoje, no par violeta da U1.
    category: constraint
    applies_to: o selo REAL no h1 de W15, W16, W18, W19 e W20 e nos cartões
    trigger: uma tela do REAL é desenhada
    logic: IF a tela é do REAL THEN o h1 de hoje leva o RealBadge ao lado do texto; o selo não muda de texto nem de test id
    violation: base.test.tsx, real-look.test.tsx ou AppShell.test.tsx falha
    source: AC3.1.1, NFR5
  - id: BR1.4
    statement: Os sinônimos state, simulated e unknown saem do selo do apps/web quando o OrderStateBadge deixa de usá-los.
    category: policy
    applies_to: components/ui/badge.tsx e badge-alert.test.tsx do apps/web
    trigger: depois da troca do OrderStateBadge
    logic: IF nenhum arquivo do apps/web usa mais state, simulated ou unknown como variante THEN as três saem do cva do selo e do teste de sinônimos, e a guarda badge-variants.test.ts passa a varrer também features/real; a troca do OrderStateBadge, a saída das três variantes, o ajuste do badge-alert.test.tsx e a ampliação da guarda entram no mesmo commit, para a CI não ficar vermelha entre eles; o selo do admin fica para a U4
    violation: tsc acusa um uso restante ou a guarda falha
    source: FR5, NFR10 [U1 e U2, code-summary: os sinônimos saem na U3]
  - id: BR2.1
    statement: Cada tela do REAL segue a prancheta dela nos dois temas, com o h1 de hoje.
    category: policy
    applies_to: W15 (WebReal), W16 (WebRealAtivacao), W18 (WebRealSaque), W19 (WebRealModo) e W20 (WebRealOrdens)
    trigger: a tela é aberta
    logic: IF a tela tem prancheta THEN cartões na superfície do tema com o raio do kit, títulos de seção, a JetBrains Mono nos valores em SOL e nos endereços, botões e campos do kit; os textos, os rótulos, os papéis e os data-testid são os de hoje
    violation: a captura da parte B3 diverge da prancheta, ou um teste ou spec que lê texto falha
    source: AC3.1.1, FR8
  - id: BR2.2
    statement: Os cartões do REAL mantêm a borda lateral na cor do REAL.
    category: policy
    applies_to: realCardClasses e realTileClasses
    trigger: um cartão do REAL é desenhado
    logic: IF o cartão é do REAL THEN mantém border-l-4 border-l-real, agora no violeta do tema (U1), como sinal do dinheiro real que não depende só do selo; o resto do cartão segue a prancheta
    violation: real-look.test.tsx falha
    source: AC3.1.1, NFR8
  - id: BR2.3
    statement: A ativação (W16) mantém "Passo N de 3" e o h2 de cada etapa, cada etapa num cartão.
    category: policy
    applies_to: ActivationScreen
    trigger: a ativação é aberta em qualquer etapa
    logic: IF a etapa é a 1, a 2 ou a 3 THEN o texto "Passo N de 3" de hoje e o cartão da etapa com o h2 de hoje; o trilho com os nomes das etapas da prancheta não entra
    violation: ActivationScreen.test.tsx ou um spec do REAL que procura o título da etapa falha
    source: AC3.1.1 [Q3]
  - id: BR2.4
    statement: O modo (W19) mostra cada modo como cartão de opção, com rádio nativo.
    category: policy
    applies_to: ModeScreen, ModeSelector
    trigger: a tela do modo é aberta
    logic: IF a tela mostra os modos THEN cada um num cartão de opção com o rádio nativo de hoje, o nome, a descrição e o "(atual)" de hoje; o cartão escolhido fica com a borda e o fundo de destaque do tema; as classes ficam em features/real, sem usar as da U2
    violation: ModeScreen.test.tsx ou o spec que usa check() no rádio falha
    source: AC3.1.1, NFR5 [team.md, Controles que os testes dirigem; unit-of-work.md, U3 não usa nada da U2]
  - id: BR2.5
    statement: As ordens (W20) mantêm as abas, a tabela em 1280 px e os cartões em 360 px de hoje.
    category: constraint
    applies_to: OrdersScreen, OrdersTabs, ConditionalsTab
    trigger: a tela de ordens é aberta
    logic: IF a tela abre THEN as abas Ordens e Condicionais com role tablist, tab e tabpanel de hoje, em trilho segmentado; a tabela com tbody, tr, td e columnheader de hoje; os cartões abaixo do ponto de quebra de hoje
    violation: OrdersScreen.test.tsx, real-look.test.tsx ou o spec real-ui falha
    source: AC3.1.1, NFR5
  - id: BR3.1
    statement: Os valores do REAL continuam formatados só pelo money.ts, em SOL, e nunca somados com o PAPER.
    category: constraint
    applies_to: todas as telas da U3
    trigger: um valor em lamports aparece
    logic: IF um valor do REAL aparece THEN vem de uma função de features/real/money.ts; nenhum bigint fora do money.ts; nenhuma soma entre um valor do REAL e um do PAPER
    violation: money.test.ts, real-lint.test.ts ou um teste de separação de modos falha
    source: AC3.1.3, FR10
  - id: BR3.2
    statement: Os valores do P&L REAL não ganham seta; a cor de alta e baixa do tema acompanha o sinal escrito.
    category: policy
    applies_to: RealPnlCard (realizado e não realizado)
    trigger: o P&L REAL aparece com valor conhecido
    logic: IF o valor é positivo THEN o texto de hoje com o "+" na cor --gain; IF negativo THEN o texto de hoje com o "−" na cor --loss; IF zero ou unknown THEN a cor do texto normal; o sinal vem de uma função do money.ts que devolve gain, loss ou zero para um bigint, e lamportsSign(texto) passa a chamar essa mesma função depois de converter o texto, para existir uma só regra de sinal; nenhum texto novo
    violation: RealPnlCard ou DashboardRealPnl.test.tsx falha, ou o texto lido muda
    source: AC3.1.3, NFR8 [Q2]
  - id: BR4.1
    statement: O saque continua disponível com o kill switch acionado, com o REAL desligado ou sem a liberação vigente.
    category: constraint
    applies_to: DepositWithdrawScreen (W18) e o atalho de saque em W15
    trigger: a tela aparece com o kill switch acionado, o REAL desligado ou sem liberação
    logic: IF qualquer dessas condições vale THEN o cartão Sacar aparece com os botões habilitados como hoje; a troca de visual não muda condição nenhuma
    violation: DepositWithdrawScreen.test.tsx, real-look.test.tsx ou o spec real-bot-wallet falha
    source: AC3.1.4 [project.md, Mandated]
  - id: BR4.2
    statement: As telas da U3 não usam localStorage nem guardam valor no navegador.
    category: constraint
    applies_to: features/real e app/real
    trigger: qualquer mudança nessas pastas
    logic: IF o código está em features/real ou app/real THEN segue as regras do ESLint dessas pastas, sem localStorage; o botão "Tema escuro" vem da moldura da U1
    violation: o ESLint ou real-lint.test.ts falha
    source: NFR11 [unit-of-work.md, Fronteiras da U3]
  - id: BR5.1
    statement: Nenhum spec de ponta a ponta muda, e os data-testid, os textos, os papéis e a estrutura que eles leem continuam iguais.
    category: constraint
    applies_to: as telas W15 a W20 e os specs do REAL do verify.sh
    trigger: qualquer mudança de marcação
    logic: IF um spec lê um elemento THEN ele continua com o mesmo seletor, texto e papel; a referência do verify.sh é de 126 casos em 30 arquivos
    violation: o verify.sh falha no run do ci
    source: AC3.1.5, NFR5
  - id: BR5.2
    statement: Em 360 px nenhuma tela do REAL rola para o lado, nos dois temas.
    category: constraint
    applies_to: W15 a W20
    trigger: a tela é aberta em 360 px
    logic: IF a largura é 360 px THEN a largura do documento não passa da janela; tabelas largas rolam dentro do TableScroll de hoje; valores e endereços longos quebram dentro do cartão
    violation: os specs de largura do REAL (real-ui, u3-real-csp, zz-real-close-delete, zz-real-discovery) falham no tema claro, ou a captura de 360 px mostra rolagem no escuro
    source: AC3.1.5, NFR7
  - id: BR5.3
    statement: W17 (/real/carteira) continua só redirecionando para /real.
    category: constraint
    applies_to: app/real/carteira/page.tsx
    trigger: a rota é aberta
    logic: IF a rota /real/carteira é aberta THEN redireciona para /real como hoje; o arquivo não muda
    violation: o spec ou o teste do redirecionamento falha
    source: AC3.1.2
  - id: BR6.1
    statement: As telas da U3 vão às capturas da parte B3 nos dois temas, e o que ficou de fora vai para a lista do fundador.
    category: policy
    applies_to: W15 a W20
    trigger: o fim da U3
    logic: IF a U3 termina THEN o code-summary lista para o fundador os símbolos mantidos nos selos, a seta do P&L (REAL e W2), o trilho de etapas da ativação e a borda lateral do REAL; o run do captures da parte B3 é a prova visual
    violation: o resumo da Unit não traz a lista
    source: NFR12, US1.7 [Q2, Q3]
```

## Assumptions & Open Questions

None.
