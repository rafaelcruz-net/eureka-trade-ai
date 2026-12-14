# Esboços refinados — Fidelidade ao canvas

Respostas Q1 a Q5 com A e resumo confirmado em 2026-12-13 [Q1] [Q5].

Base: `refined-mockups-questions.md` desta pasta (Q1 a Q5, todas com A, e o resumo confirmado) [Q1] [Q2] [Q3] [Q4] [Q5], `ideation/rough-mockups/wireframes.md` e `user-flow.md` (os esboços do que o canvas não desenha, "Qn dos esboços"), `inception/user-stories/stories.md` (US1.1 a US5.4), `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `inception/practices-discovery/team-practices.md` e o canvas da reestilização v2 (pranchetas em `docs/design/reestilizacao-v2/canvas/*.dc.html`, guia `Estilo.dc.html`, decisões em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`), no commit de partida `0367a99` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: as perguntas de `refined-mockups-questions.md`, nesta pasta: ícones do menu e traço (Q1), tipografia no `theme.css` (Q2), entrada em 360 px (Q3), detalhe do token abaixo de 1280 px (Q4) e animações (Q5).
- As etapas anteriores são citadas em texto: "Qn dos esboços" (`ideation/rough-mockups/rough-mockups-questions.md`), "Qn da captura", "Qn do escopo", "Qn das práticas" e "Qn dos requisitos"; desvios nº 1 a nº 21 em `ideation/feasibility/feasibility-assessment.md` (o nº 21 entrou por decisão do fundador de 2026-12-13, nesta etapa).

O mockup de alta fidelidade de cada tela é a sua prancheta do canvas, desenhada em 1280 px (1440 px na entrada), e esta página não redesenha nenhuma delas [desc]. Ela fixa só o que o código precisa e o canvas não fixa:
- como cada história aparece na tela e em que prancheta;
- a moldura com os ícones do menu e o h1 no topo;
- a entrada e o scanner em 360 px e abaixo de 1280 px;
- as medidas do canvas em valores de tema;
- os estados e as telas sem prancheta.

Os h1, as regiões, a primeira parada do teclado e os desvios de cada tela estão nas tabelas de `wireframes.md`, que valem sem mudança. A régua é a do FR1: em 1280 px, nos dois temas, conferem-se textos, elementos e ordem, papel de cor, fonte e ±4 px; em 360 px, só os três primeiros e a ausência de rolagem lateral.

## 1. Moldura com sessão (US1.2, US5.1)

### 1280 px ou mais

```
+--------------------+--------------------------------------------------------------+
| [M] MemeTrade      | <header> h1 da tela [selo do modo]                            |
|                    |          [☾ Tema escuro] [Enviar feedback] [A1b2…c3D4] [Sair] |
| [⌂] Painel  <-ativo+--------------------------------------------------------------+
| [⌕] Scanner        | <main> aviso da fonte simulada (quando houver)               |
| [▢] Bots PAPER     |                                                              |
| [↗] P&L PAPER      |   cartões, tabelas e formulários da prancheta da tela        |
| [▭] Carteira do bot|                                                              |
|          [REAL]    +--------------------------------------------------------------+
| [◯] Conta          | <footer> MemeTrade Analytics  Termos de uso · Política de    |
|                    |          privacidade · Versão aceita: N                      |
+--------------------+--------------------------------------------------------------+
  232 px, superfície   fundo da página; padding 28/32 px; 20 a 24 px entre blocos
```

Em texto:
- **Menu** (`WebNav.dc.html`): marca "M" de 32 px com raio de 10 px e "MemeTrade" 16/700; itens de 44 px de altura, raio de 12 px, 12 px entre o ícone e o texto e 4 px entre os itens. Ícones do `lucide-react`, de 20 px e traço 1,8: Painel `House`, Scanner `Search`, Bots PAPER `Bot`, P&L PAPER `ChartLine`, Carteira do bot `Wallet` e Conta `User` [Q1]. O item ativo leva o fundo e o texto azul claro e peso 600; os outros têm peso 400 e o texto secundário. "Carteira do bot" e o selo "REAL" à direita só aparecem com o REAL ligado (desvio nº 1; FR4.4).
- **Topo** (`WebTop.dc.html`): o h1 da tela sai do conteúdo e vai para o `header`, em 24/700 com espaçamento −0,02em, com o selo do modo ao lado pela regra de hoje (FR4.1, FR4.6) [Q2]. Depois vêm "Tema escuro", "Enviar feedback", a carteira abreviada na JetBrains Mono e "Sair".
- **Conteúdo**: as pranchetas de cada tela; o texto-base é 15/400 com altura de linha 1,5 [Q2].
- **Rodapé legal**: no fim do conteúdo, dentro de `<footer>`, como no esboço da etapa de esboços (desvio nº 2; Q4 dos esboços).
- **Admin** (`AdminNav.dc.html`, `AdminTop.dc.html`): a mesma moldura, com a marca grafite "MemeTrade Admin" e "Administração", os 8 itens com os ícones de hoje (`Activity`, `Mail`, `Power`, `Wallet`, `MessageSquare`, `FileText`, `Filter`, `Target`), agora com traço 1,8, o item ativo em cinza, a nota fixa de 13 px abaixo do h1 e as abas do REAL de `AdminRealTabs.dc.html` [Q1].

### Abaixo de 1280 px

```
+----------------------------------------------+
| [≡ Menu]  h1 da tela [selo]   [☾ Tema escuro]|
+----------------------------------------------+
| ⚠ Esta versão é feita para computador. ...   |  <- aviso de hoje, no cartão de aviso
+----------------------------------------------+
| conteúdo na largura toda, 16 px de margem;   |
| tabelas largas rolam dentro de TableScroll   |
+----------------------------------------------+
| <footer> rodapé legal, links em coluna       |
+----------------------------------------------+
```

Em texto: a estrutura de hoje não muda (decisão do intent `261210-restyle-v2`). O menu abre num painel lateral (`Sheet`) pelo botão de menu, com os mesmos itens, ícones e selo da largura grande [Q1]. O h1 continua no topo, com o selo do modo; se o h1 e o selo não cabem na linha, o selo passa para baixo do h1 e o texto quebra, sem cortar e sem rolagem lateral (NFR11). O rodapé legal empilha os links em 360 px.

## 2. Entrada do `apps/web` (US1.4)

Prancheta: `Entrar.dc.html` (1440 px), com os desvios nº 7 (marca "MemeTrade") e nº 8 (só os links "Termos de uso" e "Política de privacidade", sem a frase "Ao entrar, você aceita…").

### Quando o painel e o cartão cabem lado a lado

O painel "Sobre o MemeTrade" (`section` com `aria-label`) fica à esquerda, no fundo do painel de apresentação, com padding de 56 px: no alto, a marca "M" de 36 px, "MemeTrade" 18/700 e o botão "Tema escuro" à direita; no meio, a frase 44/700 com espaçamento −0,03em e o texto 17/400; embaixo, as pílulas "Beta por convite" e "Simulado em US$, real em SOL, nunca somados" (13 px, raio total). O `main` fica à direita, com o cartão "Entrar" centralizado: largura máxima de 420 px, raio de 24 px, padding de 36 px, sombra suave da prancheta, h1 "Entrar" 28/700, o texto, a caixa "Nunca pedimos sua frase secreta…" com o ícone do escudo, a lista "Carteiras disponíveis" com "Conectar Phantom" (pílula de 52 px) e a linha com os dois links. Cada bloco tem base de 30rem e cresce; os dois ficam lado a lado quando a janela comporta os dois [Q3].

### 360 px (sem prancheta)

```
+------------------------------------+
| <section "Sobre o MemeTrade">      |
| [M] MemeTrade       [☾ Tema escuro]|
|                                    |
| Memecoins analisadas com fonte,    |  <- 28/700, −0,03em
| horário e cobertura.               |
| Teste estratégias no modo simulado |  <- 15/400
| antes de qualquer decisão. ...     |
| (Beta por convite)                 |
| (Simulado em US$, real em SOL,     |
|  nunca somados)                    |
|  padding de 24 px                  |
+------------------------------------+
| <main>                             |
| +--------------------------------+ |
| | h1 Entrar                      | |
| | Conecte sua carteira Solana... | |
| | [escudo] Nunca pedimos sua ... | |
| | (    Conectar Phantom      )   | |
| | Termos de uso ·                | |
| | Política de privacidade        | |
| +--------------------------------+ |
+------------------------------------+
```

Em texto: abaixo da largura que comporta os dois, o painel fica em cima e o cartão embaixo, na mesma ordem do HTML e do leitor de tela [Q3]. Abaixo de 768 px o painel fica compacto: padding de 24 px, frase de 28 px e texto de 15 px; todos os textos, as duas pílulas, a marca e o botão "Tema escuro" continuam [Q3]. O `main` passa a padding de 24 px na vertical e 16 px nas laterais, e o cartão ocupa a largura toda com padding de 24 px. As pílulas quebram em linhas; nada rola para o lado (NFR11).

## 3. Scanner e detalhe do token (US2.1, US2.2, US2.3)

Pranchetas: `Scanner.dc.html` e `ScannerEscuro.dc.html`, com os desvios nº 6, nº 9, nº 10 e nº 21. O texto de ajuda do campo "Buscar token" é "Símbolo ou endereço", e não o "Nome ou endereço" da prancheta, porque a busca casa com o começo do símbolo ou com o mint exato, nunca com o nome (desvio nº 21, decisão do fundador de 2026-12-13) [desc]. A linha de filtros, "Mais filtros", o Risco no detalhe e os estados da busca seguem os esboços da etapa de esboços (Q2 e Q3 dos esboços).

### 1280 px ou mais

A tabela (região "Tabela de tokens", 7 colunas) e o detalhe (`aside`) ficam lado a lado, com 20 px entre eles. O detalhe tem base de 20rem (320 px, como na prancheta), acompanha a rolagem logo abaixo do topo e mostra, de cima para baixo: h2 do token com fonte e horário, preço e variação na JetBrains Mono (a variação em 500, com ▲ ou ▼ e sinal), o seletor 1h, 4h e 1D com o gráfico, a grade de duas colunas com Liquidez, Volume 24h, Holders, Idade e Risco na largura toda, e por fim o link "Criar bot PAPER com este token" (pílula de 48 px, cor primária) [Q4]. A linha escolhida na tabela leva o fundo de linha escolhida do canvas, além do `aria-selected` de hoje.

### Abaixo de 1280 px (e em 360 px)

```
+------------------------------------+
| h1 Scanner [selo]                  |
| aviso das fontes                   |
| <form> Filtros                     |
| Buscar token   [Símbolo ou endereço]|
| Liquidez mínima (US$) [________]   |
| Ordenar por    [Volume 24h v]      |
| [Mais filtros v]   [Aplicar]       |
| (bloco aberto: 6 campos em coluna) |
+------------------------------------+
| h2 Tokens                          |
| <TableScroll "Tabela de tokens">   |
|  Token | Preço | 24h | ... ->      |  <- rola dentro da região
| nota sobre "desconhecido"          |
+------------------------------------+
| <aside> h2 TOKEN A                 |
| preço, variação, [1h][4h][1D]      |
| Liquidez | Volume 24h              |
| Holders  | Idade                   |
| Risco (largura toda)               |
| (Criar bot PAPER com este token)   |
+------------------------------------+
```

Em texto: o detalhe vai para baixo da tabela, na largura toda, e não acompanha a rolagem [Q4]. Escolher uma linha não move o foco nem rola a página; o link "Criar bot PAPER com este token" fica no fim do detalhe e ocupa a largura toda em 360 px [Q4]. A grade do detalhe continua com duas colunas em 360 px, com o Risco na largura toda. Os campos dos filtros empilham numa coluna, e o bloco de "Mais filtros" também (Q2 dos esboços).

## 4. Painel (US2.4) e demais telas em 360 px

Pranchetas: `Main.dc.html` e `PainelEscuro.dc.html`, com o desvio nº 3. Em 1280 px os cartões seguem a grade da prancheta. Abaixo de 1280 px, os cartões empilham numa coluna, na ordem do HTML: aviso da fonte simulada, "Simulado · PAPER", "Real · carteira do bot" (quando aparece), "P&L PAPER" (aberto em 7D), "Do scanner" e "Seus bots". As tabelas largas rolam dentro de `TableScroll`, e o grupo 1D, 7D e 30D quebra de linha se não couber.

As demais telas (B3, B4 e B5) seguem a mesma regra em 360 px: a ordem do HTML da prancheta, uma coluna, tabelas dentro de `TableScroll`, botões de ação na largura toda quando não cabem na linha e nenhuma rolagem lateral (FR1.3, NFR11).

## 5. Histórias por tela

| História | Telas | Prancheta | O que o código faz na tela |
|---|---|---|---|
| US1.1 | todas, nos dois apps | `Estilo.dc.html` | texto-base de 15 px, h1 700 com −0,02em, JetBrains Mono 500 onde o canvas usa (seção 6) [Q2] |
| US1.2 | moldura do web | `WebNav`, `WebTop` | h1 no topo com o selo do modo; menu com ícones do `lucide-react`; marca "MemeTrade"; rodapé legal [Q1] |
| US1.3 | todas com dado de mercado | `Scanner`, `Estilo.dc.html` | "desconhecido" no selo neutro, nos dois apps |
| US1.4 | W1 `/entrar` | `Entrar` | painel "Sobre o MemeTrade", cartão "Entrar", só os dois links; 360 px da seção 2 [Q3] |
| US1.5, US1.6 | fatia e régua | `Estilo`, `WebNav`, `WebTop`, `Entrar` | comparação lado a lado em 1280 px nos dois temas e conferência em 360 px |
| US2.1 | W3 | `Scanner` | campo "Buscar token" com o texto de ajuda "Símbolo ou endereço" (desvio nº 21) [desc], estados da busca, "Mais filtros" com 6 controles |
| US2.2 | W3 → W5 | `Scanner`, `WebBotNovo` | link no fim do detalhe; o assistente abre na etapa 1 com Simulado e "Escolher tokens" |
| US2.3 | W3 | `Scanner`, `ScannerEscuro` | 7 colunas, detalhe com Risco, seletor 1h, 4h e 1D; detalhe da seção 3 [Q4] |
| US2.4 | W2 | `Main`, `PainelEscuro` | cartões "desde o início", "Do scanner", "Seus bots", gráfico em 7D |
| US2.5 | — | — | sem tela: cenário de carga |
| US3.1 | W4 a W7 | `WebBots`, `WebBotNovo`, `WebBot` | coluna "Seleção"; etapa 1 com Modo e Estratégia modelo; sem coluna "Decisão" |
| US3.2 | W8 | `WebPnl` | h1 "P&L PAPER"; blocos PAPER e REAL separados, com h2 e selo próprios; total em Mono 500 |
| US3.3 | W9 a W14 | `WebConta`, `WebConvite`, `WebNovoAceite`, `WebTermos` | layouts das pranchetas, com as caixas de aceite de hoje |
| US4.1 | W15 a W20 | `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo`, `WebRealOrdens` | layouts das pranchetas; textos de hoje; valores em SOL na Mono |
| US5.1 | entrada, moldura do admin | `AdminEntrar`, `AdminNav`, `AdminTop`, `AdminRealTabs` | ícones com traço 1,8; nota fixa; rodapé legal [Q1] |
| US5.2, US5.3 | A1 a A15 | pranchetas `Admin*` | layouts das pranchetas (FR22) |
| US5.4 | A16, A17 | `AdminTermos` + cabeçalho e rodapé de `WebTermos` | páginas públicas com as duas abas de documento |

## 6. Medidas do canvas usadas em todas as telas

| Elemento | Medida do canvas | No código |
|---|---|---|
| Texto-base | 15/400, altura de linha 1,5 | `--text-base` no `@theme`, no `body` [Q2] |
| h1 das telas com sessão | 24/700, −0,02em | regra de base do h1 com `font-bold` e `--tracking-title` [Q2] |
| h1 do cartão "Entrar" | 28/700, −0,02em | a mesma regra, com o tamanho da tela |
| Frase do painel da entrada | 44/700, −0,03em (28 px abaixo de 768 px) | classes da tela [Q3] |
| Apoio | 13/400 | `text-[0.8125rem]` ou a classe de apoio de hoje |
| Números | JetBrains Mono 400, 13 a 15 px | `font-mono` |
| Números de destaque | JetBrains Mono 500: variação 24h do scanner e do detalhe, total do P&L por bot, valor grande do guia (26 px) | `font-mono font-medium` [Q2] |
| Item do menu | 44 px, raio 12 px, ícone 20 px com traço 1,8 | `size-5`, `strokeWidth={1.8}` [Q1] |
| Botão | pílula, 44 px (48 px no link do detalhe, 52 px em "Conectar Phantom") | `rounded-full` e alturas da prancheta |
| Campo | raio 12 px, 44 px, rótulo visível acima | `--radius-md` |
| Cartão | raio 20 px, borda 1 px, sem sombra; cartão "Entrar" raio 24 px com sombra suave | `--radius-lg`, `--radius-xl` |
| Seletor de período | 32 px, raio total, opção ativa no fundo de segmento ativo | `PeriodToggle` |
| Selo | 12/600, raio 6 px | `badge.tsx`, seis variantes |

## 7. Estados sem prancheta

As pranchetas mostram o estado com dados. Os demais estados mantêm os textos, a estrutura e os `data-testid` de hoje, com os cartões e os avisos do guia `Estilo.dc.html`, nos dois temas (FR2). Os únicos estados novos são os dois da busca:

| Estado | Tratamento |
|---|---|
| Carregando | o status de hoje no texto de apoio, dentro do cartão da região; na busca, "Carregando a lista…" no lugar das linhas, com `aria-live="polite"`, e o detalhe com o último token escolhido |
| Vazio | o texto e a ação de hoje no cartão |
| Busca sem resultado | "Nenhum token encontrado para "<termo>"." e "Limpar busca" dentro da região da tabela; o detalhe mostra "Escolha um token na lista." |
| Erro do campo "Buscar token" | mensagem do catálogo logo abaixo do campo, ligada a ele, e nenhum pedido enviado (FR7.7) |
| Erro | selo Erro com o texto e a ação de recuperação de hoje; nunca só cor |
| Não encontrado | o h1 de hoje no layout da tela |
| Dado ausente | selo neutro "desconhecido"; nunca zero; o Risco sem cobertura mostra "desconhecido" sem número |
| Aviso | cartão de aviso do guia (por exemplo, a fonte simulada) |
| Acesso restrito (admin) | o h1 "Acesso restrito" e o texto de hoje, no cartão central |

## 8. Telas parciais ou sem prancheta

| Tela | Tratamento |
|---|---|
| W6 etapas 2 a 5 do assistente | a lista "Etapas" de `WebBotNovo`, cada etapa num cartão, com o guia de estilo |
| W11 convite com código | o estado com código da prancheta `WebConvite` |
| W14 privacidade | o layout de W13 (`WebTermos`) |
| W17 `/real/carteira` | só redireciona; não tem tela |
| A16, A17 do admin | o esboço da etapa de esboços: cabeçalho de `WebTermos` com "MemeTrade Admin", conteúdo de `AdminTermos`, rodapé legal |
| Acesso restrito do admin | o cartão central do guia |
| 360 px de todas as telas | seções 1 a 4 desta página |

## Assumptions & Open Questions

None.
