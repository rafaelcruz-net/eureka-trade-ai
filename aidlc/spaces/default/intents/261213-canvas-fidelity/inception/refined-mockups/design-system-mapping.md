# Mapa do sistema de design — Fidelidade ao canvas

Respostas Q1 a Q5 com A e resumo confirmado em 2026-12-13 [Q1] [Q5].

Base: `refined-mockups-questions.md` desta pasta (Q1 a Q5, todas com A, e o resumo confirmado) [Q1] [Q2] [Q3] [Q4] [Q5], o canvas (`docs/design/reestilizacao-v2/canvas/Estilo.dc.html` e as pranchetas, decisões em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`), o arquivo de tema de hoje (`apps/web/src/app/theme.css`, igual ao do admin salvo a cor grafite), `inception/requirements-analysis/requirements.md` (FR3, FR4, FR5, FR6; NFR12, NFR13), `inception/practices-discovery/team-practices.md` (Code Style: "Tema num lugar só", "Duas paletas no mesmo arquivo de tema", "Ícones e fontes", "Selo de seis variantes") e `mockups.md` e `interaction-spec.md` desta pasta [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: as perguntas de `refined-mockups-questions.md`, nesta pasta.

O sistema de design é o arquivo de tema de cada app (`src/app/theme.css`), ligado ao Tailwind v4 pelo `@theme`, mais o kit de `src/components/ui`. O intent `261210-restyle-v2` já levou as duas paletas, os seis selos, os raios e as fontes do canvas para o tema. Esta página mapeia o que ainda falta: a tipografia do FR3, os ícones do menu e as cores do canvas que hoje não têm variável. A régua do FR1 compara o papel de cor, não o código hexadecimal; os valores abaixo são os da prancheta.

## Cores

### Já no tema (sem mudança)

| Papel do canvas | Variável | Claro | Escuro |
|---|---|---|---|
| `bg` | `--background` | `#F6F7F9` | `#0A0B0D` |
| `surface` | `--card`, `--popover`, `--sidebar` | `#FFFFFF` | `#141519` |
| `line` | `--border` | `#E6E8EE` | `#26282E` |
| `line2` | `--divider` | `#EEF0F4` | `#1E2025` |
| `text` | `--foreground` | `#0B0D12` | `#F2F3F5` |
| `text2` | `--text-secondary` | `#3D4350` | `#C5C9D2` |
| `muted` | `--muted-foreground` | `#5B6170` | `#9399A5` |
| `chip` | `--muted`, `--secondary` (admin escuro: `#24262C`) | `#F1F3F7` | `#1E2025` |
| `btnBorder` | `--input` (escurecido para 3:1, aprovado pelo fundador) | `#868C9C` | `#666C7A` |
| `accent` | `--primary`, `--ring` (grafite no admin) | `#3B5BFD` | `#6F86FF` |
| `navActiveBg` / `navActiveFg` | `--accent` / `--accent-foreground` | `#EEF1FF` / `#1F33B0` | `#1B2240` / `#A9B8FF` |
| `link` | `--link` | `#3047D9` | `#A9B8FF` |
| `up` / `down` | `--gain` / `--loss` | `#067A55` / `#B42318` | `#3DD68C` / `#FF7A6B` |
| `warnBg`, `warnBorder`, `warnFg` | `--warning-background`, `--warning-border`, `--warning` | `#FFF8E6`, `#F3DDA6`, `#5C4300` | `#2A2108`, `#4A3A10`, `#F5D27A` |
| selos (`paperFg`, `realFg`, `fullFg`, `partFg`…) | `--badge-*-fg` e `--badge-*-bg` | os seis pares de hoje | os seis pares de hoje |

### Cores do canvas sem variável hoje

As pranchetas deste intent usam seis papéis que o tema ainda não declara. Por decisão do fundador de 2026-12-13, nesta etapa, as seis variáveis abaixo são criadas nas duas paletas, com os valores das pranchetas [desc]. Cada uma entra como variável nova nas duas paletas, com o mesmo nome nos dois apps, e vira cor do Tailwind pelo `@theme inline` (por exemplo, `bg-hero`); o teste de paridade confere que as duas paletas declaram as mesmas variáveis.

| Papel do canvas | Variável nova | Claro | Escuro | Onde | Contraste conferido |
|---|---|---|---|---|---|
| `hero` | `--hero` | `#EEF1FF` | `#11131A` | fundo do painel da entrada (`Entrar`) | `--foreground` e `--text-secondary` sobre ele, 4,5:1 |
| `pill` | `--hero-border` | `#C9D2FF` | `#33363D` | borda das pílulas do painel | decorativa: o texto das pílulas é conferido sobre `--hero` |
| `selected` | `--row-selected` | `#F7F8FF` | `#181B24` | linha escolhida da tabela do scanner | `--foreground` e as cores de variação sobre ele, 4,5:1 |
| `segActive` | `--segment-active` | `#FFFFFF` | `#2A2D34` | opção ativa dos seletores de período e das abas | `--foreground` sobre ele, 4,5:1 |
| `selBg` | `--option-selected` | `#F5F7FF` | `#161B2E` | cartão de opção marcado (`WebBotNovo`, `WebRealModo`) | `--foreground` e `--text-secondary` sobre ele, 4,5:1 |
| `idle` | `--trend-flat` | `#9AA0AD` | `#6B7180` | minigráfico de tendência sem variação | gráfico decorativo: a tendência também tem texto e seta |

O admin usa os mesmos valores. Uma cor reprovada no teste de contraste é ajustada no arquivo de tema e vai ao fundador (`team.md`, "Contraste nos dois temas").

## Tipografia

### Fontes

| Papel | Fonte | Pesos | Carregamento | Variável |
|---|---|---|---|---|
| texto | Plus Jakarta Sans | 400, 600, 700 (os de hoje) | WOFF2 em `src/app/fonts/`, `next/font/local` | `--font-sans` |
| números | JetBrains Mono | 400, 600 (hoje) e **500 (novo)** | WOFF2 novo em `src/app/fonts/`, com a `OFL.txt`; não é pacote | `--font-mono` |

A lista fechada do `font-guard.test.ts` e os pesos esperados pelo `layout.test.tsx` passam a ter o arquivo da Mono 500, nos dois apps (FR3.2).

### Tamanhos e espaçamento [Q2]

| Token do canvas | No `theme.css` (`@theme`, igual nos dois apps) | Quem usa |
|---|---|---|
| texto-base 15 px, altura de linha 1,5 | `--text-base: 0.9375rem;` e `--text-base--line-height: 1.5;` | o `body` (regra de base do `globals.css`) e toda classe `text-base` |
| espaçamento do título −0,02em | `--tracking-title: -0.02em;` (classe `tracking-title`) | a regra de base do h1 |
| h1 peso 700 | regra de base do h1 no `globals.css`: `font-bold tracking-title` | todo h1; as telas tiram as classes de peso e espaçamento repetidas no h1 |
| JetBrains Mono 500 | classe `font-mono font-medium`, sem variável nova | variação 24h do scanner e do detalhe, total do P&L por bot, valor grande do guia (26 px) |
| JetBrains Mono 400 | classe `font-mono` | os demais números: preço, volume, liquidez, carteira abreviada, valores em SOL |

| Papel tipográfico | Tamanho / peso | Classe |
|---|---|---|
| h1 das telas com sessão | 24/700, −0,02em | `text-2xl` + base do h1 |
| h1 do cartão "Entrar" | 28/700, −0,02em | `text-[1.75rem]` + base do h1 |
| frase do painel da entrada | 44/700, −0,03em; 28 px abaixo de 768 px [Q3] | classes da tela (`tracking-[-0.03em]`) |
| texto do painel da entrada | 17/400; 15 px abaixo de 768 px [Q3] | classes da tela |
| h2 de seção | 17/700 na maioria das pranchetas; 20 ou 22/700 onde a prancheta usa | `text-[1.0625rem] font-bold` e o tamanho da prancheta |
| texto | 15/400 | `text-base` |
| apoio | 13/400 | `text-[0.8125rem]` |
| selo | 12/600 | `badge.tsx` |
| marca do menu | 16/700, −0,01em | classes do menu |

## Ícones [Q1]

| Uso | Ícones do `lucide-react` | Tamanho | Traço |
|---|---|---|---|
| menu do web | `House`, `Search`, `Bot`, `ChartLine`, `Wallet`, `User` | 20 px (`size-5`) | `strokeWidth={1.8}` |
| menu do admin | `Activity`, `Mail`, `Power`, `Wallet`, `MessageSquare`, `FileText`, `Filter`, `Target` (os de hoje) | 20 px (`size-5`) | `strokeWidth={1.8}` (hoje 2) |
| "Tema escuro" | `Moon` (hoje) | 18 px (`size-[1.125rem]`), como na prancheta | 1,8 |
| caixa do escudo da entrada | `ShieldCheck` (hoje) | 20 px | 1,8 |
| demais ícones das telas | os de hoje | os de hoje | os de hoje |

Todo ícone leva `aria-hidden="true"` e fica ao lado de um texto ou dentro de um controle com nome. O `strokeWidth` vira atributo do SVG, sem `style`. O `lucide-react` 1.84.0 já é dependência dos dois apps, e a lista fechada do `real-lint.test.ts` não muda (NFR13).

## Componentes do kit

| Componente (`src/components/ui` ou moldura) | Hoje | Neste intent |
|---|---|---|
| `button` | pílula, 44 px, quatro variantes | sem mudança; o link do detalhe usa a variante principal com `asChild` em 48 px, e "Conectar Phantom" em 52 px |
| `input` | raio 12 px, 44 px | sem mudança; o campo "Buscar token" é um `<input type="search">` com esse visual |
| `card` | raio 20 px, borda 1 px | sem mudança; o cartão "Entrar" usa raio 24 px (`--radius-xl`) e a sombra suave da prancheta |
| `badge` | seis variantes | sem mudança; "desconhecido" no `neutral` |
| `table` + `TableScroll` | rolagem dentro da região | a linha escolhida ganha `bg-row-selected` |
| `PeriodToggle` (`components/charts`) | opção ativa no fundo de hoje | opção ativa em `bg-segment-active`; 1h, 4h e 1D no detalhe, sem 5 min |
| `dialog`, `alert-dialog`, `sheet` | animações de 150 a 200 ms | sem mudança [Q5] |
| `PrimaryNav`, `AdminNav` | web sem ícone; admin com ícone em traço 2 | ícones da seção acima [Q1] |
| `AppShell`, `TopBar` | h1 dentro do conteúdo | o h1 da tela no `header`, com o selo do modo (FR4.1) |
| `LoginScreen` | cartão central | painel `bg-hero` + cartão; `flex-wrap` com `basis-[30rem] grow` [Q3] |
| `AssessmentPanel` | `xl:sticky xl:top-20 xl:w-[26rem]` | `xl:sticky` com base de 20rem [Q4] |
| rodapé legal | não existe nas telas com sessão | `<footer>` novo na moldura dos dois apps (FR4.5, FR20.3) |

Nenhum pacote novo de produção entra (NFR13).

## Raios e espaçamentos

| Papel | Valor | Variável ou classe |
|---|---|---|
| selo | 6 px | `--radius-sm` |
| campo, item do menu | 12 px | `--radius-md` |
| cartão, diálogo, detalhe do token | 20 px | `--radius-lg` |
| cartão "Entrar" | 24 px | `--radius-xl` |
| botão, pílula, seletor de período | total | `rounded-full` |
| marca "M" | 10 px (11 px na entrada) | classes da marca |
| menu | 232 px | `w-58` |
| detalhe do token | base de 320 px | `basis-80` [Q4] |
| blocos da entrada | base de 480 px | `basis-[30rem]` [Q3] |
| painel da entrada | padding 56 px; 24 px abaixo de 768 px | `p-14`, `max-md:p-6` [Q3] |
| escala de espaçamento | 4, 8, 12, 16, 20, 24, 28, 32, 48, 56 px | escala do Tailwind |

## Assumptions & Open Questions

None.
