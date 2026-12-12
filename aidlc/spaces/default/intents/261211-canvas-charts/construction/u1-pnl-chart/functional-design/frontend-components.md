# Componentes de tela — U1 `u1-pnl-chart`

Base:
- `inception/refined-mockups/mockups.md` (M1), `interaction-spec.md`, `design-system-mapping.md` e `accessibility-checklist.md`;
- `inception/contract-design/contract-summary.md` (C1, C7);
- `rules.md` (BR5.1 a BR5.9).

## Hierarquia

```
DashboardScreen (já existe)
  DashboardModeCards (já existe: número do P&L PAPER)
  PnlChartCard (novo, features/dashboard)
    Card / CardHeader / CardTitle (kit)  -- título h2 "P&L PAPER"
    PeriodToggle (novo, ChartKit)        -- grupo "Período": 1D, 7D, 30D
    ChartLegend (dentro do cartão)       -- selo neutro unknown + "histórico desde" / "horas sem dado no período"
    LineChart (novo, ChartKit)           -- SVG
    CardError (já existe)                -- só no estado erro
```

O `ChartKit` (`LineChart`, `PeriodToggle`) fica fora de `src/components/ui`, por exemplo em `src/components/charts`, porque recebe texto do catálogo.

## PnlChartCard

- **Estado interno:**
  - `period`: `1D`, `7D` ou `30D`, começando em `1D`;
  - `request`, com um identificador da leitura em curso, para descartar respostas antigas;
  - `view`: o estado de BR5.2.
- **Leituras:** o cliente gerado do OpenAPI chama `getPaperPnlHistory({ period })`. O cartão lê:
  - na montagem;
  - na troca de período;
  - no primeiro instante depois de cada `hh:20`, com um temporizador que é limpo na desmontagem (BR5.4).
- **Derivação:** uma função pura, testada sozinha, recebe a resposta e devolve o estado, os pontos para o `LineChart`, o texto da legenda e o nome acessível com a direção (BR5.2, BR5.5).
- **Textos** (catálogo `features/dashboard/messages.ts`):
  - "P&L PAPER";
  - "Período";
  - "Carregando o gráfico…";
  - as duas frases de vazio;
  - "histórico desde {hora}" e "histórico desde {data}";
  - "horas sem dado no período";
  - os nomes acessíveis.
- **Erro:** o `CardError` de hoje, com a ação de tentar de novo, que repete a leitura do período atual (BR5.3).

## LineChart (ChartKit)

- **Props:** as de C7 (`state`, `points`, `historySince`, `label`, `zeroLine`, `tickFormat`, `emptyText` e `errorSlot`).
- **Desenho:**
  - `viewBox` fixo e `preserveAspectRatio="none"`, com `vector-effect="non-scaling-stroke"`;
  - um caminho por trecho contínuo de pontos `KNOWN`;
  - um círculo de 3 px para um ponto isolado;
  - um traço pontilhado `--unknown` em cada lacuna;
  - a linha do zero tracejada em `--muted-foreground`, só quando `zeroLine` está ligado e o período cruza ou encosta no zero;
  - a grade em `--divider`.
- **Escala:** os valores em texto são convertidos só para a coordenada do desenho. O valor exibido nunca sai dessa conversão.
- **Classes:** só do Tailwind, combinadas por `cn()`, sem `style`. A altura é `h-56` a partir de 640 px e `h-40` abaixo.
- **Acessibilidade:** o SVG tem `role="img"` e `aria-label={label}`, e nada dentro dele é focável (BR5.5).

## PeriodToggle (ChartKit)

- **Props:** `groupLabel`, `options`, `value` e `onChange`.
- **Marcação:** um contêiner `role="group"` com `aria-label` e um `<button type="button">` nativo por opção, com `aria-pressed` e área de toque de pelo menos 44×44 px. O foco usa o anel `--ring` (BR5.6).

## Validação de formulário

Não há formulário: os botões só escolhem entre três valores fixos.

## Testes da camada

- **Jest:**
  - a função de derivação, com a direção, a legenda e cada estado;
  - o descarte de resposta antiga;
  - a releitura em `hh:20`, com relógio falso;
  - o `LineChart` em cada estado (lacuna, ponto isolado, linha do zero);
  - o `PeriodToggle` com teclado;
  - o contraste do tema com a linha e a linha do zero;
  - o guard de estilos;
  - os termos proibidos nos textos novos.
- **Spec de ponta a ponta da fatia (pasta `zz-`):**
  - entra com a conta do smoke e abre o painel;
  - confere o cartão no 1D, com a linha, a lacuna e a legenda "horas sem dado no período" vindas do seeder;
  - troca para 7D e 30D;
  - confere a largura de 360 px e nenhuma violação de CSP (BR5.8, BR6.1).

## Assumptions & Open Questions

None.
