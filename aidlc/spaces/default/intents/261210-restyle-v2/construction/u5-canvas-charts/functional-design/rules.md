# Regras — U5 `u5-canvas-charts`

Base:
- `inception/user-stories/stories.md` (US5.1);
- `inception/requirements-analysis/requirements.md` (FR11, NFR5, NFR9);
- `inception/units-generation/unit-of-work.md` (U5: "Se nenhum gráfico tiver série, a Unit termina só com a lista");
- `inception/domain-design/components.md` (CanvasCharts) e `inception/contract-design/contract-summary.md` (C4: nenhum arquivo do OpenAPI muda);
- as pranchetas `Main`, `PainelEscuro`, `Scanner`, `ScannerEscuro`, `WebPnl` e `WebBot`;
- a conferência do `apps/api/openapi/openapi-guest.yaml` e do código do `apps/web`, resumida em `functional-spec.md`.

A U5 não tem entidade nem dado novo. A conferência mostrou que nenhum gráfico do canvas tem série na API de hoje, então as regras abaixo decidem o que fica fora e o que não muda.

```yaml
rules:
  - id: BR1.1
    statement: Um gráfico do canvas entra só quando uma resposta da API de hoje já traz a série de dados que ele desenha.
    category: policy
    applies_to: o gráfico do P&L PAPER do painel (W2), a tendência por token e o gráfico de preço do detalhe no scanner (W3)
    trigger: o desenho funcional confere cada gráfico
    logic: IF uma rota de openapi-guest.yaml, sem campo novo, devolve uma lista de pontos no tempo suficiente para o gráfico THEN o gráfico entra; IF a resposta só traz o valor atual, um agregado do período ou uma variação THEN o gráfico fica fora deste intent
    violation: um gráfico que pede rota, campo ou contrato novo entra neste intent
    source: AC5.1.1, AC5.1.2, FR11
  - id: BR1.2
    statement: Os três gráficos do canvas ficam fora deste intent e entram na lista de um intent futuro.
    category: policy
    applies_to: o gráfico do P&L PAPER (1D/7D/30D), a tendência por token e o gráfico de preço do detalhe (5m/1h/4h/1D)
    trigger: a conferência de BR1.1
    logic: IF a API não entrega a série THEN o gráfico não é desenhado nem simulado, e a lista do fundador registra o gráfico, o dado que falta e a rota de hoje mais próxima
    violation: a tela ganha um gráfico com pontos fixos, inventados ou derivados de várias chamadas
    source: AC5.1.2, FR11
  - id: BR1.3
    statement: A coluna "24h" do scanner também fica fora deste intent.
    category: policy
    applies_to: o scanner (W3)
    trigger: a conferência de BR1.1
    logic: IF o ScannerRow não traz variação de 24h THEN a coluna não entra, porque mostrar um valor que a API não entrega pediria campo novo, e um "0%" no lugar violaria a regra de que dado ausente é unknown, nunca zero
    violation: a tabela do scanner ganha uma coluna "24h" sem dado da API
    source: AC5.1.2, AC5.1.3, FR11
  - id: BR1.4
    statement: Sem gráfico, o painel e o scanner ficam como a U1 os deixou.
    category: constraint
    applies_to: DashboardScreen, DashboardModeCards, ScannerScreen e ScannerTable
    trigger: a U5 termina
    logic: IF nenhum gráfico entra THEN nenhum arquivo de código do apps/web muda, nenhum pacote entra e nenhum spec nem teste Jest muda
    violation: o diff da U5 toca código de aplicação
    source: AC5.1.4, NFR5, NFR9
  - id: BR1.5
    statement: Um ponto do gráfico sem dado aparece como unknown, nunca como zero, e nenhum texto que os specs leem muda.
    category: validation
    applies_to: qualquer gráfico do canvas que entre, neste intent ou num futuro
    trigger: um gráfico é desenhado com um ponto KNOWN/UNKNOWN da API
    logic: IF o ponto vem UNKNOWN THEN o gráfico o marca como unknown, com o texto acessível dizendo isso, e não traça o valor zero; neste intent nenhum gráfico entra (BR1.2), e a regra fica na lista do intent futuro
    violation: um gráfico liga um ponto ausente ao zero
    source: AC5.1.3, FR11
  - id: BR1.6
    statement: A cor nunca é o único sinal de um gráfico, e o gráfico não usa estilo inline.
    category: policy
    applies_to: qualquer gráfico do canvas que entre, neste intent ou num futuro
    trigger: um gráfico é desenhado
    logic: IF um gráfico aparece THEN leva rótulo ou texto acessível que diga a direção, como o aria-label das pranchetas, e os valores calculados viram atributos do SVG ou classes, nunca style=; neste intent nenhum gráfico entra (BR1.2), e a regra fica na lista do intent futuro
    violation: o gráfico depende só da cor ou gera o atributo style
    source: AC5.1.4, NFR8, NFR10
```

## Resumo das regras

| Regra | Assunto |
|---|---|
| BR1.1 | um gráfico só entra com a série já entregue pela API |
| BR1.2 | os três gráficos do canvas vão para a lista de um intent futuro |
| BR1.3 | a coluna "24h" do scanner também fica fora |
| BR1.4 | painel e scanner sem mudança de código |
| BR1.5 | ponto sem dado como `unknown`, nunca zero |
| BR1.6 | cor nunca como único sinal, sem estilo inline |

## Assumptions & Open Questions

None.
