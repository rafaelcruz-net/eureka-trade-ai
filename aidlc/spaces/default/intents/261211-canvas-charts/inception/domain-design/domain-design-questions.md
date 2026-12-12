# Desenho de domínio — Gráficos do canvas — Perguntas

Base:
- `inception/requirements-analysis/requirements.md`;
- `inception/user-stories/stories.md`;
- a base de conhecimento do código (`architecture.md`, `component-inventory.md`) e `inception/reverse-engineering/developer-scan.md`;
- `team-practices.md`;
- o código: os módulos `pnl` (`PaperModeBlockReader`, `EquityMarkingJob`), `marketdata` (`MarketDataQuery`, `MarketHistoryCleanup`) e `scanner` (`ScannerController`, `AssessmentController`), o `RetentionCatalog` do `privacy` e o `application-worker.yml`.

Fatos que já valem:
- o backend é um monólito por módulos, e um módulo só fala com outro pela interface pública ou por evento, verificado por ArchUnit;
- o `marketdata` não tem rota web; as rotas do scanner ficam em `scanner/web`;
- o processo `worker` roda as rotinas de fundo, com o pool do agendamento contado pela `RuntimeSettingsGuard`.

## Q1. Onde fica a série do P&L PAPER?

A. Um componente novo dentro do módulo `pnl`, com o job, a tabela de retratos e a leitura do gráfico. Ele reaproveita o cálculo do total do bloco PAPER (`PnlQueryService`) e lê o ledger só pelo `LedgerReadModel`. A rota fica em `pnl/web`, e os tipos entram nas listas fechadas do `NeverSumModesArchitectureTest` como tipos só PAPER (recomendada: o total já mora no `pnl`, e copiar o cálculo para outro módulo quebraria o "reaproveitado, nunca copiado")
B. Um módulo novo `charts`, que pede o total ao `pnl` pela interface pública
X. Other (please specify)

[Answer]: A

## Q2. Onde ficam o preço horário, a variação de 24 h e a tendência?

A. No módulo `marketdata`, que já guarda as amostras: um componente novo com o job do preço horário, a limpeza de 7 dias e as leituras de série, da variação e da tendência, expostos pela interface pública. O `scanner` usa essa interface e serve as três rotas do convidado: a variação na lista, a leitura da tendência e a série de preço do detalhe (recomendada: o dado fica onde é coletado, e as rotas ficam onde o convidado já lê o scanner)
B. Tudo no `scanner`, lendo as tabelas do `marketdata`
X. Other (please specify)

[Answer]: A

## Q3. Onde rodam os dois jobs novos?

A. No processo `worker`, junto da coleta de mercado. O pool sobe de 31 para 33, um por job novo, com a `RuntimeSettingsGuard` e o teste de contagem ajustados. As limpezas entram nesses mesmos jobs, como lotes depois da gravação, para não somar threads (recomendada: a API fica só com as rotas, e o `worker` já é o lugar das rotinas de fundo)
B. Na API, como o `EquityMarkingJob` de hoje
X. Other (please specify)

[Answer]: A

## Q4. Os retratos mudam a política de privacidade?

Os retratos são dado da conta. A linha "Bots e histórico de operações PAPER" (`PAPER_HISTORY`) da tabela de retenção diz "Executar a simulação e mostrar resultados", com o prazo "Enquanto a conta existir" e "Manter sem vínculo com você depois da anonimização". Os retratos ficam 31 dias, ou seja, menos que esse prazo, e servem para mostrar resultados.

A. Não mudam: os retratos entram na linha `PAPER_HISTORY` como um resultado derivado do histórico PAPER, guardado por menos tempo que o prazo da linha. O texto da política fica igual, sem versão nova dos termos e sem novo aceite. O teste de conformidade do catálogo passa a aceitar essa limpeza dentro da linha (recomendada)
B. Mudam: uma linha nova na tabela, com versão nova da política e novo aceite de todos antes de qualquer rota
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a série do P&L PAPER é um componente novo no módulo `pnl`, que reaproveita o cálculo do total PAPER e lê o ledger só pelo `LedgerReadModel`. A rota fica em `pnl/web`, e os tipos entram nas listas fechadas como só PAPER.
- Q2: o preço horário, a variação de 24 h e a tendência ficam num componente novo do `marketdata`, expostos pela interface pública. O `scanner` serve as três rotas do convidado.
- Q3: os dois jobs rodam no `worker`, com o pool de 31 para 33. As limpezas rodam dentro dos mesmos jobs.
- Q4: os retratos entram na linha `PAPER_HISTORY`, sem mudar o texto da política, sem versão nova dos termos e sem novo aceite. O teste de conformidade aceita essa limpeza dentro da linha.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
