# Plano de código — U3 `u3-real-screens`

## Summary

- Builds: as telas do REAL do convidado (visão geral, ativação, depósito e saque, modo e ordens, W15, W16, W18 a W20) no visual do canvas, com o estado das ordens no selo de seis variantes e a cor de alta e baixa no P&L REAL
- Touches: `apps/web/src/features/real/` (telas, componentes, `real-classes.ts`, `money.ts`), `components/ui/badge.tsx` (saem os sinônimos `state`, `simulated` e `unknown`) e a guarda `features/badge-variants.test.ts`; nada em `app/real/`, no `apps/admin`, no tema, na moldura nem na configuração
- Tests: cerca de 25 testes Jest novos ou ajustados (o selo das ordens, a função de sinal do `money.ts`, o visual das telas em `real-look.test.tsx`, a guarda e o teste do selo do kit); nenhum spec de ponta a ponta muda

Base:
- `construction/u3-real-screens/functional-design/`: `functional-spec.md`, `rules.md` (BR1.1 a BR6.1) e `frontend-components.md`;
- `construction/u3-real-screens/nfr-requirements/` e `nfr-design/`, com as revisões;
- `inception/contract-design/contract-summary.md`;
- `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md` (US3.1);
- `inception/requirements-analysis/requirements.md`.

A metodologia é a do contrato de testes abaixo (`custom`). As telas ficam nas "demais camadas" (interface), então cada camada é implementada e, em seguida, testada. A função de sinal do `money.ts` decide a cor do P&L REAL, que está no núcleo financeiro, então os testes dela são escritos antes do código (Step 2).

## Regras do trabalho

- **Testes:** os specs de ponta a ponta não mudam. Um teste Jest só é ajustado quando a marcação que ele lê muda, e o ajuste confere o mesmo comportamento. Cada ajuste entra no `code-summary.md`.
- **O que os specs leem:** ficam iguais os textos, os `data-testid`, os `id`, os papéis, os rótulos e a estrutura lidos pelos specs. Isso inclui:
  - o h1 de cada tela e o `real-badge`;
  - "Passo N de 3" e os h2 da ativação;
  - as abas com `tablist`, `tab` e `tabpanel`;
  - a tabela com `tbody`, `tr`, `td` e `columnheader`;
  - os símbolos e textos do `OrderStateBadge`.
- **O que não muda:**
  - nenhum pacote novo, nenhum `style=` e nenhuma cor fora do tema;
  - o `theme.css`, a moldura, o `middleware.ts`, o `layout.tsx`, o `jest.config.ts`, o `eslint.config.mjs` e `app/real/` ficam como estão;
  - do kit, só o `badge.tsx` muda, e só para perder os sinônimos.
- **Fronteira com a U2:** as telas do REAL não usam as constantes que a U2 pôs no `screen-classes.ts`.
- **Sem `bigint` fora do `money.ts`:** nenhum `bigint` fora de `features/real/money.ts` e nenhum `localStorage` nas pastas do REAL.
- **Saque:** as condições de exibição e de `disabled` dos botões de saque não mudam.
- **Commits:** vão para `main`, em inglês, com o prefixo do tipo e `u3-real-screens`, só quando o fundador pedir.

## Passos

### Step 1 — Conferir o executor de testes
- [x] Rodar o comando da Unit (`unit-test-instructions.md`) antes de mudar código, para ter a linha de base, e registrar o resultado no `code-summary.md`.

### Step 2 — Sinal do P&L REAL no `money.ts`, testes antes do código (US3.1; BR3.1, BR3.2)
- [x] `money.test.ts`: primeiro os casos de `signOfLamports(lamports: bigint)`: positivo → `gain`, negativo → `loss`, zero → `zero`. Os casos de `lamportsSign(texto)` de hoje continuam e passam por ela.
- [x] `money.ts`: `signOfLamports` com a comparação com `0n`; `lamportsSign(texto)` passa a ser `signOfLamports(toBaseUnits(texto))`. A `solSign` de `features/pnl/money-format.ts` não muda.

### Step 3 — Selo do estado da ordem e saída dos sinônimos, num só commit (US3.1; BR1.1, BR1.2, BR1.4)
- [x] `features/real/components/OrderStateBadge.tsx`:
  - exporta o mapa `Record<OrderState, BadgeVariant>`, com `OrderState` como a união dos oito estados: `CONFIRMED` → `success`; `FAILED` → `error`; `AMBIGUOUS`, `PROPOSED`, `QUOTED`, `SIGNED` e `SENT` → `warning`; `CANCELLED` → `neutral`;
  - a propriedade `state` continua `string`, e um valor fora do mapa vai para `neutral` com o código cru;
  - o símbolo `aria-hidden`, o texto, o valor reservado do `AMBIGUOUS`, o `whitespace-normal` e o `testId` ficam como hoje.
- [x] `components/ui/badge.tsx`: saem `state`, `simulated` e `unknown` do cva; o `defaultVariants` continua `neutral`.
- [x] `components/ui/badge-alert.test.tsx`: sai o caso dos sinônimos, e os demais ficam.
- [x] `features/badge-variants.test.ts`: a lista de pastas ganha `features/real`.
- [x] `OrderStateBadge.test.tsx` (novo):
  - um caso por estado, com a classe do par do selo, o símbolo e o texto;
  - um estado fora do mapa em `neutral`;
  - o valor reservado só no `AMBIGUOUS`;
  - o `testId` repassado;
  - as chaves do mapa iguais às de `realMessages.orderStates`.

### Step 4 — Classes do REAL (US3.1; BR2.1, BR2.2, BR2.4, BR2.5)
- [x] `features/real/components/real-classes.ts`:
  - `realCardClasses` mantém `border-l-4 border-l-real`;
  - entram as classes do cartão de opção do modo (borda e fundo de destaque do tema no escolhido, pelo `:has(:checked)` do rádio nativo), do trilho segmentado das abas e do valor em JetBrains Mono (`font-mono tabular-nums`);
  - todas usam só variáveis do tema.

### Step 5 — Visão geral e P&L REAL (US3.1; BR2.1, BR2.2, BR3.1, BR3.2)
- [x] W15 `OverviewScreen`:
  - cartões de `WebReal`, com o saldo total e a grade das quatro partes (`realGridClasses`) e os cartões do modo e do teto;
  - valores e endereço em `font-mono`;
  - os test ids, os textos e os botões de hoje.
- [x] `RealPnlCard`:
  - realizado e não realizado em `text-gain` ou `text-loss` pelo `signOfLamports`, com a cor normal no zero e no `unknown`;
  - `font-mono` nos valores;
  - sem seta, com o texto de hoje.
- [x] Testes: em `real-look.test.tsx`, casos novos para a cor do P&L pelo sinal (ganho, perda, zero, `unknown`) e para o `font-mono` dos valores; os ajustes dos testes de `OverviewScreen`, `DashboardRealPnl` e `base` ficam só onde a marcação lida mudar.

### Step 6 — Ativação (US3.1; BR2.3)
- [x] W16 `ActivationScreen`:
  - cada etapa num cartão de `WebRealAtivacao`, com "Passo N de 3" e o h2 de hoje;
  - sem o trilho com os nomes das etapas;
  - endereço em `font-mono`.
- [x] Testes: ajustes em `ActivationScreen.test.tsx` só onde a marcação lida mudar.

### Step 7 — Depósito e saque (US3.1; BR2.1, BR4.1)
- [x] W18 `DepositWithdrawScreen`:
  - cartões Depositar e Sacar de `WebRealSaque`, com o endereço e os valores em `font-mono`;
  - as condições de exibição e de `disabled` dos botões ficam iguais.
- [x] Testes: o caso de hoje do saque com o kill switch acionado continua verde e sem mudança; os ajustes em `DepositWithdrawScreen.test.tsx` ficam só onde a marcação lida mudar.

### Step 8 — Modo (US3.1; BR2.4)
- [x] W19 `ModeScreen` e `ModeSelector`:
  - cada modo num cartão de opção com o rádio nativo, o nome, a descrição e o "(atual)" de hoje;
  - a confirmação no diálogo do kit, como hoje.
- [x] Testes: em `real-look.test.tsx`, um caso novo para o cartão de opção (rádio nativo dentro do cartão e as classes de destaque); os ajustes em `ModeScreen.test.tsx` e `ModeSelectorExits.test.tsx` ficam só onde a marcação lida mudar.

### Step 9 — Ordens (US3.1; BR2.5, BR5.2)
- [x] W20 `OrdersScreen`:
  - `OrdersTabs` em trilho segmentado, com os papéis de hoje;
  - a tabela no `TableScroll` e os cartões abaixo do ponto de quebra de hoje;
  - `ConditionalsTab` e `FiscalExportPanel` em cartões.
- [x] Testes: em `real-look.test.tsx`, um caso novo para o trilho das abas; os ajustes em `OrdersScreen.test.tsx` e `ConditionalsTab.test.tsx` ficam só onde a marcação lida mudar.

### Step 10 — Configuração de build
- [x] Nada novo: `package.json`, lockfile, `jest.config.ts`, `eslint.config.mjs`, `Dockerfile` e CI ficam sem mudança, e o `real-lint.test.ts` continua igual.
- [x] Rodar `tsc --noEmit`, `eslint .` e `prettier --check src e2e` no `apps/web`, e a suíte Jest inteira com cobertura.

### Step 11 — Documentação e rastreabilidade
- [x] `code-summary.md` com:
  - os arquivos mudados, os testes ajustados e o porquê;
  - os selos trocados e os componentes que ficaram sem mudança;
  - a lista do fundador:
    - os símbolos mantidos nos selos, porque testes Jest os leem;
    - a seta do P&L (REAL e W2);
    - o trilho das etapas da ativação;
    - a borda lateral do REAL, que a prancheta não tem;
    - a conferência obrigatória do tema escuro em 360 px e na CSP de W15 a W20 e de W16 nos dois temas, que nenhum spec mede;
    - o run do `captures` da parte B3, que depende do `timeout-minutes` de 180.
- [x] `traceability.json` e `source-manifest.json` da Unit, no formato do verificador.

## Rastreabilidade dos passos

| Passo | Histórias | Regras |
|---|---|---|
| Step 2 | US3.1 | BR3.1, BR3.2 |
| Step 3 | US3.1 | BR1.1, BR1.2, BR1.4 |
| Step 4 | US3.1 | BR2.1, BR2.2, BR2.4, BR2.5 |
| Step 5 | US3.1 | BR1.3, BR2.1, BR2.2, BR3.1, BR3.2 |
| Step 6 | US3.1 | BR2.3 |
| Step 7 | US3.1 | BR2.1, BR4.1 |
| Step 8 | US3.1 | BR2.4, BR4.2 |
| Step 9 | US3.1 | BR2.5, BR5.1, BR5.2 |
| Step 11 | US3.1 | BR5.3, BR6.1 |

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.",
  "scope": "mvp",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra`, `classic` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    },
    {
      "layer": "team",
      "text": "- **Methodology**: custom\n- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.\n- **Methodology evidence**: decisão do responsável do projeto na entrevista\n  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a\n  passar em testes escritos depois sobre o próprio código; com o teste escrito\n  antes, ele valida o requisito e não a implementação. Test-after no restante\n  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No\n  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código\n  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,\n  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu\n  os testes de ataque da política do TxSigner (B1) e os de estados e\n  idempotência da execução REAL (B4) antes do código. No intent\n  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio\n  das vendas sem bot) já está dentro de \"P&L\" no núcleo financeiro, e os\n  cenários são escritos antes do código (CT-15 do registro de restrições). O\n  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a\n  decisão de não ter devnet muda onde a implantação é provada, não como os\n  testes são escritos. No intent `261201-bot-delete-discovery` (Q2, opção A), a\n  ordem de testes antes do código foi estendida à seleção de tokens da descoberta\n  automática, porque ela decide sozinha o que um bot REAL compra (risco R1,\n  aceito pelo fundador), e às regras de exclusão do bot, que protegem o\n  histórico financeiro. O intent\n  `261206-frontend-redesign` (escopo `mvp`) não muda a metodologia: é uma\n  mudança só de visual, sem regra de negócio nem contrato novo, e fica inteira\n  nas \"demais camadas\" (implementar a camada e, em seguida, escrever e executar\n  os testes dela). O intent `261210-restyle-v2` (escopo `mvp`) também não muda\n  a metodologia: é outra troca de visual, sem regra de negócio, rota nem\n  contrato novo (C-15); o script do tema e o botão \"Tema escuro\" são camada de\n  interface e seguem a mesma ordem (implementar e, em seguida, testar).\n- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent\n  segue a Test Strategy que o próprio estado registra (o intent\n  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`\n  e o `261201-bot-delete-discovery` também registram `Standard`) [Q8]. O piso\n  de cobertura abaixo é somado à estratégia e nunca a substitui. O intent\n  `261206-frontend-redesign` também registra `Standard`, e o\n  `261210-restyle-v2` também.\n- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no\n  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em\n  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam\n  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta\n  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa\n  passar.\n- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou\n  mantém verdes os testes de:\n  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta\n    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que\n    também validam o tenant;\n  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),\n    inclusive na visão única: cada bloco e cada total por modo mostram só o\n    próprio modo, e os modos nunca são somados [Q8];\n  - deduplicação por chave de idempotência;\n  - violação de limites autorizados e controles de risco;\n  - dado de mercado ausente vira `unknown`, nunca zero;\n  - pausa do bot impede novas operações;\n  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só\n    acontece por lançamento compensatório;\n  - P&L com cenários determinísticos de resultado conhecido, em aritmética\n    decimal e unidades de token;\n  - REAL desligado por padrão: com a configuração padrão (API, worker e\n    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia\n    transação e nenhuma assinatura é pedida ao KMS;\n  - login sem reutilização de assinatura: nonce reutilizado ou assinatura\n    expirada são rejeitados, e a assinatura de login não serve para autorizar\n    trading;\n  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log\n    consultável;\n  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,\n    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as\n    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e\n    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam\n    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio\n    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o\n    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;\n  - saque só para a carteira principal registrada: qualquer outro destino é\n    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill\n    switch acionado, com o REAL desligado e sem a liberação vigente;\n  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da\n    lista: programa fora da lista, assinante ou pagador diferente da carteira do\n    bot, destino fora da carteira do bot ou da carteira principal, saída mínima\n    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de\n    conta para terceiros e valor acima do teto autorizado; cada recusa registra o\n    motivo;\n  - uma única transação por ordem REAL: repetir a ordem com a mesma\n    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma\n    ordem ambígua nunca gera segunda transação;\n  - excluir um bot nunca altera nem apaga lançamento do ledger PAPER ou REAL, e o\n    bot excluído continua nas linhas de P&L do próprio modo\n    [Q3, 261201-bot-delete-discovery];\n  - só o rascunho que nunca operou é apagado de verdade; qualquer outro bot é só\n    marcado como excluído;\n  - bot REAL só é excluído parado e sem posição aberta; nos demais estados a\n    exclusão é recusada com erro de domínio auditado;\n  - bot excluído não roda ciclo nem gera ordem;\n  - excluir, desfazer ou listar um bot de outra conta responde 404 e nunca o\n    dado;\n  - a descoberta automática nunca escolhe token com campo do filtro `unknown` e\n    nunca passa de 10 tokens por ciclo, no PAPER e no REAL;\n  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la.\n- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o\n  reproduz.\n- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.\n  Os critérios básicos de acessibilidade do beta definidos em `project.md`\n  continuam valendo.\n- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds\n  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam\n  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação\n  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado\n  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou\n  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas\n  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da\n  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI\n  usa devnet, mainnet, KMS real ou chave real.\n- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no\n  Windows. O fim de linha é padronizado em LF por `.gitattributes` e\n  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.\n  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose\n  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;\n  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos\n  convites como descrito em `## Deployment`.\n- **Frequência**: em toda mudança e no push para `main` rodam os testes de\n  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e\n  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O\n  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push\n  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais\n  jobs verdes.\n- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o\n  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é\n  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes\n  do Terraform rodam com as raízes já sem a conta devnet e passam\n  [Q1, 261201].\n- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado\n  em silêncio.\n- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no\n  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;\n  `node:test` nos cenários de carga.\n- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não\n  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a\n  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de\n  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`\n  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201]. O portão\n  vale para código do servidor (API, worker, TxSigner e as leituras pesadas);\n  uma mudança só de visual nos apps web, mesmo nas telas do REAL, não o aciona\n  [Q6, 261210-restyle-v2].\n- **Troca de visual nos apps web: o que não muda** [C-05, C-06, C-08, C-15;\n  Q6, 261206-frontend-redesign; Q4, 261210-restyle-v2]: uma troca de visual\n  nos apps web mantém todos os specs que o `verify.sh` roda, sem mudança. A prática não fixa um\n  número, porque ele muda a cada intent; cada intent registra o número medido\n  no commit de partida como a sua referência [Q4, 261210-restyle-v2]. A\n  referência do intent `261210-restyle-v2` é de 125 casos em 29 arquivos (27\n  pastas) no `verify.sh`, no commit `6dab7e7`; ela substitui o \"79 specs\" do\n  texto anterior e os \"105 casos\" da declaração do intent. O\n  `zz-admin-default-filter` continua com o responsável, fora do `verify.sh`, e\n  não conta nessa referência.\n  Os `data-testid`, os\n  atributos `data-status` e `data-deleted`, os `id` que os specs procuram, os\n  papéis, os rótulos, os textos e a estrutura que os specs leem (tabelas com\n  `tbody`, `tr` e `td`, título h1 por tela, diálogos com nome acessível,\n  `columnheader`, `listitem`) continuam iguais. O piso de 80% do Jest continua\n  em cada app, os componentes copiados para `src/components/ui` contam na\n  cobertura (sem exclusão nova no `collectCoverageFrom`) e cada componente\n  copiado que uma tela usa ganha testes. Os testes de contraste continuam e\n  passam a ler o tema novo. Os specs que medem a rolagem lateral em 320 px e\n  360 px continuam valendo. Os testes de segurança que leem o código\n  (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`,\n  `guest-bundle-test.mjs`) continuam verdes, e qualquer mudança neles exige\n  decisão registrada do responsável.\n- **Testes Jest numa troca de visual** [Q6, 261206-frontend-redesign]: os specs\n  de ponta a ponta não mudam. Um teste Jest só é ajustado quando o componente\n  novo muda a marcação que ele lê; o ajuste confere o mesmo comportamento, não\n  baixa a cobertura e é listado no resumo da Unit.\n- **Lista fechada de dependências** [Q1, 261206-frontend-redesign]: o teste\n  `features/real/real-lint.test.ts` dos dois apps (U6-NFR1.3) continua sendo\n  uma lista fechada das `dependencies`. Ela passa a aceitar, pelo nome exato,\n  os pacotes de interface que os apps usam (os pacotes do Radix usados,\n  `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`); o SDK\n  Solana e qualquer biblioteca de transação continuam proibidos. Um pacote novo\n  de produção entra na lista só com decisão registrada do responsável.\n- **Controles que os testes dirigem** [Q2, Q3, Q4, Q5, 261206-frontend-redesign]:\n  - `<select>`, rádio e caixa de seleção que um spec (`selectOption`, `check()`)\n    ou um teste Jest (`selectOptions`) dirige continuam elementos nativos, com o\n    visual do Tailwind; o `Select`, o `RadioGroup`, o `Checkbox` e o `Switch` do\n    Radix só entram onde nenhum teste dirige o campo;\n  - a dica própria de `MarketValueCell` e de `RiskCell` (`role=\"tooltip\"` filho\n    da célula, escondida por `hidden`) continua, só com o visual novo; o\n    `Tooltip` do Radix só entra em dicas que nenhum spec lê, como o ícone de\n    cobertura do scanner;\n  - o elemento do `SystemStatusPage` do admin que leva\n    `data-state=\"known|unknown\"` nunca vira componente do Radix (que escreve o\n    próprio `data-state`), e um teste Jest confere esse atributo.\n- **Contraste nos dois temas** [C-08, C-16, R-01; Q3, 261210-restyle-v2]:\n  com duas paletas, o teste de contraste de cada app lê as duas\n  (o helper `lib/theme/contrast.ts` lê hoje só o primeiro bloco `:root`, então\n  a paleta escura ficaria fora de todos os testes se ele não mudar). Os mesmos\n  pares e os mesmos limites valem nas duas paletas (texto 4,5:1; borda de campo\n  e anel de foco 3:1), mais os pares de texto e fundo das seis variantes do\n  selo e a cor de marca grafite do admin, nas duas paletas. As duas paletas\n  declaram o mesmo conjunto de variáveis, e um teste confere essa igualdade. O ajuste de uma cor\n  reprovada é feito no arquivo de tema e vai ao fundador.\n- **Paridade do tema e do kit entre os apps** [C-02; 261210-restyle-v2]: o\n  `theme.test.ts` do web continua comparando o arquivo de tema dos dois apps; a\n  única diferença aceita é a cor de marca grafite do admin, listada no teste.\n  O script do tema e a lógica do botão \"Tema escuro\", iguais nos dois apps,\n  ganham a mesma comparação.\n- **Script do tema** [C-03, C-10, C-11, R-02; 261210-restyle-v2]: testes Jest\n  conferem que o tema claro vale na primeira visita e com valor guardado\n  ausente, inválido ou ilegível (armazenamento bloqueado), que o botão troca e\n  guarda a escolha e que o script leva o nonce da requisição. Um teste Jest de\n  guarda, em cada app, confere que só o arquivo do script do tema usa\n  `dangerouslySetInnerHTML` e que o texto do script não mudou\n  [Q2, 261210-restyle-v2]. O spec novo da\n  fatia confere no navegador o tema escuro aplicado na primeira pintura e\n  nenhuma violação de CSP.\n- **Fontes nos testes** [C-06; 261210-restyle-v2]: o mock de `next/font/google`\n  do `jest.setup.ts` dos dois apps passa a conhecer `Plus_Jakarta_Sans` e\n  `JetBrains_Mono`, e o `theme.test.ts` passa a esperar a variável da Plus\n  Jakarta Sans em `--font-sans` no lugar da Inter. É uma mudança de\n  comportamento decidida no canvas, não um ajuste para fazer um teste passar.\n- **Capturas nos dois temas** [C-18, C-20; Q5, 261210-restyle-v2]: a suíte\n  `apps/web/e2e-captures/` tira cada tela nos dois temas num só run, em 1280 px\n  e 360 px, nos três motores, dentro do limite de 180 minutos do job; em 360 px a página não rola para o lado em nenhum\n  dos temas. A suíte continua fora do `verify.sh` e é a prova da revisão visual\n  do fundador no fim de cada parte."
    },
    {
      "layer": "project",
      "text": "- Um spec de ponta a ponta que muda a conta do smoke (por exemplo, com uma operação PAPER) roda por último no verify.sh, com o prefixo `zz-` na pasta, porque o Playwright roda os arquivos em ordem alfabética e os specs anteriores esperam a conta sem essas operações. (learned 2026-11-22) \n\n- Todo cenário de carga da API registra no relatório, sem portão, as pausas do GC e o heap usado; num contêiner de 1 GB a JVM escolhe o GC serial, e uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo. (learned 2026-12-01)"
    }
  ],
  "obligations": {
    "strategy": "standard",
    "strategy_volume": [
      "Five to eight tests per component.",
      "Unit tests plus integration tests for key boundaries.",
      "Add E2E, performance, or security tests when requirements demand them."
    ],
    "scope_floor": [
      "Meet an 80% line-coverage floor.",
      "Run the selected tests in CI before merge."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "custom",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Custom ordering - No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:11d08a0b4742b2f072c70e683b7adc6f2bb70acdab2c05630327e3bf1043cb2e",
  "contract_sha256": "sha256:f26cb05deaaa1eca2b792ce791a9035cafc05e3654f8e06fb89731d24e8aca56"
}
```

## Assumptions & Open Questions

None.
