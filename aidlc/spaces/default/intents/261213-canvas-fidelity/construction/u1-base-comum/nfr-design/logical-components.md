# Componentes lógicos — U1 `u1-base-comum`

Base: `security-design.md` e `performance-design.md` desta pasta, `functional-design/frontend-components.md`, `inception/domain-design/components.md` e `inception/contract-design/contract-summary.md` (C3 a C5) [desc] [scope].

A U1 não cria serviço, fila nem recurso de infraestrutura. Os "componentes" são módulos dos dois apps web, e o raio de impacto de uma falha é a tela que os usa. A tabela diz o que muda e qual teste guarda cada parte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Inventário

| Componente | Arquivos (nos dois apps, salvo indicação) | Muda | Teste que guarda |
|---|---|---|---|
| ThemeTokens | `src/app/theme.css`, `src/app/layout.tsx`, `src/app/fonts/` (arquivo 500 e `OFL.txt`) | seis variáveis nas duas paletas, escala tipográfica, Mono 500 | `theme.test.ts`, teste de contraste, `layout.test.tsx`, `font-guard.test.ts` (lista, soma de bytes, `OFL.txt`, SHA-256) |
| UiKit | `src/components/ui/page-heading.tsx`, `nav-item.tsx` (novos, iguais) | novos | testes próprios (sem `style`, foco, selo dentro do h1); paridade automática no `apps/admin/src/lib/theme/parity.test.ts`, que lê `components/ui` com `readdirSync` e deixa os testes de fora pelo `kitFiles` |
| TextCatalog | `lib/i18n/messages.ts` e `messages.ts` de feature | textos novos e "desconhecido" | `prohibited-terms.test.ts` e os testes que leem os textos |
| ProhibitedTermsScan | web `src/lib/i18n/prohibited-terms-scan.ts` (novo, puro), `src/content/prohibited-terms.ts` (importa o JSON e reexporta) e `src/content/prohibited-terms.test.ts`; admin `src/lib/i18n/prohibited-terms-scan.ts` (cópia igual) e `src/lib/i18n/prohibited-terms.test.ts` (novo, lê o JSON do web pelo caminho); `apps/admin/src/lib/theme/parity.test.ts` (a lista `RUNTIME` ganha o módulo puro) | módulo puro, lista fechada, guarda, admin | termo plantado nos dois apps, guarda de catálogos, paridade |
| WebShell | web `components/shell/AppShell.tsx`, `TopBar.tsx`, `PrimaryNav.tsx`, `SiteFooter.tsx`; as telas que montam o `AppShell` (scanner, painel com `DashboardHeader`, P&L, conta, `BotsShell`, `RealArea`, `ActivationScreen`) | h1 por `title`, selo dentro do h1, ícones, topo abaixo de 1280 px | `AppShell.test.tsx`, `TopBar.test.tsx`, guarda de um h1, `BotScreens.test.tsx`, `BotDetail.test.tsx`, specs do `verify.sh` |
| AdminShell | admin `features/layout/AdminShell.tsx`, `AdminLayout.tsx`, `AdminNav.tsx`; as 15 rotas; `AdminDataRequestDetail`, `RealSection` | h1 por `title`, `NavItem`, topo | `AdminFrame.test.tsx`, `layout.test.tsx`, guarda de um h1, teste sem `style` do `AdminLayout` |
| WebEntryScreen | web `features/auth/LoginScreen.tsx` | painel, links, sem a frase do aceite | `LoginScreen.test.tsx`, spec da fatia |
| SliceSpec | web `e2e/canvas-fidelity-slice/` (novo) | novo | o próprio spec no `verify.sh` (linha do fundador) |
| CapturesSuite | web `e2e-captures/` | admin nos dois temas, entrada do admin | run do `captures` |
| CSP (sem mudança) | `src/middleware.ts` | nada | `middleware.test.ts`, com o teste novo da CSP inteira |
| Script do tema (sem mudança) | `src/lib/theme/ThemeScript.tsx` | nada | `theme-script-guard.test.ts` |

## Isolamento e raio de impacto

- **Os dois apps se mantêm separados.** Não há pacote compartilhado: `PageHeading`, `NavItem` e `prohibited-terms.ts` são cópias guardadas pela paridade. Uma cópia que diverge reprova a CI antes de chegar à tela.
- **A moldura é o ponto de maior impacto,** porque toda tela com sessão passa por ela. O guarda de um h1, os testes do `AppShell` e do `AdminLayout` e os specs do `verify.sh` protegem esse ponto.
- **Fica de fora:** API, worker, TxSigner e banco, e por isso a Unit não tem efeito no servidor.

## Assumptions & Open Questions

None.
