# Feasibility & Constraints — Perguntas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: NEVER afrouxar a CSP do `apps/web` sem uma decisão registrada do fundador.
- [memory:M2] `aidlc/spaces/default/memory/project.md#Forbidden`: NEVER somar os modos PAPER e REAL num total geral.
- [memory:M3] `aidlc/spaces/default/memory/project.md#Mandated`: ALWAYS exigir, para implantar um SHA na mainnet, `ci` e `security` verdes, a aprovação do fundador e, quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, um run verde do `load-test` do mesmo SHA.
- [memory:M4] `aidlc/spaces/default/memory/team.md#Testing Posture`: a lista do scanner é leitura pesada do servidor e está no cenário de carga das rotas novas; uma mudança só de visual nos apps web não aciona o portão do `load-test`.

Base: `ideation/intent-capture/intent-statement.md` (Q1 a Q8 da captura, todas com A), a comparação de 2026-12-13 e a investigação deste estágio (`investigation-notes.md`, nesta pasta), que comparou o `apps/admin` e as telas `Web*` ainda não cobertas com o canvas.

**O que já se sabe e não depende de pergunta:**

- **"Criar bot PAPER com este token" não precisa de servidor.** O assistente já recebe o token do scanner no endereço (`?chain=&mint=`), já começa em "Escolher tokens" com ele e já mostra "Token vindo do scanner adicionado à seleção.". Falta só o botão no detalhe do token.
- **Base de casos:** o `verify.sh` tem 110 casos em 31 arquivos (29 pastas) no commit de partida `0367a99`, cujo código dos apps é o mesmo do `b08d6de`. "Sem apagar caso" usa esse número.
- **O admin já está perto do canvas.** Os textos de menu, colunas, campos e diálogos conferem um a um. As diferenças ficam na moldura (o h1 sobe ao topo), na entrada (os dois botões de carteira sempre à vista e textos mais curtos), em layouts (Estado, Feedback, Kill switch REAL) e em rótulos do REAL ("Vigente" no lugar de "Ativa"). Tudo isso segue o canvas, pela régua da captura. Os conflitos estão na Q4.
- **As telas do REAL do web já têm os textos do canvas.** As 24 frases conferidas já estão no catálogo, e o que muda é o layout.
- **Fontes:** as famílias já são as do canvas (Plus Jakarta Sans e JetBrains Mono). O que o fundador notou vem de outras três coisas:
  - o h1 do canvas tem peso 700 e espaçamento −0,02em, e o do app tem peso 600;
  - o canvas usa texto de 15 px, e o app usa 16 px e 14 px;
  - o canvas usa a JetBrains Mono 500, que o app não serve e por isso desenha em 400.

  O ajuste segue o canvas e entra o arquivo da Mono 500 nos dois apps. É um arquivo de fonte com licença OFL, não um pacote. A lista do `font-guard.test.ts` muda junto.
- **CSP:** o canvas não tem tamanho calculado em estilo. Ícones, minigráficos, o painel do login e o detalhe fixo cabem em classes e atributos SVG, sem `style` [memory:M1].
- **Captures:** a suíte de capturas não fotografa o detalhe do token. Ela ganha essa captura na parte do scanner.
- **Testes:** estimativa de 9 a 11 arquivos de spec e 25 a 35 arquivos Jest com ajuste de texto ou estrutura, sem apagar caso. Os testes de guarda (`prohibited-terms`, `real-lint`, `lint-rules`, `guest-bundle-test`) não mudam e passam a ler o texto novo.

## Q1. [Servidor] Como fazer a busca de token do scanner?

A rota da lista do scanner não tem parâmetro de busca. Hoje ela filtra por liquidez, idade, volume, holders, risco e fonte, em páginas de até 100 linhas. O beta tem cerca de 400 tokens simulados (200 por fonte). Uma busca só no navegador não acha o que está fora da página carregada.

A. Busca no servidor: um parâmetro novo na lista do scanner, que aceita o começo do símbolo ou o mint exato, com o contrato `openapi-guest.yaml` e os tipos do web gerados de novo, mais os testes de contrato, de isolamento e de `unknown`. A busca acha qualquer token. A lista do scanner é leitura pesada [memory:M4], então o intent deixa de ser só visual, e a publicação passa a exigir um run verde do `load-test` no mesmo SHA, com o cenário do scanner que já existe [memory:M3] (Recommended)
B. Busca só no navegador, sobre a página carregada, com o campo dizendo que procura "nesta página". Nenhuma mudança no servidor e nenhum portão de carga, mas um token fora da página não aparece. O desvio entra na lista do fundador
C. Sem busca: o campo não entra, e o desvio entra na lista do fundador
X. Other (please specify)

[Answer]: A

## Q2. [Servidor] O que fazer com três dados do canvas que a API não entrega?

A investigação achou três:

1. a opção "Variação 24h" do "Ordenar por" do scanner: a API ordena por volume, liquidez, holders, idade e risco, e a variação de 24 h vem de outra rota, token a token;
2. "Conta criada em" na Conta: a rota da conta não traz a data, que só existe no resumo do pedido de acesso (LGPD);
3. a coluna "Decisão" (Compra PAPER / Mantém posição / Sem sinal) nos tokens do último ciclo do bot: a rota do último ciclo não traz a decisão de cada token, e a das decisões não tem o identificador do ciclo para casar as duas.

A. Nenhum dos três muda o servidor. "Variação 24h" fica fora da ordenação, e o seletor mostra as ordens que a API já tem. "Conta criada em" fica fora da Conta. A coluna "Decisão" fica fora, e a tabela mostra as colunas do canvas sem ela. Os três desvios entram na lista do fundador (Recommended)
B. Os três entram, com mudança no servidor:
   - a ordem por variação de 24 h junta a lista do scanner ao preço horário, uma leitura pesada que aciona o portão do `load-test` [memory:M3];
   - a rota da conta ganha um campo novo;
   - cada token do último ciclo ganha a decisão.

   Os três mudam o contrato e os testes de lista fechada
C. Entram só "Conta criada em" e "Decisão", que são rotas leves e não acionam o portão de carga. "Variação 24h" fica fora e entra na lista do fundador
X. Other (please specify)

[Answer]: A

## Q3. [Jurídico] As caixas de aceite do convite e do novo aceite seguem o canvas?

Hoje o convite tem duas caixas, "Li e aceito os termos de uso" e "Li e entendi o aviso de risco", e o novo aceite tem "Li e aceito os termos de uso e a política de privacidade" e "Li e entendi o aviso de risco".

O canvas mostra no convite uma só caixa, "Li e aceito os Termos de uso e a Política de privacidade.", e no novo aceite duas, "Li e aceito os Termos de uso (versão N)." e "Li e aceito a Política de privacidade (versão N).". Nas duas telas, o aviso de risco perde o aceite explícito. É uma decisão jurídica, como a frase do login (Q7 da captura).

A. As caixas e os textos de aceite ficam como hoje, e o aviso de risco continua com aceite explícito. O resto da tela segue o visual e os textos do canvas, e o desvio entra na lista do fundador. Os specs que leem "Marque os dois aceites" e "as duas caixas" não mudam (Recommended)
B. As caixas seguem o canvas, depois de um parecer jurídico. O parecer vira pendência que bloqueia a parte dessas telas, e os specs `u3-identity-access` e `zz-u2-screen-width` mudam junto
C. O canvas com uma terceira caixa, "Li e entendi o aviso de risco", nas duas telas. O texto das caixas segue o canvas, e o aceite do aviso de risco continua explícito
X. Other (please specify)

[Answer]: A

## Q4. [Admin] Onde o canvas do admin bate numa regra do produto, o que vale?

A comparação do admin achou quatro casos:

1. **Termos e privacidade do admin.** O canvas mostra essas páginas dentro da moldura logada, com o menu e as abas "Termos de uso" e "Política de privacidade". Hoje elas são públicas, sem sessão e fora da moldura (FR2.1).
2. **Botão das divergências do REAL.** O canvas mostra "Resolver". Hoje o botão é "Compensar": ele faz um lançamento compensatório, e quem resolve a divergência é a próxima reconciliação.
3. **Nota fixa do topo.** O topo do canvas não tem a nota "Sem acesso a ledger, operações ou carteira completa dos convidados…", que é o AC7.4.2.
4. **Rodapé legal.** O canvas não tem rodapé. Hoje o admin tem o rodapé legal em toda tela (BR1.11).

A. A regra vence nos quatro, com o visual do canvas:
   - as páginas legais continuam públicas e fora da moldura e ganham as abas "Termos de uso" e "Política de privacidade";
   - o botão continua "Compensar";
   - a nota fixa fica no topo, junto do h1, que sobe ao topo como no canvas;
   - o rodapé fica, como no web (Q4 da captura).

   Cada desvio entra na lista do fundador (Recommended)
B. O canvas vence nos quatro:
   - o administrador logado vê os termos dentro da moldura, e quem não entrou continua vendo a página pública;
   - o botão vira "Resolver", com a mesma ação de compensar;
   - a nota fixa e o rodapé saem, e o AC7.4.2 e o BR1.11 mudam com decisão registrada do fundador
C. A regra vence em (2), (3) e (4), e o canvas vence em (1): os termos dentro da moldura para o administrador logado
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Como fica o assistente de novo bot?

O canvas tem 5 etapas: 1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites, 5 Revisão. Na etapa 1 ficam "Como o bot escolhe os tokens", "Nome do bot" e "Criar rascunho", sem a escolha entre Simulado e Real e sem a estratégia modelo.

Hoje as etapas são 1 Modo e nome, 2 Estratégia e tokens, 3 Limites e saldo, 4 Revisão e 5 Início. A escolha do modo é regra da visão única (criar bot REAL), e o servidor exige a estratégia modelo para criar o rascunho.

A lista de bots também passa ao título do canvas, "Bots PAPER", mantendo PAPER e REAL (Q4 da captura). Isso segue o menu e a tela de P&L, que já se chama "P&L PAPER" e tem os dois blocos.

A. As etapas e os nomes do canvas. "Como o bot escolhe os tokens" vai para a etapa 1, e a escolha fica no app até o rascunho existir, sem mudar o servidor, como o token do scanner já faz. A escolha entre Simulado e Real e a estratégia modelo continuam na etapa 1, com o visual do canvas, e cada uma entra na lista do fundador. Os textos seguem o canvas ("Meus filtros", "Criar rascunho"). Os specs que leem as etapas mudam junto: `u5-bots-decision`, `zz-discovery-paper` e `zz-paper-real-unico` (Recommended)
B. O canvas ao pé da letra: a etapa 1 sem a escolha do modo nem a estratégia modelo, o rascunho sempre PAPER com a estratégia padrão, e o bot REAL criado por outro caminho. Isso muda a regra da visão única e pede decisão registrada do fundador
C. As etapas de hoje, só com o visual e os textos do canvas, e o desvio entra na lista do fundador
X. Other (please specify)

[Answer]: A

## Q6. [Entrega] Em quantas partes o trabalho é entregue?

São 41 pranchetas, 9 a 11 specs e 25 a 35 arquivos Jest com ajuste. Cada parte termina com a CI verde, o run do `captures` nos dois temas e a comparação lado a lado das suas pranchetas.

A. Cinco partes:
   1. Base comum nos dois apps, que é o esqueleto: fontes (h1 700, texto de 15 px, Mono 500), topo com o h1 e o selo do modo, ícones e marca "MemeTrade", "desconhecido", login com o painel de apresentação e os links.
   2. Scanner e painel: 7 colunas, 3 filtros mais "Mais filtros", detalhe fixo com Holders, Idade e Risco, a busca (no servidor, se a Q1 ficar com A), o botão "Criar bot PAPER com este token", a captura nova do detalhe e o painel com aviso, cartões, "Do scanner", "Seus bots" e o 7D.
   3. O resto do PAPER: bots, assistente, detalhe do bot, P&L, conta, convite, novo aceite, termos e privacidade.
   4. As 5 telas do REAL do web.
   5. O admin: moldura, entrada e telas.

   São cinco runs do `captures` e um antes da publicação (Recommended)
B. Três partes: (1) base comum, scanner e painel; (2) o resto do web, com o REAL; (3) o admin. Os runs do `captures` caem para três, mas cada revisão visual fica maior
C. Uma parte por app: o web inteiro e depois o admin. São dois runs, e o primeiro só chega com o web todo pronto
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Busca no servidor:** a lista do scanner ganha um parâmetro novo, que aceita o começo do símbolo ou o mint exato, com o contrato, os tipos gerados e os testes. Com isso, a publicação passa a exigir um run verde do `load-test` do scanner no mesmo SHA.
- **Dados que a API não entrega:** "Variação 24h" no "Ordenar por", "Conta criada em" e a coluna "Decisão" ficam fora, sem mudar o servidor. Os três entram na lista do fundador.
- **Caixas de aceite:** as do convite e do novo aceite ficam como hoje, e o aviso de risco continua com aceite explícito. O resto da tela segue o canvas.
- **Admin:** a regra vence nos quatro casos, com o visual do canvas:
  - as páginas legais continuam públicas, agora com abas;
  - o botão continua "Compensar";
  - a nota fixa fica junto do h1 no topo;
  - o rodapé legal fica.
- **Assistente de novo bot:** segue as etapas, os nomes e os textos do canvas. A escolha entre Simulado e Real e a estratégia modelo continuam na etapa 1, com o visual do canvas, e o servidor não muda. Os specs das etapas mudam junto.
- **Cinco partes:**
  1. base comum nos dois apps (o esqueleto);
  2. scanner e painel;
  3. o resto do PAPER;
  4. as telas do REAL do web;
  5. o admin.
- **Já decidido, sem pergunta:**
  - o botão "Criar bot PAPER com este token" não muda o servidor;
  - a base é de 110 casos em 31 arquivos;
  - as fontes seguem o canvas: h1 700, texto de 15 px e o arquivo da JetBrains Mono 500, que é OFL e não é pacote;
  - a CSP fica como está;
  - o `captures` ganha a foto do detalhe do token.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
