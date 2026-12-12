# Desenho de desempenho — U1 `u1-pnl-chart`

Base:
- `nfr-requirements/performance-requirements.md` (NFR1.1 a NFR1.6, NFR2.1) e `security-requirements.md` (NFR4.4);
- `functional-design/functional-spec.md` (F2, F3);
- os limitadores de hoje no código.

## Leitura da série

- **Índice:** a tabela de retratos tem a chave primária (`tenant_id`, `user_id`, `hour_start`). A leitura do período é uma faixa nessa chave (`hour_start` entre o início do período e a última hora fechada), que lê no máximo 744 linhas no 30D. Nenhuma varredura do ledger acontece na leitura (NFR1.4).
- **Primeiro retrato:** vem de uma consulta pontual na mesma chave (o menor `hour_start` da conta), e o `hasPaperBot` vem de uma consulta pontual no `BotDirectory` da própria conta, com tenant (NFR1.4).
- **Montagem:** a montagem dos baldes é feita em memória, numa passada linear sobre as linhas ordenadas: 24, 168 ou 180 pontos. Não há cache no servidor, porque a leitura é barata e cada conta lê só a própria série.
- **Conexões:** a leitura usa o pool de conexões da API de hoje e não abre transação de escrita.

## Limitador da rota (NFR4.4)

- **Contagem:** um `PnlHistoryRateLimiter` no `pnl/web` conta as leituras por pessoa (tenant e `userId`) numa janela deslizante de 60 s, com no máximo 30 leituras. Ele segue o desenho dos limitadores de hoje: um mapa concorrente de filas de instantes, com o relógio injetável.
- **Ordem:** o limite é conferido antes de qualquer acesso ao banco.
- **Escopo:** o limite vale por instância da API, como os de hoje.
- **Limpeza:** as entradas ociosas são removidas pelo job de limpeza que o `pnl/web` já tem (`ReconciliationRunLimiterEvictionJob`), que passa a chamar também a limpeza do limitador novo. Assim, a API não ganha thread de agendamento e a `RuntimeSettingsGuard` da API não muda.

## Navegador

- **Descarte:** cada leitura leva um identificador, e a resposta de um período antigo é descartada (BR5.1).
- **Releitura em `hh:20`:** o cartão agenda um único temporizador para o próximo `hh:20` UTC mais um atraso aleatório de 0 a 60 s, com o aleatório injetável para o teste, e reagenda depois de cada leitura. O temporizador é limpo na desmontagem (NFR1.5).
- **Cálculo do caminho:** é uma função pura de O(n) sobre os pontos, que devolve os trechos `KNOWN`, os pontos isolados e as lacunas. Com 180 pontos, fica abaixo de 16 ms (NFR1.6). O valor exibido nunca sai dessa conversão (NFR2.1).

## Orçamento de latência da leitura (p95 de 1 s)

| Parte | Orçamento |
|---|---|
| Autenticação, termos e limitador | 30 ms |
| Consultas (faixa, primeiro retrato, `hasPaperBot`) | 150 ms |
| Montagem e serialização | 50 ms |
| Folga para a carga de 20 pessoas e o GC | o restante, até 1 s |

## Passada (no `worker`)

- **Custo:** cada conta custa uma leitura do total do bloco PAPER (a mesma do painel) e uma gravação. Com 1 000 contas e o mercado simulado, a meta é ficar abaixo de 5 min por passada (NFR7.5).
- **Medida:** a duração vai para a métrica e para o relatório do cenário.

## Assumptions & Open Questions

- [assumption] O cálculo do total do bloco PAPER de uma conta leva menos de 200 ms no p95, o que dá menos de 3,5 min para 1 000 contas. O cenário de carga confirma esse número.
