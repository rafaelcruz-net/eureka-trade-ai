# Backlog do objetivo — Novo visual do frontend

Base: `scope-document.md`, `scope-definition-questions.md` (Q1 a Q4), `ideation/intent-capture/intent-statement.md` e `ideation/feasibility/constraint-register.md`.

A prioridade usa MoSCoW. A ordem segue a dependência e o risco (Q3), e não um WSJF: todas as partes têm o mesmo valor de negócio, que só aparece quando o trabalho inteiro termina, antes da AWS.

## Backlog (proto-Units)

| # | Item | MoSCoW | Depende de | Conteúdo | Por que nesta posição |
|---|---|---|---|---|---|
| B1 | Base de design e fatia de ponta a ponta (`apps/web`) | Must | mockups aprovados | tema escuro, layout com navegação, componentes do shadcn/ui; telas entrar, painel e scanner | todo o resto usa a base; o scanner prova o risco da CSP (R-1) |
| B2 | Telas do PAPER (`apps/web`) | Must | B1 | bots (lista, criação, detalhe), P&L, conta, convite (2), novo aceite, termos, privacidade | são as telas dos convidados do beta |
| B3 | Telas do REAL (`apps/web`) e remoção do CSS antigo do web | Must | B2 | visão geral, ativação, carteira, depósito e saque, modo, ordens; sai o `globals.css` antigo | o REAL chega aos convidados depois, já com o visual final (Q4) |
| B4 | `apps/admin` completo | Must | B1 (tema e componentes) | cópia do tema e dos componentes; as 17 telas; sai o CSS antigo do admin | só o fundador usa; vem por último (Q3) |
| B5 | Acabamento | Should | B1 a B4 | esqueleto de carregamento, transições, ícones nos menus e botões | melhora a impressão, mas não bloqueia a AWS |
| B6 | Tema claro | Could | B4 | segunda paleta com troca pelo usuário | fica para depois (Q2) |

**Fora (Won't):** telas ou funcionalidades novas, página de apresentação, mudança de regra, contrato, rota ou texto legal (Q2, C-11).

## Dependências

```mermaid
flowchart LR
  M[Mockups aprovados] --> B1[B1 Base e fatia]
  B1 --> B2[B2 Telas do PAPER]
  B2 --> B3[B3 Telas do REAL e fim do CSS antigo do web]
  B1 --> B4[B4 apps/admin]
  B3 --> B5[B5 Acabamento]
  B4 --> B5
  B4 --> B6[B6 Tema claro]
```

Em texto: os mockups aprovados liberam o B1. O B1 libera o B2 e o B4. O B2 libera o B3. O B5 espera o B3 e o B4, e o B6 espera o B4.

## Fluxo de valor

O valor chega ao convidado quando:

1. ele recebe o convite e entra (B2 convite e B1 entrar);
2. vê o painel e o scanner com o visual final (B1);
3. cria um bot PAPER e acompanha o P&L (B2).

Esse caminho inteiro fica pronto no fim do B2. O B3 e o B4 completam a mudança antes da AWS.

## Critério de pronto de cada item

- O `verify.sh` e a CI estão verdes, com os 79 specs sem mudança (C-05, C-17).
- O Jest de cada app está com pelo menos 80% de cobertura (C-06).
- Nada rola para o lado em 360 px (C-08).
- Os avisos obrigatórios estão presentes (C-12).
- A acessibilidade básica do beta continua valendo (C-15).

## Assumptions & Open Questions

None.
