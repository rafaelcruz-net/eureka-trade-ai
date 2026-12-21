# Instruções dos testes de desempenho — textos legais v4

Não se aplica a este trabalho. A mudança troca textos estáticos do catálogo, que são lidos uma vez na partida da API, e tira uma faixa das páginas legais. Não há rota nova nem leitura pesada nova, e nada muda no REAL nem no TxSigner. Por isso o portão do `load-test` não é acionado (`team.md`, Desempenho).

A rota `/api/v1/legal/**` continua com o limite de 60 pedidos por minuto por IP, sem mudança.
