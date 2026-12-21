# Decisões de tecnologia da U1 (u1-base)

Entradas: `construction/u1-base/functional-design/frontend-components.md`; `inception/requirements-analysis/requirements.md`; a base de conhecimento do código (`codekb/eureka-trader-ai/technology-stack.md`); as práticas de Code Style do `team.md`.

Nenhuma tecnologia nova. A U1 usa o que o app já tem:

| Item | Escolha | Motivo |
|---|---|---|
| Estilo | Tailwind CSS v4 com o tema em variáveis CSS (`theme.css`) ligado pelo `@theme` | prática do time; sem CSS escrito à mão além do tema e da base |
| Componentes | cópias próprias em `src/components/ui/canvas/` (só do app), no padrão `cva` + `cn()` do kit | o kit compartilhado não pode mudar (NFR2.1) |
| Fontes | `next/font/local` com WOFF2 locais (Plus Jakarta Sans 400, 500, 600, 700; JetBrains Mono 400, 500, 600) | a CSP só aceita fonte do próprio site; o build não depende da rede |
| Ícones | `lucide-react`, com `aria-hidden`, tamanho 18 a 20 e traço 1,8 onde a prancheta pede | já é dependência; a lista fechada do `real-lint.test.ts` não muda |
| Testes | Jest com Testing Library; Playwright (spec `canvas-fidelity-slice` e a suíte do `captures`) | ferramentas do time |
| Filtro do captures | variáveis de ambiente `CAPTURE_SCREENS` e `CAPTURES_RECORD_DIR` lidas pela suíte | sem pacote novo; o workflow é mudado pelo fundador |

## Assumptions & Open Questions

None.
