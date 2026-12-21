# Backlog do Intent: fidelidade do app web ao canvas

Origem: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md`, `ideation/feasibility/constraint-register.md` e `scope-document.md`. Todas as pranchetas são obrigatórias (MoSCoW: Must); a ordem segue a decisão de base primeiro e depois por área (Q1).

## Itens priorizados

| Ordem | Item (proto-Unit) | MoSCoW | Depende de | Pranchetas | Restrições |
|---|---|---|---|---|---|
| 1 | B1 Base: regras de base fora do `globals.css`, tema com sombras, raios, pesos, tamanhos e cor de link do canvas, ajustes do kit com paridade, fonte Plus Jakarta Sans 500, moldura, entrada e guia de estilo, filtro de telas no `captures` | Must | — | WebNav, WebTop, Entrar, Estilo | C-03, C-04, C-05, C-06, C-07, C-12, C-17 |
| 2 | B2 Painel e scanner | Must | B1 | Main, PainelEscuro, Scanner, ScannerEscuro | C-02, C-09, C-10 |
| 3 | B3 Resto do PAPER | Must | B1 | WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos | C-02, C-08, C-10 |
| 4 | B4 Telas do REAL | Must | B1 | WebReal, WebRealAtivacao, WebRealModo, WebRealOrdens, WebRealSaque | C-02, C-13 |
| 5 | Run completo do `captures` e comparação final | Must | B1 a B4 | Todas | C-12 |

## Por que esta ordem

- B1 primeiro: a saída das regras de base e o tema alcançam todas as telas, e o filtro do `captures` é preciso para a comparação das partes seguintes (R-01, D-01).
- B2 a B4 dependem só de B1 e seguem por área, do que o convidado vê primeiro (painel e scanner) ao REAL, que só o fundador usa nesta fase (Q1).
