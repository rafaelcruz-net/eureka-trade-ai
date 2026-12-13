# Desenho funcional — U2 `u2-scanner-trend` — Perguntas

Base:
- `inception/units-generation/unit-of-work.md` (U2) e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US2.1 a US2.3 e US4.3);
- `inception/requirements-analysis/requirements.md` (FR2.1 a FR2.8);
- `inception/domain-design/components.md` (`MarketPriceHistory`, `ScannerApi`, `ChartKit`, `ScannerChartColumns`);
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e C7).

Já decidido: o cálculo da variação, a janela da referência (23 h 50 min a 24 h), os 24 pontos da tendência, a regra de direção de 1%, a leitura separada da tendência com até 100 tokens, o mesmo limite de leitura do scanner, a releitura na troca de página, filtro e ordem e a cada 5 min, os estados de carregamento e falha, o `unknown` no selo neutro e o `TableScroll` em 360 px. As perguntas abaixo são só o que falta para o comportamento.

## Q1. A coluna "24h" pode ser usada para ordenar o scanner?

Hoje a ordem do scanner é calculada no servidor, sobre a lista toda. Ordenar pela variação exigiria calcular a variação de todos os tokens antes de paginar, e não só dos 100 da página.

A. Não: "24h" e "Tendência" são só de leitura e não entram nas opções de ordem; a lista e a sua consulta de ordem não mudam (recomendada: a prancheta não pede essa ordem, e a lista não fica mais cara)
B. Sim, só "24h", com a ordem calculada no servidor, e os tokens `unknown` sempre no fim
X. Other (please specify)

[Answer]: A

## Q2. Como o ponta a ponta confere as colunas novas, já que as linhas do `verify.sh` não mudam?

No ambiente do `verify.sh`, o banco nasce vazio, então não existe amostra de 24 h atrás: a variação sai `unknown` em todos os tokens, e a tendência tem só os pontos da última hora.

A. O spec do scanner que já roda no `verify.sh` ganha as conferências: os cabeçalhos "24h" e "Tendência", a variação `unknown` no selo neutro e a célula da tendência nunca vazia (desenho ou `unknown`), com o texto só para leitor de tela. O cálculo com valores conhecidos fica nos testes antes do código e no Jest (recomendada: prova a fatia no navegador sem spec novo e sem mudar o `verify.sh`)
B. Só os ajustes de contagem de colunas e da ordem do Tab nos specs; o comportamento novo fica só no Jest e nos testes do servidor
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: "24h" e "Tendência" são só de leitura e não entram nas opções de ordem; a lista do scanner e a sua consulta de ordem não mudam.
- Q2: o spec do scanner que já roda no `verify.sh` ganha as conferências dos cabeçalhos "24h" e "Tendência", da variação `unknown` no selo neutro e da célula da tendência nunca vazia, com o texto só para leitor de tela; o cálculo com valores conhecidos fica nos testes antes do código e no Jest, e as linhas do `verify.sh` não mudam.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
