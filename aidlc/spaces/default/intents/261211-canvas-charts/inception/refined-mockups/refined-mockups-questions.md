# Mockups refinados — Gráficos do canvas — Perguntas

Base:
- `ideation/rough-mockups/wireframes.md` e `user-flow.md`;
- `inception/user-stories/stories.md`;
- `inception/requirements-analysis/requirements.md`;
- `inception/practices-discovery/team-practices.md`;
- as pranchetas `Main` e `Scanner` (`docs/design/reestilizacao-v2/canvas/`).

Já decidido e não perguntado de novo:
- os estados de cada gráfico e os textos deles;
- as janelas e os botões;
- os nomes acessíveis e as regras de direção;
- as colunas novas do scanner;
- a tela de 360 px;
- os dois temas;
- SVG próprio, sem pacote novo e sem `style`. O `style="width:100%; height:220px"` da prancheta vira classe do Tailwind.

## Q1. Que cor tem a linha dos gráficos?

A prancheta desenha o P&L e o preço numa cor só, a de destaque do tema, e a tendência do scanner na cor da direção (ganho, perda ou neutra).

A. Como na prancheta: a linha do P&L e a do preço na cor de destaque; a tendência do scanner em `--gain` (em alta), `--loss` (em baixa) ou `--unknown` (estável), sempre com a direção escrita no nome acessível (recomendada)
B. Todas as linhas na cor da direção, inclusive o P&L e o preço
C. Todas as linhas na cor de destaque, inclusive a tendência
X. Other (please specify)

[Answer]: A

## Q2. Passar o mouse ou o foco num ponto mostra o valor?

A prancheta não mostra valor ao passar o mouse. Uma dica por ponto precisaria também de teclado e de leitor de tela.

A. Não nesta versão: o gráfico mostra a forma, os rótulos do eixo e o "histórico desde", e o valor atual continua no número do painel e no preço do detalhe (recomendada: segue a prancheta e mantém o gráfico simples e acessível)
B. Sim: uma dica com o valor e a hora, alcançável pelo mouse e pelo teclado
X. Other (please specify)

[Answer]: A

## Q3. O gráfico do P&L mostra a linha do zero?

O P&L pode ficar negativo. Sem a linha do zero, uma queda de +10 para +5 parece igual a uma queda de +2 para −3.

A. Sim: uma linha tracejada fina na cor `--divider`, só quando o período tem valores dos dois lados do zero ou encosta nele (recomendada)
B. Sim, sempre
C. Não, como na prancheta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a linha do P&L e a do preço ficam na cor de destaque, como na prancheta, e a tendência do scanner fica na cor da direção (`--gain`, `--loss` ou `--unknown`), sempre com a direção escrita.
- Q2: passar o mouse ou o foco não mostra o valor nesta versão; o valor atual continua no número do painel e no preço do detalhe.
- Q3: o P&L mostra uma linha do zero tracejada e fina em `--divider`, só quando o período cruza o zero ou encosta nele.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
