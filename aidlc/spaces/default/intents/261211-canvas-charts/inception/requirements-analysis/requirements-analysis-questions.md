# Análise de requisitos — Gráficos do canvas — Perguntas

Base:
- o pedido inicial (`project-description.json`);
- `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `ideation/rough-mockups/wireframes.md`;
- `inception/reverse-engineering/developer-scan.md` e a base de conhecimento do código;
- `inception/practices-discovery/team-practices.md`.

Já decidido e não perguntado de novo:
- os três gráficos e os períodos de cada um;
- as retenções (31 dias, 7 dias e 24 h);
- a regra do dado ausente;
- os textos dos estados;
- a fatia do P&L primeiro;
- o cenário de carga;
- a ausência de publicação na AWS.

A varredura do código trouxe quatro pontos que o pedido não responde:
- a conta PAPER é por bot, e o painel soma os bots PAPER da pessoa;
- o patrimônio (saldo mais o valor das posições) não é o mesmo número que o P&L do painel;
- um bot sem preço confiável deixa o patrimônio vazio;
- a marcação na mainnet roda pelo menos a cada 60 s.

## Q1. Que número o gráfico do P&L PAPER desenha?

O painel mostra hoje o P&L PAPER da pessoa, ou seja, o resultado. O patrimônio inclui também o valor que entrou no bot, então começa alto e não mostra se o bot ganha ou perde.

A. O P&L PAPER da pessoa, o mesmo número do painel (patrimônio menos o valor que entrou nos bots), somado nos bots PAPER dela (recomendada: o gráfico e o número ao lado contam a mesma história)
B. O patrimônio PAPER somado dos bots
X. Other (please specify)

[Answer]: A

## Q2. E quando um dos bots PAPER não tem preço naquela hora?

A. O ponto inteiro daquela hora é `unknown`, sem linha; nunca uma soma parcial (recomendada: uma soma sem um bot mostraria uma queda ou alta que não aconteceu)
B. O ponto soma só os bots com preço e leva um aviso de cobertura parcial
X. Other (please specify)

[Answer]: A

## Q3. Um bot PAPER excluído continua no gráfico?

Pela regra do time, o bot excluído continua nas linhas de P&L do próprio modo, e o histórico financeiro nunca muda.

A. Sim: os retratos já gravados não mudam, e o bot excluído continua somado nas horas em que existia; depois da exclusão, ele soma o resultado final dele (recomendada: igual às linhas de P&L)
B. Sim nos retratos já gravados, mas, depois da exclusão, ele sai da soma
X. Other (please specify)

[Answer]: A

## Q4. Até quando uma marcação vale para o retrato da hora?

O retrato é gravado uma vez por hora a partir da última marcação de cada bot. Se a coleta de preço parar, a última marcação envelhece.

A. Vale a marcação dos últimos 15 minutos; se a de algum bot for mais antiga, o ponto daquela hora é `unknown` (recomendada: segue o frescor que o scanner já usa)
B. Vale qualquer marcação dentro da última hora
C. Vale a última marcação, de quando for
X. Other (please specify)

[Answer]: A

## Q5. Quando a coluna "Tendência" do scanner diz "estável"?

A direção (em alta, em baixa ou estável) aparece no nome acessível da célula e no desenho.

A. Compara o primeiro e o último ponto das 24 h: "estável" quando a diferença é menor que 1%, para cima ou para baixo (recomendada)
B. "Estável" só quando a diferença é exatamente zero
C. Outro limite (diga qual)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o gráfico desenha o P&L PAPER da pessoa, o mesmo número do painel, somado nos bots PAPER dela.
- Q2: quando um bot PAPER não tem preço naquela hora, o ponto inteiro é `unknown`, sem linha; nunca uma soma parcial.
- Q3: o bot excluído continua: as horas gravadas não mudam e, depois da exclusão, ele soma o resultado final dele.
- Q4: vale a marcação dos últimos 15 minutos; se a de algum bot for mais antiga, o ponto daquela hora é `unknown`.
- Q5: a tendência compara o primeiro e o último ponto das 24 h e é "estável" quando a diferença é menor que 1%.

Does this all look correct before I generate the requirements artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
