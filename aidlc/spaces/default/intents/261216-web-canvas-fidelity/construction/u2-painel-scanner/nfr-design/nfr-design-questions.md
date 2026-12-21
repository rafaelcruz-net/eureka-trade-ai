# Perguntas do Design Não Funcional da U2 (u2-painel-scanner)

Contexto: as leituras novas da U2 (a última ordem em lote na lista de bots e o patrimônio PAPER) ficam no caminho do painel, que todo convidado abre. A pergunta abaixo confirma como o design protege a lista e o painel quando uma dessas leituras fica lenta ou falha.

## Q1. [Arquitetura] Como o design protege o painel?

A. (1) Cada leitura em lote da última ordem tem um tempo-limite de consulta de 300 ms; estourou ou falhou, os bots daquele modo vêm "desconhecido" e a lista responde normalmente, com um contador de falhas por modo nas métricas da API. (2) O patrimônio PAPER ganha um índice por tenant e pessoa na tabela de marcação, por migração aditiva, e também cai para "desconhecido" em falha, sem cache. (3) No app, cada cartão do painel carrega por conta própria, e trocar o período do gráfico cancela a leitura anterior. Nenhuma regra de alerta nova nesta Unit (a fase de operação fica fora do escopo `mvp`) (Recomendado)
B. Sem tempo-limite nem contador: a lista espera a leitura e só trata o erro
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: cada leitura em lote da última ordem tem tempo-limite de 300 ms e, se estourar ou falhar, o modo vem "desconhecido" e a lista responde, com um contador de falhas por modo nas métricas da API; o patrimônio PAPER ganha um índice por tenant e pessoa na tabela de marcação, por migração aditiva, sem cache, e cai para "desconhecido" em falha; no app cada cartão do painel carrega sozinho e trocar o período cancela a leitura anterior; nenhuma regra de alerta nova nesta Unit.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
