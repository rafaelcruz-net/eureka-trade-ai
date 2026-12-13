# Requisitos não funcionais — U2 `u2-scanner-trend` — Perguntas

Base:
- `construction/u2-scanner-trend/functional-design/` (functional-spec, rules, entities, frontend-components);
- `inception/requirements-analysis/requirements.md` (NFR1 a NFR13);
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e C7);
- `construction/u1-pnl-chart/nfr-requirements/` (o padrão das métricas de leitura e da conferência de custo por `EXPLAIN`);
- o código de hoje: a tabela `observation_sample` com o índice `observation_sample_lookup_idx` (`chain, mint, field, observed_at`), a limpeza de 24 h, o `ScannerRateLimitFilter` (60 por minuto por pessoa), o pool de 20 conexões da API e os leitores que já usam `set local statement_timeout` (por exemplo, o `DiscoverySelectionReader`, com 1 s).

Já decidido: p95 ≤ 1 s por rota com 20 pessoas e cada contêiner abaixo de 900 MB no cenário de carga das séries, com as pausas do GC e o heap no relatório, sem portão (NFR1, BR5.2); decimal exato com 8 casas na razão, nunca ponto flutuante (NFR2, BR1.5); nenhuma chamada nova à CoinGecko (NFR6); nenhuma tabela nova nem passada nova (limite da Unit); a leitura da tendência é GLOBAL, sem dado de conta, exige sessão e termos e conta no mesmo limite do scanner (`ScannerRateLimitFilter`, 60 por minuto por pessoa), com `429 RATE_LIMITED` (BR3.3, C3); a conferência da URL de 100 tokens no cenário de carga, com a troca para dois lotes de 50 se ela for cortada (BR4.2, BR5.2); a lista não espera a tendência, e a falha da tendência nunca vira `unknown` nem derruba a lista (BR4.3); uma falha técnica do banco na lista continua sendo `503`, como hoje, e nunca vira `unknown` na variação (Code Style, erros da API); a variação de 24 h na lista é barata (de 1 a 4 amostras por token pela janela de 10 min, no índice de hoje, como a consulta do preço anterior que a lista já faz); o scanner só lê pela interface do `marketdata` (BR3.4, ArchUnit); sem pacote novo de produção nos dois lados; sem `style`, sem violação de CSP, contraste nos dois temas, 360 px no `TableScroll` (NFR9 a NFR11); o teste antes do código na variação e na tendência (NFR12). Ficaram três pontos que o código de hoje não responde.

## Q1. Como a leitura da tendência de 100 tokens fica dentro do p95 de 1 s?

Na mainnet há uma fonte (CoinGecko), então 100 tokens têm cerca de 28 800 amostras de preço em 24 h (288 por token); no ambiente local, com duas fontes simuladas, são o dobro. O índice de hoje (`chain, mint, field, observed_at`) acha essas amostras por token, mas o valor, a fonte e o estado ficam na tabela, então cada amostra é uma leitura a mais no disco. A escolha de cada hora (a última amostra válida) pode ser feita no próprio banco, que devolve no máximo 2 400 linhas. Um índice novo é uma migração aditiva e pesa na gravação da coleta de 5 min; um cache em memória teria de ser escrito à mão, porque a API não tem biblioteca de cache e um pacote novo exige decisão do responsável.

A. Uma única consulta por pedido no índice de hoje, para os 100 tokens de uma vez, com a escolha da última amostra de cada hora feita no banco; um teste de integração com `EXPLAIN` no Testcontainers confere que ela usa o índice e não varre a tabela, como o NFR1.4 da U1; sem índice novo e sem cache. Se o cenário de carga reprovar o p95, a ordem de correção fica registrada: primeiro um índice parcial só das amostras `PRICE` e `KNOWN`, por migração aditiva; depois um cache em memória de 5 min (recomendada: o volume cabe no índice de hoje, 20 pessoas releem a tendência só a cada 5 min ou na troca de página, e a migração e o cache só entram se a medida pedir)
B. Já nesta Unit, um índice parcial novo (`chain, mint, observed_at`, com a fonte e o valor incluídos, só para `PRICE` e `KNOWN`), por migração aditiva, para a leitura sair só do índice; a coleta de 5 min passa a gravar também nesse índice
C. Já nesta Unit, um cache em memória por token, escrito à mão, que vale até a próxima janela de 5 min, mais a consulta única da opção A
X. Other (please specify)

[Answer]: A

## Q2. A leitura da tendência tem um tempo máximo no banco?

O pool da API tem 20 conexões, divididas com a lista do scanner, o P&L e as demais rotas. Uma consulta da tendência lenta demais seguraria uma conexão e poderia atrasar a lista, que é relida a cada 15 s. O contrato C3 já prevê `503 SERVICE_UNAVAILABLE`, e a tela já trata a falha com "—" e "Tentar de novo" (BR4.3). Outros leitores de hoje usam `set local statement_timeout`.

A. Um `statement_timeout` de 2 s na consulta da tendência, numa propriedade de configuração validada pela `RuntimeSettingsGuard`; ao estourar, a rota responde `503 SERVICE_UNAVAILABLE` sem repetir, e a tela mostra a falha com "Tentar de novo". O valor fica acima do p95 de 1 s, para cortar só a consulta anormal e não uma leitura normal um pouco mais lenta (recomendada: protege a conexão da lista sem gerar `503` falso, no padrão dos leitores de hoje)
B. O mesmo tempo máximo, mas de 1 s, igual à meta do p95
C. Sem tempo máximo, como a lista do scanner de hoje
X. Other (please specify)

[Answer]: A

## Q3. Que métricas as leituras novas publicam?

A latência por rota já sai da métrica HTTP de hoje do Actuator (por endereço e por resposta). A U1 acrescentou um contador de leituras por resultado (`charts_series_reads_total`). A U2 tem um sinal a mais: a fração de variações `unknown` por motivo. Depois da publicação, com a CoinGecko real, uma razão `NO_REFERENCE` alta 24 h depois indica que a coleta ou a limpeza falhou, o que a tela só mostra como selo neutro.

A. Um contador de leituras da tendência por resultado (`ok`, `rate_limited`, `invalid`, `error`), no padrão da U1, mais um contador das variações de 24 h entregues por `status` e `reason` e um das tendências entregues por `direction`; os rótulos são só esses enums, nunca o token nem a conta. O alarme da razão `NO_REFERENCE` fica descrito como candidato para a etapa de observabilidade, sem publicação neste intent (recomendada: mostra a coleta quebrada antes de um convidado, com poucos rótulos)
B. Só o contador de leituras da tendência por resultado, no padrão da U1
C. Nenhuma métrica nova; a métrica HTTP de hoje basta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a leitura da tendência é uma consulta só por pedido, para os 100 tokens, no índice de hoje, com a última amostra de cada hora escolhida no banco; um teste com `EXPLAIN` no Testcontainers confere o uso do índice; sem índice novo e sem cache. Se o cenário de carga reprovar o p95, a correção segue esta ordem: primeiro um índice parcial só de `PRICE` e `KNOWN`, por migração aditiva; depois um cache em memória de 5 min.
- Q2: a consulta da tendência tem `statement_timeout` de 2 s, numa propriedade validada pela `RuntimeSettingsGuard`; ao estourar, a rota responde `503 SERVICE_UNAVAILABLE` sem repetir, e a tela mostra a falha com "Tentar de novo".
- Q3: um contador de leituras da tendência por resultado (`ok`, `rate_limited`, `invalid`, `error`), no padrão da U1, mais um contador das variações de 24 h por `status` e `reason` e um das tendências por `direction`, sem token nem conta nos rótulos; o alarme de `NO_REFERENCE` alto fica descrito como candidato para a etapa de observabilidade, sem publicação neste intent.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
