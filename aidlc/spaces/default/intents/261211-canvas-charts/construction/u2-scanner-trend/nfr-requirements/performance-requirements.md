# Desempenho — U2 `u2-scanner-trend`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2);
- `construction/u2-scanner-trend/functional-design/functional-spec.md` (F1, F2, F3) e `rules.md` (BR1.2, BR1.3, BR1.5, BR2.1, BR2.2, BR4.2, BR5.2);
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e a pendência de C3 sobre a URL de 100 tokens);
- `construction/u1-pnl-chart/nfr-requirements/performance-requirements.md` (o padrão da conferência de custo por `EXPLAIN`);
- `project.md` e `team.md` (Testing Posture: cenários de carga, GC e heap, portão de carga das rotas novas);
- `nfr-requirements-questions.md` (Q1).

| ID | Requisito | Meta | Como se confere |
|---|---|---|---|
| NFR1.1 | Lista do scanner (`GET /api/v1/scanner/tokens`) com o campo `change24h` sob carga | p95 ≤ 1 s com 20 pessoas no cenário de carga das séries, com páginas de até 100 tokens | cenário de carga das séries, ampliado nesta Unit (asserção) (BR5.2) |
| NFR1.2 | Leitura da tendência (`GET /api/v1/scanner/trends`) com 100 tokens sob carga | p95 ≤ 1 s com 20 pessoas, sempre com 100 tokens distintos por pedido | cenário de carga das séries (asserção) (BR5.2) |
| NFR1.3 | Memória dos contêineres durante o cenário | cada contêiner (API e worker) abaixo de 900 MB | cenário de carga (asserção) |
| NFR1.4 | GC e heap no relatório | pausas do GC e heap usado registrados no relatório, sem portão | relatório do cenário (`project.md`, Testing Posture) |
| NFR1.5 | Tamanho da URL da tendência | o cenário pede a tendência com 100 tokens no endereço (cerca de 5 KB, dentro do `maxLength` de 8 000 do C3) pelo proxy do Next.js e pelo servidor da API e confere que nenhum pedido é cortado (resposta 200 com 100 itens). Se a URL for cortada, a tela passa a pedir em dois lotes de 50, sem mudar o contrato (BR4.2) | cenário de carga (asserção do número de itens) |
| NFR1.6 | Custo da leitura da tendência | uma única consulta por pedido, para os 100 tokens de uma vez, no índice de hoje `observation_sample_lookup_idx` (`chain, mint, field, observed_at`); a escolha da última amostra válida de cada hora é feita no banco, que devolve no máximo 2 400 linhas (100 × 24). Sem índice novo e sem cache nesta Unit [Q1] | teste de integração com `EXPLAIN` no Testcontainers: a consulta usa o índice e não varre a tabela (sem `Seq Scan` em `observation_sample`) |
| NFR1.7 | Ordem de correção registrada, se o p95 de NFR1.2 reprovar | primeiro, um índice parcial só das amostras `PRICE` e `KNOWN`, por migração aditiva (expand-contract); depois, se ainda reprovar, um cache em memória de 5 min, escrito à mão (sem pacote novo). Cada passo só entra com uma nova medida do cenário, registrada no relatório [Q1] | relatório do cenário de carga e revisão |
| NFR1.8 | Custo da variação de 24 h na lista | uma única consulta para os tokens da página (no máximo 100), sem uma consulta por token; a janela da referência (`agora − 24 h` a `agora − 23 h 50 min`, BR1.3) lê de 1 a 4 amostras por token no mesmo índice, como a consulta do preço anterior que a lista já faz; o preço atual vem da própria linha e não é recalculado (BR1.2) | teste de integração com `EXPLAIN` no Testcontainers (uso do índice) e teste de que a lista faz um número fixo de consultas, independente do tamanho da página |
| NFR1.9 | Ritmo das releituras na tela | a tendência é pedida depois da lista e não a bloqueia; é relida na troca de página, de filtro e de ordem e a cada 5 min; a atualização de 15 s da lista não a relê; uma resposta atrasada é descartada (BR4.2) | teste Jest com relógio falso |
| NFR1.10 | Desenho no navegador | as `Sparkline` de uma página de 100 tokens (até 2 400 pontos) são calculadas em menos de 16 ms no total, num teste de unidade da função pura do `chart-geometry.ts` | teste Jest de tempo do cálculo |
| NFR2.1 | Exatidão sem custo de conversão | o preço e a razão vão do banco à resposta como decimal exato (`BigDecimal`), a razão com 8 casas e arredondamento meio para o par (BR1.5); nunca ponto flutuante; no `apps/web`, só a coordenada do desenho vira número | ArchUnit sem `double` e `float` no `marketdata` e no `scanner`; teste Jest |
| NFR2.2 | Direção sem divisão | a direção compara `|último − primeiro| × 100` com `primeiro` em decimal exato, sem divisão, numa só função do `marketdata` (BR2.2, BR2.3) | testes de unidade com os casos de 0,99% e 1,00% |

## Assumptions & Open Questions

- [assumption] No ambiente local há duas fontes simuladas, e o volume de amostras por token é o dobro do da mainnet, que tem só a CoinGecko (ver `scalability-requirements.md`). O cenário de carga roda no ambiente local, então a meta de NFR1.2 é medida no caso mais pesado.
- [assumption] O balanceador da AWS não participa do cenário de carga local; a URL de 100 tokens é conferida nele na janela da mainnet antes dos convites, com o smoke da implantação, sem mudar NFR1.5.
