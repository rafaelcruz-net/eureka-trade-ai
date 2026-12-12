# Perguntas — práticas da equipe (Gráficos do canvas)

O jeito de trabalhar já combinado continua igual: commits direto em `main`, a
mesma CI, `bash scripts/verify.sh` como verificação, o piso de 80% e as regras
de código de hoje. As perguntas abaixo são só o que este intent traz de novo e
o código não responde. A opção recomendada vem primeiro.

## Q1. Quais partes novas ganham o teste escrito antes do código?

Hoje o teste vem antes do código no núcleo financeiro (P&L, ledger, risco), nos
dados pessoais, na carteira do bot, na descoberta automática e na exclusão do
bot; no resto, o teste vem logo depois. Este intent traz o retrato horário do
P&L PAPER, o agrupamento do 30D em pontos de 4 h, o ponto sem preço como
`unknown`, o preço horário dos tokens, a variação de 24 h, a tendência e as
limpezas que apagam o que passou de 31 dias, 7 dias ou 24 h.

A. Teste antes do código no retrato do P&L, no agrupamento de 4 h e no ponto `unknown` (já são P&L) e também no preço horário, na variação de 24 h, na tendência e nas limpezas; rotas, gráfico e o encaixe do job com teste logo depois (recomendada: um zero no lugar de `unknown` ou uma limpeza fora do prazo mostra ao convidado um resultado falso)
B. Teste antes do código só no retrato do P&L, no agrupamento de 4 h e no ponto `unknown`; preço, variação, tendência e limpezas com teste logo depois
C. Teste logo depois em tudo o que é novo, tratando as séries como uma leitura
X. Other (please specify)

[Answer]: A

## Q2. Construir primeiro uma fatia fina de ponta a ponta?

Build a thin end-to-end slice first? A walking skeleton is a minimal version that runs the whole way through, built first to prove the pieces connect before the real features go in.

A proposta é o gráfico do P&L do painel (B1): navegador → painel com o gráfico 1D → rota nova → tabela de retratos preenchida pelo job → banco, com o mercado simulado. Para o teste não esperar uma hora, só o ambiente de teste roda o job de retratos com intervalo curto.

A. Sim, com a fatia do gráfico do P&L; um teste de ponta a ponta novo, que você acrescenta ao `verify.sh`, lê o bot PAPER que o `zz-paper-real-unico` já criou e por isso roda depois dele, com o prefixo `zz-` (por exemplo, `zz-pnl-chart`); confere o ponto `unknown` como lacuna e nenhuma violação de CSP (recomendada)
B. Sim, com a mesma fatia, mas o teste novo cria o próprio bot PAPER e faz uma compra (também com o prefixo `zz-`, porque muda a conta do teste)
C. Não; seguir direto a ordem B1, B2, B3, sem a etapa de fatia
X. Other (please specify)

[Answer]: A

## Q3. Como medir a carga das rotas novas?

As rotas novas leem do servidor no P&L e no preço, e a lista do scanner passa a trazer a variação de 24 h e a tendência. Pela regra de hoje, uma publicação com leitura pesada nova só sai com um run verde do `load-test` no mesmo commit. A ideação já decidiu um cenário de carga junto com o B1.

A. Um cenário novo com as rotas de série e a lista do scanner (20 pessoas, p95 ≤ 1 s, contêiner abaixo de 900 MB), entregue no B1 e ampliado no B2 e no B3; o run verde no mesmo commit vale como portão da publicação, e o texto do `load-test.yml` sai pronto para você colar (recomendada)
B. Acrescentar as rotas novas ao cenário `pnl-by-mode` que já existe, sem cenário novo
C. Cenário novo, mas só com a rota do P&L; preço e scanner ficam fora do portão
X. Other (please specify)

[Answer]: A

## Q4. Este intent publica algo na AWS?

Nenhum ambiente na nuvem está no ar ainda, e a ideação decidiu que a publicação espera este intent e que não entra recurso AWS novo. O plano deste intent ainda tem as etapas de operação.

A. Não publica: as etapas de operação deixam a publicação pronta (cenário de carga verde, alarmes dos jobs novos e o roteiro de volta com as tabelas novas), e a publicação na mainnet segue depois pelo fluxo combinado (recomendada)
B. Publica na mainnet no fim deste intent, pelo fluxo combinado, com o REAL desligado e sem convidados
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: teste antes do código no retrato do P&L, no agrupamento de 4 h, no ponto `unknown`, no preço horário, na variação de 24 h, na tendência e nas limpezas; rotas, gráfico e encaixe do job com teste logo depois.
- Q2: fatia fina primeiro, com o gráfico 1D do P&L; o spec novo `zz-pnl-chart` roda depois do `zz-paper-real-unico` e confere a lacuna `unknown` e nenhuma violação de CSP.
- Q3: cenário de carga novo com as rotas de série e a lista do scanner (20 pessoas, p95 ≤ 1 s, contêiner abaixo de 900 MB), entregue no B1 e ampliado no B2 e no B3, com o texto do `load-test.yml` pronto para o fundador.
- Q4: o intent não publica na AWS; a operação deixa carga, alarmes e roteiro de volta prontos.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
