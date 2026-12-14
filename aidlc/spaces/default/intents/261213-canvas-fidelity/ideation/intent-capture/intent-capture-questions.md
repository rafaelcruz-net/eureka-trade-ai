# Intent Capture & Framing — Perguntas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER afrouxar a CSP do `apps/web` (por exemplo, `'unsafe-inline'` em `style-src`) sem uma decisão registrada do fundador. (origem: Q2 do Feasibility, C-03 e Q10 da descoberta de práticas do intent 261206-frontend-redesign) (affirmed 2026-12-06)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER somar os modos PAPER e REAL num total geral, em tela, API ou relatório. (origem: Q8) (affirmed 2026-11-21)"
- [memory:M3] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero, exibindo fonte, timestamp, frescor e cobertura. (origem: C-05, PRD §4) (affirmed 2026-10-26)"
- [memory:M4] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER prometer lucro ou garantia de detecção de fraude em telas ou comunicações. (origem: C-16) (affirmed 2026-10-26)"

Contexto: o fundador testou o app local (commit `b08d6de`) e viu que as telas não seguem o protótipo do canvas da reestilização v2, principalmente nos links, nos textos e na tela de login. A comparação de 2026-12-13 (`docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md`) cobre só o `apps/web` (login, menu, painel, scanner e bots) e achou cerca de 17 diferenças mantidas de propósito, 9 lacunas e 4 itens que o produto não tem.

**Já decidido pelo fundador em 2026-12-13 (não é perguntado de novo):**

- os apps ficam **exatamente** iguais ao protótipo: fontes, textos, links, layouts e a tela de login;
- os textos que os specs de ponta a ponta e os testes Jest leem também mudam, e os testes mudam junto; para este trabalho deixam de valer a prática do `team.md` "Troca de visual nos apps web: o que não muda" e a decisão C-15/Q3 do intent `261210-restyle-v2`, que congelavam esses textos;
- este é um intent separado do `261211-canvas-charts`, que fica pausado em Environment Provisioning;
- o que o protótipo mostra e o produto não tem vira pergunta deste plano (Q3 e Q7 abaixo).

As diferenças sem conflito (ícones no menu, h1 da tela no topo com o selo do modo, aviso "Fonte simulada ativa", cartão "Do scanner", tabela "Seus bots", coluna "Seleção", botão "Conectar Phantom", painel de apresentação do login) seguem o canvas direto pela decisão de "exatamente igual"; o detalhe de cada tela fica para os estágios seguintes (escopo e requisitos).

## Q1. [Produto] Qual problema este intent resolve, para quem e quem decide?

A. O app não mostra o produto que o fundador desenhou e aprovou no canvas: links, textos, layouts e o login estão diferentes. Os convidados do beta (`apps/web`) e o fundador na administração (`apps/admin`) precisam ver o produto como desenhado antes da publicação na AWS e dos convites. O fundador decide escopo e prioridade sozinho e aprova cada portão do AI-DLC; os convidados ainda não opinam; não há relatório além dos portões e da revisão visual de cada parte (Recommended)
B. O mesmo de A, mas sem pressa ligada à publicação: o trabalho pode correr depois da publicação na AWS
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O `apps/admin` entra com a mesma régua de "exatamente igual"?

A. Sim. Todas as telas `Admin*` do canvas entram com a mesma régua do `apps/web`, inclusive os textos que os testes leem; a comparação do admin com o canvas (ainda não feita) é a primeira tarefa do intent, como a do web (Recommended)
B. Só o `apps/web` agora; o admin fica com o visual de hoje e vai para outro intent
C. O admin recebe só o que é comum aos dois apps (marca, fontes, menu e topo), sem mudar textos nem layouts das telas
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O que fazer com as funções que o canvas mostra e o produto não tem?

A. Entram a busca de token no scanner e o botão "Criar bot PAPER com este token" no detalhe (que abre o assistente de novo bot PAPER com o token já escolhido). O intervalo de 5 min do gráfico do detalhe fica de fora: o seletor mostra 1h/4h/1D, e essa é a única diferença do gráfico em relação ao canvas, listada para o fundador (Recommended)
B. Entram as três. O 5 min exige mudar a rota e o contrato da série de preço no servidor (as amostras de 5 min só ficam 24 h), o que tira o intent do "só visual" e aciona o portão do `load-test` na publicação
C. Nenhuma entra: os três controles somem das telas, e só o visual segue o canvas
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Onde o canvas bate numa regra do produto ou numa decisão já gravada, o que vale?

Os casos: (1) "Carteira do bot" sempre no menu, hoje só aparece com o REAL ligado; (2) sem rodapé legal nas telas logadas, hoje há Termos, Privacidade e versão aceita, que o spec `legal-documents` confere; (3) cartões com "P&L do período", hoje "desde o início"; (4) a lista de bots como "Bots PAPER", sem a coluna Modo, hoje a visão única lista PAPER e REAL com filtro por modo; (5) o gráfico do P&L PAPER abre em 7D, hoje abre em 1D (fatia do `261211-canvas-charts`).

A. A regra do produto vence de (1) a (4), com o visual do canvas: o item só aparece com o REAL ligado; o rodapé legal fica; o painel continua "desde o início" (o "do período" pediria um cálculo novo de P&L); a lista mantém PAPER e REAL, o filtro e a coluna Modo, e ganha a coluna "Seleção". Em (5) vale o canvas: o gráfico abre em 7D, e o spec da fatia muda junto. Cada desvio entra na lista do fundador (Recommended)
B. O canvas vence em todos: o item do menu aparece sempre (levando à ativação com o REAL desligado), o rodapé sai e o spec `legal-documents` passa a ler os links em outro lugar, o "P&L do período" vira cálculo novo, a lista mostra só PAPER e o gráfico abre em 7D
C. A regra ou a decisão gravada vence nos cinco, inclusive o 1D
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Como tratar o conteúdo do canvas que muda o que as telas mostram?

Os casos: o scanner do canvas tem 7 colunas (o app tem 10: saem Holders, Idade e Risco) e 3 filtros (o app tem 8); o canvas escreve "desconhecido" (o app escreve "unknown"; o código continua com o tipo `unknown` explícito [memory:M3]); a marca aparece como "MemeTrade" no menu e "MemeTrade Analytics" no login.

A. O scanner fica com as 7 colunas do canvas, e Holders, Idade e Risco passam para o detalhe fixo do token, para a avaliação não perder informação; os 3 filtros do canvas ficam à vista e os outros 5 num "Mais filtros" recolhido; a tela escreve "desconhecido", com o mesmo selo neutro; a marca é "MemeTrade" em todas as telas (Recommended)
B. Literal: as 7 colunas, e Holders, Idade e Risco saem da tela; só os 3 filtros; "desconhecido"; a marca como cada prancheta mostra
C. As 10 colunas e os 8 filtros continuam, com o visual do canvas; mudam só os textos ("desconhecido" e a marca)
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Produto] O que esta primeira versão deixa de fora? (o plano `mvp` já foi escolhido)

A. Nenhuma regra de negócio nova além do que Q3 aprovar; nenhum pacote novo de produção; a CSP não é afrouxada e nada usa `style` [memory:M1]; PAPER e REAL nunca somados [memory:M2]; nenhuma tela promete lucro [memory:M4]; os testes mudam só para ler o texto e a estrutura novos, sem baixar a cobertura nem apagar caso, e cada ajuste é listado; os dados de exemplo e os marcadores entre colchetes do canvas não entram como texto real; nada é implantado (Recommended)
B. O mesmo de A, e as telas do REAL também ficam para depois
C. None
X. Other (please specify)

[Answer]: A

## Q7. [Jurídico] O que fazer com a frase do login "Ao entrar, você aceita os Termos de uso e a Política de privacidade"?

A frase contradiz o aceite explícito de hoje, que é uma decisão jurídica.

A. Entram só os dois links (Termos de uso e Política de privacidade) no rodapé do cartão, sem a frase; o aceite explícito continua como hoje (Recommended)
B. Entram a frase e os links como no canvas, com um parecer jurídico antes; o parecer vira pendência que bloqueia esta parte
C. Nem a frase nem os links; o login fica sem rodapé legal
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q8. [Qualidade] Como se prova que as telas ficaram iguais ao canvas?

A. Por uma comparação lado a lado de cada prancheta com a tela do app, cuja lista de diferenças termina vazia ou só com desvios aceitos pelo fundador, mais o run do `captures` de cada parte nos dois temas, em 1280 e 360 px, nos três navegadores (o fundador sobe o `timeout-minutes` do `captures.yml` para 180 antes do primeiro run), com a CI verde no commit (Recommended)
B. Só o run do `captures` de cada parte, com a revisão do fundador sobre as capturas
C. Só a comparação lado a lado, sem o `captures`
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Problema e decisão:** o app não mostra o produto desenhado no canvas. Os convidados (`apps/web`) e o fundador (`apps/admin`) precisam vê-lo como desenhado antes da publicação e dos convites. O fundador decide sozinho e aprova cada portão.
- **Os dois apps com a mesma régua:** o `apps/admin` entra igual ao `apps/web`, inclusive os textos que os testes leem. A comparação do admin com o canvas é a primeira tarefa.
- **Funções:** entram a busca de token no scanner e o botão "Criar bot PAPER com este token". O intervalo de 5 min fica de fora, e o seletor mostra 1h, 4h e 1D.
- **Conflitos com regras do produto:** a regra vence, com o visual do canvas:
  - "Carteira do bot" só aparece com o REAL ligado;
  - o rodapé legal fica;
  - o painel continua "desde o início";
  - a lista mantém PAPER e REAL, o filtro e a coluna Modo, e ganha a coluna "Seleção".

  O gráfico do P&L passa a abrir em 7D, como no canvas. Cada desvio entra na lista do fundador.
- **Conteúdo das telas:**
  - o scanner fica com as 7 colunas do canvas, e Holders, Idade e Risco passam para o detalhe do token;
  - 3 filtros ficam à vista e 5 em "Mais filtros";
  - a tela escreve "desconhecido", e o código mantém o tipo `unknown`;
  - a marca é "MemeTrade" em todas as telas.
- **Limites:**
  - nenhuma regra nova além das duas funções e nenhum pacote novo;
  - CSP sem afrouxar e sem `style`;
  - PAPER e REAL nunca somados, e nenhuma promessa de lucro;
  - os dados de exemplo do canvas não entram, e nada é implantado;
  - os testes mudam só para ler o texto novo, sem baixar a cobertura.
- **Login:** entram só os links de Termos de uso e Política de privacidade, sem a frase, e o aceite explícito continua.
- **Prova:** a comparação lado a lado de cada prancheta termina vazia ou só com desvios aceitos. Soma-se a ela o `captures` de cada parte nos dois temas, com o timeout de 180, e a CI verde.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
