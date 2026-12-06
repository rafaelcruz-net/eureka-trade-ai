# Requisitos — Novo visual do frontend

Base:

- `ideation/intent-capture/intent-statement.md`;
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md`;
- `ideation/feasibility/constraint-register.md` (C-01 a C-20) e `raid-log.md`;
- `ideation/rough-mockups/wireframes.md` e `user-flow.md`;
- `inception/practices-discovery/team-practices.md` e as perguntas daquela etapa (Q1 a Q11 da descoberta de práticas, citadas como "PD-Qn");
- a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/business-overview.md`, `architecture.md`, `code-structure.md`);
- `requirements-analysis-questions.md` (Q1 a Q4 desta etapa).

## Análise do pedido

- **Objetivo:** dar às 37 telas dos dois apps um visual de produto final antes da publicação na AWS e dos convites do beta. Hoje as telas parecem protótipo e tiram a confiança dos convidados num produto que mexe com dinheiro (intent-statement, Problem Statement).
- **Tipo:** refatoração da camada visual (enhancement), sem mudança de comportamento.
- **Alcance:** dois apps Next.js, `apps/web` com 20 telas e `apps/admin` com 17 (scope-document). Backend, contratos e TxSigner ficam de fora.
- **Complexidade:** padrão. Cada tela é simples de migrar, mas o volume é grande e há riscos técnicos concentrados:
  - a CSP estrita;
  - os specs que dirigem controles nativos;
  - a lista fechada de dependências.

## Requisitos funcionais

### FR1 — Base de design

- **FR1.1** O tema escuro fica num único arquivo de variáveis CSS, igual nos dois apps. Ele traz os papéis de cor da direção visual: `background`, `surface`, `surface-raised`, `border`, `input-border`, `text`, `text-muted`, `primary`, `focus`, `gain`, `loss`/`danger`, `real` e `unknown`. O `tokens.ts` sai, e os testes de contraste leem esse arquivo (wireframes, seção 1; PD-Q7).
- **FR1.2** Tailwind CSS v4 é configurado por `@tailwindcss/postcss` num `postcss.config.mjs`. As versões são exatas e ficam em `devDependencies` (C-01, C-02; team-practices, Code Style).
- **FR1.3** Os componentes do shadcn/ui ficam copiados em `src/components/ui` de cada app, com o helper `cn()`. O conjunto é: Button, Card, Table, Badge, Dialog, AlertDialog, Input, Select, Checkbox, Switch, Tabs, Tooltip, DropdownMenu, Sheet, Skeleton, Alert, Separator e Toast. Cada app recebe só os componentes que usa (C-04; wireframes, seção 1).
- **FR1.4** As fontes são Inter para os textos e JetBrains Mono para os endereços, servidas pelo próprio app por `next/font`. Valores e colunas numéricas usam `tabular-nums` (wireframes, seção 1).
- **FR1.5** O logotipo é só de texto: "MemeTrade" em peso 600 e "Analytics" em 400 com `text-muted`. O ícone da aba é um "M" sobre `primary` (wireframes, seção 1).
- **FR1.6** Onde um spec ou teste dirige o campo, os `<select>`, rádios e caixas de seleção continuam nativos, com o visual do Tailwind. O Select, o Checkbox e o RadioGroup do Radix entram só onde nenhum teste dirige o campo (PD-Q2, PD-Q4).
- **FR1.7** A dica de valor dentro da célula do scanner (`MarketValueCell`, `RiskCell`) continua própria, com `role="tooltip"` dentro da célula e o visual novo. O Tooltip do Radix entra só nas dicas que nenhum spec lê (PD-Q3).
- **FR1.8** O elemento com `data-state` da tela de estado do sistema do admin (`SystemStatusPage`) nunca vira componente do Radix (PD-Q5).

### FR2 — Layout e navegação

- **FR2.1** A partir de 1280 px, cada app tem uma barra lateral fixa de 240 px com os itens e a ordem de hoje. O item atual leva `aria-current="page"` e o destaque em `primary`. No `apps/web`, "Carteira do bot" com o selo REAL só aparece com o REAL ligado (wireframes, seção 2; user-flow, seção 5).
- **FR2.2** O topo do `apps/web` mostra o selo "Simulado" no PAPER e o menu da carteira. O topo do `apps/admin` mostra "Administração" e a carteira de administrador (wireframes, seção 2).
- **FR2.3** Abaixo de 1280 px, a barra lateral vira um painel (Sheet) aberto por um botão. O foco fica preso no painel enquanto ele está aberto e volta ao botão quando ele fecha (wireframes, seção 2).
- **FR2.4** O link "Pular para o conteúdo", o aviso de computador abaixo de 1280 px e a regra de termos e privacidade a partir de 320 px continuam como hoje (wireframes, seção 2; rough-mockups Q2).
- **FR2.5** O `apps/admin` em tela estreita segue a mesma regra do `apps/web`: fica usável e sem rolagem lateral em 360 px, e a barra lateral vira painel abaixo de 1280 px.

### FR3 — Telas

- **FR3.1** As 37 telas ganham o novo visual (scope-document, "Dentro do escopo"), mantendo o conteúdo, as rotas, os textos, os `data-testid`, os papéis e os rótulos de hoje (C-05, C-11).
- **FR3.2** As telas seguem os padrões da direção visual (wireframes, seções 3 a 7):
  - painel com cartões Simulado (US$) e Real (SOL) separados e nunca somados (C-13);
  - tabelas densas com cabeçalho fixo, que rolam dentro do `TableScroll` em tela estreita (C-08);
  - formulários em cartões, com o rótulo visível;
  - abas no detalhe do bot;
  - a criação do bot com o indicador de passos em texto.
- **FR3.3** Toda ação que apaga ou mexe com dinheiro abre um AlertDialog com o que vai acontecer. Isso vale para excluir bot, saque, ativação do REAL, mudança de modo e kill switch. O diálogo prende o foco e o devolve ao botão que o abriu (wireframes, seções 4 a 6). Os diálogos que já existem mantêm o texto e os `data-testid`.
- **FR3.4** Os estados comuns têm visual próprio (wireframes, seção 7):
  - carregando: esqueleto, com texto para leitor de tela;
  - erro: Alert com a mensagem e o `correlationId`;
  - vazio: ícone, frase e ação principal;
  - `unknown`: selo roxo com ícone e texto, nunca zero;
  - simulado: selo e aviso fixo.
- **FR3.5** Os estados do REAL mantêm o comportamento e as mensagens de hoje, com o visual novo:
  - REAL desligado;
  - kill switch acionado;
  - saque pendente;
  - ordem ambígua.

  O saque continua visível e disponível na carteira, inclusive com o kill switch acionado (`project.md`, Mandated).
- **FR3.6** Os avisos obrigatórios continuam em cada tela onde aparecem hoje (C-12):
  - o aviso de dinheiro simulado do PAPER;
  - o `unknown` com fonte, horário e cobertura;
  - nenhuma promessa de lucro.

### FR4 — Remoção do estilo antigo

- **FR4.1** No fim da parte B3, o `apps/web` não tem mais CSS escrito à mão além da base do Tailwind e do arquivo de tema (scope-document, "Ordem das partes").
- **FR4.2** No fim da parte B4, o `apps/admin` também não tem (scope-document, "Ordem das partes").

### FR5 — Prova e aprovação de cada parte

- **FR5.1** A parte B1 traz um spec de ponta a ponta novo, que só lê. Ele abre um Select do Radix, uma dica do Radix e um diálogo, e falha em qualquer violação da CSP registrada pelo navegador. Isso inclui o `<style>` da trava de rolagem do Radix, que recebe o nonce passado em `x-nonce`. O responsável acrescenta esse spec ao `verify.sh` (PD-Q8; team-practices, Walking Skeleton).
- **FR5.2** No fim de cada parte (B1 a B4), as capturas de tela de cada tela migrada, em 1280 px e em 360 px, vão para a aprovação visual do fundador no ponto de controle da parte. A captura é feita à mão com o Playwright, sem comparação automática de pixels (Q1).
- **FR5.3** No fim de cada parte, as telas migradas são conferidas à mão no Firefox e no Safari, além do Chromium dos specs (Q2).

## Requisitos não funcionais

- **NFR1 — Testes que não mudam:** os specs de ponta a ponta de hoje passam sem mudança no `bash scripts/verify.sh` e na CI ao fim de cada parte (C-05, C-17).
  - A parte B1 registra a contagem real de specs e de casos como linha de base. O número 79 vem do intent anterior, e há 27 arquivos de spec (evidence.md da descoberta de práticas).
- **NFR2 — Cobertura:** o Jest de cada app fica com pelo menos 80% de linhas, contando `src/components/ui` (C-06; PD-Q6).
  - Um teste Jest só é ajustado quando a marcação muda, conferindo o mesmo comportamento.
  - Cada ajuste é listado no resumo da Unit.
- **NFR3 — Segurança (CSP):** a CSP do `apps/web` continua `style-src 'self' 'nonce-…'`, sem `'unsafe-inline'` (C-03; `project.md`, Forbidden).
  - Nenhum componente usa a propriedade `style`.
  - O ESLint dos dois apps proíbe `style` com `react/forbid-dom-props` e `react/forbid-component-props` (PD-Q9).
- **NFR4 — Dependências:** a lista fechada de `dependencies` de `features/real/real-lint.test.ts` ganha os nomes exatos dos pacotes de interface usados: os pacotes `@radix-ui/*` usados, `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority` (PD-Q1).
  - O teste continua proibindo o SDK Solana e qualquer biblioteca de transação.
  - Nenhum segredo vai para `NEXT_PUBLIC_*` (C-20).
- **NFR5 — Acessibilidade:**
  - contraste de pelo menos 4,5:1 para texto e 3:1 para bordas de campo e anel de foco, conferido pelo teste de contraste sobre o arquivo de tema;
  - foco visível em todo elemento interativo, conferido nos testes de componentes;
  - navegação completa por teclado;
  - rótulos visíveis;
  - cor sempre acompanhada de texto ou ícone.

  O WCAG 2.1 AA completo fica para antes da abertura ao público (rough-mockups Q6; C-15).
- **NFR6 — Telas estreitas:** nenhuma tela rola para o lado em 360 px. Um spec confere a largura das telas da parte (C-08; `project.md`, Code Style).
- **NFR7 — Movimento:** as transições duram até 200 ms, e nenhuma animação roda com `prefers-reduced-motion: reduce` (Q3).
- **NFR8 — Navegadores:** as duas versões mais recentes de Chrome, Edge, Firefox e Safari no computador, e Chrome e Safari no celular (Q2).
- **NFR9 — Tamanho das rotas:** sem portão de desempenho (team-practices, Testing Posture, "Desempenho"). O tamanho do JavaScript de cada rota no `next build` é registrado antes e depois de cada parte, e um aumento acima de 20% é explicado no resumo da parte (Q4).
- **NFR10 — Qualidade do código:** TypeScript `strict`, ESLint, Prettier e a verificação de tipos verdes nos dois apps. Os tipos da API continuam gerados do OpenAPI (C-07; team-practices, Code Style).

## Restrições

As restrições C-01 a C-20 do `constraint-register.md` valem integralmente. As principais:

- sem mudança de regra, contrato, rota, tela ou texto legal (C-11);
- PAPER e REAL nunca somados (C-13);
- `features/real/money.ts` continua sendo a única formatação dos valores do REAL (C-10);
- o tema escuro é a base (C-14);
- trabalho direto em `main`, com commit só a pedido do fundador (C-18).

## Premissas

| ID | Premissa | Motivo |
|---|---|---|
| A-1 | O posicionamento dos componentes do Radix é aplicado por JavaScript, o que a CSP permite. O `<style>` da trava de rolagem recebe o nonce. | `raid-log.md` (A-1) e o risco do `<style>` registrado na descoberta de práticas. Prova em FR5.1 |
| A-2 | Os componentes do Radix funcionam no jsdom do Jest com os ajustes conhecidos (ponteiro, `ResizeObserver`). | `raid-log.md` (A-2). Prova na parte B1 |
| A-3 | O tamanho do JavaScript cresce com o Radix e o lucide, mas fica aceitável sem portão. | NFR9 registra e explica |

## Fora do escopo

- Telas ou funcionalidades novas e página de apresentação para quem não está logado (scope-document, "Fora do escopo").
- Tema claro (Could, B6) e acabamento extra além do desejável (B5) (intent-backlog).
- Mudança de regra de negócio, de contrato da API, de rota ou de texto legal (C-11).
- Teste automático de regressão visual (Q1) e portão de desempenho (Q4).
- WCAG 2.1 AA completo, que fica para antes da abertura ao público (NFR5).
- Telas inteiras no celular sem o aviso de computador (rough-mockups Q2).

## Perguntas em aberto

- Os textos de esboço que não existem hoje ("Atividade ao vivo", "Usar convite") não entram. Em cada tela vale o texto atual (FR3.1; achado da revisão dos esboços).
- A contagem real de specs e casos é registrada na parte B1 (NFR1).
- A lista exata dos pacotes `@radix-ui/*` sai do desenho dos componentes (NFR4).
