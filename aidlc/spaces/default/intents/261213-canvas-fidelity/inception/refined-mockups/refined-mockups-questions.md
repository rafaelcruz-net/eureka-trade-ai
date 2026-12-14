# Esboços refinados — Perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `ideation/rough-mockups/wireframes.md` e `user-flow.md` (com os esboços do que o canvas não desenha), `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `inception/user-stories/stories.md` (US1 a US5), `inception/practices-discovery/team-practices.md`, a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/`) e o canvas da reestilização v2 (`docs/design/reestilizacao-v2/canvas/*.dc.html`, guia `Estilo.dc.html`, decisões em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`), no commit de partida `0367a99`. O modelo de formato é a etapa de esboços refinados do intent `261210-restyle-v2`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn da captura", "Qn da viabilidade", "Qn do escopo", "Qn dos esboços", "Qn das práticas" e "Qn dos requisitos", todas respondidas e com o resumo confirmado. Restrições e riscos (C-xx, R-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`; desvios nº 1 a nº 20: `ideation/feasibility/feasibility-assessment.md`.

## Assumptions & Open Questions

None.

## Já decidido

Os mockups refinados deste intent são as 41 pranchetas do canvas, e os esboços da etapa de esboços cobrem só o que o canvas não desenha. Estas decisões vêm das etapas anteriores e não voltam a ser perguntadas:

- **Régua e estados:** cada tela fica igual à sua prancheta, com os 20 desvios do fundador como única diferença aceita; os estados sem prancheta mantêm os textos e a estrutura de hoje com o guia `Estilo.dc.html`, e só a busca ganha dois estados novos (FR1, FR2, FR8).
- **Interação já fechada:** busca ao clicar em "Aplicar" ou com Enter, "Mais filtros" com `aria-expanded` e foco no botão, "Limpar busca" devolvendo o foco ao campo, botão "Criar bot PAPER com este token" como link para o assistente (FR8, FR9, FR10.2; Q2 e Q3 dos esboços).
- **Herdado do intent `261210-restyle-v2`:** botão "Tema escuro" com texto fixo e `aria-pressed`, troca de tema imediata, moldura abaixo de 1280 px com o menu em painel e o aviso "feita para computador", anel de foco de 2 px na cor primária (grafite no admin), conferido a 3:1.
- **Acessibilidade:** os critérios básicos do beta (`project.md`, Corrections), cor sempre com texto ou ícone e a página sem rolagem lateral em 360 px (NFR11).

O canvas desenha só 1280 px e usa estilo inline com valores soltos. Estas perguntas tratam só do que os estágios de código precisam e o canvas não fixa.

## Q1. [Ícones] Quais ícones do `lucide-react` o menu do `apps/web` usa, e com que traço?

As pranchetas `WebNav` e `AdminNav` desenham os ícones como caminhos SVG próprios, de 20 px e traço 1,8, e não como ícones do `lucide-react`. O admin já usa um ícone do `lucide-react` por item (`AdminNav.tsx`: `Activity`, `Mail`, `Power`, `Wallet`, `MessageSquare`, `FileText`, `Filter`, `Target`), em `size-5` e com o traço padrão de 2.

A. O ícone do `lucide-react` mais parecido com o desenho de cada item: Painel `House`, Scanner `Search`, Bots PAPER `Bot`, P&L PAPER `ChartLine`, Carteira do bot `Wallet` (o mesmo do item "REAL" do admin) e Conta `User`. Nos dois menus, os ícones têm 20 px (`size-5`) e `strokeWidth={1.8}`, que vira atributo do SVG e não `style`; os ícones do admin continuam os de hoje e só passam ao traço 1,8 (Recomendada: os seis nomes existem no `lucide-react` 1.84.0 já instalado e repetem a forma de cada caminho da prancheta; o traço 1,8 é o da prancheta, e os dois menus ficam iguais entre si)
B. Os mesmos ícones da opção A, com o traço padrão de 2 do `lucide-react` nos dois menus, como o admin está hoje
X. Other (please specify)

[Answer]: A

## Q2. [Tema] Como os tamanhos novos da tipografia entram no código?

O FR3 pede texto-base de 15 px, h1 com peso 700 e espaçamento −0,02em e a JetBrains Mono 500. No canvas, o h1 das telas tem 24 px, e a Mono 500 aparece só nos valores com sinal (coluna "24h" do scanner e a variação no detalhe), no total do P&L (`WebPnl`) e no valor grande do guia (`Estilo`, 26 px); os demais números usam a Mono 400. Hoje cada tela escreve o h1 com classes próprias (`text-2xl font-bold tracking-tight` no scanner), e o `globals.css` dá `font-semibold` ao h1 sem classe.

A. Variáveis no `@theme` do `src/app/theme.css` de cada app, iguais nos dois apps: `--text-base` de 15 px (0,9375rem) com altura de linha 1,5, usado pelo `body`, e `--tracking-title` de −0,02em. A regra de base do h1 no `globals.css` passa a `font-bold` com esse espaçamento, e as telas tiram as classes de peso e espaçamento repetidas no h1. A Mono 500 é a classe `font-mono font-medium`, só nos valores com sinal, nos totais e nos valores grandes, como no canvas; os demais números ficam em `font-mono` 400 (Recomendada: segue a prática "Tema num lugar só", os dois temas herdam os mesmos tamanhos, o `theme.test.ts` compara os dois arquivos e uma mudança futura mexe num ponto só)
B. Sem variável nova: cada tela escreve `text-[15px]`, `font-bold` e `tracking-[-0.02em]` nas próprias classes
X. Other (please specify)

[Answer]: A

## Q3. [Responsivo] Como fica a entrada (painel "Sobre o MemeTrade" e o cartão "Entrar") em 360 px?

A prancheta `Entrar` tem 1440 px: o painel de apresentação e o cartão ficam lado a lado, cada um com base de 480 px, e passam um para baixo do outro quando a janela não comporta os dois. Em 360 px, com o padding de 56 px e a frase de 44 px da prancheta, o painel ocuparia mais de uma tela inteira antes de "Conectar Phantom".

A. A mesma regra da prancheta: lado a lado quando os dois cabem (`flex-wrap` com base de 30rem, sem `style`), e empilhados abaixo disso, com o painel em cima e o cartão embaixo, na mesma ordem do HTML e do leitor de tela. Abaixo de 768 px o painel fica compacto: padding de 24 px, frase principal de 28 px e texto de 15 px, com todos os textos, as duas pílulas, a marca e o botão "Tema escuro" mantidos; o cartão "Entrar" fica logo depois, sem rolagem lateral (Recomendada: mantém a ordem e os textos da prancheta, que o FR1.3 confere em 360 px, e deixa "Conectar Phantom" a pouca rolagem do topo, sem esconder nada)
B. Empilhados com o cartão "Entrar" em cima e o painel embaixo, mudando também a ordem no HTML, para "Conectar Phantom" ficar na primeira tela
X. Other (please specify)

[Answer]: A

## Q4. [Responsivo] Como fica o detalhe fixo do token no scanner abaixo de 1280 px?

A prancheta `Scanner` desenha a tabela e o detalhe (`aside`, base de 320 px) lado a lado em 1280 px, sem dizer se o detalhe acompanha a rolagem. Hoje, a partir de 1280 px, o detalhe fica ao lado da tabela e acompanha a rolagem (`xl:sticky xl:top-20`, 26rem de largura); abaixo disso ele vai para baixo da tabela.

A. Como hoje: a partir de 1280 px, o detalhe fica ao lado da tabela, acompanha a rolagem abaixo do topo e passa à largura da prancheta (base de 320 px); abaixo de 1280 px, ele vai para baixo da tabela, na largura toda, sem acompanhar a rolagem. Escolher uma linha não move o foco nem rola a página, e o botão "Criar bot PAPER com este token" fica no fim do detalhe nas duas larguras (Recomendada: não cria interação nova, mantém os specs de 320 e 360 px e a ordem do Tab, e mover o foco a cada linha escolhida atrapalharia quem navega a tabela pelo teclado)
B. Abaixo de 1280 px, escolher uma linha abre o detalhe num painel deslizante (`Sheet` do Radix), com o foco dentro dele e "Fechar" devolvendo o foco à linha
X. Other (please specify)

[Answer]: A

## Q5. [Interação] Quais animações e transições ficam?

Nenhuma das 41 pranchetas tem animação ou transição: o canvas é estático. Hoje os apps têm a entrada e a saída do diálogo (150 ms), do menu em painel (200 ms e 150 ms) e a troca de cor no passar do mouse no menu (150 ms), todas zeradas por `prefers-reduced-motion` no `theme.css`.

A. Ficam as de hoje, sem animação nova: o diálogo, o menu em painel e a troca de cor no passar do mouse continuam como estão, e a regra de `prefers-reduced-motion` continua zerando todas. O bloco "Mais filtros", o estado de carga da busca, o detalhe do token e o painel da entrada aparecem e somem sem animação, e a troca de tema continua imediata (Recomendada: as animações de hoje são curtas e não mudam nada que a comparação lado a lado confere; não acrescentar nenhuma mantém as capturas estáveis e respeita quem pede menos movimento)
B. Tirar todas as animações e transições dos dois apps, para ficarem estáticos como o canvas
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Ícones:** o menu do web usa Painel `House`, Scanner `Search`, Bots PAPER `Bot`, P&L PAPER `ChartLine`, Carteira do bot `Wallet` e Conta `User`, do `lucide-react`. Nos dois menus os ícones têm 20 px (`size-5`) e `strokeWidth={1.8}`, como atributo do SVG. O admin mantém os seus ícones e passa ao traço 1,8.
- **Tipografia:**
  - o `@theme` do `theme.css` dos dois apps ganha `--text-base` de 15 px, com altura de linha 1,5, e `--tracking-title` de −0,02em;
  - o h1 de base passa a `font-bold` com esse espaçamento, e as telas tiram as classes repetidas;
  - a Mono 500 (`font-mono font-medium`) só aparece nos valores com sinal, nos totais e nos valores grandes.
- **Entrada em 360 px:**
  - o painel e o cartão ficam lado a lado quando cabem (`flex-wrap`, base de 30rem) e se empilham abaixo disso, com o painel em cima, na ordem do HTML;
  - abaixo de 768 px o painel fica compacto (padding de 24 px, frase de 28 px, texto de 15 px), sem esconder nada e sem rolagem lateral.
- **Detalhe do token:**
  - a partir de 1280 px fica ao lado da tabela, acompanha a rolagem e tem a base de 320 px da prancheta;
  - abaixo disso vai para baixo da tabela, na largura toda;
  - escolher uma linha não move o foco, e o botão "Criar bot PAPER com este token" fica no fim do detalhe.
- **Animações:** ficam as de hoje (diálogo, menu em painel, passar do mouse), sem nenhuma nova, com `prefers-reduced-motion` zerando todas. A troca de tema continua imediata.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
