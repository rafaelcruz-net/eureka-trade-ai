# Mapa do design system — Novo visual do frontend

Base: `ideation/rough-mockups/wireframes.md` (seção 1), `inception/requirements-analysis/requirements.md` (FR1, NFR3 a NFR5), `inception/user-stories/stories.md` (US1.1, US1.2, US4.1), `inception/practices-discovery/team-practices.md` (Code Style) e `refined-mockups-questions.md` (Q1, Q2).

## 1. Tokens de cor (arquivo único de tema)

O tema fica num único arquivo de variáveis CSS, igual nos dois apps e lido pelo teste de contraste (FR1.1). Os nomes seguem a convenção do shadcn/ui; entre parênteses vai o papel da direção visual. As razões de contraste foram calculadas pela fórmula do WCAG em 2026-12-06.

| Variável | Papel | Valor | Contraste sobre `background` / `surface` / `surface-raised` |
|---|---|---|---|
| `--background` | fundo da página | `#0b0f17` | — |
| `--card`, `--sidebar` | `surface` | `#111827` | — |
| `--popover`, `--muted` | `surface-raised` | `#1a2231` | — |
| `--border` | divisórias (decorativo) | `#2a3444` | não se aplica (decorativo) |
| `--input` | borda de campo | `#66728a` | 3,96 / 3,67 / 3,29 (mínimo 3:1) |
| `--foreground` | `text` | `#e6e9ef` | 15,77 / 14,59 / 13,11 |
| `--muted-foreground` | `text-muted` | `#a3acba` | 8,37 / 7,74 / 6,96 |
| `--primary` | ações, links, item ativo | `#6ea8fe` | 7,94 / 7,35 / 6,60 |
| `--primary-foreground` | texto sobre `primary` | `#0b0f17` | 7,94 sobre `primary` |
| `--ring` | `focus`, o anel de foco | `#ffd166` | 13,30 / 12,30 / 11,06 |
| `--gain` | ganho, sempre com "+" e texto | `#4ade80` | 11,01 / 10,18 / 9,15 |
| `--destructive`, `--loss` | perda (sempre com "−") e perigo | `#f87171` | 6,93 / 6,41 / 5,76 |
| `--real` | selo do REAL, sempre com texto e ícone | `#f59e0b` | 8,93 / 8,26 / 7,42 |
| `--unknown` | selo `unknown`, sempre com texto e ícone | `#c4b5fd` | 10,39 / 9,61 / 8,64 |

Mudança em relação ao esboço: a borda de campo era `#5b6678`, que dava 2,75:1 sobre `surface-raised` (abaixo de 3:1). Ela passa a `#66728a`.

## 2. Tipografia, espaço e forma

| Item | Valor |
|---|---|
| Fonte de texto | Inter, pesos 400, 500 e 600, por `next/font` (FR1.4) |
| Fonte de endereços | JetBrains Mono, peso 400, por `next/font` |
| Números | `tabular-nums` em valores e colunas |
| Escala | título da tela 24/32, seção 18/28, texto 14/20, legenda 12/16 (tamanho/altura de linha em px) |
| Espaço | escala de 4 px do Tailwind; o conteúdo usa margens de 24 px no computador e 16 px no celular |
| Raio | `--radius: 0.5rem` (8 px) em cartões, campos e botões |
| Largura | barra lateral de 240 px; conteúdo até 1200 px; leitura de termos até cerca de 70 caracteres |

## 3. Componentes

Cada componente abaixo é um componente do shadcn/ui copiado em `src/components/ui`, um controle nativo com o visual do Tailwind, ou um componente próprio que continua. Fica de fora o que nenhuma tela usa.

| Necessidade | Componente | Base | Pacote de interface | Onde |
|---|---|---|---|---|
| Botão | `Button` (variantes `default`, `secondary`, `outline`, `ghost`, `destructive`, `link`) | shadcn | `class-variance-authority`, `@radix-ui/react-slot` | todas as telas |
| Cartão | `Card` | shadcn | — | painel, formulários, P&L, filtro padrão |
| Tabela | `Table` dentro do `TableScroll` de hoje | shadcn, com a marcação nativa `table/thead/tbody/tr/td` | — | listas dos dois apps; os specs leem `tbody tr` e `td` |
| Selo | `Badge` (variantes `simulated`, `real`, `unknown`, `state`) | shadcn | `class-variance-authority` | modo, estado, `unknown`, REAL |
| Diálogo | `Dialog` e `AlertDialog` por dentro dos 3 componentes base de hoje | Radix (Q1) | `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog` | todos os diálogos de hoje |
| Painel de navegação | `Sheet` | shadcn sobre o Dialog do Radix | `@radix-ui/react-dialog` | menu abaixo de 1280 px |
| Menu | `DropdownMenu` | Radix | `@radix-ui/react-dropdown-menu` | menu da carteira no topo |
| Abas | `Tabs` | Radix | `@radix-ui/react-tabs` | detalhe do bot, P&L |
| Dica | `Tooltip` | Radix | `@radix-ui/react-tooltip` | só onde nenhum spec lê, como o ícone de cobertura do scanner (FR1.7) |
| Dica de valor | `MarketValueCell`, `RiskCell` | própria, visual novo | — | célula do scanner (FR1.7) |
| Seleção | `<select>` nativo com classes | nativo | — | onde um teste dirige o campo (FR1.6) |
| Seleção sem teste | `Select` | Radix | `@radix-ui/react-select` | só onde nenhum teste dirige o campo; prova da CSP (FR5.1) |
| Caixa e rádio | `<input type=checkbox/radio>` nativo com classes | nativo | — | onde um teste dirige o campo (FR1.6) |
| Interruptor | `Switch` | Radix | `@radix-ui/react-switch` | só onde nenhum teste dirige o campo |
| Campo de texto | `Input`, `Label`, `Textarea` | shadcn (nativo por baixo) | `@radix-ui/react-label` | formulários |
| Aviso | `Alert` | shadcn | — | erro com `correlationId`, avisos do sistema |
| Carregando | `Skeleton` | shadcn | — | listas e cartões |
| Separador | `Separator` | Radix | `@radix-ui/react-separator` | barra lateral, cartões |
| Desfazer | `UndoToast` | próprio, visual novo (Q2) | — | exclusão do bot |
| Ícones | `lucide-react`, com `aria-hidden` quando há texto ao lado | — | `lucide-react` | todas as telas |
| Classes | `cn()` | `clsx` + `tailwind-merge` | `clsx`, `tailwind-merge` | todos os componentes |

O Toast do shadcn não entra, e o `sonner` também não (Q2). O `Checkbox` e o `RadioGroup` do Radix só entram se uma tela sem teste precisar deles.

## 4. Lista fechada de dependências (NFR4)

O `features/real/real-lint.test.ts` de cada app passa a aceitar as 7 dependências de hoje e mais os pacotes de interface que o app usa, pelo nome exato. A lista provável é:

- `@radix-ui/react-slot`, `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-dropdown-menu`, `@radix-ui/react-tabs`, `@radix-ui/react-tooltip`, `@radix-ui/react-select`, `@radix-ui/react-switch`, `@radix-ui/react-label` e `@radix-ui/react-separator`;
- `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`.

A lista final é fechada no desenho dos componentes, antes da geração de código. O teste continua proibindo o SDK Solana e qualquer biblioteca de transação. Tailwind, `@tailwindcss/postcss` e as fontes ficam em `devDependencies` ou vêm do próprio Next.

## 5. Regras de uso

- **Sem estilo inline:** nenhum componente usa a propriedade `style`, e o ESLint a proíbe nos dois apps (NFR3). O posicionamento do Radix é aplicado por JavaScript. O `<style>` da trava de rolagem recebe o nonce do pedido.
- **Sem texto próprio:** os componentes copiados do shadcn não trazem texto de interface próprio. Todo texto vem do catálogo de mensagens de hoje.
- **Cor nunca é o único sinal:** sinal e texto em ganho e perda; texto e ícone em REAL e `unknown`.
- **Sem CSS escrito à mão:** só o arquivo de tema e a base do Tailwind (FR4).
