# Esboços — Fidelidade ao canvas

Base: `rough-mockups-questions.md` (Q1 a Q5 desta pasta, todas com A, e o resumo confirmado em 2026-12-13, com os achados da revisão 1 aplicados), `ideation/intent-capture/intent-statement.md` (Q1 a Q8 da captura), `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (as partes B1 a B5 e as 41 pranchetas), a lista fechada de 20 desvios de `ideation/feasibility/feasibility-assessment.md` e o canvas em `docs/design/reestilizacao-v2/canvas/`, no commit de partida `0367a99` [desc] [Q1].

A régua do intent é uma só: cada tela dos dois apps fica igual à sua prancheta, nas fontes, nos textos, nos links e no layout, inclusive nos textos que os specs e os testes Jest leem, que mudam junto com os testes. Uma diferença só fica se estiver na lista de desvios do fundador (Q1, Q2 e Q8 da captura) [desc].

A fonte dos esboços são as próprias pranchetas (Q1): cada tela abaixo aponta para a sua prancheta `docs/design/reestilizacao-v2/canvas/<Nome>.dc.html` e registra a hierarquia, as regiões e a nota de acessibilidade. O que a prancheta já mostra não é desenhado de novo; os esboços em ASCII cobrem só o que o canvas não desenha, decidido em Q2 a Q5 [Q1].

## Moldura das telas com sessão (`apps/web`)

A moldura segue as pranchetas `WebNav.dc.html` (menu) e `WebTop.dc.html` (topo), que entram na parte B1 (`intent-backlog.md`) [Q1] [desc]:

- **menu lateral** (`nav`, 232 px a partir de 1280 px): marca "MemeTrade" e os itens Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot e Conta, cada um com o seu ícone antes do texto e o selo "REAL" alinhado à direita de "Carteira do bot"; o item "Carteira do bot" só aparece com o REAL ligado (desvio nº 1) [desc] [Q1];
- **topo** (`header`): o h1 da tela com o selo do modo ao lado, "Tema escuro", "Enviar feedback", a carteira abreviada e "Sair"; o h1 sai de dentro de cada tela e passa para o topo [desc] [Q1];
- **conteúdo** (`main`): os cartões, tabelas e formulários de cada prancheta [Q1];
- **rodapé legal** (`footer`): não tem prancheta logada; fica pelo desvio nº 2 e segue o esboço abaixo (Q4) [Q4].

No `apps/admin` a moldura segue `AdminNav.dc.html` (marca "MemeTrade Admin", menu Estado, Convites, Kill switch, REAL, Feedback, Pedidos LGPD, Filtro padrão, Metas do beta), `AdminTop.dc.html` (h1 da tela, selo "REAL" sem símbolo nas telas do REAL, "Tema escuro", "Administrador", carteira e "Sair") e, nas telas do REAL, as abas de `AdminRealTabs.dc.html` (Usuários, Tokens bloqueados, Kill switch REAL, Divergências, Restauração); a nota fixa e o rodapé legal seguem os esboços de Q4 [Q1] [Q4].

### Rodapé legal nas telas logadas, nos dois apps (Q4; desvios nº 2 e nº 18)

```
+--------------------------------------------------------------------------+
| ... fim do conteúdo da tela ...                                          |
+--------------------------------------------------------------------------+
| <footer>  MemeTrade Analytics   Termos de uso · Política de privacidade  |
|           Versão aceita: N                                               |
+--------------------------------------------------------------------------+
```

Em texto: o rodapé reaproveita o rodapé da prancheta `WebTermos.dc.html` (marca e links), com Termos de uso, Política de privacidade e a versão aceita. A marca do rodapé é a da prancheta, "MemeTrade Analytics", por decisão do fundador de 2026-12-13, sem desvio novo [Q4] [Q1]. Ele fica no fim do conteúdo, não fixo na tela, dentro de `<footer>`, no `apps/web` e no `apps/admin` [Q4].

### Celular (360 px): sem prancheta

Nenhuma das 41 pranchetas desenha a largura de 360 px. O menu em painel e o aviso "Esta versão é feita para computador…" continuam com a estrutura de hoje e o guia de estilo `Estilo.dc.html`, nos dois temas, e nenhuma tela rola para o lado; uma tabela larga rola dentro da própria região (`TableScroll`) [desc] [Q1].

## Telas sem sessão

As telas sem sessão do `apps/web` seguem as pranchetas `Entrar.dc.html`, `WebConvite.dc.html`, `WebNovoAceite.dc.html` e `WebTermos.dc.html`: cabeçalho com a marca e "Tema escuro", e o cartão ou o documento da tela [desc] [Q1]. A marca segue a prancheta, por decisão do fundador de 2026-12-13: "MemeTrade" no login e no convite (`Entrar.dc.html` e `WebConvite.dc.html`, desvio nº 7) e "MemeTrade Analytics" no novo aceite, nos Termos de uso e na Política de privacidade (`WebNovoAceite.dc.html` e `WebTermos.dc.html`, como na prancheta, sem desvio novo) [desc] [Q1]. No `apps/admin`, a entrada segue `AdminEntrar.dc.html`, e as páginas legais públicas seguem o esboço de Q4 em B5 [Q1] [Q4].

## Telas do `apps/web`

A coluna **h1** traz o título da prancheta, que passa a ser o da tela (régua do intent). A coluna **Desvios** lista os itens da lista do fundador que afetam a tela; em cada um a tela segue o visual do canvas e a regra do produto decide o conteúdo [desc] [Q1].

### B1 — Base comum (o esqueleto)

| Tela | Prancheta | h1 e hierarquia | Regiões (landmarks) | Entrada do teclado | Desvios |
|---|---|---|---|---|---|
| Guia de estilo (tipografia, cores, componentes) | `Estilo.dc.html` | não é tela do app: fonte das fontes (h1 peso 700, −0,02em, texto de 15 px, JetBrains Mono 500), das cores e dos componentes nos dois temas [desc] | — | — | — [Q1] |
| Menu do app | `WebNav.dc.html` | marca, itens com ícone, selo "REAL" à direita [desc] | `nav` | primeiro item do menu, depois do link "Pular para o conteúdo" | nº 1 [Q1] |
| Topo do app | `WebTop.dc.html` | h1 da tela + selo do modo [desc] | `header` | "Tema escuro" | — [Q1] |
| W1 `/entrar` | `Entrar.dc.html` | h1 "Entrar"; à esquerda, o painel "Sobre o MemeTrade" com as frases e as pílulas "Beta por convite" e "Simulado em US$, real em SOL, nunca somados" [desc] | `header`, `main` | do h1, um Tab vai a "Conectar Phantom", sempre visível | nº 7 (marca "MemeTrade"), nº 8 (só os links Termos de uso e Política de privacidade, sem a frase "Ao entrar, você aceita…") [desc] |

### B2 — Scanner e painel, com a busca e o botão

| Tela | Prancheta | h1 e hierarquia | Regiões (landmarks) | Entrada do teclado | Desvios |
|---|---|---|---|---|---|
| W2 `/` painel | `Main.dc.html`, `PainelEscuro.dc.html` | h1 "Painel"; aviso "Fonte simulada ativa. Os dados de mercado não são reais."; h2 "Simulado · PAPER", "Real · carteira do bot", "P&L PAPER" (aberto em 7D), "Do scanner", "Seus bots" com "Novo bot" [desc] | `nav`, `header`, `main`, região da tabela "Seus bots" | menu lateral, depois o topo, depois o grupo 1D/7D/30D | nº 3 (o resultado continua "desde o início", não "P&L do período") [desc] |
| W3 `/scanner` | `Scanner.dc.html`, `ScannerEscuro.dc.html` | h1 "Scanner"; aviso das fontes; formulário de filtros; h2 "Tokens" com a região "Tabela de tokens" (7 colunas: Token, Preço, 24h, Tendência, Volume 24h, Liquidez, Cobertura) e a nota sobre "desconhecido"; detalhe fixo (`aside`) com h2 do token, seletor, células e "Criar bot PAPER com este token" [desc] | `nav`, `header`, `main`, `form` de filtros, região da tabela, `aside` do detalhe | "Buscar token" | nº 6 (seletor 1h, 4h e 1D, sem 5 min), nº 9 ("Mais filtros", agora com 6 controles, e Holders, Idade e Risco no detalhe), nº 10 ("Ordenar por" só com as ordens que a API já tem) [desc] [Q2] |

#### Scanner: linha de filtros e "Mais filtros" (Q2)

```
<form> Filtros
+--------------------------------------------------------------------------------+
| Buscar token        Liquidez mínima (US$)   Ordenar por      [Mais filtros v]  [Aplicar] |
| [______________]    [__________]            [Volume 24h v]   aria-expanded=false          |
+--------------------------------------------------------------------------------+

"Mais filtros" aberto (aria-expanded=true), logo abaixo da linha, no mesmo <form>:
+--------------------------------------------------------------------------------+
| Idade máxima     Volume 24h mínimo   Holders mínimo                            |
| [________]       [__________]        [________]                                |
| Risco máximo     Fonte               Ordem                                     |
| [________]       [Todas v]           [Decrescente v]                           |
+--------------------------------------------------------------------------------+
```

Em texto: a linha à vista é a da prancheta, "Buscar token", "Liquidez mínima (US$)" e "Ordenar por", mais o botão "Mais filtros" e "Aplicar" [Q2]. "Mais filtros" é um botão nativo com `aria-expanded` que abre, logo abaixo e dentro do mesmo formulário, um bloco com 6 controles: Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem [Q2]. O bloco começa fechado e abre sozinho quando algum desses campos já tem valor, para que um filtro em uso nunca fique escondido; "Aplicar" aplica tudo [Q2]. Em 360 px, o bloco empilha os 6 controles numa coluna, e a página não rola para o lado [Q2] [Q1]. Ao abrir o bloco, o foco fica no botão "Mais filtros"; ao fechar, o foco volta ao botão; na ordem do Tab, o bloco vem logo depois do botão [Q2]. Os campos que um spec ou um teste Jest dirige continuam elementos nativos (`team.md`, "Controles que os testes dirigem") [Q2].

**Desvio nº 9, de 5 para 6 controles:** a Ordem (crescente ou decrescente) entra no bloco recolhido. O texto do desvio nº 9 na lista do fundador (`feasibility-assessment.md`, repetido no `scope-document.md` e no `intent-backlog.md`) passa de "os outros 5 em 'Mais filtros'" para "os outros 6 em 'Mais filtros'", com a decisão do fundador nesta etapa (Q2) [Q2].

#### Scanner: Risco no detalhe fixo (Q2)

```
<aside> Detalhe do token
+--------------------------------------------+
| h2 TOKEN A          Fonte simulada A · hh:mm |
| US$ 0,004812   ▲ 12,4%                     |
| [1h] [4h] [1D]      (gráfico de preço)     |
+---------------------+----------------------+
| Liquidez            | Volume 24h           |
| US$ 84,2 mil        | US$ 1,21 mi          |
+---------------------+----------------------+
| Holders             | Idade                |
| 3.418               | [desconhecido]       |
+---------------------+----------------------+
| Risco                                      |
| <pontuação> [selo de cobertura]            |
|   ou, com cobertura insuficiente:          |
| [desconhecido]  (sem número)               |
+--------------------------------------------+
| [Criar bot PAPER com este token]           |
+--------------------------------------------+
```

Em texto: o Risco é a quinta célula do detalhe fixo, na largura toda da grade, depois de Holders e Idade. Ele mostra a pontuação com o selo de cobertura e, quando a cobertura é insuficiente, o selo neutro "desconhecido", sem número, pela regra de nunca mostrar score sem cobertura [Q2]. Os valores do esboço são os exemplos da prancheta e não entram como texto real (Q6 da captura) [desc].

#### Scanner: estados da busca (Q3)

```
Carregando (depois de "Aplicar" ou Enter):
+------------------------------------------+  +-----------------------------+
| h2 Tokens                                |  | <aside> detalhe fixo        |
| Token | Preço | 24h | ... | Cobertura    |  | último token escolhido      |
|------------------------------------------|  | (continua à vista)          |
| Carregando a lista…   (aria-live=polite) |  |                             |
+------------------------------------------+  +-----------------------------+

Busca sem resultado:
+------------------------------------------+  +-----------------------------+
| h2 Tokens                                |  | <aside> detalhe fixo        |
| região "Tabela de tokens"                |  | Escolha um token na lista.  |
|                                          |  |                             |
| Nenhum token encontrado para "<termo>".  |  |                             |
| [Limpar busca]  -> foco volta ao campo   |  |                             |
+------------------------------------------+  +-----------------------------+
```

Em texto: a busca roda ao clicar em "Aplicar" ou ao apertar Enter, como os filtros, e não roda enquanto a pessoa digita [Q3]. Carregando, a tabela continua no lugar com a linha "Carregando a lista…", anunciada por `aria-live="polite"`, e o detalhe fixo mostra o último token escolhido [Q3]. Sem resultado, a região da tabela mostra "Nenhum token encontrado para "<termo>"." e o botão "Limpar busca", que devolve o foco ao campo "Buscar token"; o detalhe fixo mostra "Escolha um token na lista."; os dois textos novos entram no catálogo em português do Brasil [Q3].

### B3 — O resto do PAPER

| Tela | Prancheta | h1 e hierarquia | Regiões (landmarks) | Entrada do teclado | Desvios |
|---|---|---|---|---|---|
| W4 `/bots` | `WebBots.dc.html` | h1 "Bots PAPER"; "Filtrar por estado", a contagem de bots ativos, "Criar bot" e a tabela (Nome, Estado, Seleção, P&L, Ações) [desc] | `nav`, `header`, `main`, região da tabela | "Filtrar por estado" | nº 4 (a lista mantém PAPER e REAL, o filtro e a coluna Modo, e ganha "Seleção") [desc] |
| W5 `/bots/new` | `WebBotNovo.dc.html` | h1 "Novo bot" com o selo do modo; lista "Etapas" (1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites, 5 Revisão); etapa 1 como no esboço de Q5 abaixo; vindo do scanner, abre com Simulado e "Escolher tokens" marcados (decisão do fundador de 2026-12-13) [desc] [Q5] | `nav`, `header`, `main`, `form` | primeiro rádio do grupo "Modo" | nº 19 (escolha do modo), nº 20 (estratégia modelo) [Q5] |
| W6 `/bots/new/[botId]` | `WebBotNovo.dc.html` (lista de etapas) | h1 "Novo bot"; a etapa atual realçada na lista "Etapas"; as etapas 2 a 5 não têm prancheta própria e seguem o guia de estilo `Estilo.dc.html` [desc] | `nav`, `header`, `main`, `form` | primeiro campo da etapa atual | nº 19, nº 20 [desc] |
| W7 `/bots/[botId]` | `WebBot.dc.html` | h1 com o nome do bot e o selo do modo; estado, descrição da seleção, "Pausar", "Encerrar", "Excluir"; cartões Saldo virtual, P&L, Posições abertas, Ordens PAPER; h2 "Filtros em uso" e "Tokens do último ciclo" [desc] | `nav`, `header`, `main`, região da tabela | primeira ação do bot | nº 12 (sem a coluna "Decisão") [desc] |
| W8 `/pnl` | `WebPnl.dc.html` | h1 "P&L PAPER"; grupo "Período", "Comparar com o período anterior", cartões de resumo, h2 "P&L por bot" e "Ledger e conciliação"; o bloco REAL fica separado, com h2 próprio (texto de hoje) e o selo REAL (decisão do fundador de 2026-12-13) [desc] [Q1] | `nav`, `header`, `main`, regiões das tabelas | grupo "Período" | nº 5 (os blocos PAPER e REAL ficam, sem soma) [desc] |
| W9 `/conta` | `WebConta.dc.html` | h1 "Conta"; h2 "Seus dados" (carteira, termos aceitos, links) e "Pedidos sobre os seus dados (LGPD)" [desc] | `nav`, `header`, `main`, `form` | "Tipo de pedido" | nº 11 (sem "Conta criada em"); "Modo REAL: indisponível no beta" sai (`intent-backlog.md`) [desc] |
| W10 `/convite` | `WebConvite.dc.html` (estado `/convite`) | h1 "Entrar com convite"; "Código do convite" e "Continuar" [desc] | `header`, `main` | "Código do convite" | nº 7 (marca "MemeTrade") [desc] |
| W11 `/convite/[codigo]` | `WebConvite.dc.html` (estado com código) | h1 "Entrar com convite"; h2 "Você foi convidado", os documentos com a versão, as caixas de aceite e "Conectar Phantom" [desc] | `header`, `main` | primeira caixa de aceite | nº 7, nº 13 (as duas caixas de hoje, com o aceite explícito do aviso de risco) [desc] |
| W12 `/novo-aceite` | `WebNovoAceite.dc.html` | h1 "Novo aceite dos termos"; h2 "Resumo dos termos de uso" e "Resumo da política de privacidade"; caixas e "Aceitar e continuar" [desc] | `header`, `main`, `form` | primeira caixa de aceite | nº 14 (as duas caixas de hoje); os tópicos de exemplo do resumo não entram como texto real; marca "MemeTrade Analytics", como na prancheta, sem desvio (decisão do fundador de 2026-12-13) [desc] [Q1] |
| W13 `/termos` | `WebTermos.dc.html` | h1 "Termos de uso"; linha "Versão N · vigente desde…"; h2 das seções [desc] | `header`, `nav` "Nesta página", `main`, `footer` | índice "Nesta página" | — (marca "MemeTrade Analytics" no cabeçalho e no rodapé, como na prancheta; decisão do fundador de 2026-12-13) [desc] [Q1] |
| W14 `/privacidade` | `WebTermos.dc.html` (mesmo leiaute) | h1 "Política de privacidade"; mesma estrutura de W13 [desc] | `header`, `nav` "Nesta página", `main`, `footer` | índice "Nesta página" | — (marca "MemeTrade Analytics", como em W13; decisão do fundador de 2026-12-13) [desc] [Q1] |

#### Assistente, etapa 1 (Q5; desvios nº 19 e nº 20)

```
h1 Novo bot  [selo do modo]
Etapas: (1 Estratégia) 2 Seleção de tokens  3 Saldo virtual  4 Limites  5 Revisão

<form>
<fieldset> <legend>Modo</legend>
  +-------------------------------+  +-------------------------------+
  | (o) Simulado                  |  | ( ) Real                      |
  |     descrição de hoje         |  |     aviso de hoje sobre a     |
  |                               |  |     disponibilidade do Real   |
  +-------------------------------+  +-------------------------------+

<fieldset> <legend>Estratégia modelo</legend>
  +-------------------------------+  +-------------------------------+
  | (o) estratégia A (de hoje)    |  | ( ) estratégia B (de hoje)    |
  +-------------------------------+  +-------------------------------+

<fieldset> <legend>Como o bot escolhe os tokens</legend>   (como na prancheta)
  | (o) Descoberta automática | ( ) Escolher tokens | ( ) Meus filtros |

Nome do bot  [______________]   De 1 a 60 caracteres.

                                      [Voltar]  [Criar rascunho]
```

Em texto: a etapa 1 fica, de cima para baixo, com o Modo (Simulado e Real em dois cartões de opção, no mesmo visual dos cartões de "Como o bot escolhe os tokens", com o rádio nativo dentro e os avisos de hoje sobre a disponibilidade do Real), a Estratégia modelo (cartões de opção com o rádio nativo, como hoje), "Como o bot escolhe os tokens" como na prancheta, e "Nome do bot" com "Criar rascunho" [Q5]. Cada grupo é um `fieldset` com `legend`, e o modo vem primeiro porque decide o resto do assistente [Q5].

**Vindo do scanner** (decisão do fundador de 2026-12-13): "Criar bot PAPER com este token" abre esta etapa 1 com Simulado e "Escolher tokens" já marcados; a pessoa ainda dá o "Nome do bot" e clica em "Criar rascunho", e a etapa 2 já traz o token escolhido. Com o REAL desligado, o cartão Real aparece indisponível, como hoje [Q5].

### B4 — As 5 telas do REAL do web

Os textos das 5 telas já estão no catálogo; muda o layout, não o texto. O REAL continua desligado por padrão e formatado só por `features/real/money.ts`, e nenhuma tela soma PAPER e REAL (`intent-backlog.md`, B4) [desc] [Q1].

| Tela | Prancheta | h1 e hierarquia | Regiões (landmarks) | Entrada do teclado | Desvios |
|---|---|---|---|---|---|
| W15 `/real` | `WebReal.dc.html` | h1 "Carteira do bot · Visão geral" + selo REAL; saldo total, "Depósito e saque", "Ordens"; h2 "Modo", "Teto de operação", "P&L REAL (com taxas)" [desc] | `nav`, `header`, `main`, `form` do teto | "Depósito e saque" | — [desc] |
| W16 `/real/ativacao` | `WebRealAtivacao.dc.html` | h1 "Carteira do bot" + selo REAL; passos "Termos do REAL", "2 · Consentimento", "3 · Pronto"; h2 do passo atual [desc] | `nav`, `header`, `main` | ação do passo atual | — [desc] |
| W17 `/real/carteira` | — (a rota só redireciona para `/real`) | o de W15 [desc] | — | — | — [desc] |
| W18 `/real/deposito-saque` | `WebRealSaque.dc.html` | h1 "Depósito e saque" + selo REAL; h2 "Depositar" e "Sacar"; o saque para a carteira principal sempre à vista [desc] | `nav`, `header`, `main` | "Copiar", depois "Valor do saque em SOL" | — [desc] |
| W19 `/real/modo` | `WebRealModo.dc.html` | h1 "Modo do REAL" + selo REAL; grupo "Como o bot opera com dinheiro real?" (Assinada, Automática nas saídas, Automática total), "Salvar modo" e o diálogo "Voltar para Assinada" [desc] | `nav`, `header`, `main`, `form`, `dialog` | primeiro rádio do modo | — [desc] |
| W20 `/real/ordens` | `WebRealOrdens.dc.html` | h1 "Ordens" + selo REAL; abas "Ordens" e "Condicionais"; tabela (Data e hora, Lado, Token, Valor, Estado) [desc] | `nav`, `header`, `main`, `tablist`, região da tabela | primeira aba | — [desc] |

## Telas do `apps/admin`

### B5 — O `apps/admin`

O `apps/admin` não tem rota `/entrar`: a entrada aparece no lugar de qualquer tela protegida quando não há sessão. A moldura, a nota fixa e o rodapé legal valem em todas as telas com sessão [desc] [Q4].

| Tela | Prancheta | h1 e hierarquia | Regiões | Entrada do teclado | Desvios |
|---|---|---|---|---|---|
| Menu do admin | `AdminNav.dc.html` | marca "MemeTrade Admin", "Administração" e os 8 itens [desc] | `nav` | primeiro item | — [desc] |
| Topo do admin | `AdminTop.dc.html` | h1 da tela, selo "REAL" sem símbolo nas telas do REAL, nota fixa logo abaixo do h1 (esboço abaixo) [desc] [Q4] | `header` | "Tema escuro" | nº 17 (nota fixa junto do h1) [Q4] |
| Abas do REAL | `AdminRealTabs.dc.html` | Usuários, Tokens bloqueados, Kill switch REAL, Divergências, Restauração [desc] | `nav` das abas | aba atual | — [desc] |
| Entrada (sem sessão) | `AdminEntrar.dc.html` | h1 "Entrada do administrador"; "Conectar Phantom" e "Conectar Solflare" sempre à vista [desc] | `header`, `main` | "Conectar Phantom" | — [desc] |
| Acesso restrito (403) | — (sem prancheta) | h1 "Acesso restrito", com o texto de hoje e o guia de estilo [desc] [Q3] | `header`, `main` | — | — [Q3] |
| A1 `/` | `AdminEstado.dc.html` | h1 "Estado do sistema"; 4 cartões (Convidados ativos, Kill switch, Ordens recusadas hoje, Eventos de auditoria) e depois os grupos Convites, Bots por estado, Fontes de dados [desc] | `nav`, `header`, `main` | "Atualizar" | nº 17, nº 18 [desc] |
| A2 `/convites` | `AdminConvites.dc.html` | h1 "Convites"; "+ Emitir convite", tabela e o diálogo "Emitir convite" [desc] | `nav`, `header`, `main`, `dialog` | "+ Emitir convite" | nº 17, nº 18 [desc] |
| A3 `/feedback` | `AdminFeedback.dc.html` | h1 "Feedback dos convidados"; cartões por feedback e "Carregar mais" [desc] | `nav`, `header`, `main` | primeiro cartão | nº 17, nº 18 [desc] |
| A4 `/filtro-padrao` | `AdminFiltro.dc.html` | h1 "Filtro padrão da descoberta automática"; h2 "Nova versão" e "Histórico" [desc] | `nav`, `header`, `main`, `form` | primeiro campo | nº 17, nº 18 [desc] |
| A5 `/metas` | `AdminMetas.dc.html` | h1 "Metas do beta"; janela, cartões das metas e h2 "Convidados" [desc] | `nav`, `header`, `main`, região da tabela | região da tabela | nº 17, nº 18 [desc] |
| A6 `/kill-switch` | `AdminKillSwitch.dc.html` | h1 "Kill switch"; estado, última mudança, motivo e o diálogo "Acionar kill switch" [desc] | `nav`, `header`, `main`, `dialog` | "Acionar kill switch" | nº 17, nº 18 [desc] |
| A7 `/pedidos` | `AdminPedidos.dc.html` | h1 "Pedidos de titular (LGPD)"; "Situação", "Registrar pedido recebido por e-mail" e a tabela com o cabeçalho "Ações" visível [desc] | `nav`, `header`, `main`, região da tabela | "Situação" | nº 17, nº 18 [desc] |
| A8 `/pedidos/novo` | `AdminPedidoNovo.dc.html` | h1 "Registrar pedido recebido por e-mail"; "← Voltar para os pedidos" e o formulário [desc] | `nav`, `header`, `main`, `form` | "Tipo de pedido" | nº 17, nº 18 [desc] |
| A9 `/pedidos/[id]` | `AdminPedido.dc.html` | h1 "Pedido de {tipo}"; h2 "Texto do pedido", resposta, "Concluir", "Recusar" e o diálogo "Anonimizar a conta deste pedido" [desc] | `nav`, `header`, `main`, `dialog` | "← Voltar para os pedidos" | nº 17, nº 18 [desc] |
| A10 `/real` | `AdminRealUsuarios.dc.html` | h1 "REAL · Usuários" + selo; tabela com "Liberação" mostrando "Vigente" no lugar de "Ativa" [desc] | `nav`, `header`, `main`, abas, região da tabela | primeira aba | nº 17, nº 18 [desc] |
| A11 `/real/usuarios/[id]` | `AdminRealUsuario.dc.html` | h1 "REAL · Detalhe do usuário" + selo; h2 "Ações" e "Ordens recentes" [desc] | `nav`, `header`, `main`, abas | "Liberar" | nº 17, nº 18 [desc] |
| A12 `/real/divergencias` | `AdminRealDivergencias.dc.html` | h1 "REAL · Divergências" + selo; tabela na ordem de colunas da prancheta [desc] | `nav`, `header`, `main`, abas, região da tabela | região da tabela | nº 16 (botão "Compensar"), nº 17, nº 18 [desc] |
| A13 `/real/kill-switch` | `AdminRealKillSwitch.dc.html` | h1 "Kill switch REAL" + selo; linha de estado, h2 "O que muda" e o motivo na tela [desc] | `nav`, `header`, `main`, abas | "Ligar kill switch REAL" | nº 17, nº 18 [desc] |
| A14 `/real/restauracao` | `AdminRealRestauracao.dc.html` | h1 "REAL · Restauração" + selo; explicação e "Confirmar restauração"; o aviso de exemplo não entra como texto real [desc] | `nav`, `header`, `main`, abas | "Confirmar restauração" | nº 17, nº 18 [desc] |
| A15 `/real/tokens` | `AdminRealTokens.dc.html` | h1 "REAL · Tokens bloqueados" + selo; "+ Bloquear token", tabela e a frase do efeito na tela [desc] | `nav`, `header`, `main`, abas, região da tabela | "+ Bloquear token" | nº 17, nº 18 [desc] |
| A16 `/termos` | `AdminTermos.dc.html` (conteúdo) + cabeçalho e rodapé da `WebTermos.dc.html` | h1 "Termos de uso"; abas "Termos de uso" e "Política de privacidade"; linha "Versão N · vigente desde…" [desc] [Q4] | `header`, `main`, `footer` | aba do documento | nº 15 (página pública, fora da moldura, com abas) [Q4] |
| A17 `/privacidade` | igual a A16 | h1 "Política de privacidade"; mesma estrutura de A16 [desc] [Q4] | `header`, `main`, `footer` | aba do documento | nº 15 [Q4] |

#### Nota fixa do admin junto do h1 (Q4; desvio nº 17)

```
<header> (AdminTop)
+-----------------------------------------------------------------------------+
| h1 Estado do sistema   [REAL]*        [Tema escuro] Administrador Adm1…9zQ [Sair] |
| Sem acesso a ledger, operações ou carteira completa dos convidados…         |
|   ^ texto muted, 13 px, aria-describedby no h1, sem selo e sem ícone        |
+-----------------------------------------------------------------------------+
  * o selo "REAL" só nas telas do REAL
```

Em texto: a nota "Sem acesso a ledger, operações ou carteira completa dos convidados…" é uma linha de texto `muted` de 13 px logo abaixo do h1, no topo da prancheta `AdminTop.dc.html`, ligada ao h1 por `aria-describedby`, sem selo e sem ícone [Q4].

#### Páginas legais públicas do admin (Q4; desvio nº 15)

```
+-----------------------------------------------------------------------------+
| <header>  [M] MemeTrade Admin                         [Tema escuro] [Entrar] |
+-----------------------------------------------------------------------------+
| <main>                                                                      |
|   [Termos de uso] [Política de privacidade]      <- abas (AdminTermos)      |
|   h1 Termos de uso                                                          |
|   Versão N · vigente desde dd/mm/aaaa                                       |
|   h2 Resumo ...  h2 Uso do serviço ...                                      |
+-----------------------------------------------------------------------------+
| <footer>  MemeTrade Analytics   Termos de uso · Política de privacidade     |
+-----------------------------------------------------------------------------+
  sem menu e sem a moldura logada
```

Em texto: as páginas legais públicas do admin usam o cabeçalho da prancheta `WebTermos.dc.html` (marca e "Entrar"), o conteúdo da `AdminTermos.dc.html` (as abas "Termos de uso" e "Política de privacidade" e a linha "Versão N · vigente desde…") e o rodapé legal, sem menu e sem a moldura logada [Q4]. A marca do cabeçalho segue a do admin na prancheta `AdminEntrar.dc.html`, "MemeTrade Admin", por decisão do fundador de 2026-12-13; o rodapé reaproveitado da `WebTermos.dc.html` mantém "MemeTrade Analytics", como na prancheta [desc] [Q4].

## Estados sem esboço

As pranchetas mostram o estado com dados. Nas telas e listas que o canvas não desenha em outro estado, ficam os textos de hoje com o visual do canvas, e nenhum estado novo é inventado (Q3) [Q3]:

- **carregando, vazio, erro e não encontrado:** os textos e a estrutura de hoje, com os cartões e as tabelas do guia de estilo `Estilo.dc.html` nos dois temas [Q3];
- **aviso** (por exemplo, fontes indisponíveis): o cartão de aviso do `Estilo.dc.html` [Q3];
- **"desconhecido":** o selo neutro, nos dois apps, com o código mantendo o tipo `unknown` explícito (B1 do `intent-backlog.md`) [Q3] [desc];
- **busca do scanner:** os dois estados novos do esboço de Q3 acima são os únicos textos novos de estado [Q3].

## Acessibilidade em todas as telas

Nos dois temas: teclado em toda ação, foco visível, rótulos visíveis, contraste de 4,5:1 no texto e 3:1 em bordas e anéis, e cor sempre com texto, como na acessibilidade básica do beta (`project.md`) [Q1]. Cada tela tem um único h1, no topo; as seções são h2 e os grupos de campos são `fieldset` com `legend` [Q1] [Q5]. "Mais filtros" usa `aria-expanded`, o carregamento da busca usa `aria-live="polite"`, "Limpar busca" devolve o foco ao campo e a nota do admin entra no h1 por `aria-describedby` [Q2] [Q3] [Q4]. O link "Pular para o conteúdo" continua nos dois apps, com o visual do canvas [Q1].

## Tamanhos

Computador a partir de 1280 px, com o menu lateral das pranchetas; celular em 360 px, com o menu em painel e o aviso de computador de hoje (sem prancheta). Nenhuma tela rola para o lado, nos dois temas; tabelas largas rolam dentro da própria região [desc] [Q1].

## Decisões do fundador de 2026-12-13

Depois da primeira revisão dos esboços, o fundador decidiu no chat, em 2026-12-13 [Q1] [Q4] [Q5]:

- **marca:** segue a prancheta: "MemeTrade Analytics" onde a prancheta diz isso (`WebTermos.dc.html` e a Política de privacidade no mesmo leiaute, `WebNovoAceite.dc.html` e o rodapé legal reaproveitado da `WebTermos.dc.html`), e "MemeTrade" no login e no convite, pelo desvio nº 7; nenhum desvio novo [Q1] [Q4];
- **botão do scanner:** "Criar bot PAPER com este token" abre a etapa 1 do assistente com Simulado e "Escolher tokens" marcados; com o REAL desligado, o modo Real aparece indisponível, como hoje [Q5];
- **páginas legais públicas do admin:** cabeçalho com a marca "MemeTrade Admin" [Q4];
- **P&L:** h1 "P&L PAPER", com o bloco REAL mantido pelo desvio nº 5, com h2 e selo próprios [Q1].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: `rough-mockups-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas das etapas anteriores são citadas no texto como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`), "Qn da viabilidade" (`ideation/feasibility/feasibility-questions.md`) e "Qn do escopo" (`ideation/scope-definition/scope-definition-questions.md`), todas com A [Q1].
- Pranchetas: `docs/design/reestilizacao-v2/canvas/*.dc.html` e `canvas.json` (títulos e páginas); lista de desvios: `ideation/feasibility/feasibility-assessment.md`; partes e pranchetas por parte: `ideation/scope-definition/intent-backlog.md` [desc] [Q1].

## Assumptions & Open Questions

None.
