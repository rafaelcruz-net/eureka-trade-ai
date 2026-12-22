# Mapeamento ao sistema de design

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Canvas `docs/design/site-comercial/canvas/Main.dc.html` (objeto `THEMES` do script da prancheta).
- Tema do app: `apps/web/src/app/theme.css`.
- `requirements.md` (estágio `requirements-analysis/`), `team-practices.md` (estágio `practices-discovery/`), `mockups.md` e `interaction-spec.md` deste estágio, `wireframes.md` (estágio `rough-mockups/`), `stories.md` (estágio `user-stories/`).
- Respostas: `refined-mockups-questions.md` Q1 e Q4.

## Arquivos de tema do site

- `apps/site/.../theme.css`: cópia do `theme.css` do `apps/web`, igual linha a linha, conferida pelo teste de paridade do site (`team.md#Code Style`).
- `apps/site/.../site-theme.css`: arquivo só do site, com as variáveis que o app não tem, nas duas paletas, ligado ao Tailwind pelo `@theme` [Q1]. Nenhuma variável do `apps/web` ou do `apps/admin` muda.

## Cores do canvas → variáveis

| Canvas | Claro | Escuro | Variável | Origem |
|---|---|---|---|---|
| `bg` | #F6F7F9 | #0A0B0D | `--background` | app |
| `surface` | #FFFFFF | #141519 | `--card` | app |
| `line` | #E6E8EE | #26282E | `--border` | app |
| `text` | #0B0D12 | #F2F3F5 | `--foreground` | app |
| `text2` | #3D4350 | #C5C9D2 | `--text-secondary` | app |
| `muted` | #5B6170 | #9399A5 | `--muted-foreground` | app |
| `btnBorder` | #D5D9E2 | #33363D | `--btn-border` | app |
| `accent` | #3B5BFD | #6F86FF | `--primary` | app |
| `onAccent` | #FFFFFF | #0A0B0D | `--primary-foreground` | app |
| link e hover | #3047D9 / #1F33B0 | do tema escuro do app | `--link`, `--link-hover` | app |
| `paperFg` / `paperBg` | #1F33B0 / #EEF1FF | #A9B8FF / #1B2140 | `--badge-paper-fg` / `--badge-paper-bg` | app (o escuro usa o valor do app) |
| `realFg` / `realBg` | #5B21B6 / #F1EBFF | #C9B8FF / #261B40 | `--badge-real-fg` / `--badge-real-bg` | app |
| `okFg` / `okBg` | #065F43 / #E3F7EE | #3DD68C / #12261D | `--badge-success-fg` / `--badge-success-bg` | app |
| `neuFg` / `neuBg` | #3D4350 / #F1F3F7 | #C5C9D2 / #1E2025 | `--badge-neutral-fg` / `--badge-neutral-bg` | app |
| `warnFg` / `warnBg` | #5C4300 / #FFF8E6 | #F5C451 / #2A2410 | `--badge-warning-fg` / `--badge-warning-bg` | app |
| `up` / `down` | #067A55 / #B42318 | #3DD68C / #FF7A6B | `--gain` / `--loss` | app |
| `hero` | #EEF1FF | #11131A | `--site-hero` | site (o claro repete `--hero`; o escuro do canvas difere do app) |
| `chip` | #F6F7F9 | #1E2025 | `--site-chip` | site |
| `band` | #0B0D12 | #141519 | `--site-band` | site |
| `bandText` | #F2F3F5 | #F2F3F5 | `--site-band-text` | site |
| `bandText2` | #C5C9D2 | #C5C9D2 | `--site-band-text-2` | site |
| `bandLine` | #2A2D35 | #33363D | `--site-band-line` | site |
| `bandAccent` | #A9B8FF | #A9B8FF | `--site-band-accent` | site |

- Onde o canvas difere do app por poucos tons (o fundo PAPER e o aviso no tema escuro), vale o valor do app, para o site e o app mostrarem o mesmo selo; a diferença entra na tabela de desvios das capturas.
- As cores das bolinhas dos tokens fictícios da prévia (#F5A524, #7C8CFF, #FF7A6B, #3DD68C) são decoração escondida do leitor de tela; viram variáveis do `site-theme.css` (`--site-dot-1` a `--site-dot-4`), nunca cor solta numa classe.
- Os pares de texto e fundo novos (`--site-band-*`, `--site-chip`, `--site-hero`) entram no teste de contraste do site, nas duas paletas.

## Tipografia

| Uso | Canvas | Site |
|---|---|---|
| Texto | Plus Jakarta Sans 15 px, 1,55 | Mesma fonte, WOFF2 local (`next/font/local` ou equivalente do gerador), cópia do `apps/web` com o `OFL.txt` |
| Pesos | 400, 500, 600, 700 | Os quatro arquivos do app |
| Números | JetBrains Mono 400 e 500 | Arquivos do app |
| h1 | 700, −0,02em | Escala do tema do app |

O canvas carrega as fontes do Google; o site as serve da própria origem (C-04, C-06; desvio D6 de `mockups.md`).

## Componentes

| Tela | Componente | Fonte |
|---|---|---|
| Site | Botões (primário, contorno), campo, selo, cartão | Cópia do kit do `apps/web` no `apps/site`, só os usados, com paridade conferida |
| Site | ThemeToggle, SkipLink, InviteForm, FaqAccordion, AppPreview | Componentes do site (`interaction-spec.md`) |
| Site | Script do tema | Cópia do `apps/web`, mesmo texto, hash na CSP |
| Admin | Tabela, `TableScroll`, diálogo, botões, campo de seleção | Kit do admin como está (NFR9) |
| Admin | Diálogo de convite | O diálogo de hoje, com o e-mail do pedido e "Copiar e-mail" acrescentados por propriedade |
| Admin | Ícone do menu "Lista de espera" | `lucide-react` (por exemplo, `ListChecks`), com `aria-hidden` |
| Admin | WaitlistSummary | Tabela do kit [Q4] |

## Espaçamento e raios

- Conteúdo com largura máxima de 1200 px e 24 px de margem lateral, como o canvas; abaixo de 480 px, 16 px.
- Raios e sombras do tema do app; o botão de tema e os links do topo usam o raio pílula do canvas (999 px), já presente no kit.
- Valores que se repetem entre seções (largura do conteúdo, altura do topo) viram variáveis do `site-theme.css`, seguindo a regra dos valores do canvas no tema.
