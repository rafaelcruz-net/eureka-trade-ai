# Definição de escopo — Gráficos do canvas — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md` e `constraint-register.md` (C-01 a C-19), e `raid-log.md`.

Já decidido e não perguntado de novo:
- **O que entra** [intent, Q7]: o P&L PAPER no painel; a tendência e a variação de 24h no scanner; o preço no detalhe do token. O `apps/admin` fica de fora [intent, Q8].
- **Retratos e preço** [viabilidade, Q1 a Q4]: um retrato do P&L PAPER por hora, por conta, por 31 dias; o preço por hora por 7 dias, só dos tokens do scanner; as janelas 1h, 4h e 1D no detalhe.
- **Passado** [viabilidade, Q5]: não é preenchido.
- **Data** [viabilidade, Q6]: sem data fixa, e os convites esperam este intent e alguns dias de dado na mainnet.

## Q1. [Produto] O que é indispensável e o que pode ficar para uma segunda leva?

Os três gráficos têm pesos diferentes:
- o P&L PAPER mostra ao convidado se o bot vai bem;
- a tendência e a variação de 24h ajudam a escolher tokens;
- o preço no detalhe aprofunda um token só.

A. Must: o P&L PAPER e a tendência com a variação de 24h; Should: o preço no detalhe do token (entra se couber, sem segurar os convites)
B. Must: os três gráficos; nenhum convite sai sem os três
C. Must: só o P&L PAPER; Should: a tendência, a variação de 24h e o preço no detalhe
X. Other (please specify)

[Answer]: B

## Q2. [Produto] Em que ordem construir?

O maior risco técnico é o portão do `load-test` nas rotas novas (R-01). O maior valor para o convidado é o gráfico do P&L PAPER.

A. Valor e risco juntos: primeiro a fatia completa do P&L PAPER (retrato no servidor, rota, gráfico no painel e o cenário de carga dela), depois o scanner, depois o detalhe
B. Risco primeiro: as duas séries no servidor e o cenário de carga, depois os três gráficos
C. Valor primeiro, sem olhar o risco: os gráficos com a série que já existe no scanner, depois o P&L
X. Other (please specify)

[Answer]: A

## Q3. [Design] Onde a tendência e a variação de 24h aparecem na tabela do scanner?

A prancheta `Scanner` tem duas colunas a mais na tabela, "24h" e "Tendência". Hoje a tabela tem 8 colunas, e testes e specs leem essa estrutura: o número de colunas, os cabeçalhos e a ordem do Tab.

A. Duas colunas novas, como na prancheta. Os testes Jest e os specs que contam colunas ou leem a ordem do Tab são ajustados, e cada ajuste é listado; os specs mudam em `apps/web/e2e`, e as linhas do `verify.sh` não mudam
B. Sem coluna nova: a variação de 24h e a tendência entram dentro da célula de preço que já existe, sem mudar a estrutura da tabela
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: os três gráficos são Must: o P&L PAPER no painel, a tendência com a variação de 24h no scanner e o preço no detalhe do token; nenhum convite sai sem os três.
- Q2: a ordem junta valor e risco. Primeiro vem a fatia completa do P&L PAPER: o retrato no servidor, a rota, o gráfico no painel e o cenário de carga dela. Depois vêm o scanner e, por fim, o detalhe do token.
- Q3: a tabela do scanner ganha as duas colunas novas, "24h" e "Tendência", como na prancheta. Os testes e specs que contam colunas ou leem a ordem do Tab são ajustados e listados; as linhas do `verify.sh` não mudam.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
