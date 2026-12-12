# Regras de negócio — U1 `u1-pnl-chart`

Base:
- `inception/requirements-analysis/requirements.md` (FR1, FR4, FR5, NFR1 a NFR13);
- `inception/user-stories/stories.md`;
- `inception/domain-design/decisions.md` (ADR-001, ADR-003, ADR-004, ADR-005, ADR-007);
- `inception/contract-design/contract-summary.md` (C1, C5, C7, C8);
- `inception/refined-mockups/` (M1);
- `functional-design-questions.md` (Q1, Q2).

```yaml
rules:
  - id: BR1.1
    statement: O valor do retrato é o total do bloco PAPER da conta, pelo mesmo cálculo do painel (realizado mais não realizado menos taxas, ledger PAPER inteiro, com bots excluídos), reaproveitado e nunca copiado.
    category: calculation
    applies_to: PnlSnapshot.amount
    trigger: cada tentativa da passada para uma conta
    logic: SE o total do bloco PAPER da conta no instante da tentativa é conhecido ENTÃO o valor é esse total exato em US$
    violation: um valor diferente do total do painel no mesmo instante reprova o teste de igualdade
    source: FR1.1, NFR2
  - id: BR1.2
    statement: A hora hh ganha o primeiro valor conhecido calculado entre hh:00 e hh:15 UTC; a passada tenta em hh:00, hh:05, hh:10 e hh:15 só para as contas ainda sem retrato da hora.
    category: policy
    applies_to: PnlSnapshot
    trigger: passada a cada 5 min
    logic: SE é entre hh:00 e hh:15 E a conta não tem retrato da hora hh E o total é conhecido ENTÃO grava KNOWN com recordedAt da tentativa
    violation: nenhum retrato é gravado fora da janela
    source: FR1.2, AC1.2.1
  - id: BR1.3
    statement: Se até a tentativa de hh:15 o total continuar desconhecido, a hora é gravada UNKNOWN com motivo PRICE_UNKNOWN; nunca soma parcial nem zero.
    category: policy
    applies_to: PnlSnapshot
    trigger: tentativa de hh:15
    logic: SE é a tentativa de hh:15 E o total é desconhecido ENTÃO grava UNKNOWN(PRICE_UNKNOWN)
    violation: um zero ou uma soma parcial reprova o teste
    source: FR1.2, AC1.2.1, NFR7
  - id: BR1.4
    statement: Há um retrato só por conta e hora; repetir a passada, reiniciar ou rodar em duas instâncias nunca grava um segundo nem troca o gravado.
    category: constraint
    applies_to: PnlSnapshot
    trigger: gravação
    logic: SE já existe retrato para (conta, hora) ENTÃO a gravação não faz nada
    violation: a chave única recusa; a passada conta como já gravada, sem erro
    source: FR1.4, AC4.1.1, NFR7
  - id: BR1.5
    statement: Ganha retrato toda conta não anonimizada que tem ou já teve bot PAPER, inclusive excluído; a conta que nunca teve bot PAPER e a anonimizada não ganham.
    category: policy
    applies_to: passada de retratos
    trigger: início da passada
    logic: as contas vêm de BotDirectory.accountsWithPaperBots, que já exclui as anonimizadas
    violation: retrato de conta sem bot PAPER ou anonimizada reprova o teste
    source: FR1.3, AC1.2.3, AC4.1.2
  - id: BR1.6
    statement: Um bot excluído ou parado sem posição aberta entra pelo resultado final que deixou no ledger e não precisa de preço; uma posição aberta precisa de preço com no máximo 5 min em qualquer estado do bot.
    category: calculation
    applies_to: PnlSnapshot.amount
    trigger: cálculo do total
    logic: segue BR1.1; a falta de preço de uma posição aberta torna o total desconhecido
    violation: hora UNKNOWN causada por bot excluído sem posição reprova o teste
    source: FR1.3, AC1.2.2
  - id: BR1.7
    statement: O retrato soma só o ledger PAPER; nada do REAL entra na série, na rota nem no gráfico.
    category: constraint
    applies_to: PaperPnlHistory
    trigger: sempre
    logic: os tipos são só PAPER nas listas fechadas do NeverSumModesArchitectureTest
    violation: o ArchUnit reprova o build
    source: FR1.5, AC1.1.4, NFR3
  - id: BR2.1
    statement: A rota da série usa só a conta do token de acesso; não existe parâmetro de conta, e a série de outra conta nunca é devolvida.
    category: authorization
    applies_to: GET /api/v1/pnl/paper/history
    trigger: cada leitura
    logic: tenantId e userId vêm do contexto de autenticação
    violation: o teste negativo de isolamento reprova
    source: NFR4, AC1.4.1, AC1.4.2
  - id: BR2.2
    statement: "O período define os baldes: 1D é 24 horas, 7D é 168 horas e 30D é 180 blocos de 4 h alinhados em 00, 04, 08, 12, 16 e 20 h UTC; período fora disso é 400 VALIDATION_FAILED."
    category: validation
    applies_to: PnlSeries
    trigger: leitura
    logic: SE o período não é 1D, 7D ou 30D ENTÃO 400
    violation: 400 com Problem
    source: FR1.7, AC1.1.1, AC1.1.2
  - id: BR2.3
    statement: Uma hora hh só entra na série a partir de hh:20 UTC; antes disso a série termina na hora anterior, e uma hora lida nunca muda depois.
    category: policy
    applies_to: PnlSeries
    trigger: leitura
    logic: a última hora fechada é a maior hh com hh + 20 min ≤ agora
    violation: uma hora vista UNKNOWN e depois KNOWN reprova o teste
    source: FR1.7, FR1.11, AC1.1.5, ADR-007
  - id: BR2.4
    statement: Uma hora fechada sem retrato é UNKNOWN com motivo NOT_RECORDED; nada é preenchido nem interpolado.
    category: calculation
    applies_to: SeriesPoint
    trigger: leitura
    logic: SE não há retrato para a hora E a hora é posterior ao primeiro retrato ENTÃO UNKNOWN(NOT_RECORDED)
    violation: reprova o teste
    source: FR1.8, AC1.2.4, AC4.1.4
  - id: BR2.5
    statement: As horas anteriores ao primeiro retrato da conta são UNKNOWN com motivo BEFORE_HISTORY, e a resposta traz firstSnapshotAt quando existe retrato.
    category: calculation
    applies_to: SeriesPoint, PnlSeries.firstSnapshotAt
    trigger: leitura
    logic: SE a hora é anterior ao primeiro retrato ENTÃO UNKNOWN(BEFORE_HISTORY)
    violation: reprova o teste
    source: FR1.10, AC1.2.6
  - id: BR2.6
    statement: No 30D, o bloco de 4 h é KNOWN só se todas as horas fechadas dele forem KNOWN e vale o valor da última; senão é UNKNOWN com o motivo da primeira hora UNKNOWN; o bloco corrente usa só as horas fechadas.
    category: calculation
    applies_to: SeriesPoint (30D)
    trigger: leitura
    logic: 06:20 UTC usa 04, 05 e 06 h; 06:10 UTC usa 04 e 05 h
    violation: reprova o teste
    source: FR1.9, AC1.1.2, AC1.2.5
  - id: BR2.7
    statement: A resposta diz hasPaperBot; falso só quando a conta nunca teve bot PAPER.
    category: calculation
    applies_to: PnlSeries.hasPaperBot
    trigger: leitura
    logic: hasPaperBot é verdadeiro quando a conta tem ou teve bot PAPER, inclusive excluído
    violation: reprova o teste
    source: FR1.3, AC1.3.4
  - id: BR2.8
    statement: Os valores trafegam como decimal exato em texto, em US$, sem arredondar e sem ponto flutuante.
    category: constraint
    applies_to: C1
    trigger: sempre
    logic: o valor do retrato é devolvido sem conversão
    violation: o ArchUnit sem double e float e o teste de contrato reprovam
    source: NFR2, AC1.1.3
  - id: BR3.1
    statement: A limpeza apaga em lotes os retratos com mais de 31 dias, dentro da passada.
    category: policy
    applies_to: PnlSnapshot
    trigger: cada passada, depois da gravação
    logic: apaga hourStart < agora − 31 dias, em lotes com uma transação por lote
    violation: retrato de 31 dias e 1 hora presente, ou de 30 dias e 23 horas apagado, reprova o teste
    source: FR1.6, AC4.1.3, NFR5
  - id: BR3.2
    statement: Cada conta é gravada numa transação curta; a falha de uma conta não impede as outras, e a hora dela fica sem retrato.
    category: policy
    applies_to: passada de retratos
    trigger: falha numa conta
    logic: registra a falha e segue; a hora sem retrato é lida como NOT_RECORDED depois de hh:20
    violation: reprova o teste
    source: NFR7, AC4.1.4
  - id: BR3.3
    statement: Uma passada com 1 000 contas termina em menos de 5 min, medida no cenário de carga.
    category: constraint
    applies_to: passada de retratos
    trigger: cenário de carga
    logic: a duração da passada entra no relatório do cenário
    violation: duração acima de 5 min aparece no relatório e na métrica
    source: NFR7, AC4.1.5, AC4.3.2
  - id: BR3.4
    statement: Um único método agendado (ChartSeriesScheduler, em shared.scheduling) chama as passadas registradas como SeriesPass, cada uma com o próprio ShedLock; a falha de uma não impede a outra.
    category: policy
    applies_to: ChartSeriesScheduler
    trigger: a cada 5 min no worker
    logic: o pool do worker sobe de 31 para 32 (MIN_WORKER_SCHEDULER_POOL) e o de conexões de 39 para 40 (MIN_WORKER_POOL)
    violation: a RuntimeSettingsGuard e o teste de contagem reprovam; o ArchUnit reprova shared.scheduling que importe um módulo
    source: NFR7, ADR-003, C5
  - id: BR3.5
    statement: Cada passada publica as execuções por resultado, a duração, os pontos gravados por KNOWN e UNKNOWN e as linhas apagadas, e registra cada falha no log sem dado pessoal.
    category: policy
    applies_to: passada de retratos
    trigger: fim de cada passada
    logic: os números saem do PassOutcome
    violation: reprova o teste
    source: NFR8, AC4.2.1, AC4.2.2
  - id: BR3.6
    statement: O volume fica em até 744 retratos por conta, sem recurso AWS novo.
    category: constraint
    applies_to: PnlSnapshot
    trigger: sempre
    logic: 31 dias × 24 horas, garantido pela limpeza de BR3.1
    violation: reprova o teste de volume
    source: NFR5, AC4.1.6
  - id: BR4.1
    statement: O retrato guarda só o identificador interno da conta, a hora, o status, o valor, o motivo e o instante da gravação; nenhuma coluna de dado pessoal.
    category: constraint
    applies_to: PnlSnapshot
    trigger: sempre
    logic: um teste confere as colunas da tabela
    violation: reprova o teste
    source: NFR13, AC4.4.1
  - id: BR4.2
    statement: Na anonimização e no pedido de exclusão (atendido pela anonimização), os retratos já gravados ficam sem vínculo com a pessoa, a passada para de gravar retratos novos para a conta e a limpeza apaga os que sobraram.
    category: policy
    applies_to: PnlSnapshot
    trigger: anonimização
    logic: a conta anonimizada sai de accountsWithPaperBots (BR1.5)
    violation: retrato novo depois da anonimização reprova o teste
    source: NFR13, AC4.4.2, ADR-004
  - id: BR4.3
    statement: Os retratos entram na linha PAPER_HISTORY do catálogo de retenção com a limpeza de 31 dias; o texto da política não muda e o teste de conformidade continua verde.
    category: policy
    applies_to: PrivacyRetention
    trigger: build
    logic: a conformidade aceita a limpeza declarada sob PAPER_HISTORY com prazo menor que "Enquanto a conta existir"
    violation: o teste de conformidade reprova
    source: NFR13, AC4.4.3, ADR-004
  - id: BR4.4
    statement: A consulta das contas com bot PAPER roda fora do tenant, devolve só identificadores, pagina por cursor e só o PaperPnlHistory a chama.
    category: authorization
    applies_to: BotDirectory.accountsWithPaperBots
    trigger: passada
    logic: restrita por ArchUnit, como o ownedByAnotherTenant; segunda exceção autorizada pelo fundador
    violation: o ArchUnit reprova
    source: NFR4, C8
  - id: BR5.1
    statement: O cartão abre no 1D com os botões 1D, 7D e 30D; trocar de período descarta a resposta antiga e só a última conta.
    category: policy
    applies_to: DashboardPnlChart
    trigger: abertura e clique nos botões
    logic: cada leitura leva o período; resposta de período antigo é ignorada
    violation: reprova o teste Jest
    source: FR1.12, AC1.1.1, AC1.1.2
  - id: BR5.2
    statement: "O cartão mostra um estado só: ready (dois ou mais pontos KNOWN), partial (trecho inicial BEFORE_HISTORY), gap (UNKNOWN no meio, com a legenda \"horas sem dado no período\"), vazio com bot PAPER (\"Ainda não há histórico. O primeiro ponto aparece em até 1 hora.\"), vazio sem bot PAPER (\"Crie um bot PAPER para ver a evolução do seu resultado.\"), carregando (\"Carregando o gráfico…\") ou erro (CardError)."
    category: policy
    applies_to: DashboardPnlChart
    trigger: cada resposta
    logic: hasPaperBot falso dá o vazio sem bot; firstSnapshotAt ausente com hasPaperBot verdadeiro dá o vazio com bot
    violation: reprova o teste Jest
    source: FR1.12, FR4.1, FR4.3, AC1.2.6, AC1.3.1, AC1.3.2, AC1.3.4
  - id: BR5.3
    statement: Um erro na leitura fica dentro do cartão e nunca derruba o painel nem os outros cartões.
    category: policy
    applies_to: DashboardPnlChart
    trigger: falha da leitura
    logic: o erro do cartão usa o CardError do painel
    violation: reprova o teste Jest
    source: FR1.13, AC1.3.3
  - id: BR5.4
    statement: Com a tela aberta, o cartão relê a série só no primeiro instante depois de cada hh:20, além da abertura e da troca de período.
    category: policy
    applies_to: DashboardPnlChart
    trigger: relógio do navegador
    logic: agenda uma leitura para o próximo hh:20 e reagenda depois dela
    violation: reprova o teste Jest com relógio falso
    source: FR1.11, Q1
  - id: BR5.5
    statement: O nome acessível traz o período e a direção; a direção compara o primeiro e o último ponto KNOWN, sem limite percentual ("em alta", "em baixa", "estável"); com menos de dois pontos KNOWN termina em "sem dados suficientes"; com UNKNOWN no meio acrescenta ", com horas sem dado".
    category: calculation
    applies_to: LineChart do cartão
    trigger: cada resposta
    logic: comparação de decimais exatos em texto
    violation: reprova o teste Jest
    source: NFR9, AC1.5.1
  - id: BR5.6
    statement: Os botões de período ficam em role group com o rótulo "Período", usam aria-pressed e funcionam por Tab, Enter e Espaço.
    category: policy
    applies_to: PeriodToggle
    trigger: sempre
    logic: botões nativos
    violation: reprova o teste Jest e o spec
    source: NFR9, AC1.5.2
  - id: BR5.7
    statement: O gráfico é SVG do próprio app com as cores do tema nos dois temas (linha --primary, zero tracejado --muted-foreground só quando o período cruza ou encosta no zero, grade --divider decorativa, lacuna --unknown), sem style, sem pacote novo e sem texto próprio.
    category: constraint
    applies_to: ChartKit
    trigger: sempre
    logic: o contraste de 4,5:1 no texto e de 3:1 na linha, na linha do zero e no anel é conferido nos dois temas
    violation: o ESLint, o real-lint e os testes de contraste reprovam
    source: FR4.4, NFR9, NFR11, AC1.1.6, AC1.5.3
  - id: BR5.8
    statement: Em 360 px o gráfico ocupa a largura do cartão e a página não rola para o lado; no painel aberto não há violação de CSP.
    category: constraint
    applies_to: DashboardPnlChart
    trigger: sempre
    logic: altura h-40 abaixo de 640 px e 4 rótulos no eixo
    violation: o spec da fatia reprova
    source: NFR10, NFR11, AC1.5.4, AC1.5.5
  - id: BR5.9
    statement: Os rótulos do eixo X ficam no fuso do usuário e contam para trás a partir do último ponto, assim como o "histórico desde HH:mm" no 1D e "histórico desde dd/mm" no 7D e no 30D.
    category: calculation
    applies_to: LineChart do cartão
    trigger: cada resposta
    logic: 1D um a cada 4 h, 7D um por dia, 30D um a cada 5 dias; 4 rótulos abaixo de 640 px
    violation: reprova o teste Jest
    source: FR4.2, AC1.2.6
  - id: BR6.1
    statement: Só no perfil de teste, um seeder grava na subida retratos das últimas 24 horas fechadas para a conta do smoke, com uma hora UNKNOWN no meio, para o spec da fatia.
    category: policy
    applies_to: seeder de teste
    trigger: subida no perfil test
    logic: grava só se a conta do smoke não tem retrato daquelas horas; nunca roda fora do perfil test
    violation: o teste do seeder e o ArchUnit dos perfis reprovam
    source: Q2, AC1.5.5
  - id: BR6.2
    statement: O cenário de carga mede a rota da série com 20 pessoas (p95 até 1 s, contêiner abaixo de 900 MB) e a passada com 1 000 contas, e registra GC e heap; o trecho do load-test.yml sai pronto para o fundador.
    category: policy
    applies_to: ChartsLoadScenario
    trigger: run manual do load-test
    logic: as metas viram asserções do cenário
    violation: o cenário falha acima das metas
    source: FR5.1, NFR1, AC4.3.1, AC4.3.2, AC4.3.3
```

## Resumo

| Grupo | Regras | Assunto |
|---|---|---|
| BR1 | BR1.1 a BR1.7 | Valor e gravação do retrato |
| BR2 | BR2.1 a BR2.8 | Leitura da série |
| BR3 | BR3.1 a BR3.6 | Limpeza, passada, agendador, métricas e volume |
| BR4 | BR4.1 a BR4.4 | Dados pessoais, retenção e consulta fora do tenant |
| BR5 | BR5.1 a BR5.9 | Cartão do painel e kit de gráficos |
| BR6 | BR6.1 a BR6.2 | Seeder de teste e cenário de carga |

O teste vem antes do código em BR1.1 a BR1.6, BR2.3 a BR2.6, BR3.1 e BR4.2 (practices Q1). As demais regras têm teste logo depois da camada.
