# Desenho de confiabilidade — U3 `u3-token-price-chart`

Base:
- `nfr-requirements/reliability-requirements.md` (NFR7.1 a NFR7.9, NFR1.11, NFR1.12, NFR2.3, NFR2.4, NFR12.1 a NFR12.3), com NFR7.4 na versão revisada (orçamento também antes de cada lote da limpeza, folga de 30 s, gatilho de 20 s), e `tech-stack-decisions.md` (NFR12.4, NFR12.5);
- `functional-design/functional-spec.md` (F1 a F4, ciclo de vida de uma hora, estados do gráfico, exemplos de recuperação) e `rules.md` (BR1.5, BR1.6, BR1.8, BR2.1, BR3.4, BR4.4, BR5.3, BR5.4);
- `inception/contract-design/contract-summary.md` (C4: `503 SERVICE_UNAVAILABLE`; C5: `SeriesPass` e `PassOutcome`);
- `nfr-design-questions.md` (as decisões de desenho e a confirmação do resumo);
- no código: `ChartSeriesScheduler` (passadas em ordem, cada uma num `try` próprio, métricas e eventos a partir do `PassOutcome`, último instante concluído por passada), `ChartSeriesHealthIndicator` (percorre `passNames()`), `PaperPnlHistoryPass` (`@Order(1)`, ShedLock `charts_pnl_pass`, `lockAtMostFor` de 4 min 30 s, `lockAtLeastFor` de 30 s, lote de 10 000) e `JdbcPriceHistoryQuery` (`REQUIRES_NEW` só de leitura, `set local statement_timeout`, SQLState `57014` e falha do banco em `PriceHistoryUnavailableException` com `TIMEOUT` ou `DATABASE`).

## Passada do preço horário (NFR7.1, NFR7.2)

- **Registro:** a `HourlyPricePass` (`marketdata.infra`) implementa `SeriesPass` com o nome `price` e `@Order(2)`, depois da `PaperPnlHistoryPass`. O `ChartSeriesScheduler` a recebe na lista injetada, sem mudar código, no cron de hoje alinhado ao relógio UTC (minutos múltiplos de 5), que só roda no worker. Sem thread nova; os pools de 32 e 40 e a `RuntimeSettingsGuard` não mudam (o `RuntimeSettingsGuardWorkerCountTest` fica igual, porque o agendador não ganha método).
- **Trava:** ShedLock `charts_price_pass`, ao lado de `charts_pnl_pass`, com as constantes da própria passada: `lockAtMostFor` de 4 min 30 s e `lockAtLeastFor` de 30 s, como a U1. Sem a trava, a passada devolve logo `skipped_locked`, sem gravar nada.
- **Constantes da passada:** orçamento de 4 min, lote da limpeza de 10 000 e retenção de 7 dias, sem propriedade nova.

## Fluxo de uma passada

1. Um único `agora` do relógio injetável calcula `C` (a hora corrente), o prazo do orçamento (`agora + 4 min`), o corte da limpeza (`agora − 7 dias`) e a faixa de horas (NFR2.4).
2. `L` vem de uma consulta pontual no índice da hora. A faixa gravável é calculada por uma função pura do domínio (por exemplo, `HourlyRecoveryRange`): de `max(L + 1 h, C − 23 h)` até a última hora `H` com `H + 1 h 5 min ≤ agora`, da mais antiga para a mais nova (NFR7.7). Com a tabela vazia, começa em `C − 23 h`.
3. As fontes habilitadas são lidas uma vez e entram como parâmetro de cada hora.
4. Para cada hora da faixa: antes de começar, a função pura do orçamento (por exemplo, `PassBudget`) compara o instante lido no relógio injetável com o prazo. Passado o prazo, a passada não começa hora nova; as horas restantes ficam para a próxima passada, na mesma ordem, sem marcar falha, e o evento `INFO` `charts_price_pass_deferred` registra quantas ficaram (NFR7.4). A hora já em gravação termina.
5. A limpeza roda depois, mesmo que uma hora tenha falhado, e confere o mesmo orçamento antes de cada lote.
6. A passada devolve o `PassOutcome` com a duração, os pontos `KNOWN` e `UNKNOWN` gravados (somando as horas), as linhas apagadas e `failed`.

## Gravação de uma hora (NFR7.3, NFR7.5)

- **Transação:** nova e curta (`REQUIRES_NEW`), `READ COMMITTED`, com `set local lock_timeout = '1s'` e a instrução única `INSERT … SELECT … ON CONFLICT (chain, mint, hour_start) DO NOTHING` (`performance-design.md`). Sem transação externa na passada; nenhuma transação fica dentro de outra.
- **Tudo ou nada:** como a hora inteira é uma instrução numa transação, ela entra para todos os tokens da lista ou não entra (BR1.5).
- **`READ COMMITTED` basta:** as amostras de uma hora fechada há pelo menos 5 min não mudam mais, porque a coleta só grava o balde corrente.
- **Idempotência:** um par token e hora que já existe não faz nada nem é erro. Repetir a passada, reiniciar o worker ou rodar em duas instâncias nunca grava um segundo ponto nem troca o gravado (BR1.6).
- **Testes de integração:** uma hora com vários tokens grava todos ou nenhum; uma falha forçada no meio não deixa linha da hora; o `lock_timeout` estourado desfaz a hora; duas passadas na mesma hora e duas chamadas simultâneas não duplicam.

## Orçamento e folga (NFR7.4) [Q1 de NFR Requirements]

- O orçamento de 4 min fica 30 s antes do `lockAtMostFor` de 4 min 30 s. Esses 30 s são a folga da hora ou do lote que começou antes do prazo.
- O relatório do cenário de carga mede a hora mais lenta com 5 000 tokens e o lote de limpeza mais lento (`observability-design.md`, evento `charts_price_pass_catchup`). Qualquer um acima de 20 s pede revisão da instrução da hora ou do tamanho do lote. O risco é de custo, não de dado errado, porque a gravação é idempotente e protegida pela chave única.
- **Testes com relógio injetável:** o orçamento esgotado no meio de uma recuperação grava só as primeiras horas, e a próxima passada continua da hora seguinte; o mesmo para a limpeza, que para entre lotes e termina na passada seguinte.

## Falha (NFR7.6)

- Uma falha na gravação de uma hora desfaz só aquela hora e interrompe as seguintes nesta passada (elas esperam a próxima, para a ordem e a regra "hora lida não muda" valerem). A limpeza roda mesmo assim.
- Uma falha na limpeza para os lotes seguintes; as horas já gravadas ficam.
- Qualquer falha devolve `failed = true`. A passada captura a exceção, registra o nome da passada e a classe da exceção e nunca a lança ao agendador; o `try` próprio do agendador continua como segunda proteção. A passada do P&L não é afetada.
- **Testes:** unidade do agendador com a passada do preço falhando (a do P&L roda e publica normalmente); integração da falha no meio de uma recuperação (as horas anteriores ficam, as seguintes esperam, a limpeza roda).

## Recuperação e hora lida (NFR7.7, NFR7.8)

- Uma hora que sai da faixa de 23 horas sem ser gravada nunca é gravada depois e é lida no `1D` como `NOT_RECORDED`, nunca preenchida nem interpolada. Os 5 min depois do fim da hora garantem que a coleta já gravou as amostras daquela hora.
- O `1D` termina em `L` e uma hora entra inteira, então uma hora já mostrada nunca muda de `UNKNOWN` para `KNOWN`.
- **Testes com relógio fixo:** "Antes de `hh+1:05`", "Recuperação curta", "Recuperação longa", "Recuperação longa, passada cedo", "Falha no meio" e "Repetição" do `functional-spec.md`.

## Saúde (NFR7.9)

- O `ChartSeriesHealthIndicator` não muda de código: ele já percorre `passNames()` e passa a ver a passada `price`, com `DOWN` e `NO_PASS_COMPLETED` quando ela não completa há mais de 15 min. Continua fora dos grupos de liveness e readiness, então uma passada parada nunca reinicia o worker. O teste do indicador ganha o caso com as duas passadas.

## Leitura da série (NFR1.11, NFR2.3, NFR2.4)

- **Tempo máximo:** a instrução única roda na transação de hoje do `JdbcPriceHistoryQuery` (`REQUIRES_NEW`, só de leitura, `READ COMMITTED`), com `set local statement_timeout` de `memetrade.marketdata.trend-read-timeout` (padrão 2 s, de 1 s a 5 s, já validado pela `RuntimeSettingsGuard`), sem propriedade nova. O `set local` termina com a transação, então a conexão volta ao pool sem o limite.
- **Estouro e falha:** o SQLState `57014` vira `PriceHistoryUnavailableException` com `TIMEOUT`, e qualquer outra falha do banco com `DATABASE`, com a causa encadeada. O `scanner` a converte em `503 SERVICE_UNAVAILABLE` em `ProblemDetail`, com `correlationId`, sem SQL nem mensagem do banco, sem repetir no servidor.
- **Falha nunca vira `unknown`:** a exceção técnica nunca é trocada por uma série de pontos `UNKNOWN`. O `unknown` fica só para dado de mercado ausente, com o motivo (`NO_SAMPLE`, `NOT_RECORDED`, `BEFORE_HISTORY`), no tipo selado, nunca zero. O token sem registro é `Optional.empty()` e `404 TOKEN_NOT_FOUND`, que a tela mostra como vazio.
- **Instante único:** o controlador lê o relógio uma vez e passa o instante a `series`; todos os baldes usam esse instante.
- **Testes:** integração com a consulta forçada a passar do limite (o `503` e o pool ativo de volta ao número de antes); integração da rota com o banco falhando; unidade com relógio fixo.

## Tela (NFR1.12)

- **Erro só no gráfico:** uma falha da série põe o gráfico em `error`, com o selo de erro e "Tentar de novo", que repete só a janela atual. O topo e a avaliação continuam na tela. Não há repetição automática além da releitura de 5 min.
- **Cancelamento:** cada pedido tem número de sequência e `AbortController`. A troca de janela, o "Tentar de novo" e o fechamento do painel abortam o pedido em curso e param o relógio; uma resposta com número antigo é descartada. Um pedido abortado não vira `error`.
- **Releitura:** a releitura de 5 min mantém o gráfico na tela até a resposta e, se falhar, vai a `error` sem passar por `loading`.
- **Testes Jest** com relógio falso: a série falhando com o topo e a avaliação intactos, o descarte de resposta atrasada, o aborto ao fechar e o relógio parado ao desmontar.

## Testes que o desenho pede (NFR12.1 a NFR12.5)

- **Antes do código (NFR12.1):** os testes das funções puras do domínio (a faixa de recuperação, o orçamento e a montagem da série por janela) e os de integração do ponto horário e da limpeza, com os exemplos de cálculo do `functional-spec.md`, vêm antes das classes; a geração de código registra essa ordem nos commits.
- **Determinismo (NFR12.2):** relógio injetável (o domínio do `marketdata` nunca chama `now()`, ArchUnit de hoje), seeds fixas, nenhuma rede real; integração com PostgreSQL no Testcontainers e as migrações da aplicação; cada teste grava as próprias amostras e pontos com mints sintéticos.
- **Piso (NFR12.3):** 80% de linhas no backend e no `apps/web`, sem exclusão nova.
- **Spec (NFR12.4):** o `u4-discovery`, que já roda no `verify.sh`, ganha as conferências do grupo "Intervalo", do topo antes do gráfico, do gráfico no `1h` e no `1D` nunca em erro, do nome acessível e de nenhuma violação de CSP; sem spec novo, sem seeder e sem linha nova no `verify.sh`.
- **Listas fechadas (NFR12.5):** `U7ContractsTest`, `RouteRegistryTest`, o catálogo de códigos de erro, as contagens de changesets dos `Migration00xxIT`, os testes de contrato do OpenAPI e o `check:api` do `apps/web` rodam e são ajustados antes do push; o `RetentionEnforcerDeclarationTest` fica sem entrada nova.

## Recuperação

- **Backup:** os pontos horários seguem o backup do banco de hoje.
- **Perda de pontos:** um ponto não é recalculado depois que as amostras da hora saem pela limpeza de 24 h; as horas perdidas ficam `NOT_RECORDED`. O `1h` e o `4h` não dependem da tabela e continuam funcionando.
- **Passada parada ou falhando sempre:** o `1D` fica parado na última hora gravada, com as horas faltantes como lacuna; os três alarmes de `observability-design.md` avisam.
- **Rollback:** o changeset só cria a tabela (expand); voltar a imagem basta, e a tabela fica (`team.md`, Rollback).

## Assumptions & Open Questions

None.
