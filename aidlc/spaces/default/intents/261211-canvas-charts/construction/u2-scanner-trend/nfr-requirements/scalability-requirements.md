# Escalabilidade — U2 `u2-scanner-trend`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR5, NFR6);
- `construction/u2-scanner-trend/functional-design/entities.md` (`ObservationSample`, retenção de 24 h) e `rules.md` (BR1.3, BR2.1, BR3.1, BR4.2);
- `inception/contract-design/contract-summary.md` (C3, C6);
- o código de hoje: coleta de 5 min, limpeza de 24 h, pool de 20 conexões da API, `ScannerRateLimitFilter`;
- `team.md` (Deployment: até 20 convidados; mais exige nova medida de capacidade);
- `nfr-requirements-questions.md` (Q1, Q2).

| ID | Requisito | Meta | Como se confere |
|---|---|---|---|
| NFR5.1 | Sem dado novo | a Unit não cria tabela, passada no agendador nem limpeza nova; a tabela `observation_sample` e a sua retenção de 24 h não mudam, então o volume gravado não cresce por causa da Unit | revisão do changelog do Liquibase (sem changeset novo da U2) e do agendador |
| NFR5.2 | Volume lido pela tendência | na mainnet (uma fonte), 288 amostras de preço por token em 24 h, cerca de 28 800 para 100 tokens; no ambiente local (duas fontes simuladas), cerca de 57 600. A saída do banco é de no máximo 2 400 linhas (24 por token) e a resposta, de no máximo 100 itens com 24 pontos cada (cerca de 170 KB no pior caso) | teste de integração com o volume do ambiente local e o `EXPLAIN` de NFR1.6 |
| NFR5.3 | Volume lido pela variação | de 1 a 4 amostras por token na janela de 10 min (dois baldes de 5 min, até duas fontes), no máximo 400 linhas por página de 100 tokens | teste de integração e `EXPLAIN` de NFR1.8 |
| NFR5.4 | Carga esperada | 20 pessoas: a lista relida a cada 15 s (cerca de 80 pedidos por minuto no total) e a tendência a cada 5 min ou na troca de página, filtro ou ordem; por pessoa, cerca de 4 leituras da lista e de 1 a algumas da tendência por minuto, dentro do limite comum de 60 por minuto (NFR4.3) | cenário de carga das séries, com o perfil de 20 pessoas |
| NFR5.5 | Conexões | o pool de 20 conexões da API não muda; uma consulta da tendência segura uma conexão por no máximo 2 s (NFR1.12), e a variação entra na mesma consulta de leitura da lista, sem conexão a mais [Q2] | cenário de carga (sem espera de conexão registrada) e configuração |
| NFR6.1 | Custo de fornecedor | a variação e a tendência usam só as amostras já guardadas e não chamam a CoinGecko; o orçamento de 250 chamadas por minuto e 450 000 por mês não muda | ArchUnit de fronteiras (o `MarketPriceHistory` não depende de adaptador de fornecedor) e revisão |

## Gatilhos para rever

- **p95 da tendência acima de 1 s no cenário:** aplicar a ordem de correção registrada em NFR1.7 (índice parcial de `PRICE` e `KNOWN`, depois cache de 5 min) [Q1].
- **Mais de 20 pessoas:** exige uma nova medida de capacidade, como pede a regra dos convites (`team.md`).
- **Uma segunda fonte de preço na mainnet:** dobra o volume lido por token (NFR5.2) e pede uma nova rodada do cenário de carga antes da implantação.
- **Página do scanner acima de 100 tokens:** fora do contrato C3; exigiria mudar o contrato e medir de novo.

## Assumptions & Open Questions

- [assumption] O número de releituras da tendência por pessoa considera a troca de página como ação manual, rara frente ao relógio de 5 min; o cenário de carga simula as duas.
