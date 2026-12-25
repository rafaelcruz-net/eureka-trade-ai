# Requisitos de observabilidade: U6 `u6-visits-conversion`

Fontes: `requirements.md` NFR3 e NFR8, `functional-spec.md` F2, `rules.md` BR1.2 e BR2.6 e `contract-summary.md` C2.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.5 | A API conta cada resultado final da rota, com rótulos de lista fechada que nascem em zero: contada, robô, limite, corpo, modo, chave e falha | teste de cada resultado |
| NFR8.8 | Uma linha de log por chamada, só com o modelo da rota, o resultado, a duração e a correlação; a falha leva só o código de estado do banco | teste das saídas |

## Alertas

| ID | Condição | Gravidade |
|---|---|---|
| NFR8.6 | mais de 100 recusas por limite em 1 hora | média (e-mail) |
| NFR8.7 | 5 ou mais falhas em 1 hora | média (e-mail) |

As regras ficam em `infra/observability/`, no formato das de hoje, com teste que prova que cada uma dispara e que não dispara logo abaixo do limiar. Os alarmes do CloudWatch usam os mesmos limiares, e o teste de paridade confere.

## Indicadores

| Indicador | Meta | Janela |
|---|---|---|
| Chamadas que chegam à rota sem 5xx (NFR8.1); não há alarme próprio para a meta, só o de NFR8.7 | 99,5% | 30 dias corridos |

O site não manda métrica nem erro a servidor algum. Não há painel novo: o fundador vê o resumo na tela do admin.
