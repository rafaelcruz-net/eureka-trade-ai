# Decisões de tecnologia — U2 `u2-web-paper-screens`

Base: `construction/u2-web-paper-screens/nfr-requirements/nfr-requirements-questions.md` (Q1), `construction/u2-web-paper-screens/functional-design/` (Q1 e Q2 do desenho), `inception/refined-mockups/design-system-mapping.md` e `aidlc/spaces/default/memory/team.md` (Code Style).

A U2 usa a pilha que a U1 montou, sem pacote novo.

| Tecnologia | Uso na U2 | Mudança |
|---|---|---|
| Tailwind CSS v4 e o `theme.css` da U1 | classes das telas W4 a W14 | nenhuma |
| Componentes de `src/components/ui` da U1 (`Card`, `Table`, `Badge`, `Alert`, `Skeleton`, `Dialog`, `AlertDialog`, `Input`, `Label`, `Separator`, `Button`) e `native-controls.ts` | telas, formulários e diálogos | nenhum componente novo copiado |
| `lucide-react` | ícones ao lado de texto | nenhuma |
| `DetailShortcuts` | barra de atalhos do detalhe do bot | componente próprio em `features/bots`, sem pacote |
| `UndoToast` | aviso "Desfazer" da exclusão | continua próprio |
| Jest, Testing Library e Playwright | testes | nenhuma; os specs de ponta a ponta não mudam |

## Não entram

- `@radix-ui/react-tabs`: o detalhe do bot fica sem abas (Q1 do desenho funcional).
- `@radix-ui/react-tooltip`, `@radix-ui/react-select`, `@radix-ui/react-dropdown-menu`, `@radix-ui/react-switch` e `sonner`: nenhuma tela da U2 precisa deles (Q1).
