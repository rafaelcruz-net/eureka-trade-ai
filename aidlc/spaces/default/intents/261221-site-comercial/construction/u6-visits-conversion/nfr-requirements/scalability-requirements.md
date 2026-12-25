# Requisitos de escala: U6 `u6-visits-conversion`

Fontes: `requirements.md` NFR4, NFR7 e NFR11, `functional-spec.md` (Suposições), `rules.md` BR1.1 e BR2.1 e `contract-summary.md` C2 e C10.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.6 | Volume | aceita 10 visitas por segundo, muito acima do esperado no beta, sem mudar os alvos; a tabela cresce uma linha por dia | cenário de carga |
| NFR7.7 | Visitas simultâneas no mesmo dia | nenhuma se perde, inclusive as que criam a linha do dia | teste de integração com 50 chamadas ao mesmo tempo |
| NFR7.8 | Conexões do banco | usa o conjunto de hoje, sem aumentar; cada visita segura uma conexão por um comando curto, e a recusa e o robô não usam nenhuma | teste de cada resultado; cenário de carga |
| NFR4.6 | Memória do limite | menos de 20 MB com 10.000 origens de 60 chamadas cada | conta no desenho, com teste dos dois tetos (origens e chamadas por origem) |
| NFR11.1 | Custo | até US$ 5 por mês a mais na AWS, dentro do teto de US$ 400; nenhum recurso novo além de alarmes | conta no desenho de infraestrutura |
