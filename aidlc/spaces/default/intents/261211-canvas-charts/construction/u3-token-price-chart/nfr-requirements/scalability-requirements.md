# Escalabilidade — U3 `u3-token-price-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR5, NFR6, NFR7);
- `construction/u3-token-price-chart/functional-design/entities.md` (`HourlyTokenPrice`, `ObservationSample`) e `rules.md` (BR1.4 a BR1.7, BR2.1, BR2.2, BR3.1, BR4.3, BR5.4);
- `inception/contract-design/contract-summary.md` (C4, C5, C6);
- o código de hoje: coleta de 5 min com até 5 000 tokens, uma amostra por token, fonte, campo e balde, limpeza de 24 h; pool de 20 conexões da API; pools do worker (32 de agendamento e 40 de conexões, desde a U1); `ScannerRateLimitFilter`;
- `construction/u1-pnl-chart/nfr-requirements/scalability-requirements.md` (o padrão da limpeza em lotes e da concorrência pela trava);
- `team.md` (Deployment: até 20 convidados; mais exige nova medida de capacidade);
- `nfr-requirements-questions.md` ("Já decidido", Q1).

| ID | Requisito | Meta | Como se confere |
|---|---|---|---|
| NFR5.1 | Volume da tabela horária | no máximo 168 pontos por token (7 dias × 24 horas); com o limite de 5 000 tokens por coleta, no máximo 840 000 linhas (BR2.2) | teste de integração de volume: 7 dias de passadas para um token deixam no máximo 168 linhas |
| NFR5.2 | Tamanho em disco | a tabela e os seus índices (chave única token e hora e o índice da hora) ficam dentro do total de 200 MB que o NFR5 fixa para as duas tabelas novas, somados aos retratos da U1, sem recurso AWS novo e dentro dos 20 GB do banco de hoje | estimativa medida com `pg_total_relation_size` no relatório do cenário de carga, com 5 000 tokens e 168 horas |
| NFR5.3 | Limpeza | apaga os pontos com `hourStart` anterior a `agora − 7 dias` em lotes de 10 000 linhas, uma transação por lote, dentro da passada e depois da gravação, no padrão da U1; no regime normal sai uma hora por vez (até 5 000 linhas), num único lote (BR2.1) | teste de integração da limpeza (limites de 7 d 1 h, 7 d e 6 d 23 h; mais de um lote) |
| NFR5.4 | Volume lido pela gravação de uma hora | com 5 000 tokens, de 60 000 (mainnet, uma fonte, 12 baldes) a 120 000 (ambiente local, duas fontes) amostras de preço lidas no banco; a saída é de no máximo 5 000 linhas gravadas por hora. Uma recuperação de 23 horas repete isso até 23 vezes, uma hora por transação [Q1] | teste de integração com o volume do ambiente local e o `EXPLAIN` de NFR1.5; duração no relatório (NFR1.4) |
| NFR5.5 | Volume lido por pedido da série | `1h`: até 24 amostras lidas, 12 pontos; `4h`: até 96 amostras, 48 pontos; `1D`: até 24 linhas da tabela horária; a resposta tem no máximo 48 pontos (alguns KB) | teste de integração e `EXPLAIN` de NFR1.6 e NFR1.7 |
| NFR5.6 | Carga esperada | 20 pessoas; por painel aberto, uma leitura na abertura, uma por troca de janela e uma a cada 5 min (BR5.4); essas leituras contam no limite comum de 60 por minuto por pessoa, somadas à lista (a cada 15 s) e à tendência (NFR4.3) | cenário de carga das séries, com o perfil de 20 pessoas abrindo o detalhe e trocando de janela |
| NFR5.7 | Conexões | o pool de 20 conexões da API não muda: uma leitura da série segura uma conexão por no máximo 2 s (NFR1.11). No worker, a passada usa uma conexão por vez (a da hora em gravação ou a do lote da limpeza), sem thread nova e sem mudar os pools de 32 e 40 (C5, BR6.4) | cenário de carga (sem espera de conexão registrada); `RuntimeSettingsGuardWorkerCountTest` sem mudança |
| NFR5.8 | Concorrência entre instâncias | uma passada do preço por vez entre as instâncias do worker, com o ShedLock próprio da passada; a chave única (token e hora) com `ON CONFLICT DO NOTHING` impede duplicata mesmo sem a trava (NFR7.1, NFR7.5) | teste de integração com duas chamadas simultâneas da passada |
| NFR6.1 | Custo de fornecedor | a passada e a série usam só as amostras já guardadas e a tabela horária; nenhuma chamada nova à CoinGecko nem a outro fornecedor; o orçamento de 250 chamadas por minuto e 450 000 por mês não muda (BR1.7) | ArchUnit (a passada e o `MarketPriceHistory` sem dependência de adaptador de fonte); teste sem rede |

## Gatilhos para rever

- **Uma hora com 5 000 tokens acima de 20 s no relatório (NFR1.4):** a recuperação de 23 horas passaria a precisar de várias passadas para alcançar o presente; rever a instrução da hora (por exemplo, um índice parcial das amostras `PRICE` e `KNOWN`, por migração aditiva) com uma nova medida do cenário.
- **p95 da série de preço acima de 1 s no cenário (NFR1.1):** conferir de novo o `EXPLAIN` das três janelas e medir antes de qualquer cache; um cache só entra escrito à mão, sem pacote novo, como na ordem de correção da U2.
- **Tabela e índices acima da parte que cabe à U3 em NFR5.2:** rever a forma das colunas antes de subir o limite de tokens da coleta.
- **Mais de 20 pessoas:** exige uma nova medida de capacidade, como pede a regra dos convites (`team.md`).
- **Uma segunda fonte de preço na mainnet ou um limite de tokens acima de 5 000:** dobra ou aumenta o volume lido por hora (NFR5.4) e pede uma nova rodada do cenário de carga antes da implantação.

## Assumptions & Open Questions

- [assumption] O lote de 10 000 linhas da limpeza segue o da passada da U1; no regime normal, como a passada roda a cada 5 min e só uma hora por vez passa de 7 dias, a limpeza fecha num lote só, e os lotes múltiplos só aparecem depois de um worker parado por mais de duas horas.
