# Esboços — Fidelidade ao canvas — Perguntas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

Base: `ideation/intent-capture/intent-statement.md` (Q1 a Q8 da captura), `ideation/feasibility/feasibility-assessment.md` (com a lista fechada de 20 desvios), `investigation-notes.md` e `feasibility-questions.md` (Q1 a Q6 da viabilidade), `ideation/scope-definition/scope-document.md`, `intent-backlog.md` e `scope-definition-questions.md` (Q1 a Q5 do escopo), todas com A, no commit de partida `0367a99`. Os esboços deste intent já existem: são as 41 pranchetas de `docs/design/reestilizacao-v2/canvas/*.dc.html`, com as decisões em texto em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md` [desc] [scope].

**Já decidido nas etapas anteriores (não é perguntado de novo):**

- **Régua:** cada tela dos dois apps fica igual à sua prancheta, inclusive nos textos que os specs e os testes Jest leem, que mudam junto com os testes (Q1, Q2 e Q8 da captura) [desc].
- **Sistema de design:** o canvas e o guia de estilo `Estilo.dc.html`, nos dois temas, em 1280 px e 360 px, sem a página rolar para o lado (intent `261210-restyle-v2`) [desc].
- **Acessibilidade:** a acessibilidade básica do beta (`project.md`): teclado, foco visível, rótulos visíveis, contraste de 4,5:1 no texto e 3:1 em bordas e anéis, cor sempre com texto [scope].
- **Funções novas:** a busca de token, no servidor (começo do símbolo ou mint exato), e o botão "Criar bot PAPER com este token", só no app. O intervalo de 5 min fica fora: o seletor do detalhe mostra 1h, 4h e 1D (Q3 da captura; Q1 da viabilidade) [desc].
- **Desvios:** a lista fechada de 20 itens do `feasibility-assessment.md`. Uma diferença nova volta ao fundador como pergunta antes do código (Q3 do escopo) [desc].
- **O que cada desvio mantém:** a regra já decidiu o conteúdo. Esta etapa só pergunta onde e como ele aparece nas telas que não têm prancheta para isso.

O canvas não desenha o que vem a seguir. Cada pergunta trata de uma tela ou de um estado que um desvio aprovado ou uma função nova cria sem prancheta.

## Q1. [Fonte] Qual é a fonte dos esboços desta etapa?

A. As próprias pranchetas. O `wireframes.md` e o `user-flow.md` apontam, tela a tela, para a prancheta de cada uma e registram a hierarquia, as regiões e a nota de acessibilidade. Eles esboçam em ASCII só o que o canvas não desenha: as respostas de Q2 a Q5. Nada que a prancheta já mostra é desenhado de novo (Recommended)
B. Esboços novos em ASCII de todas as telas, independentes das pranchetas
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Scanner] Onde ficam "Mais filtros" e o Risco no detalhe fixo?

A prancheta `Scanner` mostra "Buscar token", "Liquidez mínima (US$)", "Ordenar por" e "Aplicar". O app tem também Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e a Ordem (crescente ou decrescente). O desvio nº 9 fala em 5 filtros recolhidos, mas a Ordem é o sexto controle. O detalhe fixo da prancheta já tem Liquidez, Volume 24h, Holders e Idade. Falta o Risco.

A. Uma linha só, como na prancheta: "Buscar token", "Liquidez mínima (US$)", "Ordenar por", o botão "Mais filtros" e "Aplicar".
   - "Mais filtros" é um botão nativo com `aria-expanded`. Ele abre, logo abaixo da linha e dentro do mesmo formulário, um bloco com Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem.
   - O bloco começa fechado. Ele abre sozinho quando algum desses campos já tem valor, para que um filtro em uso nunca fique escondido. "Aplicar" aplica tudo.
   - A Ordem entra no bloco. O texto do desvio nº 9 passa de "5" para "6" controles, com a decisão do fundador.
   - O Risco é a quinta célula do detalhe fixo, na largura toda da grade, depois de Holders e Idade. Ele mostra a pontuação com o selo de cobertura e "desconhecido", sem número, quando a cobertura é insuficiente (regra de não mostrar score sem cobertura)
   (Recommended)
B. Igual a A, mas a Ordem fica na linha à vista, ao lado de "Ordenar por". A linha passa de 3 para 4 controles, e isso vira um desvio novo da prancheta
C. Os filtros recolhidos abrem num painel lateral (Sheet), não abaixo da linha. O Risco fica como em A
X. Other (please specify)

[Answer]: A

## Q3. [Estados] O que o scanner mostra durante a busca e quando ela não acha nada? E os outros estados que o canvas não mostra?

A prancheta mostra só a lista cheia. O app já tem textos para estes estados: "Carregando a lista…", "Não foi possível carregar a lista" com "Tentar de novo", "Nenhum token encontrado ainda…", "Nenhum token passa nos filtros escolhidos." com "Limpar filtros" e as fontes indisponíveis. O mesmo vale para as listas e os cartões das outras telas.

A. A busca roda ao clicar em "Aplicar" ou ao apertar Enter, como os filtros. Ela não roda enquanto a pessoa digita.
   - **Carregando:** a tabela continua no lugar, com a linha "Carregando a lista…" anunciada por `aria-live="polite"`, e o detalhe fixo mostra o último token escolhido.
   - **Busca sem resultado:** dentro da região da tabela aparecem "Nenhum token encontrado para "<termo>"." e o botão "Limpar busca", que devolve o foco ao campo. O detalhe fixo mostra "Escolha um token na lista." Os textos novos entram no catálogo.
   - **Demais estados das telas sem prancheta** (vazio, erro, carregando, fontes indisponíveis): ficam os textos de hoje, com o visual do canvas. O aviso usa o cartão de aviso do `Estilo.dc.html`, e o "desconhecido" usa o selo neutro. Nenhum estado novo é inventado.
   (Recommended)
B. A busca roda sozinha enquanto a pessoa digita, depois de uma pausa curta. Os demais estados ficam como em A. Isso faz mais pedidos à lista do scanner, que é uma leitura pesada com portão de carga
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Moldura] Como ficam os três elementos da moldura que não têm prancheta?

Nenhuma prancheta logada desenha estes três elementos: o rodapé legal nas telas logadas do web e do admin (desvios nº 2 e nº 18), a nota fixa do admin junto do h1 (nº 17) e as páginas legais públicas do admin com abas (nº 15).

A. Cada elemento reaproveita uma peça que o canvas já desenha.
   - **Rodapé legal:** usa o rodapé da prancheta `WebTermos` (marca e links), com Termos de uso, Política de privacidade e a versão aceita. Ele fica no fim do conteúdo, não fixo na tela, dentro de `<footer>`, nos dois apps.
   - **Nota do admin:** "Sem acesso a ledger, operações ou carteira completa dos convidados…" é uma linha de texto `muted` de 13 px logo abaixo do h1, no topo da prancheta `AdminTop`, ligada ao h1 por `aria-describedby`, sem selo e sem ícone.
   - **Páginas legais públicas do admin:** usam o cabeçalho da `WebTermos` (marca e "Entrar"), com o conteúdo da `AdminTermos` (as abas "Termos de uso" e "Política de privacidade" e a linha "Versão N · vigente desde…") e o rodapé legal, sem menu e sem a moldura logada.
   (Recommended)
B. Igual a A, mas a nota do admin vira uma faixa de aviso própria, abaixo do topo, com o cartão de aviso do `Estilo.dc.html`. Ela fica mais visível, mas toma espaço vertical em todas as telas do admin
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Assistente] Em que ordem ficam a escolha do modo e a estratégia modelo na etapa 1?

A etapa 1 da prancheta `WebBotNovo` traz "Como o bot escolhe os tokens" (Descoberta automática, Escolher tokens, Meus filtros), "Nome do bot" e "Criar rascunho". Os desvios nº 19 e nº 20 mantêm nessa etapa a escolha entre Simulado e Real e a estratégia modelo, que a prancheta não desenha.

A. A etapa 1 fica, de cima para baixo, assim:
   1. **Modo:** Simulado e Real em dois cartões de opção, no mesmo visual dos cartões de "Como o bot escolhe os tokens", com o rádio nativo dentro e os avisos de hoje sobre a disponibilidade do Real;
   2. **Estratégia modelo:** cartões de opção com o rádio nativo, como hoje;
   3. **"Como o bot escolhe os tokens":** como na prancheta;
   4. **"Nome do bot"** e **"Criar rascunho"**.

   Cada grupo é um `fieldset` com `legend`. O modo vem primeiro porque decide o resto do assistente
   (Recommended)
B. A ordem da prancheta primeiro ("Como o bot escolhe os tokens" e o nome), e o modo e a estratégia modelo depois, logo antes de "Criar rascunho"
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Fonte dos esboços:** são as próprias pranchetas. O `wireframes.md` e o `user-flow.md` apontam para a prancheta de cada tela, com a hierarquia, as regiões e a nota de acessibilidade. Esboçam em ASCII só o que o canvas não desenha.
- **Scanner:**
  - a linha da prancheta é "Buscar token", "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" e "Aplicar";
  - "Mais filtros" (`aria-expanded`) abre logo abaixo um bloco com 6 controles: Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem;
  - o bloco começa fechado e abre sozinho quando algum campo tem valor;
  - o desvio nº 9 passa de 5 para 6 controles, com a decisão do fundador;
  - o Risco é a quinta célula do detalhe fixo e mostra "desconhecido", sem número, quando a cobertura é insuficiente.
- **Estados:**
  - a busca roda no "Aplicar" ou no Enter;
  - carregando, aparece "Carregando a lista…" (`aria-live`);
  - sem resultado, aparecem "Nenhum token encontrado para "<termo>"." e "Limpar busca", e o detalhe mostra "Escolha um token na lista.";
  - os demais estados ficam com os textos de hoje e o visual do canvas, sem estado novo.
- **Moldura:**
  - o rodapé legal usa o rodapé da `WebTermos`, no fim do conteúdo, nos dois apps;
  - a nota do admin é uma linha `muted` de 13 px abaixo do h1, ligada por `aria-describedby`;
  - as páginas legais públicas do admin usam o cabeçalho da `WebTermos` com o conteúdo e as abas da `AdminTermos`, sem a moldura logada.
- **Assistente, etapa 1:** de cima para baixo, Modo (Simulado e Real em cartões de opção com rádio nativo), Estratégia modelo, "Como o bot escolhe os tokens", "Nome do bot" e "Criar rascunho". Cada grupo é um `fieldset` com `legend`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
