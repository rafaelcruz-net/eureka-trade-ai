# Backlog do objetivo — Reestilização v2

Base: `scope-document.md`, `scope-definition-questions.md` (Q1 a Q4), `ideation/intent-capture/intent-statement.md` e `ideation/feasibility/constraint-register.md`.

A prioridade usa MoSCoW. A ordem segue a dependência e o risco (Q3), não um WSJF: todas as partes têm o mesmo valor de negócio, que só aparece quando o trabalho inteiro termina, antes da AWS.

## Backlog (proto-Units)

| # | Item | MoSCoW | Depende de | Conteúdo | Por que nesta posição |
|---|---|---|---|---|---|
| B1 | Base do tema e fatia de ponta a ponta (`apps/web`) | Must | canvas aprovado | duas paletas, script do tema com o nonce, botão "Tema escuro", Plus Jakarta Sans, selo de seis variantes, botões, campos, cartões, menu e topo; telas entrar, painel e scanner | todo o resto usa a base; prova os riscos da CSP (R-02) e do contraste (R-01) |
| B2 | Telas do PAPER (`apps/web`) | Must | B1 | bots (lista, criação, assistente, detalhe), P&L, conta, convite (2), novo aceite, termos, privacidade | são as telas dos convidados |
| B3 | Telas do REAL (`apps/web`) | Must | B2 | visão geral, ativação, carteira, depósito e saque, modo, ordens | o REAL chega aos convidados depois |
| B4 | `apps/admin` completo | Must | B1 | tema, botão, fonte, selo e marca grafite; as 17 telas | só o fundador usa; vem por último (Q3) |
| B5 | Gráficos do canvas | Should | B1 | gráfico do P&L no painel e tendência no scanner | só se não mudarem dados nem os textos que os specs leem (Q2) |

**Fora (Won't):** regra, rota, contrato, banco, AWS, specs, pacote novo sem decisão, CSP mais frouxa, layout novo para telas fora do canvas (scope-document, "Fora do escopo").

## Dependências

```mermaid
flowchart LR
  C[Canvas aprovado] --> B1[B1 Base do tema e fatia]
  B1 --> B2[B2 Telas do PAPER]
  B2 --> B3[B3 Telas do REAL]
  B1 --> B4[B4 apps/admin]
  B1 --> B5[B5 Gráficos do canvas]
```

Em texto: o canvas aprovado libera o B1. O B1 libera o B2, o B4 e o B5. O B2 libera o B3.

## Fluxo de valor

O valor chega ao convidado quando ele entra (B1), vê o painel e o scanner no tema claro (B1), troca para o escuro se quiser (B1) e cria um bot PAPER e acompanha o P&L (B2). Esse caminho fica pronto no fim do B2; o B3 e o B4 completam a mudança antes da AWS.

## Critério de pronto de cada item

- O `verify.sh` e a CI estão verdes, com os specs sem mudança (C-07).
- O Jest de cada app está com pelo menos 80% de cobertura, e o contraste passa nos dois temas (C-08).
- Nada rola para o lado em 360 px, nos dois temas (C-09).
- A CSP continua estrita, sem violação no navegador (C-03).
- As capturas da parte, nos dois temas, foram revisadas pelo fundador (C-18, C-20).

## Assumptions & Open Questions

None.
