# Scope Definition — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md` e `constraint-register.md`. O prazo já foi respondido no estudo de viabilidade (Q5 de lá: sem data fixa, antes da AWS) e não é perguntado de novo.

As telas de hoje:

- **`apps/web`, 20 telas:**
  - início (painel) e entrar;
  - convite (2 telas) e novo aceite;
  - scanner;
  - bots: lista, criação (2 telas) e detalhe;
  - P&L e conta;
  - termos e privacidade;
  - REAL (6 telas): visão geral, ativação, carteira, depósito e saque, modo e ordens.
- **`apps/admin`, 17 telas:**
  - início, convites, feedback, filtro padrão, metas e kill switch;
  - pedidos de dados (3 telas);
  - termos e privacidade;
  - REAL (6 telas): visão geral, divergências, kill switch, restauração, tokens e usuário.

## Q1. [Produto] Qual é o escopo mínimo deste trabalho?

A. Todas as 37 telas dos dois apps ganham o novo visual e o CSS antigo sai dos dois apps, como diz a métrica de sucesso (Recommended)
B. Só as 20 telas do `apps/web`; o `apps/admin` fica para outro trabalho
C. Só as telas que os convidados do PAPER usam (sem as telas do REAL e sem o admin)
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O que é obrigatório e o que é desejável?

A. **Obrigatório:** o tema, o layout com navegação, os componentes, todas as telas dos dois apps e a remoção do CSS antigo. **Desejável:** acabamento, como estados de carregamento com esqueleto, transições suaves e ícones nos menus e botões. **Pode ficar para depois:** tema claro. **Fora:** telas ou funcionalidades novas e página de apresentação para quem não está logado (Recommended)
B. O mesmo de A, mas com o acabamento também obrigatório
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Em que ordem fazer as partes?

A. Pela dependência e pelo risco:
   1. A base com uma fatia de ponta a ponta: o tema, o layout com navegação, os componentes e as telas entrar, painel e scanner. O scanner tem tabela, filtros e tooltips, então prova o risco da CSP.
   2. As telas do `apps/web` na ordem de uso dos convidados: bots, P&L, conta, convite, novo aceite, termos e privacidade.
   3. As telas do REAL no `apps/web`.
   4. Todo o `apps/admin`.

   (Recommended)
B. Pelo valor: primeiro todas as telas dos convidados do PAPER, depois o resto
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Produto] E as telas do REAL, que hoje só você usa?

A. Entram neste trabalho com o mesmo visual, depois das telas do PAPER no `apps/web` (parte 3 da ordem), porque o REAL é liberado aos convidados mais tarde e já deve chegar com o visual final (Recommended)
B. Ficam para depois, num trabalho próprio
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
