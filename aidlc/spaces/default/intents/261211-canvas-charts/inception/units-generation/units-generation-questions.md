# Geração de Units — Gráficos do canvas — Perguntas

Base:
- `inception/domain-design/components.md` (15 componentes) e `decisions.md` (ADR-001 a ADR-007);
- `inception/requirements-analysis/requirements.md`;
- `inception/user-stories/stories.md` (4 grupos, 16 histórias);
- `team-practices.md`.

Já decidido:
- a primeira Unit é a fatia fina de ponta a ponta do gráfico do P&L, com o spec novo no `verify.sh` (practices Q2);
- a implantação continua sendo a de hoje, um monólito por módulos mais os dois apps web na mesma imagem e no mesmo fluxo, sem publicação neste intent (practices Q4);
- a ordem de entrega, B1, B2 e B3, é decidida no planejamento de entrega, e não aqui.

## Q1. Como dividir o trabalho em Units?

A. Uma Unit por parte do backlog, cada uma de ponta a ponta (servidor, rota, tela, testes e carga):
   - **U1, P&L:** retratos, rota da série, `ChartSeriesScheduler` com a passada do P&L, a consulta do `bots`, a conformidade do `privacy`, o `ChartKit` com `LineChart` e `PeriodToggle`, o cartão do painel e o cenário de carga inicial;
   - **U2, scanner:** a variação de 24 h e a tendência no `marketdata`, a lista e a leitura da tendência no `scanner`, a `Sparkline` e as colunas, e o cenário de carga ampliado;
   - **U3, detalhe:** o preço horário no `marketdata`, com a passada no `ChartSeriesScheduler`, a série de preço no `scanner`, o gráfico do detalhe e o cenário de carga ampliado.

   (recomendada: cada Unit entrega uma parte que o convidado vê, e a U1 é a fatia)
B. Duas Units por camada: uma do servidor e outra dos apps web
C. Uma Unit por componente novo (cerca de oito Units)
X. Other (please specify)

[Answer]: A

## Q2. As Units do scanner e do detalhe dependem uma da outra?

As duas usam o `MarketPriceHistory`, mas em partes diferentes: a U2 usa as derivações das amostras de 5 min (24 h e tendência), e a U3 usa a tabela horária e a série. As duas precisam da U1, por causa do agendador, do `ChartKit` e do cenário de carga.

A. Não: a U2 e a U3 dependem só da U1, e cada uma cria a parte dela do `MarketPriceHistory`. A regra de direção de 1%, que as duas usam, entra na U2 e é reaproveitada pela U3 se a U2 vier antes, ou criada pela U3 se a ordem mudar (recomendada: deixa o planejamento livre para escolher a ordem)
B. Sim: a U3 depende da U2, que cria o componente inteiro
X. Other (please specify)

[Answer]: B

## Consolidated Summary Confirmation

- Q1: uma Unit por parte do backlog, cada uma de ponta a ponta: U1 é o P&L (a fatia), U2 o scanner e U3 o detalhe.
- Q2: a U3 depende da U2, e a U2 depende da U1; a cadeia fica U1 → U2 → U3. Para não contradizer a Q1, a U2 cria o componente `MarketPriceHistory`, com a variação de 24 h, a tendência e a regra de direção de 1%, e a U3 o estende com a tabela horária, a passada no agendador e a série de preço.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
