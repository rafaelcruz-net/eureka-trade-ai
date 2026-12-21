# Perguntas dos Esboços Refinados

Contexto: as pranchetas do canvas são o visual final; esta etapa detalha estados, interações e o mapeamento para o tema e o kit. As perguntas fecham os pontos que a revisão das histórias deixou abertos (`inception/user-stories/reviews/review-01.md`).

## Q1. [Produto] O que é o "período anterior" na comparação do P&L (história US3.5)?

A. Os cortes usam o fuso do usuário. "Hoje" vai do início do dia até agora, e o anterior é o mesmo trecho de ontem (do início do dia até a mesma hora). "7 dias" são as últimas 168 horas, e o anterior são as 168 horas antes delas. Falta dado quando alguma hora do período anterior não tem retrato ou tem retrato "desconhecido"; então o valor anterior mostra "desconhecido"
B. "Hoje" compara com o dia de ontem inteiro, e "7 dias" com os 7 dias de calendário anteriores; o resto igual à opção A
X. Other (please specify)

[Answer]: A

## Q2. [Design] Que explicação aparece quando a comparação fica desligada (30 dias e Tudo)?

A. Abaixo da caixa, no texto de apoio: "A comparação vale só para Hoje e 7 dias."
B. Só uma dica ao passar o mouse sobre a caixa
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Quais regras valem para a "Última ordem" de cada bot no painel (história US2.2)?

A. Cada bot usa só as ordens do próprio modo (PAPER ou REAL), sem cruzar modos; o bot excluído não aparece em "Seus bots", como hoje; com o REAL desligado, o bot REAL mostra a última ordem que já teve ou "desconhecido"; a leitura entra no cenário de carga do painel; os testes seguem a ordem das demais camadas (implementar e depois testar)
B. A data vem da última ordem de qualquer modo, e o resto igual à opção A
X. Other (please specify)

[Answer]: A

## Q4. [Design] Quais estados cada tela mostra?

A. Toda tela que carrega dado tem os estados de carregando, vazio e erro, no padrão dos cartões, avisos e selos da sua prancheta; o mapa dos esboços lista, por tela, os estados e os `data-testid` que continuam
B. Só as telas que já têm esses estados hoje
X. Other (please specify)

[Answer]: A

## Q5. [Design] Que selo de modo aparece nas telas que não são de um modo (scanner, conta, convite, novo aceite, termos e privacidade)?

A. Segue a prancheta: nenhum selo nessas telas
B. "MODO PAPER (simulado)" em todas as telas com login
X. Other (please specify)

[Answer]: A

## Q6. [Design] Como o usuário sai e envia feedback a partir do scanner, cujo topo não tem esses botões?

A. Pelas outras telas: o scanner segue a prancheta, e "Sair" e "Enviar feedback" ficam no topo de todas as outras telas com login; a diferença fica registrada como desvio aprovado, e os testes que leem esses botões no scanner mudam junto
B. Os dois botões vão para o menu lateral, em todas as telas
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: cortes no fuso do usuário; "Hoje" vai do início do dia até agora e o anterior é o mesmo trecho de ontem; "7 dias" são as últimas 168 horas e o anterior são as 168 horas antes delas; hora sem retrato ou com retrato "desconhecido" no período anterior deixa o valor anterior "desconhecido".
- Q2: em 30 dias e Tudo, abaixo da caixa: "A comparação vale só para Hoje e 7 dias."
- Q3: cada bot usa só as ordens do próprio modo; bot excluído não aparece; com o REAL desligado, o bot REAL mostra a última ordem que já teve ou "desconhecido"; a leitura entra no cenário de carga; testes depois do código.
- Q4: toda tela que carrega dado tem carregando, vazio e erro, no padrão da sua prancheta; o mapa lista por tela os estados e os data-testid que continuam.
- Q5: scanner, conta, convite, novo aceite, termos e privacidade sem selo de modo, como as pranchetas.
- Q6: o scanner fica sem "Sair" e "Enviar feedback", que ficam no topo das outras telas; desvio registrado e testes ajustados.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
