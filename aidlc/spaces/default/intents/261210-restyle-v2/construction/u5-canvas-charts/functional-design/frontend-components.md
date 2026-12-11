# Componentes de interface — U5 `u5-canvas-charts`

Base: `functional-spec.md` e `rules.md` desta Unit e `inception/domain-design/components.md` (CanvasCharts).

## Hierarquia

Nenhum componente novo. O componente lógico CanvasCharts de `components.md` não é criado neste intent, porque nenhum gráfico tem a série na API de hoje (BR1.2). O painel (`features/dashboard`) e o scanner (`features/scanner`) ficam como a U1 os deixou (BR1.4).

## O que um intent futuro precisa respeitar

Quando a API entregar as séries, os gráficos entram nas telas sem mudar nada do que os testes leem hoje:

- **Painel:**
  - o h1 "Painel" e o foco inicial no h2 "Bots PAPER";
  - a região "Resultados por modo · desde o início", com os dois h3;
  - os `data-testid` do painel (`dashboard-title`, `dashboard-mode-cards`, `dashboard-bots-card` e os demais lidos pelo spec `u9-dashboard`);
  - a chamada única a `getPnlByMode`;
  - as classes de `layout.ts`.
- **Scanner:**
  - as 8 colunas `scope="col"` de `ScannerTable`;
  - a ordem do Tab conferida em `ScannerScreen.test.tsx`, em que um elemento focável a mais quebra o teste;
  - os `data-testid` lidos pelos specs `u4-discovery`, `csp-radix` e `u1-walking-skeleton`.
- **Os dois:**
  - nenhum estilo inline;
  - nenhum pacote novo fora da lista fechada;
  - ponto ausente como `unknown`, nunca zero;
  - cor nunca como único sinal, com rótulo ou texto acessível como no `aria-label` das pranchetas.

## Estado e dados

Nenhum estado nem chamada nova.

## Validação de formulário

Nenhuma.

## Assumptions & Open Questions

None.
