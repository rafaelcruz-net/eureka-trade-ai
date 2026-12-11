# Especificação funcional — U5 `u5-canvas-charts`

Base: `inception/units-generation/unit-of-work.md` (U5), `unit-of-work-story-map.md` (US5.1), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md` (FR11), `inception/domain-design/components.md` (CanvasCharts), `inception/contract-design/contract-summary.md` (C4), as pranchetas do canvas, `rules.md` desta Unit e a conferência do `apps/api/openapi/openapi-guest.yaml` e do `apps/web`.

A U5 implementa a US5.1 de `inception/user-stories/stories.md`. Pelo FR11, um gráfico do canvas só entra onde a API de hoje já entrega a série de dados que ele precisa, sem rota nem contrato novo. A conferência abaixo mostra que nenhum dos três gráficos tem série. Por isso, como `unit-of-work.md` prevê, a Unit termina só com a lista para um intent futuro.

## Entidades da Unit

Nenhuma. A U5 não cria entidade nem dado.

## Conferência dos gráficos

| Gráfico | Tela e prancheta | O que desenha | O que a API de hoje entrega | Veredito |
|---|---|---|---|---|
| P&L PAPER | W2, `Main.dc.html` e `PainelEscuro.dc.html` | linha e área do P&L PAPER em US$, com o seletor 1D/7D/30D | `getPnlByMode` (`/api/v1/pnl/by-mode`), já chamada pelo painel: só agregados do período (`realized`, `unrealized`, `fees`, `total`) por modo, sem pontos no tempo. `getPnl` é um agregado por token, e o teste do painel exige que o painel não a chame. O `/api/v1/ledger` traz lançamentos de caixa, não P&L. As linhas de P&L por bot são só do REAL | fora deste intent |
| Tendência por token | W3, `Scanner.dc.html` e `ScannerEscuro.dc.html`, coluna "Tendência" | linha curta de 9 pontos por token | `listScannerTokens` (`/api/v1/scanner/tokens`): o `ScannerRow` traz só o valor atual (`MarketValue`) de preço, liquidez, volume, holders e idade, sem série nem variação de 24h | fora deste intent |
| Preço do token no detalhe | W3, painel de detalhe, seletor 5m/1h/4h/1D | linha e área do preço | nenhuma rota de preço no tempo; `getTokenAssessment` é a avaliação de risco | fora deste intent |
| `WebPnl`, `WebBot` | W8, W7 | nenhum gráfico nas pranchetas | — | nada a avaliar |

### Fontes candidatas do P&L PAPER, e por que não servem

| Fonte | O que traz | Por que não é a série do gráfico |
|---|---|---|
| `listBotTrades` (`PaperTrade`, com `filledAt` e `realized`) | as operações PAPER de um bot, com o realizado de cada venda | é por bot e só traz o realizado. Somar as operações de todos os bots no navegador deixaria de fora o não realizado e os pontos `unknown`, calcularia P&L no app, que fica fora da regra de valores do projeto e do `lint-rules.test.ts` das pastas do painel e do P&L, e pediria uma chamada por bot |
| `listLedgerEntries` (`createdAt`, `amount`) | os lançamentos de caixa do PAPER (aporte, custo de operação e outros) | é fluxo de caixa, não P&L. Montar o P&L a partir dele repetiria no navegador a conta do servidor, com o mesmo problema do não realizado |
| `getPnlByMode` com `period=RANGE`, uma chamada por intervalo | o agregado de um intervalo | daria 7 ou 30 chamadas por gráfico, quando o teste do painel exige uma só chamada a `getPnlByMode`. O `unrealized` de cada intervalo é o das posições abertas agora, não o daquele instante, então a curva seria falsa |
| `getTokenAssessment` | a avaliação de risco e a cobertura dos dados do token | não traz nenhuma lista de pontos no tempo nem preço passado |

As três primeiras derivariam uma série que a API não entrega (BR1.2). O gráfico mostraria um número diferente do resultado oficial do período, que é o do servidor.

O `openapi-guest.yaml` não tem nenhum campo de série. Não há lista de pontos com instante e valor, nem histórico de preço ou de P&L. O único "history" do arquivo é o motivo `INSUFFICIENT_HISTORY` de uma avaliação.

## Lista para um intent futuro

Cada gráfico pede, antes, uma mudança no contrato da API, fora deste intent (C4):

1. **P&L PAPER no painel:** uma série do P&L PAPER por período (1D, 7D, 30D), em US$, com cada ponto `KNOWN` ou `UNKNOWN`, como o `PnlAmount` de hoje, e nunca somada com o REAL.
2. **Tendência por token no scanner:** uma série curta de preço por token na resposta do scanner, com os pontos ausentes como `UNKNOWN`. Junto entra a variação de 24h da coluna "24h", que também não existe hoje.
3. **Preço do token no detalhe:** uma rota de preço no tempo por token, nos intervalos 5m, 1h, 4h e 1D.

Para os três, também ficam para o intent futuro:
- o modo de desenhar sem estilo inline e sem pacote novo, já que a lista fechada do `real-lint.test.ts` não aceita biblioteca de gráfico;
- a conta em decimal fora de `Number`, que o `lint-rules.test.ts` proíbe nas pastas do painel e do P&L.

## Fluxos

### F1 — Conferir um gráfico (US5.1)

1. Para cada gráfico do canvas, procurar no `openapi-guest.yaml` uma resposta que já traga a série que ele desenha (BR1.1).
2. Se a resposta traz a série, o gráfico entra nas telas de hoje, sem rota nem contrato novo.
3. Se não traz, o gráfico fica fora e entra na lista acima (BR1.2, BR1.3).

### F2 — Abrir o painel e o scanner depois da U5

1. O painel (W2) e o scanner (W3) aparecem como a U1 os deixou, nos dois temas.
2. Nenhum gráfico, ponto fixo ou coluna sem dado aparece (BR1.2 a BR1.4).

## Transições de tela

Nenhuma. A U5 não muda tela.

## Resumo das regras

Derivado de `rules.md`, que é a fonte:
- um gráfico só entra com a série que a API já entrega (BR1.1);
- os três gráficos e a coluna "24h" ficam para um intent futuro (BR1.2, BR1.3);
- painel e scanner ficam sem mudança de código (BR1.4).

## Fora desta Unit

- Qualquer rota, campo ou contrato novo na API (C4).
- Os gráficos e a coluna "24h" da lista acima.

## Histórias

US5.1 de `inception/user-stories/stories.md`.

## Assumptions & Open Questions

None.
