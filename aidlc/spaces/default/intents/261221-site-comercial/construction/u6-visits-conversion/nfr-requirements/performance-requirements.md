# Requisitos de desempenho: U6 `u6-visits-conversion`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1 a F3, `rules.md` BR3.2 e BR5.1, `contract-summary.md` C2 e C4 e `technology-stack.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Tempo de resposta de `POST /api/v1/site/visits` e do pedido de convite, medidos juntos | p95 de até 1 s em cada rota, com 20 usuários simultâneos durante 5 minutos | cenário de carga, no mesmo SHA da publicação |
| NFR7.2 | Resposta certa durante a carga | nenhum 5xx, falha de rede ou resposta fora do esperado; o contador "contada" cresce exatamente o número de `204` | o mesmo cenário lê a métrica antes e depois; que a tabela acompanha o `204` é do teste de NFR7.7 |
| NFR7.3 | Uso de recurso durante a carga | contêiner da API abaixo de 900 MB; pausas do coletor de memória e heap usado no relatório, sem portão | relatório do cenário |
| NFR7.4 | Leitura do resumo | até 1 s, com 28 dias de cada total, sem cache | teste de integração com os 28 dias gravados mede o tempo e confere que são só duas consultas por intervalo de dias |
| NFR7.5 | Página do site | a chamada não atrasa a primeira pintura nem a ativação do formulário; o JavaScript continua em até 100 KB comprimido | spec com a contagem presa; orçamento do build |
