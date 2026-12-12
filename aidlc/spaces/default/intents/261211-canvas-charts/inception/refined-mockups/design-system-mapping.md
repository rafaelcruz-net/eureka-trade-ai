# Mapa para o sistema de design — Gráficos do canvas

Base: `mockups.md`, `interaction-spec.md`, o arquivo de tema `apps/web/src/app/theme.css`, o kit `apps/web/src/components/ui` e `team-practices.md` (Code Style).

## Cores (variáveis do tema, duas paletas)

| Uso | Variável | Observação |
|---|---|---|
| Linha do P&L e do preço | `--primary` | É a "cor de destaque" da prancheta: `#3b5bfd` no claro e `#6f86ff` no escuro [Q1]. |
| Grade | `--divider` | É decorativa e fica fora do critério de 3:1. |
| Linha do zero | `--muted-foreground` | É tracejada [Q3], com pelo menos 3:1 contra o cartão nos dois temas (`#5b6170` sobre `#ffffff` e `#9399a5` sobre `#141519`). |
| Tendência em alta, variação positiva | `--gain` | Sempre com o sinal escrito. |
| Tendência em baixa, variação negativa | `--loss` | Sempre com o sinal escrito. |
| Tendência estável | `--muted-foreground` | Não usa `--unknown`, para não parecer falta de dado. |
| Lacuna pontilhada | `--unknown` | Sempre acompanhada da legenda com o selo neutro. |
| Selo `unknown` | `--badge-neutral-bg` e `--badge-neutral-fg` | É o selo neutro do kit, variante `neutral`. |
| Texto de carregamento e de apoio | `--text-secondary` | |
| Anel de foco dos botões | `--ring` | |

Nenhuma cor solta numa classe e nenhuma variável nova no tema. Se o contraste reprovar, o ajuste é feito no `theme.css` e vai ao fundador.

## Componentes do kit reaproveitados

| Necessidade | Componente |
|---|---|
| Cartão do P&L | `Card`, `CardHeader` e `CardTitle` (`components/ui/card.tsx`) |
| Selo `unknown` e erro | `Badge`, variantes `neutral` e `error` (`components/ui/badge.tsx`) |
| Botões de período e "Tentar de novo" | `Button` (`components/ui/button.tsx`), com `aria-pressed` |
| Erro do cartão do painel | `CardError` (`features/dashboard`) |
| Aviso da tendência | o padrão do `DataSourceNotice` (`features/scanner`) |
| Rolagem da tabela | `TableScroll` (`components/TableScroll.tsx`) |

## Componentes novos

- `LineChart`, `PeriodToggle` e `Sparkline` (`interaction-spec.md`).
  - São SVG desenhados à mão, sem pacote novo, e a lista fechada de dependências não muda.
  - As classes são combinadas por `cn()`, e as variantes de cor por `cva`.
  - Não têm texto próprio: todo texto vem do catálogo por propriedade.
  - Ficam fora de `src/components/ui`, porque recebem texto.

## Tipografia e medidas

- **Fontes:** rótulos do eixo e números em JetBrains Mono (`--font-mono`), 12 px; texto de apoio em Plus Jakarta Sans, 14 px.
- **Alturas:** `h-56` e `h-40` no painel, `h-36` no detalhe, 96×28 na tendência.
- **Medidas que a prancheta escreve como estilo inline:** viram classes (`w-full`, `h-56`, `block`). O atributo `style` nunca aparece.

## Textos novos (catálogo `lib/i18n/messages.ts` e `messages.ts` das features)

- "Carregando o gráfico…"
- "Carregando a tendência…"
- "Não foi possível carregar a tendência."
- "Não foi possível carregar o gráfico de preço."
- "Ainda não há histórico. O primeiro ponto aparece em até 1 hora."
- "Ainda não há histórico. O primeiro ponto aparece em até 5 minutos."
- "Crie um bot PAPER para ver a evolução do seu resultado."
- "horas sem dado no período" e o final de nome acessível ", com horas sem dado"
- "histórico desde {hora}" e "histórico desde {data}"
- os rótulos "Período", "Intervalo", "24h" e "Tendência"
- as direções "em alta", "em baixa", "estável" e "sem dados suficientes"
- os nomes acessíveis dos três gráficos

Todos entram na varredura do `prohibited-terms.test.ts`, e nenhum promete lucro.

## Assumptions & Open Questions

None.
