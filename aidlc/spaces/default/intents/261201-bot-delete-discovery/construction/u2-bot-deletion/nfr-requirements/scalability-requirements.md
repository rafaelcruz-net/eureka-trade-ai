# Requisitos de escalabilidade — U2 `u2-bot-deletion`

A exclusão não cria processo, fila nem serviço novo. Ela roda dentro da API, numa única transação por pedido. O que cresce é a tabela de marcas: elas são permanentes depois da janela, e o desfazer só existe por 15 segundos.

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR4.6 | A tabela de marcas cresce no máximo uma linha por bot e não precisa de expurgo. A marca vive enquanto o bot existir e some com ele (BR2.1, BR2.8). | Uma restrição de chave única por bot no banco; teste de integração que repete a exclusão e confere uma linha só. |
| NFR4.7 | As leituras de produto continuam dentro das metas com até 30% dos bots marcados (NFR4.1, NFR4.2) e com a semente de 10.000 bots, 3.000 deles marcados (NFR4.5). | O cenário de carga e o IT do NFR4.5. |
| NFR4.8 | A exclusão e o desfazer não aumentam o uso do pool de conexões da API: uma conexão por pedido, liberada no fim da transação. A auditoria de recusa usa uma segunda transação curta, depois do rollback, como já faz o `auditRefusal`. | Teste de integração que conta as conexões ativas durante uma recusa: no máximo uma por vez. |

## Sources

- `construction/u2-bot-deletion/functional-design/rules.md`: BR1.6, BR2.1 e BR2.8.
- `performance-requirements.md`: NFR4.1, NFR4.2 e NFR4.5.

## Assumptions & Open Questions

None.
