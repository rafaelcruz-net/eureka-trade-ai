# Fluxo do usuário — Reestilização v2

Base: `rough-mockups-questions.md` (Q1 a Q5), `wireframes.md` e `ideation/scope-definition/intent-backlog.md` (fluxo de valor).

Os fluxos de hoje não mudam (Q3). O que é novo é a escolha do tema, que vale em qualquer ponto do caminho.

## Caminho principal do convidado

```
Convite --> Entrar --> Painel --> Scanner --> Novo bot --> Bot --> P&L
  (W10/W11)  (W1)       (W2)      (W3)        (W5/W6)     (W7)    (W8)
```

Em texto: o convidado abre o convite, entra com a carteira, vê o painel, olha o scanner, cria um bot PAPER, acompanha o bot e o P&L. Todas essas telas abrem no tema claro na primeira visita.

## Escolha do tema

```
Primeira visita --> tema claro
       |
       v
[Tema escuro] clicado --> tema escuro aplicado na hora + escolha guardada no navegador
       |
       v
Próxima visita (mesmo navegador) --> tema escuro já na primeira pintura, sem piscar
       |
       v
[Tema escuro] clicado de novo --> volta ao claro e guarda a escolha
```

Em texto: o tema começa claro. O botão "Tema escuro", no topo das telas com sessão e no cabeçalho das telas sem sessão (Q2), troca o tema na hora e guarda a escolha neste navegador. Na visita seguinte, o tema guardado já aparece na primeira pintura. O botão mostra, por `aria-pressed`, se o tema escuro está ligado (Q5).

## Caminho do fundador no admin

```
Entrada do administrador --> Estado do sistema --> (Convites | Kill switch | REAL | Pedidos LGPD | Filtro padrão | Metas | Feedback)
```

Em texto: o fundador entra pelo admin e navega pelo menu; o tema funciona igual ao do web, com a marca grafite.

## Arquitetura de informação

O menu do `apps/web` continua: Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot (com o selo REAL), Conta. O do `apps/admin` continua: Estado, Convites, Kill switch, REAL, Feedback, Pedidos LGPD, Filtro padrão, Metas do beta. As telas do REAL no admin ganham abas: Usuários, Tokens bloqueados, Kill switch REAL, Divergências, Restauração (canvas, `AdminRealTabs.dc.html`).

## Assumptions & Open Questions

None.
