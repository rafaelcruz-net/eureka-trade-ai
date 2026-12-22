# Requisitos de observabilidade: U1 `u1-site-skeleton`

Fontes: `requirements.md` NFR3 e NFR8, `functional-spec.md` F3 e F5, `rules.md` BR2.7 e BR2.8, `contract-summary.md` C1, `reviews/review-02.md` do desenho funcional (R-12 e R-13) e o resumo confirmado em `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.8 | A API conta cada resultado final da rota, com rótulos de lista fechada: aceito, limite, chave, formato, modo e falha. Um aceito não diz se era novo ou repetido | teste de cada resultado |
| NFR8.9 | A API mostra o total de pedidos novos do dia UTC, lido da tabela de totais no máximo uma vez a cada 5 minutos, para não ligar um valor a uma requisição | teste com o relógio injetável |
| NFR8.10 | A limpeza conta execuções com sucesso e com falha, pedidos apagados e o instante do último sucesso | teste da limpeza |
| NFR8.11 | O log da rota tem só o modelo da rota, o resultado e o identificador de correlação; o da limpeza, só a quantidade e a duração | teste das saídas (NFR3.1) |

## Alertas

| ID | Condição | Gravidade |
|---|---|---|
| NFR8.12 | mais de 100 recusas por limite em 1 hora | média (e-mail) |
| NFR8.13 | mais de 100 pedidos novos no dia UTC | média (e-mail) |
| NFR8.14 | mais de 3 horas sem uma limpeza com sucesso, ou a métrica ausente por 3 horas com a API no ar | média (e-mail) |

As três regras ficam num arquivo próprio em `infra/observability/`, no formato das regras de hoje. O `promtool check rules` as valida, e um teste de regras prova que cada uma dispara e que não dispara logo abaixo do limiar. Os limiares ficam só nesse arquivo.

## Indicadores

| Indicador | Meta | Janela |
|---|---|---|
| Chamadas à rota sem 5xx (NFR8.1) | 99,5% | 30 dias corridos |
| Pedidos vencidos apagados em até 1 hora (NFR8.6) | 100%, fora de incidente | 30 dias corridos |

O site estático não manda métrica nem erro a servidor algum. Os alarmes do CloudWatch com os mesmos limiares são criados na U5, junto com a infraestrutura.
