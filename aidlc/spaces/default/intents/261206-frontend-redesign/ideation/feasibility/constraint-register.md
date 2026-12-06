# Registro de restrições — Novo visual do frontend

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` (Q1 a Q6) e as regras do projeto (`team.md`, `project.md`).

## Técnicas

| ID | Restrição | Origem |
|---|---|---|
| C-01 | Usar Tailwind CSS v4 e shadcn/ui (com Radix UI e lucide-react) nos dois apps. A escolha da biblioteca é uma restrição do pedido do fundador, não uma decisão em aberto | pedido inicial (intent-statement, Problem Statement); Q1 |
| C-02 | Versões fixadas no `package.json` e no lockfile versionado; a CI instala a partir do lockfile | `project.md` Mandated; Q1 |
| C-03 | A CSP do `apps/web` continua estrita, sem `'unsafe-inline'` em `style-src`; um afrouxamento volta para o fundador | `apps/web/src/middleware.ts`; Q2 |
| C-04 | Componentes do shadcn/ui copiados em `src/components/ui` de cada app, com o mesmo arquivo de tema; sem workspace pnpm nem mudança nos workflows | Q3; `team.md` (só o responsável altera `.github/workflows/`) |
| C-05 | `data-testid`, papéis, rótulos e textos usados pelos 79 specs continuam iguais | Q4; intent-statement, Success Metrics |
| C-06 | Piso de 80% de cobertura de linhas no Jest de cada app; os componentes do shadcn contam na cobertura; o piso nunca baixa | `team.md` Testing Posture; Q4 |
| C-07 | TypeScript `strict`, ESLint e Prettier verdes; lint, formatação e tipos rodam na CI | `team.md` Code Style |
| C-08 | Nenhuma tela rola para o lado em 360 px; tabela larga rola dentro do `TableScroll` | intent-statement, Success Metrics; `project.md` Code Style |
| C-09 | Carregando, erro e `unknown` continuam como estados visíveis distintos | `team.md` Code Style |
| C-10 | Valores do REAL continuam formatados só por `features/real/money.ts`, cada modo na própria unidade (PAPER em US$, REAL em SOL) | `team.md` Code Style |

## Produto e escopo

| ID | Restrição | Origem |
|---|---|---|
| C-11 | Não mudar regra de negócio, contrato da API, rotas, telas ou funcionalidades, nem textos legais | intent-statement, Initial Scope Signal (Q7 do Intent Capture) |
| C-12 | Os avisos obrigatórios continuam em cada tela: o aviso de dinheiro simulado do PAPER, o `unknown` com fonte e horário e nenhuma promessa de lucro | intent-statement, Initial Scope Signal; `project.md` Mandated e Forbidden |
| C-13 | Nunca somar PAPER e REAL num total, nem visualmente | `project.md` Forbidden |
| C-14 | Tema escuro como base, com a direção visual (paleta, tipografia, espaçamentos) definida nos mockups e aprovada pelo fundador | intent-statement, Initial Scope Signal (Q8 do Intent Capture) |
| C-15 | Acessibilidade básica do beta: teclado, foco visível, rótulos visíveis, contraste legível no tema escuro e cor sempre acompanhada de texto ou ícone | `project.md` Corrections; intent-statement, Success Metrics |

## Organizacionais

| ID | Restrição | Origem |
|---|---|---|
| C-16 | O trabalho termina antes da publicação na AWS; não há data fixa | Q5; intent-statement, Initial Scope Signal |
| C-17 | Migração por partes: a base com uma tela de ponta a ponta, depois o resto do `apps/web`, depois o `apps/admin`; cada parte termina com o `verify.sh` verde | Q6 |
| C-18 | Trabalho direto em `main`; um commit só a pedido do fundador; CI vermelha corrigida no commit seguinte | `team.md` Way of Working |

## Regulatórias

| ID | Restrição | Origem |
|---|---|---|
| C-19 | Nenhum dado novo é coletado; as telas de termos e privacidade ficam como estão | intent-statement, Initial Scope Signal |
| C-20 | Nenhum segredo em `NEXT_PUBLIC_*` ou no código do navegador | `project.md` Forbidden |

## Assumptions & Open Questions

None.
