# Histórias de Usuário: fidelidade do app web ao canvas

Entradas: `inception/requirements-analysis/requirements.md`, `personas.md`, `codekb/eureka-trader-ai/component-inventory.md`, `inception/practices-discovery/team-practices.md` e as respostas de `user-stories-questions.md`. Um épico por parte (Q2). "Prancheta" é a do canvas em `docs/design/reestilizacao-v2/canvas/`. Em todas as telas valem a CSP sem mudança, os critérios de acessibilidade do beta e, em 360 px, nenhuma rolagem lateral (NFR1, NFR3, NFR4).

Regra comum de comparação (FR10.4, Q5, Q6): em 1280 px, cada tela é comparada com a sua prancheta nos dois temas; o escuro é comparado com a prancheta aberta no modo escuro do canvas (no painel e no scanner, com a prancheta escura separada); a lista de conferência cobre layout, cartões, tipografia, cores, links e botões, selos e textos; até 2 px numa medida não conta; abaixo de 1280 px confere-se que em 360 px a página não rola para o lado, que as regiões ficam na mesma ordem da prancheta e que o menu vira painel lateral.

## Épico 1: Base (parte B1)

### US1.1 Base visual sem regras que mudam o visual

Como convidado do beta, quero que links, botões, textos e listas tenham o visual do canvas, para reconhecer de imediato o que é ação e o que é texto.

- **AC1.1.1** Dado o `globals.css` do app, quando ele é lido, então só traz a entrada do Tailwind, o tema e a base de `html`, `body` e foco visível, sem regra para `a`, `p`, `dl`, `dd`, `ul`, `ol`, `table`, `th`, `strong`, `b`, `fieldset`, h2 e h3.
- **AC1.1.2** Dado um link com aparência de botão, quando a tela é aberta nos dois temas, então ele não é sublinhado; dado um link de texto, então ele tem a cor de link do canvas e o sublinhado.
- **AC1.1.3** Dado o arquivo de tema, quando ele é lido, então traz as sombras, os raios, a escala tipográfica, a cor de link e as medidas que se repetem do canvas nas duas paletas, e o teste de contraste passa nos dois temas.

Prioridade: Must. Depende de: —. INVEST: pequena o bastante para uma Unit, testável pelo teste de estilos, pelo de tema e pelo spec da fatia.

### US1.2 Kit de componentes no visual do canvas

Como convidado do beta, quero que botões, cartões, selos, campos, tabelas, avisos e diálogos sigam o canvas, para que todas as telas tenham o mesmo visual.

- **AC1.2.1** Dado o kit de `src/components/ui`, quando um componente é mostrado, então segue os valores do canvas (botão em pílula com o principal em 700, cartão com raio 20, campo de 44 px com 15 px, selo 12/600 com raio 6).
- **AC1.2.2** Dado um componente que o admin também usa, quando ele muda, então o visual do admin continua igual; dado um visual que só o app pede, então ele fica num arquivo só do app, listado no teste de paridade.

Prioridade: Must. Depende de: US1.1.

### US1.3 Fonte Plus Jakarta Sans 500

Como fundador, quero o peso 500 onde a prancheta o pede, para o texto ficar igual ao canvas.

- **AC1.3.1** Dado o app, quando a prancheta pede 500 num texto, então o navegador usa o arquivo local da Plus Jakarta Sans 500.
- **AC1.3.2** Dado o teste de fontes, quando ele roda, então aceita até 122.880 bytes, confere o arquivo novo nas pastas dos dois apps e no `OFL.txt`, e o admin não carrega o peso 500.

Prioridade: Must. Depende de: —.

### US1.4 Moldura: menu e topo

Como convidado do beta, quero o menu e o topo do canvas, para navegar como no protótipo aprovado.

- **AC1.4.1** Dado o menu, quando a tela é aberta, então segue WebNav (logo e "MemeTrade", itens com ícone de 20 px, 44 px, raio 12, item ativo com fundo e peso 600, "Carteira do bot" com o selo REAL, sem sublinhado).
- **AC1.4.2** Dado o topo, quando a tela é aberta, então segue WebTop (h1 24/700 com o selo do modo, e "Tema escuro", "Enviar feedback", a carteira num chip e "Sair" em pílulas de 40 px).
- **AC1.4.3** Dada uma tela, quando o topo é mostrado, então o selo segue a prancheta da tela: painel com PAPER e REAL lado a lado, telas do PAPER com "MODO PAPER (simulado)" e telas do REAL com "REAL".

Prioridade: Must. Depende de: US1.1, US1.2.

### US1.5 Entrada

Como convidado do beta, quero a entrada do canvas, para começar pela tela que foi aprovada.

- **AC1.5.1** Dada a rota `/entrar`, quando ela é aberta, então segue a prancheta Entrar (painel de apresentação e cartão de 420 px com raio 24 e sombra, h1 "Entrar", aviso e "Conectar Phantom" em largura total).
- **AC1.5.2** Dada a entrada, quando ela é mostrada, então traz a frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade" com os dois links, vinda do catálogo de textos.
- **AC1.5.3** Dado um login, quando ele termina, então nenhum aceite dos termos é registrado; o aceite continua explícito no convite e no novo aceite.

Prioridade: Must. Depende de: US1.1, US1.2.

### US1.6 Filtro do `captures` e comparação da B1

Como fundador, quero comparar as telas da B1 com as pranchetas antes de aprovar a parte, para não repetir o intent anterior.

- **AC1.6.1** Dada a suíte do `captures`, quando ela recebe a lista de telas da parte, então fotografa só essas telas e grava no registro deste intent; o texto pronto da mudança do `captures.yml` é entregue nesta parte.
- **AC1.6.2** Dado o run da B1, quando ele termina, então traz todas as telas do app e do admin nos dois temas, e o admin está igual ao de antes.
- **AC1.6.3** Dado o fim da B1, quando o resumo da Unit é escrito, então traz uma tabela por tela (captura, prancheta e desvios) com a lista de conferência, o guia Estilo conferido pelas telas da parte, a contagem de casos medida no commit de partida e o spec `canvas-fidelity-slice` com os casos novos (botão que é link sem sublinhado e nenhuma violação de CSP, nos dois temas).

Prioridade: Must. Depende de: US1.1 a US1.5.

## Épico 2: Painel e scanner (parte B2)

### US2.1 Painel

Como convidado do beta, quero o painel do canvas, para ver meus saldos, o P&L, os tokens do scanner e meus bots como no protótipo.

- **AC2.1.1** Dado o painel, quando ele é aberto, então segue Main no claro e PainelEscuro no escuro (aviso, dois cartões de saldo com valor 40/700, "P&L PAPER" com 1D/7D/30D, "Do scanner" e "Seus bots" com "Novo bot" e a tabela Nome, Modo, Estado, P&L, Última ordem).
- **AC2.1.2** Dados os saldos, quando são mostrados, então os modos PAPER e REAL ficam em cartões separados e nunca são somados.
- **AC2.1.3** Dados os estados de carregando, vazio e erro, quando aparecem, então seguem os cartões e avisos da prancheta; os `data-testid` que os specs leem continuam.

Prioridade: Must. Depende de: US1.4, US2.2.

### US2.2 Última ordem de cada bot

Como convidado do beta, quero ver quando foi a última ordem de cada bot em "Seus bots", para saber se ele está operando.

- **AC2.2.1** Dado um bot com ordens, quando o painel é aberto, então a coluna "Última ordem" mostra a data e a hora da última ordem dele, no fuso do usuário.
- **AC2.2.2** Dado um bot sem ordem, quando o painel é aberto, então a coluna mostra "desconhecido", nunca uma data inventada.
- **AC2.2.3** Dado o contrato `openapi-guest.yaml`, quando a leitura é acrescentada, então os tipos do app são gerados de novo, os testes de contrato passam e um bot de outra conta nunca aparece (403 ou 404).

Prioridade: Must. Depende de: —.

### US2.3 Scanner

Como convidado do beta, quero o scanner do canvas, para filtrar e comparar tokens como no protótipo.

- **AC2.3.1** Dado o scanner, quando ele é aberto, então segue Scanner no claro e ScannerEscuro no escuro (topo com a hora, aviso das fontes, cartão de filtros, cartão "Tokens" com 7 colunas e cabeçalho sem maiúsculas, cartão de detalhe ao lado).
- **AC2.3.2** Dado o topo do scanner, quando é mostrado, então traz só "Tema escuro" e a carteira, sem "Enviar feedback" e "Sair".
- **AC2.3.3** Dados a busca de token e os estados de carregando, vazio, erro e "desconhecido", quando acontecem, então funcionam como hoje, no visual da prancheta.

Prioridade: Must. Depende de: US1.4.

### US2.4 Comparação da B2

Como fundador, quero comparar o painel e o scanner com as pranchetas antes de aprovar a parte.

- **AC2.4.1** Dado o fim da B2, quando o `captures` roda só com as telas da parte, então o resumo da Unit traz a tabela por tela com a lista de conferência, nos dois temas, e a contagem de casos sem perda.

Prioridade: Must. Depende de: US2.1 a US2.3.

## Épico 3: Resto do PAPER (parte B3)

### US3.1 Lista de bots

Como convidado do beta, quero a lista de bots do canvas, para ver e abrir meus bots.

- **AC3.1.1** Dada a rota `/bots`, quando ela é aberta, então segue WebBots (filtro de estado, contagem, "Criar bot" e a tabela Nome, Estado, Seleção, P&L, Ações com "Abrir" ou "Retomar" em botão de borda).
- **AC3.1.2** Dados os estados de carregando, vazio e erro, quando aparecem, então seguem os cartões da prancheta.

Prioridade: Must. Depende de: US1.4.

### US3.2 Novo bot

Como convidado do beta, quero o assistente de novo bot do canvas, para criar um bot PAPER passo a passo.

- **AC3.2.1** Dadas as rotas `/bots/new` e `/bots/new/[botId]`, quando são abertas, então seguem WebBotNovo (etapas em pílulas numeradas, opções em cartão, "Voltar" e "Criar rascunho").
- **AC3.2.2** Dados os controles que os testes dirigem, quando a tela muda, então continuam elementos nativos.

Prioridade: Must. Depende de: US1.4.

### US3.3 Detalhe do bot

Como convidado do beta, quero o detalhe do bot do canvas, para acompanhar e controlar o bot.

- **AC3.3.1** Dada a rota `/bots/[botId]`, quando ela é aberta, então segue WebBot (estado com Pausar, Encerrar e Excluir, quatro números, "Filtros em uso" e "Tokens do último ciclo").
- **AC3.3.2** Dados os diálogos de excluir e de encerrar, quando abrem, então seguem o diálogo de WebRealModo (raio 24, 28 px, sombra, título 20/700, botões à direita).

Prioridade: Must. Depende de: US1.4.

### US3.4 P&L

Como convidado do beta, quero a tela de P&L do canvas, para entender meu resultado simulado.

- **AC3.4.1** Dada a rota `/pnl`, quando ela é aberta, então segue WebPnl (períodos, caixa "Comparar com o período anterior", quatro números, "P&L por bot" e "Ledger e conciliação").

Prioridade: Must. Depende de: US1.4, US3.5.

### US3.5 Comparação com o período anterior

Como convidado do beta, quero comparar o P&L com o período anterior, para ver se o resultado melhorou.

- **AC3.5.1** Dado o período Hoje ou 7 dias, quando marco a caixa, então cada número mostra também o valor do período anterior, só do PAPER, em decimal exato.
- **AC3.5.2** Dado o período 30 dias ou Tudo, quando a tela é aberta, então a caixa fica desligada, com uma explicação.
- **AC3.5.3** Dado que falta dado do período anterior, quando marco a caixa, então o valor anterior mostra "desconhecido", nunca zero.
- **AC3.5.4** Dada a leitura nova, quando ela entra, então os testes de resultado conhecido são escritos antes do código, o contrato e os tipos do app mudam juntos, os testes de contrato passam, a conta de outro usuário nunca aparece e, se for leitura pesada, ela entra no cenário de carga.

Prioridade: Must. Depende de: —.

### US3.6 Conta

Como convidado do beta, quero a tela de conta do canvas, para ver meus dados e fazer pedidos sobre eles.

- **AC3.6.1** Dada a rota `/conta`, quando ela é aberta, então segue WebConta ("Seus dados" com três caixas e os links, e "Pedidos sobre os seus dados (LGPD)").

Prioridade: Must. Depende de: US1.4.

### US3.7 Convite e página não encontrada

Como convidado do beta, quero o convite do canvas, para entrar no beta com o meu código.

- **AC3.7.1** Dadas as rotas `/convite` e `/convite/[codigo]`, quando são abertas, então seguem WebConvite (cabeçalho simples, "Entrar com convite" e "Você foi convidado" com o aceite explícito).
- **AC3.7.2** Dada uma rota inexistente, quando é aberta, então a página segue o cabeçalho simples e o cartão de WebConvite.

Prioridade: Must. Depende de: US1.1, US1.2.

### US3.8 Novo aceite

Como convidado do beta, quero o novo aceite do canvas, para aceitar uma versão nova dos termos.

- **AC3.8.1** Dada a rota `/novo-aceite`, quando ela é aberta, então segue WebNovoAceite (coluna de 720 px, dois resumos com links e as duas caixas com "Aceitar e continuar").

Prioridade: Must. Depende de: US1.1, US1.2.

### US3.9 Termos e privacidade

Como convidado do beta, quero os termos e a privacidade do canvas, para ler os textos com o índice ao lado.

- **AC3.9.1** Dadas as rotas `/termos` e `/privacidade`, quando são abertas, então seguem WebTermos (cabeçalho com "Entrar", índice "Nesta página", artigo com h1 36/700 e seções em caixas, rodapé).

Prioridade: Must. Depende de: US1.1, US1.2.

### US3.10 Comparação da B3

Como fundador, quero comparar as telas da B3 com as pranchetas antes de aprovar a parte.

- **AC3.10.1** Dado o fim da B3, quando o `captures` roda só com as telas da parte, então o resumo da Unit traz a tabela por tela com a lista de conferência, nos dois temas, e a contagem de casos sem perda.

Prioridade: Must. Depende de: US3.1 a US3.9.

## Épico 4: Telas do REAL (parte B4)

### US4.1 Carteira do bot

Como fundador, quero a visão geral da carteira do bot do canvas.

- **AC4.1.1** Dada a rota `/real`, quando ela é aberta, então segue WebReal (saldo 44/700 com "Depósito e saque" e "Ordens", quatro caixas, "Modo", "Teto de operação" e "P&L REAL (com taxas)"); `/real/carteira` continua redirecionando para `/real`.

Prioridade: Must. Depende de: US1.4.

### US4.2 Ativação da carteira do bot

Como fundador, quero a ativação do canvas.

- **AC4.2.1** Dada a rota `/real/ativacao`, quando ela é aberta, então segue WebRealAtivacao (etapas em pílulas, "Consentimento" com teto inicial e o cartão tracejado "Pronto").

Prioridade: Must. Depende de: US1.4.

### US4.3 Depósito e saque

Como fundador, quero o depósito e o saque do canvas.

- **AC4.3.1** Dada a rota `/real/deposito-saque`, quando ela é aberta, então segue WebRealSaque ("Depositar" com endereço e "Copiar"; "Sacar" com destino, saldos, valor e os três botões), com "Sacar" na cor principal, registrado como desvio do guia Estilo.
- **AC4.3.2** Dado o saque, quando a tela muda, então ele continua disponível nos mesmos casos de hoje e só para a carteira principal registrada.

Prioridade: Must. Depende de: US1.4.

### US4.4 Modo do REAL

Como fundador, quero a tela de modo do canvas.

- **AC4.4.1** Dada a rota `/real/modo`, quando ela é aberta, então segue WebRealModo (três opções em cartão, "Salvar modo" e o diálogo de confirmação com sombra).

Prioridade: Must. Depende de: US1.4.

### US4.5 Ordens REAL

Como fundador, quero a tela de ordens do canvas.

- **AC4.5.1** Dada a rota `/real/ordens`, quando ela é aberta, então segue WebRealOrdens (abas "Ordens" e "Condicionais" e a tabela com os selos de estado); a aba "Condicionais" segue a mesma tabela.

Prioridade: Must. Depende de: US1.4.

### US4.6 Comparação da B4 e run final

Como fundador, quero comparar as telas do REAL e, no fim, todas as telas com as pranchetas, para liberar a publicação.

- **AC4.6.1** Dado o fim da B4, quando o `captures` roda com as telas do REAL, então o resumo da Unit traz a tabela por tela com a lista de conferência, nos dois temas.
- **AC4.6.2** Dado o fim do intent, quando o run completo do `captures` termina, então todas as telas do app e do admin estão comparadas e aprovadas, e a contagem de casos não perdeu nenhum.

Prioridade: Must. Depende de: US4.1 a US4.5 e US1.6.

## Dependências

```
US1.1 -> US1.2 -> US1.4 -> (US2.1, US2.3, US3.x, US4.x)
US1.1, US1.2 -> US1.5, US3.7, US3.8, US3.9
US2.2 -> US2.1        US3.5 -> US3.4
US1.1..US1.5 -> US1.6;  cada épico -> a sua história de comparação
```
