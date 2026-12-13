# Confiabilidade — U3 `u3-token-price-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2, NFR7, NFR12);
- `construction/u3-token-price-chart/functional-design/functional-spec.md` (F1 a F4, ciclo de vida de uma hora, estados do gráfico) e `rules.md` (BR1.5, BR1.6, BR1.8, BR2.1, BR3.4, BR4.4, BR5.3, BR5.4);
- `inception/contract-design/contract-summary.md` (C4: `503 SERVICE_UNAVAILABLE`; C5: `SeriesPass` e `PassOutcome`);
- `construction/u1-pnl-chart/nfr-requirements/reliability-requirements.md` (o padrão da passada: ShedLock, `lock_timeout`, `ON CONFLICT DO NOTHING`, falha sem subir ao agendador) e `construction/u2-scanner-trend/nfr-requirements/reliability-requirements.md` (o tempo máximo da leitura);
- o código de hoje: `ChartSeriesScheduler` e `ChartSeriesHealthIndicator` (`shared.scheduling`), a propriedade `memetrade.marketdata.trend-read-timeout` (2 s, de 1 s a 5 s, validada pela `RuntimeSettingsGuard`), o padrão de limite de tempo das limpezas em lotes (`BatchedDeletion`);
- `team.md` (Code Style: erros da API, `unknown` como tipo explícito, séries no servidor; Testing Posture: ordem de testes e determinismo; Deployment: rollback);
- `nfr-requirements-questions.md` ("Já decidido", Q1).

## Passada do preço horário

| ID | Requisito | Como se confere |
|---|---|---|
| NFR7.1 | A passada `HourlyPricePass` pega o próprio ShedLock (nome próprio, distinto do da passada do P&L), com `lockAtMostFor` de 4 min 30 s, como a U1, para a trava se soltar antes da próxima passada; se outra instância tem a trava, devolve logo, sem gravar nada, com o resultado `skipped_locked` | teste de integração com duas chamadas simultâneas; configuração |
| NFR7.2 | A passada é a segunda `SeriesPass` do `ChartSeriesScheduler`, registrada depois da passada do P&L, no cron alinhado ao relógio UTC de hoje (minutos múltiplos de 5). O agendador, a ordem da U1, os pools (32 de agendamento e 40 de conexões) e a `RuntimeSettingsGuard` não mudam; não há thread nova (C5, BR6.4) | teste do agendador com as duas passadas em ordem; `RuntimeSettingsGuardWorkerCountTest` sem mudança |
| NFR7.3 | Gravação de uma hora: uma única instrução `INSERT … SELECT`, com a escolha da última amostra válida de cada token feita no banco (empate de instante pela menor fonte) e `ON CONFLICT DO NOTHING`, numa transação própria e curta, com `lock_timeout` de 1 s, como a gravação da U1. A hora entra inteira, para todos os tokens da lista, ou não entra (BR1.5); a lista de fontes habilitadas no instante da passada entra como parâmetro da instrução (BR1.1) [Q1] | teste de integração: uma hora com vários tokens grava todos ou nenhum; falha forçada no meio não deixa linha da hora; `lock_timeout` estourado desfaz a hora |
| NFR7.4 | Orçamento de tempo da passada: 4 min contados do início da passada. Antes de começar cada hora, a passada confere o orçamento; passado dele, não começa hora nova e deixa as seguintes para a próxima passada, na mesma ordem, sem marcar falha (`failed=false`). A hora já em gravação termina. A limpeza também confere o orçamento antes de cada lote, no padrão de limite de tempo das limpezas de hoje: passado dele, não começa lote novo e o resto sai na próxima passada. Os 30 s entre o orçamento e o `lockAtMostFor` são a folga da hora e do lote em curso [Q1]. O relatório do cenário de carga mede a duração de uma hora com 5 000 tokens e a de um lote de limpeza de 10 000 linhas contra essa folga: qualquer uma acima de 20 s pede revisão da instrução da hora ou do tamanho do lote; o risco é de custo, não de dado errado, porque a gravação é idempotente | teste com relógio injetável: o orçamento esgotado no meio de uma recuperação grava só as primeiras horas e a próxima passada continua da hora seguinte; o mesmo para a limpeza; as duas durações no relatório do cenário de carga |
| NFR7.5 | Idempotência: a gravação de um par token e hora que já existe não faz nada e não é erro; repetir a passada, reiniciar o worker ou rodar em duas instâncias nunca grava um segundo ponto nem troca o gravado (BR1.6) | teste de integração com duas passadas na mesma hora e com duas chamadas simultâneas |
| NFR7.6 | Falha: a falha na gravação de uma hora desfaz só aquela hora e interrompe as seguintes nesta passada; a limpeza roda mesmo assim; a passada devolve `failed=true` no `PassOutcome`, publica a métrica e registra o log, e nunca lança exceção para o agendador, então a passada do P&L não é afetada (BR1.8) | teste de unidade do agendador com a passada do preço falhando; teste de integração da falha no meio de uma recuperação (as horas anteriores ficam, as seguintes esperam) |
| NFR7.7 | Recuperação: a passada grava as horas de `max(L + 1 h, C − 23 h)` até a última hora com `H + 1 h 5 min ≤ agora`, da mais antiga para a mais nova; uma hora que sai da faixa sem ser gravada nunca é gravada depois e é lida no `1D` como `NOT_RECORDED`, nunca preenchida nem interpolada. Os 5 min depois do fim da hora garantem que a coleta já gravou as amostras daquela hora (BR1.5) | testes com relógio fixo: os exemplos "Antes de `hh+1:05`", "Recuperação curta", "Recuperação longa" e "Recuperação longa, passada cedo" do `functional-spec.md` |
| NFR7.8 | Hora lida não muda: o `1D` termina em `L`, e uma hora só entra na tabela inteira, então uma hora já mostrada nunca muda de `UNKNOWN` para `KNOWN` (BR3.4) | testes da leitura com relógio fixo |
| NFR7.9 | Saúde: o componente informativo `chartSeries` do worker (`ChartSeriesHealthIndicator`) passa a cobrir também a passada do preço, pelo nome dela na lista de passadas do agendador: `DOWN` com `NO_PASS_COMPLETED` quando ela não completa há mais de 15 min. Ele continua fora dos grupos de liveness e readiness, então uma passada parada nunca reinicia o worker | teste do indicador com as duas passadas |

## Leitura da série e tela

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.11 | Tempo máximo da consulta da série: `set local statement_timeout` numa transação só de leitura, com o mesmo valor da leitura da tendência da U2 (`memetrade.marketdata.trend-read-timeout`, padrão 2 s, de 1 s a 5 s, já validado pela `RuntimeSettingsGuard`), sem propriedade nova. Ao estourar (SQLState `57014`) ou numa falha de banco, a rota responde `503 SERVICE_UNAVAILABLE` em `ProblemDetail`, sem repetir no servidor, e devolve a conexão ao pool (BR4.4) | teste de integração com consulta forçada a passar do limite (`503`, conexão devolvida ao pool) |
| NFR1.12 | O gráfico nunca derruba o painel: uma falha da série mostra o erro só no gráfico, com "Tentar de novo" que repete só a janela atual; o topo e a avaliação continuam na tela; não há repetição automática além da releitura normal de 5 min; uma resposta atrasada ou de janela antiga é descartada; fechar o painel cancela o relógio (BR5.3, BR5.4) | teste Jest com relógio falso e com a série falhando |
| NFR2.3 | Uma falha técnica nunca vira `unknown`: uma falha de banco ou o tempo máximo dão `503`, nunca uma série de pontos `UNKNOWN`; o `unknown` é só para dado de mercado ausente, com o motivo (`NO_SAMPLE`, `NOT_RECORDED`, `BEFORE_HISTORY`), e nunca vira zero; o `TOKEN_NOT_FOUND` é o estado vazio, nunca erro (BR1.3, BR3.3, BR3.4, BR4.4, BR5.3) | teste de integração da rota com o banco falhando; teste Jest dos estados `error` e `empty` |
| NFR2.4 | Instante único: uma leitura da série usa um único `agora` do relógio injetável para todos os baldes, e uma passada usa um único `agora` para calcular `C`, `L`, as horas graváveis, o corte da limpeza e o orçamento | teste de unidade com relógio fixo |

## Testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR12.1 | O teste vem antes do código no ponto horário, na série por janela e na limpeza: amostra válida, última amostra da hora com empate pela menor fonte, `UNKNOWN` sem zero, tokens da lista no momento, faixa de recuperação e ordem, chave única, falha no meio, limpeza por 7 dias, volume de 168 pontos, os 12, 48 e 24 baldes, o fim no último balde fechado e em `L`, os três motivos de `UNKNOWN`, `firstPointAt` e a direção (BR1.1 a BR1.6, BR1.8, BR2.1, BR2.2, BR3.1 a BR3.6), com os exemplos de cálculo do `functional-spec.md`; o orçamento de tempo de NFR7.4 entra nos mesmos testes da passada | ordem dos commits e o plano da geração de código |
| NFR12.2 | Determinismo: relógio injetável (sem `now()` no domínio), seeds fixas e nenhum acesso de rede real; os testes de integração usam PostgreSQL real em contêiner (Testcontainers) com as migrações da aplicação, sem depender de estado compartilhado nem da ordem de execução; fixtures sem mint real | ArchUnit (sem `now()` no domínio) e revisão |
| NFR12.3 | O piso de 80% de linhas vale no backend e no `apps/web`, sem exclusão nova | JaCoCo e `coverageThreshold` |

## Recuperação

- **Backup:** os pontos horários seguem o backup do banco de hoje, sem regra nova.
- **Perda de pontos:** um ponto horário não é recalculado depois que as amostras da hora saem pela limpeza de 24 h; as horas perdidas ficam `NOT_RECORDED` no `1D` (NFR7.7). O `1h` e o `4h` não dependem da tabela e continuam funcionando com as amostras.
- **Passada parada ou falhando sempre:** o `1D` fica parado na última hora gravada, sem erro na tela (as horas faltantes aparecem como lacuna); os alarmes de `observability-requirements.md` (NFR8.10) avisam a falha repetida, a passada sem execução e o `1D` atrasado [Q2].
- **Rollback:** a tabela nova entra por migração aditiva (expand-contract), sem mudar nenhuma tabela existente; voltar a imagem basta, e a tabela fica (`team.md`, Rollback).

## Assumptions & Open Questions

- [assumption] O nome do ShedLock e o nome da passada (`price`, o rótulo `pass` das métricas) são fixados no desenho não funcional, sem mudar o comportamento acima.
- [assumption] A instrução da hora roda em READ COMMITTED: as amostras de uma hora já fechada há 5 min não mudam mais (a coleta só grava o balde corrente), então a leitura dentro da instrução é estável sem isolamento mais forte.
