# Refined Mockups — Perguntas

Base: `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/practices-discovery/team-practices.md` e uma leitura dos diálogos e avisos de hoje.

## O que a leitura do código mostrou

- **As cinco ações do FR3.3 já têm diálogo hoje:**
  - excluir bot: `DeleteBotDialog`;
  - saque: `MoneyConfirmDialog` em depósito e saque;
  - ativação do REAL: `MoneyConfirmDialog` em ativação;
  - mudança de modo: `MoneyConfirmDialog` em modo;
  - kill switch geral: `KillSwitchDialog`;
  - kill switch do REAL: `AdminActionDialog`.

  Por isso, nenhum diálogo novo é necessário. O conflito apontado nas revisões dos requisitos e das histórias se resolve sem passo novo.
- **Os diálogos se apoiam em três componentes base próprios:**
  - `apps/web/src/features/bots/Dialog.tsx`;
  - `apps/web/src/features/real/components/ModalDialog.tsx`;
  - `apps/admin/src/components/Dialog.tsx`.

  Todos já prendem o foco e o devolvem ao botão que abriu o diálogo.
- **Aviso temporário:** o único é o "desfazer" da exclusão do bot (`UndoToast`).

## Q1. [Design] Sobre o que os diálogos são construídos?

A. Os três componentes base passam a usar o Dialog e o AlertDialog do Radix por dentro, com as mesmas propriedades, títulos e `data-testid`. Os diálogos das telas não mudam, e o spec da CSP da parte B1 prova o Dialog do Radix (Recommended)
B. Os componentes base próprios continuam, só com o visual novo
X. Other (please specify)

[Answer]: A

## Q2. [Design] E o aviso temporário de "desfazer"?

A. Continua próprio (`UndoToast`), com o visual novo. O Toast do shadcn não entra, e com ele não entra o pacote `sonner` (Recommended)
B. Usar o Toast do shadcn, acrescentando o `sonner` à lista fechada de dependências
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] As capturas de cada parte mostram quais estados?

A. Além da tela padrão, cada parte mostra um exemplo de erro, um de vazio e um de `unknown`. A parte B3 mostra também o REAL desligado, o kill switch acionado, o saque pendente e a ordem ambígua (Recommended)
B. Só a tela padrão de cada rota
X. Other (please specify)

[Answer]: A

## Q4. [Qualidade] Como conferir o celular?

A. Em cada parte, as telas migradas são abertas à mão no Chrome do Android e no Safari do iPhone, entre 360 e 390 px de largura, conferindo a navegação em painel, a ausência de rolagem lateral e o aviso de computador (Recommended)
B. Só pela emulação de celular do Chromium
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
