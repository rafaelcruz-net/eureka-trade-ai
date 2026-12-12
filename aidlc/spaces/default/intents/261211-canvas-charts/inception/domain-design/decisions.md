# Decisões de arquitetura — Gráficos do canvas

Base:
- `components.md`;
- `domain-design-questions.md` (Q1 a Q4);
- `inception/requirements-analysis/requirements.md`, com as revisões (achados menores levados para cá);
- `inception/refined-mockups/interaction-spec.md`;
- `team-practices.md`;
- a base de conhecimento do código.

## ADR-001: A série do P&L PAPER fica no módulo `pnl`

- **Context:**
  - o valor de cada retrato precisa ser o mesmo total do bloco PAPER do painel (FR1.1);
  - esse cálculo mora no `pnl` (`PnlQueryService`, `PaperModeBlockReader`) e é "reaproveitado, nunca copiado";
  - as regras ArchUnit do `pnl` fecham as listas de tipos PAPER, REAL e neutros, e só `pnl.modeview` vê os dois modos.
- **Decision:**
  - um componente novo, `PaperPnlHistory`, dentro do `pnl`, com o job, a tabela de retratos, a leitura e a rota em `pnl/web`;
  - os tipos novos entram nas listas fechadas do `NeverSumModesArchitectureTest` como só PAPER, fora do `modeview`;
  - o `PnlTotals` ganha uma entrada para o cálculo rodar numa tarefa de fundo, com conta e instante dados e a validação de tenant das tarefas de fundo [Q1].
- **Consequences:**
  - o retrato e o painel nunca divergem de regra;
  - a separação PAPER e REAL continua verificada pelas regras de hoje;
  - o `pnl` cresce um pouco;
  - o custo de calcular o total de cada conta uma vez por hora é medido no cenário de carga (AC4.1.5).
- **Alternatives Rejected:**
  - **Um módulo `charts` pedindo o total ao `pnl`:** mais uma interface pública e mais uma fronteira para algo que só o `pnl` faz.
  - **Ler o `equity_peak`:** é patrimônio, e não o resultado que o painel mostra (premissa A-01 substituída).

## ADR-002: O preço horário e as derivações ficam no `marketdata`, e as rotas no `scanner`

- **Context:**
  - as amostras de 5 min e a lista do scanner moram no `marketdata`, que não tem rota web;
  - o convidado lê o scanner pelas rotas de `scanner/web`;
  - um módulo só fala com outro pela interface pública.
- **Decision:**
  - um componente novo, `MarketPriceHistory`, no `marketdata`, com o job do preço horário, a limpeza de 7 dias e as leituras da variação, da tendência e da série, expostas pela interface pública;
  - o `ScannerApi` usa essa interface e serve a variação na lista, a leitura da tendência e a série de preço [Q2].
- **Consequences:**
  - as regras de preço ficam junto do dado e testáveis sem a web;
  - o `scanner` não conhece as tabelas do `marketdata`;
  - a interface pública do `marketdata` ganha métodos novos, que entram nos contratos de esquema compartilhado do monólito.
- **Alternatives Rejected:**
  - **Tudo no `scanner`:** obrigaria o `scanner` a ler as tabelas de outro módulo.
  - **Um módulo novo de séries de preço:** separaria a derivação da amostra sem ganho.

## ADR-003: Os dois jobs novos rodam no `worker`, numa só thread, com as limpezas dentro deles

- **Context:**
  - o `worker` roda as rotinas de fundo, e o pool do agendamento é contado pela `RuntimeSettingsGuard`: de 31 a 33 (`MIN_WORKER_SCHEDULER_POOL` e `MAX_WORKER_SCHEDULER_POOL`);
  - o padrão é 31, e com o REAL ligado é 32, uma a mais para a troca gravada;
  - o pool de conexões do `worker` tem mínimo de 39 (`MIN_WORKER_POOL`), contando 31 métodos agendados;
  - a API serve o convidado, e as rotas novas já pesam no portão de carga.
- **Decision:**
  - um único método agendado novo, o `ChartSeriesScheduler`, roda no `worker` a cada 5 min;
  - em sequência, ele chama a passada do `PaperPnlHistory` e a do `MarketPriceHistory`, pelas interfaces públicas, cada uma com o próprio ShedLock;
  - cada passada termina em menos de 5 min com 1 000 contas, e a falha de uma não impede a outra;
  - as limpezas rodam dentro das passadas, em lotes;
  - o pool do agendamento sobe uma thread: de 31 para 32 no padrão e de 32 para 33 com o REAL, dentro do teto;
  - `MIN_WORKER_SCHEDULER_POOL` vai de 31 para 32, e o teste de contagem é ajustado;
  - o pool de conexões sobe uma conexão: `MIN_WORKER_POOL` vai de 39 para 40 [Q3; revisão do desenho de domínio].
- **Consequences:**
  - a API não ganha thread, e o `worker` ganha uma só;
  - a janela das novas tentativas do retrato, de `hh:00` a `hh:15`, vira passadas curtas a cada 5 min, sem prender a thread;
  - o preço horário é gravado na primeira passada a partir de `hh+1:05`;
  - o teto de 33 fica todo ocupado com o REAL ligado, então uma rotina futura no `worker` vai exigir rever o teto;
  - o registro em `tenancy/route-registry.yml` segue o padrão das tarefas de fundo.
- **Alternatives Rejected:**
  - **Os jobs na API:** competem com as rotas do convidado.
  - **Um método agendado por job:** levaria o pool a 34 com o REAL, acima do teto, e exigiria mexer no teto e no pool de conexões em 2.
  - **Limpezas em jobs separados:** mais threads, sem ganho.

## ADR-004: Os retratos entram na linha `PAPER_HISTORY`, sem versão nova da política

- **Context:**
  - a linha `PAPER_HISTORY` cobre "Bots e histórico de operações PAPER", para "Executar a simulação e mostrar resultados";
  - o prazo dessa linha é "Enquanto a conta existir", e depois da anonimização o dado fica sem vínculo;
  - os retratos são um resultado derivado desse histórico, guardado só 31 dias, sem dado pessoal;
  - uma versão nova da política exigiria novo aceite de todos antes de qualquer rota.
- **Decision:**
  - os retratos entram na linha `PAPER_HISTORY`, e o texto da política não muda;
  - não há versão nova dos termos;
  - a conformidade do catálogo passa a aceitar a limpeza de 31 dias declarada sob essa linha;
  - resultado na anonimização:
    - os retratos já gravados ficam, presos só ao identificador interno da conta, que depois da anonimização não leva a nenhuma pessoa, como o histórico PAPER ("Manter sem vínculo com você depois da anonimização");
    - a passada deixa de gravar retratos novos para a conta anonimizada;
    - a limpeza de 31 dias apaga os que sobraram.
  - resultado no pedido de exclusão (`DELETION`): é atendido pela anonimização, então o resultado é o mesmo.
  - assim, a anonimização e a exclusão alcançam os retratos, como pede o C-19.
  - os testes conferem os três pontos:
    - depois da anonimização, nenhum retrato novo é gravado para a conta;
    - os retratos que ficam não têm dado pessoal;
    - o teste de anonimização de hoje continua verde [Q4; decisão do fundador].
- **Consequences:**
  - nenhum convidado precisa aceitar de novo;
  - o retrato nunca fica mais tempo que o prazo da linha;
  - a regra do teste de conformidade muda e precisa de teste próprio.
- **Alternatives Rejected:**
  - **Uma linha nova com versão nova da política:** o novo aceite de todos e uma mudança jurídica, para um dado que a linha atual já descreve.

## ADR-005: Os gráficos são SVG próprio do `apps/web`, num kit fora de `components/ui`

- **Context:**
  - a lista de dependências é fechada, a CSP é estrita e o ESLint proíbe `style`;
  - os componentes de `components/ui` não podem ter texto próprio;
  - os três gráficos têm as mesmas regras de lacuna, cor e acessibilidade.
- **Decision:**
  - o `ChartKit` tem `LineChart`, `PeriodToggle` e `Sparkline`, em SVG desenhado no app, com classes do Tailwind e cores do tema;
  - todo texto chega por propriedade;
  - o kit fica fora de `components/ui`, e o valor decimal nunca vira número para dinheiro.
- **Consequences:**
  - nenhum pacote novo e nenhuma mudança na CSP;
  - as regras de desenho são testadas uma vez, no kit;
  - o código de desenho é nosso para manter.
- **Alternatives Rejected:**
  - **Uma biblioteca de gráficos:** exigiria decisão do fundador para entrar na lista fechada, e as conhecidas usam estilo inline ou `<style>` sem nonce.

## ADR-006: A tendência vem numa leitura separada, com 24 pontos por hora

- **Context:**
  - a página do scanner tem até 100 tokens;
  - 288 pontos de 5 min por token deixariam a lista 28 800 pontos maior;
  - a lista atualiza a cada 15 s, e o portão de carga pede p95 de no máximo 1 s.
- **Decision:**
  - a variação de 24 h vem na lista;
  - a tendência vem numa leitura separada dos tokens da página visível, com até 24 pontos por token, uma por hora;
  - a tendência é relida na troca de página, de filtro e de ordem e a cada 5 min, e não a cada 15 s.
- **Consequences:**
  - a lista não cresce, e uma falha da tendência não a derruba;
  - a resolução por hora vai para a lista de diferenças do fundador.
- **Alternatives Rejected:**
  - **A série inteira de 5 min na lista:** resposta grande demais a cada 15 s.
  - **A tendência só na abertura da página:** ficaria velha.

## ADR-007: Uma hora do P&L fica legível a partir de `hh:20`

- **Context:**
  - a última passada do retrato começa em `hh:15` e pode levar até 5 min para 1 000 contas;
  - uma leitura entre `hh:15` e o fim dessa passada poderia ver `UNKNOWN` e depois `KNOWN`, contra o NFR7.
  - este ponto foi levado da revisão dos requisitos para o desenho de domínio.
- **Decision:**
  - a leitura considera fechada a hora `hh` a partir de `hh:20` UTC, ou seja, o fim da janela de gravação mais o limite de 5 min da passada;
  - entre `hh:00` e `hh:20`, o 1D termina na hora anterior.
  - isso ajusta o "a partir de `hh:15`" do FR1.7 e de AC1.1.5 sem mudar o sentido deles: uma hora lida nunca muda.
- **Consequences:**
  - o último ponto pode ficar até 1 h e 20 min atrás do instante da leitura;
  - os critérios de AC1.1.5 passam a usar `hh:20`;
  - se uma passada passar de 5 min, a métrica de duração mostra, e a hora ainda não lida continua `UNKNOWN`.
- **Alternatives Rejected:**
  - **Fechar em `hh:15`:** é a janela da troca de `UNKNOWN` para `KNOWN`.
  - **Marcar a hora como "pendente" na tela:** seria um estado novo, sem prancheta.

## Assumptions & Open Questions

- [assumption] A duração da passada do job no cenário de carga, o outro achado menor da revisão dos requisitos, já está em AC4.3.2 e no `ChartsLoadScenario`.
