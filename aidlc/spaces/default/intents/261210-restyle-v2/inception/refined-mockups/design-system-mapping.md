# Mapa do sistema de design — Reestilização v2

Base: o canvas (`aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`, `docs/design/reestilizacao-v2/canvas/Estilo.dc.html`), `inception/practices-discovery/team-practices.md` (Code Style: "Duas paletas no mesmo arquivo de tema", "Selo de seis variantes", "Ícones e fontes"), `inception/requirements-analysis/requirements.md` (FR1, FR4 a FR6), `inception/user-stories/stories.md`, `ideation/rough-mockups/wireframes.md` e `mockups.md` desta etapa.

O sistema de design é o arquivo de tema de cada app (`src/app/theme.css`), ligado ao Tailwind v4 pelo `@theme`, mais o kit de `src/components/ui`. Esta página mapeia os papéis de cor do canvas para as variáveis do tema e o kit de hoje para as variantes novas. Os nomes exatos das variáveis seguem os que o arquivo de tema já usa e são fixados no desenho funcional. A tabela usa o papel como chave.

## Cores (FR1)

| Papel | Claro | Escuro | Uso |
|---|---|---|---|
| fundo | `#F6F7F9` | `#0A0B0D` | fundo da página |
| superfície | `#FFFFFF` | `#141519` | cartões, menu, topo, diálogos |
| linha | `#E6E8EE` | `#26282E` | bordas de cartão |
| divisória | `#EEF0F4` | `#1E2025` | linhas internas de tabela |
| texto | `#0B0D12` | `#F2F3F5` | texto principal |
| texto secundário | `#3D4350` | `#C5C9D2` | rótulos, subtítulos |
| apoio | `#5B6170` | `#9399A5` | texto de apoio, status "Carregando…" |
| chip / campo neutro | `#F1F3F7` | `#1E2025` | fundo de campo, trilho do grupo de períodos, botão pressionado |
| borda de botão e campo | `#D5D9E2` | `#33363D` | bordas de controles (3:1) |
| primária | `#3B5BFD` (texto `#FFFFFF`) | `#6F86FF` (texto `#0A0B0D`) | botão principal, anel de foco (web) |
| link | `#3047D9` | `#A9B8FF` | links |
| alta | `#067A55` | `#3DD68C` | variação positiva, com ▲ e sinal |
| baixa / perigo | `#B42318` | `#FF7A6B` | variação negativa, com ▼ e sinal; botão de ação de dinheiro |
| aviso (fundo, borda, texto) | `#FFF8E6`, `#F3DDA6`, `#5C4300` | `#2A2108`, `#4A3A10`, `#F5D27A` | aviso da fonte simulada, aviso "feita para computador" |
| sobreposição de diálogo | derivada do texto do tema com transparência | derivada do fundo do tema com transparência | sai o `bg-black/60` |
| `color-scheme` | `light` | `dark` | controles nativos e barras de rolagem |

**Admin (FR1.4):**
- a primária e o anel de foco são grafite: `#0B0D12` no claro, com texto `#FFFFFF`, e `#F2F3F5` no escuro, com texto `#0A0B0D`;
- o item ativo do menu fica em cinza: `#F1F3F7` no claro e `#24262C` no escuro;
- todo o resto é igual ao web.

## Selos (FR5)

| Variante do kit | Claro (texto / fundo) | Escuro (texto / fundo) | Hoje |
|---|---|---|---|
| `paper` | `#1F33B0` / `#EEF1FF` | `#A9B8FF` / `#1B2240` | `SimulatedBadge` ("◇ SIMULADO") e o texto "MODO PAPER (simulado)" |
| `real` | `#5B21B6` / `#F1EBFF` | `#C9B8FF` / `#2A2045` | `RealBadge` ("◆ REAL") |
| `success` | `#065F43` / `#E3F7EE` | `#86EFAC` / `#123323` | estados ativos ou concluídos, hoje em texto puro ou em variante do `Badge` |
| `warning` | `#5C4300` / `#FFF8E6` | `#F5D27A` / `#2A2108` | pausado, em conferência, parcial |
| `error` | `#8F1D12` / `#FDECEA` | `#FFB4A9` / `#3A1512` | falhou, vencido, não atingida |
| `neutral` | `#3D4350` / `#F1F3F7` | `#C5C9D2` / `#1E2025` | rascunho, encerrado, `unknown` |

O `Badge` de hoje tem 4 variantes e passa a ter as 6 acima, sem ícone. O `SimulatedBadge` e o `RealBadge` passam a usar o `Badge` (`paper` e `real`) e mantêm o texto que os specs leem. O glifo continua `aria-hidden`, e a remoção do glifo segue a regra do FR5.2.

## Tipografia (FR4)

| Papel | Fonte | Variável |
|---|---|---|
| texto | Plus Jakarta Sans, por `next/font/google` (`Plus_Jakarta_Sans`) | `--font-sans` (sai a Inter) |
| números | JetBrains Mono, por `next/font/google` (`JetBrains_Mono`) | `--font-mono` (continua) |

O mock de `next/font/google` dos dois `jest.setup.ts` passa a conhecer `Plus_Jakarta_Sans`.

## Componentes do kit (FR6)

| Componente | Hoje | Mudança |
|---|---|---|
| `button` | variantes do shadcn/ui | pílula, altura mínima de 44 px; variantes principal (primária), secundária (borda), discreta (sem fundo) e perigo (baixa / perigo) |
| `input`, `textarea`, `<select>` nativo | raio e altura de hoje | raio de 12 px, altura de 44 px, fundo do chip neutro, borda de 3:1 |
| `card` | borda e sombra de hoje | raio de 20 px, borda de 1 px na cor linha, sem sombra |
| `dialog`, `alert-dialog`, `sheet` | sobreposição `bg-black/60` | raio de 20 px, sombra suave, sobreposição do tema |
| `tabs` e grupo de períodos | estilo de hoje | trilho no chip neutro, opção ativa na superfície |
| `badge` | 4 variantes | 6 variantes (tabela acima), tamanho de destaque |
| `table` + `TableScroll` | estilo de hoje | divisória interna; a rolagem dentro da região continua |
| menu lateral, topo | `components/shell`, `features/layout` | 232 px, item ativo azul claro (web) ou cinza (admin), `ThemeToggle` no topo |
| `ThemeToggle`, `ThemeScript` | não existem | novos, na moldura e em `lib/theme` (`interaction-spec.md`) |

Nenhum pacote novo entra: o kit usa o Radix, o `lucide-react`, o `clsx`, o `tailwind-merge` e o `class-variance-authority`, que já estão na lista fechada (NFR9).

## Raios e espaçamentos

| Papel | Valor |
|---|---|
| raio do selo | 6 px (destaque: 8 px) |
| raio do campo | 12 px |
| raio do cartão e do diálogo | 20 px |
| raio do cartão central | 24 px |
| raio do botão | total (pílula) |
| escala de espaçamento | 4, 8, 12, 16, 24, 32, 48 px |
| largura do menu | 232 px |

## Assumptions & Open Questions

None.
