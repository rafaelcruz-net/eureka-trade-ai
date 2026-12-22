# Requisitos de desempenho: U1 `u1-site-skeleton`

Fontes: `requirements.md` NFR7 e NFR9, `functional-spec.md` F3 e F5, `rules.md` BR6.6, `contract-summary.md` C1, `technology-stack.md` e o resumo confirmado em `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Tempo de resposta de `POST /api/v1/waitlist/requests` | p95 de até 1 s com 20 usuários simultâneos durante 5 minutos, medido no cliente | cenário de carga `waitlist`, na CI, no mesmo SHA da publicação |
| NFR7.2 | Erros durante a carga | nenhum 5xx, nenhuma falha de rede e nenhuma resposta fora de `202` | o mesmo cenário, com e-mails fictícios diferentes e uma parte repetida |
| NFR7.3 | Uso de recurso durante a carga | contêiner da API abaixo de 900 MB; pausas do coletor de memória e heap usado no relatório, sem portão | relatório do cenário |
| NFR7.4 | Peso do JavaScript da página | até 100 KB comprimido (gzip), somando todos os arquivos que a página carrega | teste sobre a saída do build |
| NFR7.5 | Peso do CSS da página | até 20 KB comprimido (gzip) | teste sobre a saída do build |
| NFR7.6 | Peso das fontes | até 122.880 bytes no total, o teto que o app já usa; a página só baixa os pesos que usa | `font-guard` do site |
| NFR7.7 | Primeira pintura | o texto e o tema certos aparecem com o HTML e o CSS, sem esperar o script do site | spec de ponta a ponta com o script do site bloqueado |
| NFR7.8 | Limpeza dos pedidos | lotes de até 500 linhas, cada um em até 2 s, sem travar a rota do pedido | teste de integração com 1.200 pedidos vencidos |

O alvo de 1 s é o mesmo do cenário `charts`. Não há meta de tempo de carregamento em rede real, porque a publicação é da U5 e não há ambiente na nuvem nesta Unit.
