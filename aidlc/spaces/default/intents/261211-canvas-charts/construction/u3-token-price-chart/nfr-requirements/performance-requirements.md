# Desempenho — U3 `u3-token-price-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2);
- `construction/u3-token-price-chart/functional-design/functional-spec.md` (F1 a F4) e `rules.md` (BR1.2, BR1.5, BR3.1 a BR3.7, BR4.4, BR5.4, BR6.3);
- `inception/contract-design/contract-summary.md` (C4, C5, C6);
- `construction/u1-pnl-chart/nfr-requirements/performance-requirements.md` e `construction/u2-scanner-trend/nfr-requirements/performance-requirements.md` (o padrão da conferência de custo por `EXPLAIN` e das metas do cenário de carga das séries);
- o código de hoje: `observation_sample` com os índices `observation_sample_lookup_idx` (`chain, mint, field, observed_at`) e `observation_sample_observed_idx` (`observed_at`), uma amostra por token, fonte, campo e balde de 5 min;
- `project.md` e `team.md` (Testing Posture: cenários de carga, GC e heap, portão de carga das rotas novas);
- `nfr-requirements-questions.md` ("Já decidido", Q1).

| ID | Requisito | Meta | Como se confere |
|---|---|---|---|
| NFR1.1 | Rota da série de preço (`GET /api/v1/tokens/{chain}/{mint}/price-history`) sob carga | p95 ≤ 1 s com 20 pessoas no cenário de carga das séries, medido separadamente em cada janela (`1h`, `4h`, `1D`) (BR6.3) | cenário de carga das séries, ampliado nesta Unit (asserção por janela) |
| NFR1.2 | Memória dos contêineres durante o cenário | cada contêiner (API e worker) abaixo de 900 MB, com a passada do preço horário rodando no worker durante a medida | cenário de carga (asserção) |
| NFR1.3 | GC e heap no relatório | pausas do GC e heap usado registrados no relatório, sem portão | relatório do cenário (`project.md`, Testing Posture) |
| NFR1.4 | Duração da passada do preço horário no relatório | o relatório registra, com 5 000 tokens e o volume do ambiente local (duas fontes), a duração da gravação de uma hora e a de uma recuperação de 23 horas (quantas horas cada passada gravou até o orçamento de NFR7.4), sem portão; a referência é o limite de 5 min do C5 [Q1] | relatório do cenário de carga |
| NFR1.5 | Custo da gravação de uma hora | uma única instrução `INSERT … SELECT` por hora, que escolhe no banco a última amostra válida de cada token da lista (empate pela menor fonte) e grava `KNOWN` ou `UNKNOWN`; nenhuma instrução por token e nenhuma amostra trazida para a memória do worker. A leitura das amostras da hora usa índice (`observation_sample_observed_idx` ou `observation_sample_lookup_idx`), sem varrer a tabela [Q1] | teste de integração com `EXPLAIN` no Testcontainers: sem `Seq Scan` em `observation_sample` na instrução da hora |
| NFR1.6 | Custo da leitura do `1h` e do `4h` | uma consulta por pedido para os baldes de um token só, no índice `observation_sample_lookup_idx`, com a escolha da última amostra válida de cada balde feita no banco: no máximo 12 (`1h`) ou 48 (`4h`) linhas devolvidas, a partir de no máximo 24 ou 96 amostras lidas (até duas fontes por balde); mais uma consulta pontual, no mesmo índice, da amostra válida mais antiga do token (`BEFORE_HISTORY`, BR3.3). Sem índice novo e sem cache | teste de integração com `EXPLAIN` no Testcontainers (uso do índice, sem `Seq Scan` em `observation_sample`) |
| NFR1.7 | Custo da leitura do `1D` | `L` (a hora mais recente da tabela) por consulta pontual no índice da hora, as 24 horas do token pela chave única (token e hora) e o primeiro ponto do token pela mesma chave (BR3.4); no máximo 24 linhas devolvidas | teste de integração com `EXPLAIN` no Testcontainers (sem `Seq Scan` na tabela horária) |
| NFR1.8 | Consulta de existência do token | a conferência do registro do token (404 `TOKEN_NOT_FOUND`, BR4.2) é uma consulta pontual pela chave do `token` (`chain`, `mint`), na mesma transação de leitura da série | teste de integração |
| NFR1.9 | Ritmo das leituras na tela | o gráfico lê a série na abertura do painel, na troca de janela, no "Tentar de novo" e a cada 5 min com o painel aberto, nunca a cada 15 s; a resposta atrasada é descartada; o topo (preço e variação de 24 h) vem da linha já carregada, sem leitura nova, e a avaliação não espera o gráfico (BR5.2, BR5.4) | teste Jest com relógio falso |
| NFR1.10 | Desenho no navegador | o cálculo da geometria do `LineChart` para os 48 pontos do `4h` leva menos de 16 ms num teste de unidade da função pura do `chart-geometry.ts` | teste Jest de tempo do cálculo |
| NFR2.1 | Exatidão sem custo de conversão | o preço vai da amostra ou do ponto horário à resposta como decimal exato (`numeric` no banco, `BigDecimal` no Java, texto decimal no contrato C4), sem arredondar e sem ponto flutuante; no `apps/web`, só a coordenada do desenho vira número (BR3.7, BR5.6) | ArchUnit sem `double` e `float` no `marketdata` e no `scanner`; teste de contrato (pattern decimal); teste Jest |
| NFR2.2 | Direção sem cópia nem divisão | a direção da série vem da mesma `TrendDirections` da U2, aplicada ao primeiro e ao último ponto `KNOWN`, por comparação sem divisão; nenhuma segunda cópia da regra (BR3.6, C6) | testes de unidade com os casos de 0,99% e 1,00%; revisão |

## Assumptions & Open Questions

- [assumption] O cenário de carga roda no ambiente local, com duas fontes simuladas, então o volume de amostras por hora (até 120 000 com 5 000 tokens) é o dobro do da mainnet, que tem só a CoinGecko; as medidas de NFR1.1 e NFR1.4 ficam no caso mais pesado.
- [assumption] A passada roda no worker e não disputa a CPU da API; por isso a duração dela fica só no relatório (NFR1.4), e a meta de p95 de NFR1.1 é só da leitura, como na U1.
