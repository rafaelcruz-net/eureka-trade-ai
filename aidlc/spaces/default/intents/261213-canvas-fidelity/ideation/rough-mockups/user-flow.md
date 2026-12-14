# Fluxo do usuário — Fidelidade ao canvas

Base: `rough-mockups-questions.md` (Q1 a Q5 desta pasta, todas com A, e o resumo confirmado em 2026-12-13, com os achados da revisão 1 aplicados), `wireframes.md`, `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (fluxo de valor das partes B1 a B5) [desc] [Q1].

Os caminhos de hoje continuam; o que muda neles é o visual, os textos e os links das pranchetas, mais as duas funções novas que a captura decidiu: a busca de token no scanner e o botão "Criar bot PAPER com este token" (Q3 da captura) [desc]. Os códigos W1 a W20 e A1 a A17 são as telas do `wireframes.md` [Q1].

## Caminho principal do convidado: entrar até o painel

```mermaid
flowchart LR
  CV["Convite W10"] --> CC["Convite com código W11"]
  CC --> EN["Entrar W1"]
  EN --> NA{"Termos novos?"}
  NA -- "sim" --> AC["Novo aceite W12"]
  AC --> PA["Painel W2"]
  NA -- "não" --> PA
  EN -. "links" .-> LG["Termos W13 e Privacidade W14"]
```

Em texto: o convidado abre o convite (W10), cola o código, marca as duas caixas de aceite de hoje e conecta a carteira (W11; desvio nº 13); depois entra pelo login com o painel de apresentação "Sobre o MemeTrade" e "Conectar Phantom" sempre à vista (W1) [desc]. A marca segue a prancheta (decisão do fundador de 2026-12-13): "MemeTrade" no convite e no login (desvio nº 7) e "MemeTrade Analytics" no novo aceite, nos Termos de uso e na Política de privacidade [desc] [Q1]. O login tem só os links de Termos de uso e de Política de privacidade, sem a frase "Ao entrar, você aceita…" (desvio nº 8), e o aceite explícito continua no convite e no novo aceite [desc]. Se os documentos mudaram, o novo aceite (W12; desvio nº 14) vem antes de qualquer outra tela; senão, o convidado chega ao painel (W2), com o aviso da fonte simulada, os dois cartões "desde o início" (desvio nº 3), "Do scanner", "Seus bots" e o gráfico do P&L PAPER aberto em 7D [desc].

## Scanner, busca, detalhe e criação do bot

```mermaid
flowchart TD
  SC["Scanner W3"] --> BU["Buscar token e Aplicar ou Enter"]
  SC --> MF["Mais filtros com 6 controles"]
  MF --> BU
  BU --> CA["Carregando a lista"]
  CA --> RS{"Achou tokens?"}
  RS -- "não" --> VZ["Nenhum token encontrado e Limpar busca"]
  VZ --> BU
  RS -- "sim" --> TB["Tabela de tokens"]
  TB --> DT["Detalhe fixo do token"]
  DT --> CB["Criar bot PAPER com este token"]
  CB --> AS["Assistente W5 etapa 1 com Simulado e Escolher tokens"]
  AS --> NM["Nome do bot"]
  NM --> RD["Criar rascunho"]
  RD --> E2["Etapa 2 Seleção de tokens com o token"]
```

Em texto: no scanner (W3), a pessoa digita no campo "Buscar token" o começo do símbolo ou o mint exato e aplica com "Aplicar" ou Enter; a busca não roda enquanto ela digita [desc] [Q3]. "Mais filtros" abre logo abaixo os 6 controles recolhidos (desvio nº 9, agora com 6 controles), e "Aplicar" aplica tudo [Q2]. Em 360 px o bloco empilha numa coluna, sem rolar a página para o lado; ao abrir, o foco fica no botão, ao fechar volta a ele, e o bloco segue o botão na ordem do Tab [Q2]. Durante a carga aparece "Carregando a lista…" e o detalhe mostra o último token escolhido; sem resultado, aparecem "Nenhum token encontrado para "<termo>"." e "Limpar busca", que devolve o foco ao campo [Q3]. Com resultado, a pessoa escolhe uma linha da tabela e vê o detalhe fixo, com Liquidez, Volume 24h, Holders, Idade e Risco e o seletor 1h, 4h e 1D (desvio nº 6) [desc] [Q2].

"Criar bot PAPER com este token" é um link para o assistente com a rede e o mint no endereço, só no app (`intent-backlog.md`, B2) [desc]. Por decisão do fundador de 2026-12-13, o assistente abre na etapa 1 com o modo Simulado e "Escolher tokens" marcados; com o REAL desligado, o modo Real aparece indisponível, como hoje [Q5]. A pessoa dá o "Nome do bot" (de 1 a 60 caracteres) e clica em "Criar rascunho"; só então segue para a etapa 2, que já traz o token escolhido [desc] [Q5].

## Bots: lista, assistente e detalhe

```mermaid
flowchart LR
  BL["Bots PAPER W4"] --> NB["Criar bot"]
  NB --> E1["Etapa 1 Estratégia"]
  E1 --> RD["Criar rascunho W6"]
  RD --> E2["2 Seleção de tokens"]
  E2 --> E3["3 Saldo virtual"]
  E3 --> E4["4 Limites"]
  E4 --> E5["5 Revisão"]
  E5 --> BD["Bot W7"]
  BL --> BD
  BD --> AC2["Pausar, Encerrar ou Excluir"]
```

Em texto: a lista "Bots PAPER" (W4) mostra os bots PAPER e REAL, com "Filtrar por estado", a coluna Modo e a coluna "Seleção" (desvio nº 4) [desc]. "Criar bot" abre o assistente: na etapa 1 a pessoa escolhe o Modo, a Estratégia modelo e "Como o bot escolhe os tokens", dá o nome e clica em "Criar rascunho" (desvios nº 19 e nº 20) [Q5]. Com o rascunho criado, o assistente segue pelas etapas 2 Seleção de tokens, 3 Saldo virtual, 4 Limites e 5 Revisão (W6) e termina no detalhe do bot (W7) [desc]. No detalhe ficam "Pausar", "Encerrar" e "Excluir", "Filtros em uso" e "Tokens do último ciclo", sem a coluna "Decisão" (desvio nº 12) [desc].

## P&L

```mermaid
flowchart LR
  PL["P&L PAPER W8"] --> PE["Período"]
  PL --> PB["P&L por bot"]
  PL --> LC["Ledger e conciliação"]
  PL --> BR["Bloco REAL separado, sem soma"]
```

Em texto: a pessoa abre "P&L PAPER" (W8), escolhe o período e, se quiser, compara com o período anterior; vê o P&L por bot e o ledger com a conciliação [desc]. O h1 é "P&L PAPER", e o bloco REAL fica separado do PAPER, com h2 e selo REAL próprios, e os dois nunca são somados (desvio nº 5; decisão do fundador de 2026-12-13) [desc] [Q1].

## Conta

```mermaid
flowchart LR
  CT["Conta W9"] --> SD["Seus dados e links legais"]
  CT --> PD["Fazer um pedido LGPD"]
  PD --> LS["Lista de pedidos com a situação"]
```

Em texto: na Conta (W9), a pessoa vê "Seus dados" (carteira, termos aceitos e os links dos documentos), sem "Conta criada em" (desvio nº 11), e faz um pedido em "Pedidos sobre os seus dados (LGPD)", que aparece na lista com a situação [desc].

## REAL do convidado

```mermaid
flowchart TD
  MN{"REAL ligado?"} -- "não" --> SM["Carteira do bot fora do menu"]
  MN -- "sim" --> VG["Visão geral W15"]
  VG --> AT["Ativação W16: termos, consentimento, pronto"]
  AT --> DS["Depósito e saque W18"]
  VG --> DS
  VG --> MD["Modo do REAL W19"]
  VG --> OR["Ordens W20"]
  DS --> SQ["Sacar para a carteira principal, a qualquer momento"]
```

Em texto: o item "Carteira do bot" só aparece no menu com o REAL ligado (desvio nº 1) [desc]. Da visão geral (W15), a pessoa ativa a carteira do bot pelos passos "Termos do REAL", "Consentimento" e "Pronto" (W16), deposita e saca (W18), escolhe o modo entre Assinada, Automática nas saídas e Automática total (W19) e acompanha as ordens nas abas "Ordens" e "Condicionais" (W20) [desc]. O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado, como na prancheta `WebRealSaque.dc.html` [desc].

## Caminho do fundador no admin

```mermaid
flowchart TD
  EA["Entrada do administrador"] --> ES["Estado do sistema A1"]
  ES --> MA{"Menu do admin"}
  MA --> CO["Convites A2"]
  MA --> KS["Kill switch A6"]
  MA --> RE["REAL A10"]
  MA --> FB["Feedback A3"]
  MA --> PE2["Pedidos LGPD A7"]
  MA --> FP["Filtro padrão A4"]
  MA --> ME["Metas do beta A5"]
  RE --> AB{"Abas do REAL"}
  AB --> RU["Usuários A10 e detalhe A11"]
  AB --> RT["Tokens bloqueados A15"]
  AB --> RK["Kill switch REAL A13"]
  AB --> RV["Divergências A12"]
  AB --> RR["Restauração A14"]
  ES -. "rodapé legal" .-> PL2["Termos A16 e Privacidade A17, públicas"]
```

Em texto: sem sessão, qualquer tela protegida mostra a entrada do administrador, com "Conectar Phantom" e "Conectar Solflare" à vista [desc]. Depois de entrar, o fundador vê o Estado do sistema (A1) e navega pelo menu do admin; em todas as telas com sessão ficam a nota fixa abaixo do h1 (desvio nº 17) e o rodapé legal no fim do conteúdo (desvio nº 18) [Q4]. O item REAL abre as abas Usuários, Tokens bloqueados, Kill switch REAL, Divergências (com o botão "Compensar", desvio nº 16) e Restauração [desc]. Os links do rodapé abrem as páginas públicas de Termos de uso e de Política de privacidade (A16 e A17), com as abas e sem a moldura logada (desvio nº 15), com a marca "MemeTrade Admin" no cabeçalho e o rodapé "MemeTrade Analytics" da `WebTermos.dc.html` (decisão do fundador de 2026-12-13) [Q4].

## Escolha do tema

O tema continua como no intent `261210-restyle-v2`: claro na primeira visita, o botão "Tema escuro" no topo e no cabeçalho das telas sem sessão troca o tema e guarda a escolha neste navegador, e todas as pranchetas valem nos dois temas [desc] [Q1].

## Arquitetura de informação

O menu do `apps/web` segue `WebNav.dc.html`: Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot (com o selo REAL, só com o REAL ligado) e Conta [desc]. O menu do `apps/admin` segue `AdminNav.dc.html`: Estado, Convites, Kill switch, REAL, Feedback, Pedidos LGPD, Filtro padrão e Metas do beta, e as telas do REAL ganham as abas de `AdminRealTabs.dc.html` [desc]. Nos dois apps o h1 da tela fica no topo da moldura, e o rodapé legal fica no fim do conteúdo das telas com sessão [desc] [Q4].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: `rough-mockups-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas das etapas anteriores são citadas no texto como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`) e "Qn da viabilidade" (`ideation/feasibility/feasibility-questions.md`), todas com A [Q1].
- Pranchetas: `docs/design/reestilizacao-v2/canvas/*.dc.html`; lista de desvios: `ideation/feasibility/feasibility-assessment.md`; partes: `ideation/scope-definition/intent-backlog.md` [desc] [Q1].

## Assumptions & Open Questions

None.
