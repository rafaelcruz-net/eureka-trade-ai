# Componentes de interface — U1 `u1-theme-base`

Base: `functional-spec.md` e `rules.md` desta pasta, `inception/refined-mockups/interaction-spec.md` e `design-system-mapping.md`, `inception/contract-design/contract-summary.md` (C1 a C3), `inception/domain-design/components.md`, `functional-design-questions.md` (Q1 a Q4) e o código de hoje do `apps/web` (`components/shell`, `components/ui`, `lib/theme`, `app/layout.tsx`).

## Hierarquia

```
app/layout.tsx  (lê x-nonce; <html lang="pt-BR" suppressHydrationWarning>; fontes)
├─ <head>
│  └─ ThemeScript nonce={nonce}          ← novo (lib/theme)
└─ <body>
   ├─ SkipLink "Pular para o conteúdo"   (de hoje)
   ├─ DesktopOnlyNotice                  (de hoje, cores de aviso do tema)
   └─ AppShell                           (telas com sessão)
      ├─ Sidebar (232 px ≥ 1280) / Sheet (< 1280)
      │  ├─ Logo
      │  └─ PrimaryNav (aria-current; item ativo em --accent; selo REAL no item da carteira)
      ├─ TopBar
      │  ├─ h1 da tela + selo do modo (SimulatedBadge | RealBadge)
      │  ├─ ThemeToggle                  ← novo
      │  ├─ FeedbackButton, WalletBadge, SignOutButton
      └─ main#conteudo → telas W2, W3
   └─ cabeçalho das telas sem sessão (marca + ThemeToggle) → W1
```

## Componentes novos

| Componente | Lugar | Props | Estado | Notas |
|---|---|---|---|---|
| `ThemeScript` | `src/lib/theme/ThemeScript.tsx` | `nonce?: string` | — | não renderiza sem nonce; texto fixo; único `dangerouslySetInnerHTML` (BR3.3, BR3.4) |
| `theme.ts` | `src/lib/theme/theme.ts` | — | — | `THEME_STORAGE_KEY`, `Theme`, `readTheme`, `applyTheme`, `saveTheme` (C2) |
| `useTheme` | `src/lib/theme/useTheme.ts` | — | `theme` lido do `<html>` na montagem | `toggle()` aplica e grava |
| `ThemeToggle` | `src/components/shell/ThemeToggle.tsx` | `label: string` | de `useTheme` | `<button aria-pressed>`, ícone `Moon` do `lucide-react` com `aria-hidden`; texto do catálogo |

## Componentes alterados

| Componente | Mudança |
|---|---|
| `app/theme.css` | paleta clara no `:root` e escura no `:root.dark`, mesmas variáveis (C1); `@custom-variant dark`; 12 pares `--badge-*` por paleta; `--text-secondary`, `--divider`, `--link`, `--warning-background`, `--warning-border`, `--overlay` com os `--color-*` no `@theme`; `--radius` sai e os raios ficam fixos; `--font-sans` com a Plus Jakarta Sans |
| `lib/theme/contrast.ts` | lê o bloco claro e o escuro; pares novos dos selos e do anel |
| `app/layout.tsx` | `Plus_Jakarta_Sans` no lugar de `Inter`; `ThemeScript` no `<head>`; `suppressHydrationWarning` |
| `jest.setup.ts` | o mock de `next/font/google` conhece `Plus_Jakarta_Sans` |
| `components/ui/badge.tsx` | seis variantes e `size` (`default`, `highlight`), padrão `neutral`, só classes `badge-*` |
| `components/ui/button.tsx`, `input`, `card`, `dialog`, `sheet`, `alert-dialog`, `table`, `native-controls` | medidas e cores do canvas (pílula 44 px, campo 12 px e 44 px, cartão 20 px sem sombra, sobreposição `--overlay`) |
| `SimulatedBadge`, `RealBadge` | usam `Badge` `paper` e `real`; mesmo texto e `data-testid`; glifo `aria-hidden` |
| `TopBar`, `PrimaryNav`, `AppShell`, `Logo` | medidas do canvas; `ThemeToggle` no topo |
| `icon.svg` | cores do tema ou neutras |
| `eslint.config.mjs` | exceção da `react/no-danger` só para `src/lib/theme/ThemeScript.tsx` |
| telas W1 a W3 (`features/auth/LoginScreen`, `features/dashboard`, `features/scanner`) | cartões, campos e selos do canvas; mesma estrutura, textos e `data-testid` |

## Troca das variantes do selo e do `--real`

| Uso de hoje | Novo |
|---|---|
| `variant="simulated"` | `paper` |
| `variant="real"` | `real` |
| `variant="unknown"` (itálico, com ícone) | `neutral`, sem itálico nem ícone, com o texto de hoje |
| `variant="state"` | pelo sentido: ativo, confirmado, concluído → `success`; pausado, em conferência, parcial → `warning`; falhou, vencido → `error`; rascunho, encerrado, excluído → `neutral` |
| `bg-real` como fundo | `bg-badge-real-bg` com `text-badge-real-fg` |

A U1 troca os usos nos arquivos que toca (moldura, `SimulatedBadge`, `RealBadge`, `MarketValueCell`, `AssessmentPanel`, `BotsCard` do painel). Os usos em `features/bots`, `features/pnl` e `features/real` trocam nas Units U2 e U3. Enquanto isso, as variantes antigas ficam como sinônimos no `cva` para não quebrar o build; a última Unit a trocá-las as remove. A lista dos usos trocados vai no resumo da Unit.

## Integração com a API

Nenhuma rota nova. O painel e o scanner continuam chamando as mesmas rotas do `openapi-guest.yaml`.

## Validação de formulário

Nenhuma regra nova. Os campos de filtro do scanner mudam só de visual; a validação de hoje continua.

## Assumptions & Open Questions

None.
