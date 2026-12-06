# Decisões de arquitetura — Novo visual do frontend

Base: `components.md`, `domain-design-questions.md` (Q1 a Q3), `inception/requirements-analysis/requirements.md`, `inception/practices-discovery/team-practices.md`, `ideation/feasibility/feasibility-questions.md` e `inception/refined-mockups/design-system-mapping.md`.

## ADR-001: Blocos por app e por camada de interface

- **Context:** o trabalho troca a camada visual de dois apps com `package.json` e lockfile separados (C-04), sem mudar regra nem contrato. As telas já pertencem às features de hoje, e os specs dependem dos `data-testid` delas.
- **Decision:** em cada app, quatro camadas: tema, componentes base, moldura e telas. A CSP do `apps/web` e a lista fechada de dependências de cada app são blocos de proteção separados. As telas continuam nas features de hoje (Q1).
- **Consequences:**
  - (+) a ordem das partes B1 a B4 segue a ordem das camadas;
  - (+) as telas mudam só a forma, não o lugar, o que preserva os imports e os testes;
  - (−) os componentes base existem duas vezes, uma por app.
- **Alternatives Rejected:**
  - por área de funcionalidade (bots, REAL, scanner, admin): duplicaria tema e componentes dentro do mesmo app;
  - pacote compartilhado `packages/ui` com workspace pnpm: muda instalação, lockfiles e workflows da CI, que são do responsável (Q3 do estudo de viabilidade).

## ADR-002: Um único arquivo de tema, idêntico nos dois apps, conferido por teste

- **Context:** o tema está hoje duplicado em `tokens.ts` e no `:root` do CSS de cada app. Sem workspace, os dois apps não podem importar um arquivo comum.
- **Decision:** o `ThemeSystem` é dono dos tokens. O arquivo de variáveis CSS é copiado igual nos dois apps, e um teste Jest de cada app compara o arquivo com o do outro app no repositório, falhando se forem diferentes (Q2). O teste de contraste lê esse arquivo, e o `tokens.ts` sai (PD-Q7).
- **Consequences:**
  - (+) uma fonte de verdade por conteúdo, com a divergência pega na CI;
  - (−) toda mudança de tema precisa ser feita nos dois arquivos no mesmo commit.
- **Alternatives Rejected:**
  - só revisão de código: a divergência passaria em silêncio;
  - `tokens.ts` como fonte com geração do CSS: mantém duas representações.

## ADR-003: Diálogos base ficam onde estão, com o Radix por dentro

- **Context:** as cinco ações do FR3.3 já têm diálogo hoje, construídos sobre três componentes base próprios que já prendem o foco. Os testes importam desses caminhos.
- **Decision:** `features/bots/Dialog.tsx`, `features/real/components/ModalDialog.tsx` e `admin/src/components/Dialog.tsx` continuam nos mesmos arquivos, com a mesma interface pública, os mesmos títulos, papéis (`dialog` ou `alertdialog`, como cada um é hoje) e `data-testid`. Por dentro, passam a usar o Dialog e o AlertDialog do Radix (Q3; Q1 dos mockups refinados). Nenhum passo de confirmação novo é criado.
- **Consequences:**
  - (+) nenhum diálogo de tela e nenhum import mudam;
  - (+) o Radix traz as regras de acessibilidade testadas;
  - (−) o `<style>` da trava de rolagem exige o nonce, que o spec da CSP da B1 prova.
- **Alternatives Rejected:**
  - unificar num único componente em `src/components/ui`: muda os imports de mais de 20 arquivos e dos testes;
  - manter a base própria só com o visual novo: perde as primitivas do Radix, mas continua possível se a prova da CSP falhar.

## ADR-004: Controles dirigidos pelos testes continuam nativos

- **Context:** specs e testes dirigem `<select>`, rádios e caixas de seleção com `selectOption` e `check`. A dica de valor do scanner é lida dentro da célula. A tela de estado do sistema do admin usa `data-state`, que o Radix também escreve.
- **Decision:**
  - controles nativos com o visual do tema onde um teste dirige o campo, e Radix só nos demais (PD-Q2, PD-Q4);
  - a dica de valor continua própria (PD-Q3);
  - o elemento com `data-state` nunca vira componente do Radix (PD-Q5).
- **Consequences:**
  - (+) os specs não mudam;
  - (−) dois estilos de controle convivem: os nativos e os do Radix.
- **Alternatives Rejected:** Radix em tudo, que mudaria os specs, contra NFR1.

## ADR-005: A CSP como bloco próprio que fornece o nonce aos componentes

- **Context:** a CSP do `apps/web` proíbe estilo inline, e os componentes do Radix com trava de rolagem injetam um `<style>`.
- **Decision:** `WebCspPolicy` continua dono da política e do nonce, e o `WebUiKit` lê o nonce do pedido para aplicá-lo nesse `<style>`. A CSP do `apps/admin`, que já aceita `'unsafe-inline'`, não muda neste trabalho.
- **Consequences:**
  - (+) a regra firme do `project.md` (NEVER afrouxar a CSP do `apps/web`) é cumprida;
  - (−) a dependência do nonce precisa ser provada na B1.
- **Alternatives Rejected:** acrescentar `'unsafe-inline'` em `style-src`, rejeitado no estudo de viabilidade (Q2 de lá) e proibido no `project.md`.
