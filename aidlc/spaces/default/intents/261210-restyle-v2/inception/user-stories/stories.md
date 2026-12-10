# Histórias de usuário — Reestilização v2

Base: `inception/requirements-analysis/requirements.md` (FR1 a FR11, NFR1 a NFR13), `personas.md`, `user-stories-questions.md` (Q1 a Q3), `ideation/scope-definition/intent-backlog.md` (B1 a B5), `ideation/rough-mockups/wireframes.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`business-overview.md`, `component-inventory.md`).

As histórias seguem as partes do backlog (Q1). Nas histórias de tela, cada critério confere três coisas (Q3):
- o visual do canvas, ou do guia de estilo (`Estilo.dc.html`), nos dois temas;
- que nada rola para o lado em 360 px;
- que os specs da tela continuam verdes, sem mudança.

"Os dois temas" quer dizer o claro e o escuro. "Os specs" são todos os que o `verify.sh` roda; a referência é de 125 casos em 29 arquivos (NFR5).

## Grupo 1 — Base do tema e fatia de ponta a ponta (B1, Must)

### US1.1 — Abrir o app no tema claro

Como **Clara (P1)**, quero que o app abra num tema claro e suave, para sentir que estou num produto financeiro em que posso confiar.

- **AC1.1.1** — Given é minha primeira visita (nada guardado no navegador), When abro qualquer tela do `apps/web`, Then a tela aparece na paleta clara do canvas, mesmo que o sistema esteja em modo escuro.
- **AC1.1.2** — Given o arquivo de tema do app, When o teste de paridade roda, Then a paleta clara e a escura declaram o mesmo conjunto de variáveis, cada uma com o próprio `color-scheme`, e nenhuma tela usa cor fora do tema (inclusive a sobreposição dos diálogos e o ícone do app).
- **AC1.1.3** — Given as duas paletas, When o teste de contraste roda, Then todo par de texto passa de 4,5:1 e toda borda de campo e anel de foco passam de 3:1, nas duas paletas, inclusive os pares das seis variantes do selo.
- **AC1.1.4** — Given uma cor reprovada no teste de contraste, When ela é corrigida, Then a correção é feita só no arquivo de tema e listada para o fundador.

Prioridade: Must. Depende de: nada. INVEST: independente, pequena (só o tema), testável no Jest.

### US1.2 — Trocar para o tema escuro

Como **Clara (P1)**, quero um botão "Tema escuro" que troca o tema na hora e se lembra da minha escolha, para usar o app à noite sem cansar a vista.

- **AC1.2.1** — Given estou numa tela com sessão ou sem sessão, When procuro o botão, Then o "Tema escuro" está no topo (com sessão) ou no cabeçalho (sem sessão), alcançável pelo teclado, com nome acessível e `aria-pressed="false"`.
- **AC1.2.2** — Given o tema claro, When clico em "Tema escuro", Then a tela passa à paleta escura na hora, o botão fica com `aria-pressed="true"` e a escolha fica guardada no navegador; nada é enviado à API.
- **AC1.2.3** — Given o tema escuro, When clico de novo, Then a tela volta ao claro e essa escolha fica guardada.
- **AC1.2.4** — Given tenho outra aba do app aberta, When troco o tema nesta aba, Then a outra aba só muda de tema quando eu recarregar ou navegar nela.

Prioridade: Must. Depende de: US1.1. INVEST: pequena, testável no Jest e no spec da fatia.

### US1.3 — Ver o tema escolhido desde o primeiro instante

Como **Clara (P1)**, quero que o tema escuro escolhido apareça desde o primeiro instante da página, sem um clarão do tema claro, para a troca parecer bem-feita.

- **AC1.3.1** — Given escolhi o tema escuro, When recarrego a página, Then a primeira pintura já está no tema escuro, sem piscar o claro, e o navegador não registra nenhuma violação de CSP (spec de ponta a ponta novo, só de leitura, que o fundador acrescenta ao `verify.sh`).
- **AC1.3.2** — Given o armazenamento do navegador está bloqueado, ou o valor guardado está ausente, inválido ou ilegível, When abro a página, Then ela aparece no tema claro e nenhum erro aparece na tela.
- **AC1.3.3** — Given o script do tema, When os testes rodam, Then o script leva o nonce da requisição, é o único arquivo do app que usa `dangerouslySetInnerHTML` (teste de guarda) e o texto dele não mudou desde o aprovado.
- **AC1.3.4** — Given a configuração do app, When a CI roda, Then a CSP do `apps/web` continua sem `'unsafe-inline'`, nenhum pacote novo de produção entrou (nem `next-themes`) e os testes de segurança que leem o código continuam verdes.

Prioridade: Must. Depende de: US1.2. INVEST: concentra o risco R-02; testável no Jest e no navegador.

### US1.4 — Ler o app na fonte e nos selos novos

Como **Clara (P1)**, quero textos na Plus Jakarta Sans e selos em que cada cor tem um só sentido e o texto diz o estado, para entender cada tela sem decorar símbolos.

- **AC1.4.1** — Given qualquer tela, When ela carrega, Then os textos usam a Plus Jakarta Sans e os números a JetBrains Mono, servidas pelo próprio app; a Inter não aparece mais.
- **AC1.4.2** — Given um selo de estado ou de modo, When ele aparece, Then usa uma das seis variantes do canvas (modo PAPER, modo REAL, sucesso, atenção, erro, neutro), não leva ícone e o texto diz o estado; o dado `unknown` usa a variante neutro.
- **AC1.4.3** — Given um selo cujo texto com símbolo é lido por algum spec ou teste Jest, When ele ganha o visual novo, Then o texto fica como está e o caso entra na lista do fundador.
- **AC1.4.4** — Given um h1 com o selo do modo, When um leitor de tela o lê, Then os glifos "◆" e "◇" continuam escondidos (`aria-hidden`).

Prioridade: Must. Depende de: US1.1. INVEST: pequena, testável no Jest.

### US1.5 — Usar a moldura e os componentes novos

Como **Clara (P1)**, quero o menu lateral, o topo, os botões, os campos, os cartões, as abas e os diálogos no estilo do canvas, para o app inteiro parecer um produto só.

- **AC1.5.1** — Given uma tela com sessão em 1280 px, When ela carrega, Then o menu lateral e o topo seguem `WebNav.dc.html` e `WebTop.dc.html`, nos dois temas.
- **AC1.5.2** — Given uma tela em 360 px, When ela carrega, Then o menu vira painel, o aviso "feita para computador" aparece com o mesmo texto e `data-testid` de hoje, e nada rola para o lado, nos dois temas.
- **AC1.5.3** — Given os componentes do kit (`src/components/ui`), When os testes rodam, Then nenhum usa `style=`, nenhum gera `<style>` sem nonce, nenhum tem texto próprio e o kit é igual nos dois apps.
- **AC1.5.4** — Given um campo, um botão ou uma aba, When navego pelo teclado, Then o foco fica visível nos dois temas.

Prioridade: Must. Depende de: US1.1, US1.4. INVEST: pequena, testável no Jest e nas capturas.

### US1.6 — Entrar, ver o painel e o scanner no visual novo

Como **Clara (P1)**, quero entrar, ver o painel e consultar o scanner no visual do canvas, para o primeiro contato com o produto já passar confiança.

- **AC1.6.1** — Given as telas W1 (entrar), W2 (painel) e W3 (scanner), When abro cada uma, Then ela segue a prancheta do canvas (`Entrar`, `Main` e `PainelEscuro`, `Scanner` e `ScannerEscuro`) nos dois temas.
- **AC1.6.2** — Given essas telas, When o `verify.sh` roda, Then todos os specs continuam verdes sem mudança, com o mesmo h1, as mesmas seções e a mesma ordem.
- **AC1.6.3** — Given um dado de mercado ausente no scanner, When a linha aparece, Then o valor continua `unknown` (nunca zero), agora com o selo neutro.
- **AC1.6.4** — Given os estados carregando, vazio e erro dessas telas, When aparecem, Then seguem o guia de estilo nos dois temas e continuam distintos entre si.
- **AC1.6.5** — Given 360 px, When abro cada tela, Then nada rola para o lado e as tabelas largas rolam dentro da própria região, nos dois temas.

Prioridade: Must. Depende de: US1.1 a US1.5. INVEST: é a fatia de ponta a ponta do esqueleto.

### US1.7 — Revisar cada parte pelas capturas

Como **Rafael (P2)**, quero as capturas de todas as telas dos dois apps nos dois temas no fim de cada parte, para aprovar o visual sem abrir tela por tela.

- **AC1.7.1** — Given o fim de uma parte (B1 a B4, e o B5 quando entrar), When disparo o workflow `captures`, Then ele fotografa todas as telas dos dois apps nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit, num só run.
- **AC1.7.2** — Given o limite do job subiu para 180 minutos, When o run termina, Then ele terminou dentro do limite; se passar, o caso vai para o fundador antes de dividir o run.
- **AC1.7.3** — Given as capturas de uma parte, When as reviso, Then a minha aprovação é o critério de saída da parte; uma tela quebrada volta para correção antes da parte seguinte.

Prioridade: Must. Depende de: US1.6 para o primeiro run. INVEST: testável pelo run do workflow.

## Grupo 2 — Telas do PAPER (B2, Must)

### US2.1 — Acompanhar meus bots PAPER no visual novo

Como **Clara (P1)**, quero a lista, a criação, o assistente e o detalhe dos bots no visual novo, para criar e acompanhar bots com a mesma confiança do painel.

- **AC2.1.1** — Given as telas W4 (Meus bots), W5 (Novo bot) e W7 (detalhe do bot), When abro cada uma, Then ela segue a prancheta (`WebBots`, `WebBotNovo`, `WebBot`) nos dois temas, com o mesmo h1 de hoje.
- **AC2.1.2** — Given o assistente W6, que não tem prancheta própria, When avanço pelas etapas, Then ele segue o guia de estilo e a base de `WebBotNovo` nos dois temas, sem layout novo.
- **AC2.1.3** — Given os estados dos bots (rascunho, ativo, pausado, excluído), When aparecem, Then usam as variantes do selo com o texto de hoje, e os atributos `data-status` e `data-deleted` não mudam.
- **AC2.1.4** — Given essas telas, When o `verify.sh` roda e abro cada uma em 360 px, Then os specs dos bots continuam verdes sem mudança e nada rola para o lado, nos dois temas.

Prioridade: Must. Depende de: US1.6. INVEST: grupo de telas com o mesmo objetivo (Q2).

### US2.2 — Ver o resultado e a minha conta no visual novo

Como **Clara (P1)**, quero o resultado (P&L) e a conta no visual novo, para conferir meu desempenho e meus dados com clareza.

- **AC2.2.1** — Given W8 (Resultado) e W9 (Conta), When abro cada uma, Then ela segue `WebPnl` e `WebConta` nos dois temas, com o mesmo h1 de hoje.
- **AC2.2.2** — Given o resultado mostra o simulado e o real, When a tela aparece, Then os blocos continuam separados, sem total geral, e cada valor fica na própria unidade (US$ no PAPER, SOL no REAL).
- **AC2.2.3** — Given essas telas, When o `verify.sh` roda e abro cada uma em 360 px, Then os specs continuam verdes sem mudança e as tabelas largas rolam dentro da própria região, nos dois temas.

Prioridade: Must. Depende de: US1.6. INVEST: pequena.

### US2.3 — Entrar por convite e ler os termos no visual novo

Como **Clara (P1)**, quero o convite, o novo aceite, os termos e a privacidade no visual novo, para a primeira entrada e os textos legais parecerem do mesmo produto.

- **AC2.3.1** — Given W10 e W11 (convite), W12 (novo aceite), W13 (termos) e W14 (privacidade), When abro cada uma, Then ela segue `WebConvite`, `WebNovoAceite` e `WebTermos` nos dois temas; W11 e W14 usam o mesmo leiaute da prancheta da tela irmã.
- **AC2.3.2** — Given o texto dos termos e da privacidade, When a tela aparece, Then o texto legal e os avisos obrigatórios não mudam; só o visual muda.
- **AC2.3.3** — Given os estados de erro e de versão não encontrada dos termos, When aparecem, Then seguem o guia de estilo nos dois temas, com o h1 de hoje.
- **AC2.3.4** — Given essas telas, When o `verify.sh` roda e abro cada uma em 360 px, Then os specs continuam verdes sem mudança e nada rola para o lado, nos dois temas.

Prioridade: Must. Depende de: US1.6. INVEST: pequena.

## Grupo 3 — Telas do REAL no `apps/web` (B3, Must)

### US3.1 — Cuidar da carteira do bot no visual novo

Como **Clara (P1)**, quero a visão geral, a ativação, o depósito e saque, o modo e as ordens do REAL no visual novo, para confiar ao bot o meu dinheiro real.

- **AC3.1.1** — Given W15, W16, W18, W19 e W20, When abro cada uma, Then ela segue a prancheta (`WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo`, `WebRealOrdens`) nos dois temas, com o h1 de hoje e o selo REAL.
- **AC3.1.2** — Given a rota `/real/carteira` (W17), When a abro, Then ela continua redirecionando para `/real`.
- **AC3.1.3** — Given os valores do REAL, When aparecem, Then continuam formatados só pelo `features/real/money.ts`, em SOL, e nunca somados com o PAPER.
- **AC3.1.4** — Given o saque, When a tela aparece com o kill switch acionado ou o REAL desligado, Then o saque continua disponível, como hoje.
- **AC3.1.5** — Given essas telas, When o `verify.sh` roda e abro cada uma em 360 px, Then os specs do REAL continuam verdes sem mudança e nada rola para o lado, nos dois temas.

Prioridade: Must. Depende de: US2.1 (ordem do backlog). INVEST: telas com o mesmo objetivo; sem regra nova.

## Grupo 4 — `apps/admin` (B4, Must)

### US4.1 — Usar o admin com o tema novo e a marca grafite

Como **Rafael (P2)**, quero o admin com o mesmo tema claro e escuro do web e a marca grafite, para operar o produto com o visual aprovado.

- **AC4.1.1** — Given o `apps/admin`, When abro qualquer tela pela primeira vez, Then ela aparece no tema claro, e o botão "Tema escuro" funciona como no web (troca na hora, guarda no navegador, `aria-pressed`).
- **AC4.1.2** — Given o arquivo de tema do admin, When o teste de paridade roda, Then ele só difere do web na cor de marca grafite, que passa no contraste nas duas paletas.
- **AC4.1.3** — Given escolhi o tema escuro no admin, When recarrego a página, Then a primeira pintura já está no escuro, o script leva o nonce que o layout do admin agora lê, e os testes do script e as capturas conferem isso.
- **AC4.1.4** — Given a CSP do admin, When a CI roda, Then ela não fica mais frouxa do que hoje; o `'unsafe-inline'` que já existe em `style-src` está na lista de pendências do fundador.

Prioridade: Must. Depende de: US1.1 a US1.5. INVEST: pequena.

### US4.2 — Operar convites, kill switch, metas e pedidos no visual novo

Como **Rafael (P2)**, quero a entrada, o acesso restrito, o estado do sistema, os convites, o feedback, o filtro padrão, as metas, o kill switch e os pedidos LGPD no visual novo, para operar o dia a dia com clareza.

- **AC4.2.1** — Given a entrada, A1 a A9, When abro cada tela, Then ela segue a prancheta do canvas (`AdminEntrar`, `AdminEstado`, `AdminConvites`, `AdminFeedback`, `AdminFiltro`, `AdminMetas`, `AdminKillSwitch`, `AdminPedidos`, `AdminPedidoNovo`, `AdminPedido`) nos dois temas, com o h1 de hoje.
- **AC4.2.2** — Given o acesso restrito (403), que não tem prancheta, When aparece, Then segue o guia de estilo nos dois temas, com o h1 de hoje.
- **AC4.2.3** — Given o estado do sistema, When aparece, Then o elemento com `data-state="known|unknown"` continua um elemento próprio (não vira componente do Radix) e o teste Jest dele continua verde.
- **AC4.2.4** — Given essas telas, When os testes rodam e abro cada uma em 360 px, Then os testes continuam verdes sem mudança e nada rola para o lado, nos dois temas.

Prioridade: Must. Depende de: US4.1. INVEST: grupo de telas com o mesmo objetivo (Q2).

### US4.3 — Cuidar do REAL e dos textos legais no admin no visual novo

Como **Rafael (P2)**, quero as telas do REAL e dos termos no admin no visual novo, com as abas do REAL, para acompanhar usuários, divergências e o kill switch REAL com o mesmo visual.

- **AC4.3.1** — Given A10 a A15, When abro cada tela, Then ela segue a prancheta (`AdminRealUsuarios`, `AdminRealUsuario`, `AdminRealDivergencias`, `AdminRealKillSwitch`, `AdminRealRestauracao`, `AdminRealTokens`) e as abas de `AdminRealTabs`, nos dois temas, com o h1 e o selo REAL de hoje.
- **AC4.3.2** — Given A16 (termos) e A17 (privacidade), When abro cada uma, Then segue `AdminTermos` nos dois temas, sem o menu da moldura, e o texto legal não muda.
- **AC4.3.3** — Given essas telas, When os testes rodam e abro cada uma em 360 px, Then os testes continuam verdes sem mudança e nada rola para o lado, nos dois temas.

Prioridade: Must. Depende de: US4.1. INVEST: pequena.

## Grupo 5 — Gráficos do canvas (B5, Should)

### US5.1 — Ver o gráfico do resultado e a tendência do token

Como **Clara (P1)**, quero o gráfico do resultado no painel e a tendência no scanner, para enxergar a evolução sem ler número por número.

- **AC5.1.1** — Given a API de hoje já entrega a série de dados de um gráfico, When abro a tela, Then o gráfico aparece como no canvas, nos dois temas, sem rota nem contrato novo.
- **AC5.1.2** — Given a API de hoje não entrega a série de um gráfico, When o desenho funcional confere, Then aquele gráfico fica fora deste intent e entra na lista de um intent futuro.
- **AC5.1.3** — Given um ponto do gráfico sem dado, When o gráfico aparece, Then o ponto aparece como `unknown`, nunca como zero, e nenhum texto que os specs leem muda.
- **AC5.1.4** — Given o gráfico, When aparece, Then a cor nunca é o único sinal (há rótulo ou legenda em texto) e ele não usa estilo inline.

Prioridade: Should. Depende de: US1.6. INVEST: condicional; não bloqueia as demais.

## Dependências

```mermaid
flowchart LR
  US1_1["US1.1"] --> US1_2["US1.2"] --> US1_3["US1.3"]
  US1_1 --> US1_4["US1.4"] --> US1_5["US1.5"]
  US1_3 --> US1_6["US1.6"]
  US1_5 --> US1_6 --> US1_7["US1.7"]
  US1_6 --> US2_1["US2.1"] --> US3_1["US3.1"]
  US1_6 --> US2_2["US2.2"]
  US1_6 --> US2_3["US2.3"]
  US1_5 --> US4_1["US4.1"] --> US4_2["US4.2"]
  US4_1 --> US4_3["US4.3"]
  US1_6 --> US5_1["US5.1"]
```

Em texto: a base do tema (US1.1 a US1.5) vem antes da fatia (US1.6). A fatia libera as telas do PAPER (US2.1 a US2.3), os gráficos (US5.1) e o primeiro run de capturas (US1.7). As telas do REAL (US3.1) vêm depois dos bots (US2.1). O admin (US4.1 a US4.3) depende só da base.

## Assumptions & Open Questions

None.
