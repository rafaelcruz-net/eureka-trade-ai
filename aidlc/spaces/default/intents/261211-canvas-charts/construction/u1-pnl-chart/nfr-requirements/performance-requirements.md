# Desempenho — U1 `u1-pnl-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2);
- `construction/u1-pnl-chart/functional-design/functional-spec.md` e `rules.md` (BR2, BR3.3, BR5.4);
- `inception/contract-design/contract-summary.md` (C1);
- `project.md` (Testing Posture, cenários de carga).

| ID | Requisito | Meta | Como se confere |
|---|---|---|---|
| NFR1.1 | Leitura da série (`GET /api/v1/pnl/paper/history`) sob carga | p95 ≤ 1 s com 20 pessoas no cenário novo, nos três períodos | cenário de carga novo (asserção) |
| NFR1.2 | Memória dos contêineres durante o cenário | cada contêiner (API e worker) abaixo de 900 MB | cenário de carga (asserção) |
| NFR1.3 | GC e heap no relatório | pausas do GC e heap usado registrados, sem portão | relatório do cenário (`project.md`) |
| NFR1.4 | Custo da leitura | uma consulta por índice (conta e hora) que lê no máximo 744 retratos, mais o primeiro retrato e o `hasPaperBot` por consultas pontuais; sem varrer o ledger na leitura | teste de integração com `EXPLAIN` no Testcontainers |
| NFR1.5 | Pico de releitura em `hh:20` | cada navegador espera um atraso aleatório de 0 a 60 s depois de `hh:20` antes de reler (BR5.4), para não concentrar as leituras no mesmo segundo | teste Jest com relógio e aleatório falsos |
| NFR1.6 | Desenho no navegador | o `LineChart` desenha 180 pontos sem travar: menos de 16 ms de cálculo do caminho num teste de unidade | teste Jest de tempo do cálculo |
| NFR2.1 | Exatidão sem custo de conversão | o valor vai do banco à resposta como decimal exato, sem ponto flutuante; no `apps/web`, só a coordenada do desenho vira número | ArchUnit sem `double` e `float` no `pnl`; teste Jest |

## Assumptions & Open Questions

- [assumption] A passada (NFR7.5, em `reliability-requirements.md`) roda no `worker` e não disputa a CPU da API, por isso não entra na meta de p95 da leitura.
