# Desenho de escalabilidade — U3 `u3-token-price-chart`

Base: `nfr-requirements/scalability-requirements.md` (NFR5.1 a NFR5.8, NFR6.1, gatilhos para rever), `functional-design/entities.md` (`HourlyTokenPrice`, `ObservationSample`), `inception/contract-design/contract-summary.md` (C4, C5, C6), `nfr-design-questions.md` (Q1 A) e, no código, o `0003-marketdata.sql` (`token` com chave `chain, mint`, `mint` em `varchar(44)`) e o `0035-pnl-snapshot.sql` da U1.

- **Leituras sem estado:** a série é montada no instante do pedido e não fica em memória. O único estado em memória das instâncias da API continua sendo o do limitador do scanner, por instância.
- **Estado novo no worker:** só o último `L` conhecido, guardado pelo componente do medidor de idade (`observability-design.md`), recalculado a cada passada; perder esse valor num reinício só atrasa a publicação do medidor até a primeira passada.

## Tabela horária (NFR5.1, NFR5.2, NFR5.3)

- **Changeset aditivo:** um changeset novo do Liquibase, depois do `0035`, cria a tabela com chave única `(chain, mint, hour_start)`, um índice por `hour_start` (para `L` e para a limpeza), a checagem `KNOWN` com preço e `UNKNOWN` sem preço, o `price` em `numeric` e a chave estrangeira para `token`. Nenhuma tabela existente muda e `observation_sample` não ganha índice.
- **Colunas na ordem que evita preenchimento:** `hour_start` e `recorded_at` (8 bytes cada) primeiro, depois `status`, `price`, `chain` e `mint`, para a linha não perder bytes de alinhamento.
- **Volume:** no máximo 168 linhas por token e 840 000 com o limite de 5 000 tokens por coleta (BR2.2). O teste de integração de volume grava 7 dias de passadas para um token e confere no máximo 168 linhas.
- **Tamanho estimado no pior caso** (5 000 tokens na lista durante 168 horas, mints de 44 caracteres): cerca de 110 bytes por linha com o cabeçalho, uns 95 MB de dados; uns 70 MB da chave única, que carrega `chain` e `mint`; e poucos MB do índice por `hour_start`, que o PostgreSQL 17 deduplica (5 000 linhas por hora com o mesmo valor). Total de cerca de 170 MB. O valor real é medido com `pg_total_relation_size` no relatório do cenário de carga, com 5 000 tokens e 168 horas (`performance-design.md`).
- **Limpeza:** apaga as linhas com `hour_start < agora − 7 dias` em lotes de 10 000 (seleção pelo índice da hora com `limit`), uma transação por lote, dentro da passada e depois da gravação, conferindo o orçamento antes de cada lote (`reliability-design.md`). No regime normal sai uma hora por vez (até 5 000 linhas), num lote só.

## Volume lido (NFR5.4, NFR5.5)

- **Gravação de uma hora:** de 60 000 (mainnet, uma fonte) a 120 000 (ambiente local, duas fontes) amostras de preço lidas no banco, no máximo 5 000 linhas gravadas; uma recuperação de 23 horas repete isso até 23 vezes, uma hora por transação, até o orçamento de 4 min.
- **Pedido da série:** `1h` até 24 amostras e 12 pontos; `4h` até 96 amostras e 48 pontos; `1D` até 24 linhas da tabela horária. A resposta tem no máximo 48 pontos (alguns KB).

## Carga e conexões (NFR5.6, NFR5.7, NFR5.8)

- **Carga esperada:** 20 pessoas; por painel aberto, uma leitura na abertura, uma por troca de janela e uma a cada 5 min, somadas à lista (a cada 15 s) e à tendência no limite comum de 60 por minuto por pessoa. O cenário de carga mede esse perfil com a recuperação de 23 horas rodando ao mesmo tempo [Q1].
- **API:** o pool de 20 conexões não muda; um pedido da série segura uma conexão por no máximo 2 s, numa instrução só. O cenário confere que não há espera por conexão.
- **Worker:** a passada usa uma conexão por vez (a da hora em gravação ou a do lote da limpeza), na thread do agendador que já existe; os pools de 32 e 40 e a `RuntimeSettingsGuard` não mudam (C5).
- **Instâncias:** o ShedLock `charts_price_pass` deixa uma passada do preço por vez entre as instâncias; a chave única com `ON CONFLICT DO NOTHING` impede duplicata mesmo sem a trava. A recuperação disputa o banco com as leituras da API, e o cenário mede justamente esse caso.

## Fornecedor (NFR6.1)

- A passada e a série leem só as amostras guardadas e a tabela horária; nenhuma chamada nova à CoinGecko nem a outro fornecedor. O orçamento de 250 chamadas por minuto e 450 000 por mês não muda. A regra ArchUnit nova da passada sem adaptador de fonte confere isso (`security-design.md`), e os testes rodam sem rede.

## Limites e gatilhos

| Sinal | Limite | Ação |
|---|---|---|
| Hora mais lenta ou lote de limpeza mais lento no relatório | 20 s | índice parcial das amostras `PRICE` e `KNOWN` ou lote menor, por migração aditiva, com nova medida |
| p95 da série de preço no cenário | 1 s | a ordem de correção de `performance-design.md` |
| Espera por conexão no cenário | qualquer espera registrada | rever o tempo máximo e a instrução, com nova medida |
| Tabela horária e índices no relatório | a parte da U3 nos 200 MB de NFR5.2 | rever a forma das colunas antes de subir o limite de tokens da coleta |
| Pessoas convidadas | 20 | nova medida de capacidade antes de passar (`team.md`) |
| Fontes de preço na mainnet ou limite de tokens | 1 fonte, 5 000 tokens | nova rodada do cenário antes da implantação |

## Assumptions & Open Questions

- [assumption] A estimativa de cerca de 170 MB é do pior caso, com todos os 5 000 tokens na lista durante 7 dias seguidos; somada aos menos de 100 MB que a U1 estima para os retratos com 1 000 contas, a saturação simultânea das duas tabelas pode passar dos 200 MB de NFR5. Mesmo assim, fica muito abaixo dos 20 GB do banco e não pede recurso AWS novo. O desenho não muda a chave por causa disso: o token não tem chave substituta, e criar uma exigiria tabela nova. O valor medido no relatório vai ao fundador, e o gatilho "rever a forma das colunas antes de subir o limite de tokens" vale a partir dele.
