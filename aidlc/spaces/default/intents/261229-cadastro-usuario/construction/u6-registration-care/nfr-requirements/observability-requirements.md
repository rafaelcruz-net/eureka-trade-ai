# Requisitos de observabilidade: U6 `u6-registration-care`

Fontes: `requirements.md` NFR2 e NFR10, `functional-spec.md` F2, F3 e F4, `rules.md` BR2.3, BR4.3 e BR4.5, `contract-summary.md` C11 e C13 e `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR10.1 | Quatro eventos de auditoria: mudança, mudança recusada, correção e correção recusada, só com os nomes dos campos ou o código do motivo | teste do evento e do validador |
| NFR10.2 | O log de cada rota nova tem só o modelo da rota, o resultado, a duração e o identificador de correlação; nas do admin, também quem consultou e, na busca, quantas linhas saíram (NFR4.6) | teste da saída |
| NFR10.3 | Um CPF que não pode ser decifrado conta na métrica da U1, uma vez por leitura, e dispara o alarme que já existe. Sem a chave configurada, com o cadastro desligado, não conta | teste dos dois casos |
| NFR10.4 | As métricas de cadastros concluídos, recusados e de contas por situação não mudam por causa de uma mudança ou correção | teste dos contadores |

## Alertas

Nenhum novo [Q3]. Uma falha geral do banco dispara os alertas de hoje. Uma falha só destas rotas quase nunca dispara o alarme de disponibilidade, que olha a API inteira. É um risco aceito: quem usa a tela vê o erro na hora, e o dinheiro não depende dela.

## Indicadores

Nenhum novo. As rotas novas entram no indicador de disponibilidade de hoje.
