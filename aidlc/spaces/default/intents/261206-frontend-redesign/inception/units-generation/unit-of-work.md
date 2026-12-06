# Units de trabalho — Novo visual do frontend

Base: `inception/domain-design/components.md` e `decisions.md` (ADR-001 a ADR-005), `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` e `units-generation-questions.md` (Q1, Q2 e a aprovação do plano).

Quatro Units, uma por parte do backlog, todas do tipo `ui` (Q1). Nenhuma Unit é implantada na nuvem: os apps continuam rodando localmente com o Docker Compose e na CI, e a publicação na AWS vem depois deste trabalho.

| Unit ID | Directory | Kind | Complexidade | Componentes (`components.md`) | Implantação |
|---|---|---|---|---|---|
| U1 | `u1-web-foundation` | ui | L | ThemeSystem, WebCspPolicy, WebUiKit, WebShell, WebScreens (W1 a W3), WebDependencyGuard | embutida no `apps/web` (imagem `web` do Docker Compose) |
| U2 | `u2-web-paper-screens` | ui | L | WebScreens (W4 a W14) | embutida no `apps/web` |
| U3 | `u3-web-real-screens` | ui | M | WebScreens (W15 a W20) e a remoção do CSS antigo do `apps/web` | embutida no `apps/web` |
| U4 | `u4-admin` | ui | L | ThemeSystem (cópia), AdminUiKit, AdminShell, AdminScreens (A1 a A17), AdminDependencyGuard | embutida no `apps/admin` (imagem `admin`) |

## U1 — `u1-web-foundation` (fatia fina de ponta a ponta)

- **O que entrega:**
  - o arquivo de tema único, com o teste de contraste e o teste de paridade entre os apps (o lado do `apps/admin` entra na U4);
  - Tailwind v4 com `postcss.config.mjs`;
  - os componentes do shadcn/ui em `src/components/ui`;
  - os dois diálogos base do web com o Radix por dentro;
  - o nonce da CSP chegando aos componentes do Radix;
  - a moldura nova;
  - as telas entrar, painel e scanner;
  - o spec novo de prova da CSP, que o responsável acrescenta ao `verify.sh`;
  - a lista fechada de dependências ampliada;
  - o ESLint sem `style`.
- **Limites:** não migra as outras telas, que continuam com o CSS antigo e convivem com o tema novo. O `tokens.ts` do web sai nesta Unit, e o `:root` antigo passa a ler as variáveis novas até a U3.
- **Histórias:** US1.1 a US1.5, mais US5.1 e US5.2 nesta parte.
- **Notas:**
  - registrar a contagem real de specs e casos como linha de base (NFR1);
  - definir o caminho do nonce do servidor ao cliente (achado da revisão do Domain Design).

## U2 — `u2-web-paper-screens`

- **O que entrega:** bots (lista, criação e detalhe), P&L, conta, convite (2 telas), novo aceite, termos e privacidade, com o visual novo. Os diálogos de hoje ganham o visual novo, sem passo novo.
- **Limites:** não toca nas telas do REAL nem remove o CSS antigo.
- **Histórias:** US2.1 a US2.3, mais US5.1 e US5.2.
- **Notas:** o `UndoToast` continua próprio; rádios e selects que os specs dirigem continuam nativos.

## U3 — `u3-web-real-screens`

- **O que entrega:**
  - visão geral, ativação, carteira (redirecionamento), depósito e saque, modo e ordens, com o visual novo;
  - os estados do REAL (desligado, kill switch, saque pendente, ordem ambígua);
  - a remoção do CSS antigo do `apps/web`.
- **Limites:** os valores do REAL continuam só por `features/real/money.ts`; o saque continua sempre disponível.
- **Histórias:** US3.1 e US3.2, mais US5.1 e US5.2.

## U4 — `u4-admin`

- **O que entrega:**
  - a cópia do tema (com o teste de paridade do lado do admin) e dos componentes;
  - o diálogo base do admin com o Radix por dentro;
  - a moldura do admin;
  - as 17 telas;
  - a lista fechada de dependências do admin;
  - o ESLint sem `style`;
  - a remoção do CSS antigo do `apps/admin`.
- **Limites:**
  - a CSP do admin não muda (já aceita estilo inline);
  - o elemento com `data-state` da tela de estado do sistema não vira componente do Radix;
  - o admin não ganha o aviso de computador.
- **Histórias:** US4.1 a US4.4, mais US5.1 e US5.2.
