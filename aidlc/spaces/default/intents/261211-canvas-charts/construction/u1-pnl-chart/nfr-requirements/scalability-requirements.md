# Escalabilidade — U1 `u1-pnl-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR5, NFR6);
- `construction/u1-pnl-chart/functional-design/rules.md` (BR3.1, BR3.3, BR3.6);
- `team.md` (Deployment: orçamento, RDS);
- `inception/domain-design/decisions.md` (ADR-003).

| ID | Requisito | Meta | Como se confere |
|---|---|---|---|
| NFR5.1 | Volume de retratos | no máximo 744 por conta (31 × 24) | teste de integração da limpeza |
| NFR5.2 | Limpeza | apaga em lotes de 10 000 linhas, uma transação por lote, no padrão de hoje; com 1 000 contas, cerca de 24 000 linhas por dia saem em poucos lotes | teste de integração da limpeza |
| NFR5.3 | Projeção de crescimento | com 1 000 contas, até 744 000 linhas, abaixo de 100 MB com o índice; cabe nos 20 GB do RDS de hoje, sem recurso AWS novo | estimativa no relatório do cenário |
| NFR5.4 | Contas por passada | a consulta das contas pagina por cursor, em lotes de 200, para a passada não carregar todas as contas na memória | teste de integração |
| NFR5.5 | Concorrência | uma passada por vez entre as instâncias do `worker` (ShedLock), e a chave única impede duplicata mesmo sem a trava | teste de integração com duas chamadas simultâneas |
| NFR6.1 | Custo de fornecedor | a passada usa só preços já guardados e não chama a CoinGecko | ArchUnit de fronteiras e revisão |

## Gatilhos para rever

- **Passada acima de 4 min:** se a métrica de duração passar de 4 min, ou seja, perto do limite de 5 min de NFR7.5, rever o tamanho dos lotes ou paralelizar dentro da passada.
- **Mais de 1 000 contas com bot PAPER:** exige uma nova medida de capacidade, como pede a regra dos convites (`team.md`).

## Assumptions & Open Questions

None.
