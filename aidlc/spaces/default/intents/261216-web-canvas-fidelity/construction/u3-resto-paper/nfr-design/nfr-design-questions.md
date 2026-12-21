# Perguntas do Design Não Funcional da U3 (u3-resto-paper)

Contexto: as leituras novas da U3 ficam no caminho da tela de P&L e da conta: a comparação pelos retratos, a contagem de ordens PAPER, o símbolo do token no ledger e a data de criação da conta. A U2 criou o padrão `GuardedRead` (savepoint e tempo-limite de 300 ms, com a falha virando `UNKNOWN`). A pergunta abaixo confirma como o design protege a tela quando uma dessas leituras fica lenta ou falha.

## Q1. [Arquitetura] Como o design protege a tela de P&L?

A. As três leituras novas do P&L usam o `GuardedRead` da U2, com 300 ms. Estourou ou falhou:
   - a comparação vem com os dois totais `UNKNOWN`;
   - a contagem de ordens vem `UNKNOWN`, e o cartão mostra "desconhecido";
   - o símbolo dos lançamentos da página vem `UNKNOWN`.

   Em todos os casos, a rota responde 200 com o resto. Cada falha soma num contador por leitura nas métricas da API e vai para o log em WARN com o `correlationId`. A data de criação da conta é uma coluna da própria linha que a rota já lê e não precisa de guarda. No app, cada cartão carrega por conta própria, e trocar o período ou a caixa cancela a leitura anterior. Nenhuma regra de alerta nova nesta Unit, porque a fase de operação fica fora do escopo `mvp` (Recomendado)
B. Sem tempo-limite nem contador: a rota espera a leitura e só trata o erro
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o design protege a tela de P&L assim:
  - a comparação, a contagem de ordens PAPER e o símbolo do ledger usam o `GuardedRead` da U2 (300 ms);
  - em falha ou tempo-limite, o valor vem "desconhecido" e a rota responde com o resto, com contador por leitura e log WARN com o `correlationId`;
  - a data de criação da conta vem da linha que a rota já lê;
  - no app, cada cartão carrega sozinho, e trocar o período ou a caixa cancela a leitura anterior;
  - nenhuma regra de alerta nova nesta Unit.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
