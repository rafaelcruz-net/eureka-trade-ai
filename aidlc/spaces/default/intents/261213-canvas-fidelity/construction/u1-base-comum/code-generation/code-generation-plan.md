# Plano de geração de código — U1 `u1-base-comum`

## Summary

- Builds: a base comum do canvas nos dois apps: tema e fontes, `PageHeading` e `NavItem`, h1 na moldura em todas as telas com sessão, entrada com o painel, "desconhecido", varredura de termos nos dois apps e o spec da fatia
- Touches: `apps/web/src` e `apps/admin/src` (tema, fontes, `components/ui`, moldura, telas com sessão, catálogos, `content`/`lib/i18n`, middlewares), `apps/web/e2e/canvas-fidelity-slice/`, `apps/web/e2e-captures/`, os specs e testes Jest com texto ajustado
- Tests: cerca de 90 testes Jest novos ou ajustados nos dois apps (5 a 8 por componente), um spec de ponta a ponta novo e o piso de 80% em cada app

Base: `construction/u1-base-comum/functional-design/` (`rules.md` BR1.1 a BR7.12, `functional-spec.md`, `frontend-components.md`), `nfr-requirements/` (NFR1.1 a NFR15.3), `nfr-design/` (`security-design.md`, `performance-design.md`, `logical-components.md`), `infrastructure-design/cicd-pipeline.md`, `inception/contract-design/contract-summary.md` (C3 a C5), `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md` (US1.1 a US1.6) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Ordem dos testes

A U1 fica inteira nas "demais camadas" do Testing Contract: em cada camada testável, primeiro se implementa a camada e, em seguida, se escrevem e rodam os testes dela (test-after por camada). A U1 não tem núcleo financeiro, dado pessoal, REAL nem descoberta. As camadas aplicáveis são só o comportamento de interface dos dois apps; não há modelo de dados, repositório nem rota. Volume `Standard`: de 5 a 8 testes por componente, com piso de 80% de linhas em cada app, medido na CI.

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada, inclusive na busca de token da lista do scanner [Q1, 261211-canvas-charts; Q3, 261213-canvas-fidelity].",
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
      "text": "- **Methodology**: custom\n- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada, inclusive na busca de token da lista do scanner [Q1, 261211-canvas-charts; Q3, 261213-canvas-fidelity].\n- **Methodology evidence**: decisão do responsável do projeto na entrevista\n  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a\n  passar em testes escritos depois sobre o próprio código; com o teste escrito\n  antes, ele valida o requisito e não a implementação. Test-after no restante\n  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No\n  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código\n  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,\n  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu\n  os testes de ataque da política do TxSigner (B1) e os de estados e\n  idempotência da execução REAL (B4) antes do código. No intent\n  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio\n  das vendas sem bot) já está dentro de \"P&L\" no núcleo financeiro, e os\n  cenários são escritos antes do código (CT-15 do registro de restrições). O\n  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a\n  decisão de não ter devnet muda onde a implantação é provada, não como os\n  testes são escritos. No intent `261201-bot-delete-discovery` (Q2, opção A), a\n  ordem de testes antes do código foi estendida à seleção de tokens da descoberta\n  automática, porque ela decide sozinha o que um bot REAL compra (risco R1,\n  aceito pelo fundador), e às regras de exclusão do bot, que protegem o\n  histórico financeiro. O intent\n  `261206-frontend-redesign` (escopo `mvp`) não muda a metodologia: é uma\n  mudança só de visual, sem regra de negócio nem contrato novo, e fica inteira\n  nas \"demais camadas\" (implementar a camada e, em seguida, escrever e executar\n  os testes dela). O intent `261210-restyle-v2` (escopo `mvp`) também não muda\n  a metodologia: é outra troca de visual, sem regra de negócio, rota nem\n  contrato novo (C-15); o script do tema e o botão \"Tema escuro\" são camada de\n  interface e seguem a mesma ordem (implementar e, em seguida, testar). No\n  intent `261211-canvas-charts` (escopo `feature`), a série horária do P&L\n  PAPER e o agrupamento do 30D já estão dentro de \"P&L\" no núcleo financeiro;\n  na entrevista (Q1, opção A), o responsável estendeu a ordem de testes antes\n  do código à derivação do preço\n  horário, à variação de 24 h, à tendência e às purgas por retenção, porque um\n  ponto sem preço que vire zero ou uma purga que apague dado dentro do prazo\n  mostram ao convidado um resultado falso (R-04); as rotas, o gráfico em SVG e\n  o job como encanamento seguem a ordem das demais camadas\n  [Q1, 261211-canvas-charts]. O intent `261213-canvas-fidelity` (escopo `mvp`)\n  não muda a metodologia: a troca de layout, tipografia e texto fica nas\n  \"demais camadas\", e a busca de token, um filtro de leitura na lista do\n  scanner sem regra financeira nem dado de cliente, também segue a ordem das\n  demais camadas (implementar e, em seguida, testar), com os testes\n  obrigatórios por risco listados abaixo [Q3, 261213-canvas-fidelity].\n- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent\n  segue a Test Strategy que o próprio estado registra (o intent\n  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`\n  e o `261201-bot-delete-discovery` também registram `Standard`) [Q8]. O piso\n  de cobertura abaixo é somado à estratégia e nunca a substitui. O intent\n  `261206-frontend-redesign` também registra `Standard`, e o\n  `261210-restyle-v2` também, e o `261211-canvas-charts` também, e o\n  `261213-canvas-fidelity` também.\n- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no\n  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em\n  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam\n  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta\n  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa\n  passar.\n- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou\n  mantém verdes os testes de:\n  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta\n    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que\n    também validam o tenant;\n  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),\n    inclusive na visão única: cada bloco e cada total por modo mostram só o\n    próprio modo, e os modos nunca são somados [Q8];\n  - deduplicação por chave de idempotência;\n  - violação de limites autorizados e controles de risco;\n  - dado de mercado ausente vira `unknown`, nunca zero;\n  - pausa do bot impede novas operações;\n  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só\n    acontece por lançamento compensatório;\n  - P&L com cenários determinísticos de resultado conhecido, em aritmética\n    decimal e unidades de token;\n  - REAL desligado por padrão: com a configuração padrão (API, worker e\n    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia\n    transação e nenhuma assinatura é pedida ao KMS;\n  - login sem reutilização de assinatura: nonce reutilizado ou assinatura\n    expirada são rejeitados, e a assinatura de login não serve para autorizar\n    trading;\n  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log\n    consultável;\n  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,\n    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as\n    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e\n    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam\n    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio\n    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o\n    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;\n  - saque só para a carteira principal registrada: qualquer outro destino é\n    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill\n    switch acionado, com o REAL desligado e sem a liberação vigente;\n  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da\n    lista: programa fora da lista, assinante ou pagador diferente da carteira do\n    bot, destino fora da carteira do bot ou da carteira principal, saída mínima\n    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de\n    conta para terceiros e valor acima do teto autorizado; cada recusa registra o\n    motivo;\n  - uma única transação por ordem REAL: repetir a ordem com a mesma\n    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma\n    ordem ambígua nunca gera segunda transação;\n  - excluir um bot nunca altera nem apaga lançamento do ledger PAPER ou REAL, e o\n    bot excluído continua nas linhas de P&L do próprio modo\n    [Q3, 261201-bot-delete-discovery];\n  - só o rascunho que nunca operou é apagado de verdade; qualquer outro bot é só\n    marcado como excluído;\n  - bot REAL só é excluído parado e sem posição aberta; nos demais estados a\n    exclusão é recusada com erro de domínio auditado;\n  - bot excluído não roda ciclo nem gera ordem;\n  - excluir, desfazer ou listar um bot de outra conta responde 404 e nunca o\n    dado;\n  - a descoberta automática nunca escolhe token com campo do filtro `unknown` e\n    nunca passa de 10 tokens por ciclo, no PAPER e no REAL;\n  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la.\n- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o\n  reproduz.\n- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.\n  Os critérios básicos de acessibilidade do beta definidos em `project.md`\n  continuam valendo.\n- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds\n  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam\n  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação\n  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado\n  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou\n  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas\n  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da\n  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI\n  usa devnet, mainnet, KMS real ou chave real.\n- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no\n  Windows. O fim de linha é padronizado em LF por `.gitattributes` e\n  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.\n  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose\n  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;\n  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos\n  convites como descrito em `## Deployment`.\n- **Frequência**: em toda mudança e no push para `main` rodam os testes de\n  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e\n  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O\n  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push\n  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais\n  jobs verdes.\n- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o\n  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é\n  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes\n  do Terraform rodam com as raízes já sem a conta devnet e passam\n  [Q1, 261201].\n- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado\n  em silêncio.\n- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no\n  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;\n  `node:test` nos cenários de carga.\n- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não\n  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a\n  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de\n  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`\n  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201]. O portão\n  vale para código do servidor (API, worker, TxSigner e as leituras pesadas);\n  uma mudança só de visual nos apps web, mesmo nas telas do REAL, não o aciona\n  [Q6, 261210-restyle-v2]. A busca de token do intent `261213-canvas-fidelity`\n  muda a rota da lista do scanner, que é leitura pesada do servidor, e por isso\n  aciona o portão (ver \"Portão de carga da busca de token\") [C-20, R-01;\n  Q1 da viabilidade, 261213-canvas-fidelity].\n- **Troca de visual nos apps web: o que não muda** [C-05, C-06, C-08, C-15;\n  Q6, 261206-frontend-redesign; Q4, 261210-restyle-v2;\n  Q1, 261213-canvas-fidelity]: uma troca de visual nos apps web que não segue\n  um canvas aprovado pelo responsável mantém todos os specs que o `verify.sh`\n  roda, sem mudança; a que segue um canvas aprovado segue o item \"Troca de\n  visual que segue um canvas aprovado\", abaixo. A prática não fixa um\n  número, porque ele muda a cada intent; cada intent registra o número medido\n  no commit de partida como a sua referência [Q4, 261210-restyle-v2]. A\n  referência do intent `261210-restyle-v2` é de 125 casos em 29 arquivos (27\n  pastas) no `verify.sh`, no commit `6dab7e7`; ela substitui o \"79 specs\" do\n  texto anterior e os \"105 casos\" da declaração do intent. O\n  `zz-admin-default-filter` continua com o responsável, fora do `verify.sh`, e\n  não conta nessa referência. A referência do intent `261213-canvas-fidelity`\n  é de 110 casos em 31 arquivos (29 pastas) no `verify.sh`, no commit de\n  partida `0367a99`, medida com `playwright test --list` sobre as pastas do\n  `verify.sh`; a causa da diferença para os 125 do `6dab7e7` é apurada na parte\n  B1 e levada ao responsável, e até lá vale a medida de 110 [C-06, I-04;\n  Q5 do escopo, 261213-canvas-fidelity].\n  Os `data-testid`, os\n  atributos `data-status` e `data-deleted`, os `id` que os specs procuram, os\n  papéis, os rótulos, os textos e a estrutura que os specs leem (tabelas com\n  `tbody`, `tr` e `td`, título h1 por tela, diálogos com nome acessível,\n  `columnheader`, `listitem`) continuam iguais. O piso de 80% do Jest continua\n  em cada app, os componentes copiados para `src/components/ui` contam na\n  cobertura (sem exclusão nova no `collectCoverageFrom`) e cada componente\n  copiado que uma tela usa ganha testes. Os testes de contraste continuam e\n  passam a ler o tema novo. Os specs que medem a rolagem lateral em 320 px e\n  360 px continuam valendo. Os testes de segurança que leem o código\n  (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`,\n  `guest-bundle-test.mjs`) continuam verdes, e qualquer mudança neles exige\n  decisão registrada do responsável.\n- **Testes Jest numa troca de visual** [Q6, 261206-frontend-redesign]: numa\n  troca de visual sem canvas aprovado, os specs de ponta a ponta não mudam. Um\n  teste Jest só é ajustado quando o componente novo muda a marcação que ele\n  lê; o ajuste confere o mesmo comportamento, não baixa a cobertura e é listado\n  no resumo da Unit.\n- **Troca de visual que segue um canvas aprovado** [C-06, C-14, R-04;\n  Q1, 261213-canvas-fidelity]: quando uma troca de visual segue um canvas\n  (protótipo) que o responsável aprovou, os textos e os rótulos que os specs e\n  os testes Jest leem mudam junto com os testes. O ajuste nunca apaga caso,\n  não baixa a cobertura, confere o mesmo comportamento e é listado no resumo da\n  Unit; no fim de cada parte, os casos do `verify.sh` são contados contra a\n  referência do commit de partida. Continuam iguais os `data-testid`, os\n  atributos `data-status`, `data-state` e `data-deleted`, os `id` que os specs\n  procuram, os papéis e a estrutura (um h1 por tela, tabelas com `tbody`, `tr`\n  e `td`, diálogos com nome acessível, `columnheader`, `listitem`). Os demais\n  itens de \"o que não muda\" (piso de 80%, componentes copiados na cobertura,\n  contraste, rolagem lateral em 320 px e 360 px, testes de segurança que leem o\n  código) continuam valendo. O primeiro caso é o intent\n  `261213-canvas-fidelity`, com o canvas da reestilização v2\n  (`docs/design/reestilizacao-v2/canvas/*.dc.html`).\n- **Lista fechada de dependências** [Q1, 261206-frontend-redesign]: o teste\n  `features/real/real-lint.test.ts` dos dois apps (U6-NFR1.3) continua sendo\n  uma lista fechada das `dependencies`. Ela passa a aceitar, pelo nome exato,\n  os pacotes de interface que os apps usam (os pacotes do Radix usados,\n  `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`); o SDK\n  Solana e qualquer biblioteca de transação continuam proibidos. Um pacote novo\n  de produção entra na lista só com decisão registrada do responsável.\n- **Controles que os testes dirigem** [Q2, Q3, Q4, Q5, 261206-frontend-redesign]:\n  - `<select>`, rádio e caixa de seleção que um spec (`selectOption`, `check()`)\n    ou um teste Jest (`selectOptions`) dirige continuam elementos nativos, com o\n    visual do Tailwind; o `Select`, o `RadioGroup`, o `Checkbox` e o `Switch` do\n    Radix só entram onde nenhum teste dirige o campo;\n  - a dica própria de `MarketValueCell` e de `RiskCell` (`role=\"tooltip\"` filho\n    da célula, escondida por `hidden`) continua, só com o visual novo; o\n    `Tooltip` do Radix só entra em dicas que nenhum spec lê, como o ícone de\n    cobertura do scanner;\n  - o elemento do `SystemStatusPage` do admin que leva\n    `data-state=\"known|unknown\"` nunca vira componente do Radix (que escreve o\n    próprio `data-state`), e um teste Jest confere esse atributo.\n- **Contraste nos dois temas** [C-08, C-16, R-01; Q3, 261210-restyle-v2]:\n  com duas paletas, o teste de contraste de cada app lê as duas\n  (o helper `lib/theme/contrast.ts` lê hoje só o primeiro bloco `:root`, então\n  a paleta escura ficaria fora de todos os testes se ele não mudar). Os mesmos\n  pares e os mesmos limites valem nas duas paletas (texto 4,5:1; borda de campo\n  e anel de foco 3:1), mais os pares de texto e fundo das seis variantes do\n  selo e a cor de marca grafite do admin, nas duas paletas. As duas paletas\n  declaram o mesmo conjunto de variáveis, e um teste confere essa igualdade. O ajuste de uma cor\n  reprovada é feito no arquivo de tema e vai ao fundador.\n- **Paridade do tema e do kit entre os apps** [C-02; 261210-restyle-v2]: o\n  `theme.test.ts` do web continua comparando o arquivo de tema dos dois apps; a\n  única diferença aceita é a cor de marca grafite do admin, listada no teste.\n  O script do tema e a lógica do botão \"Tema escuro\", iguais nos dois apps,\n  ganham a mesma comparação.\n- **Script do tema** [C-03, C-10, C-11, R-02; 261210-restyle-v2]: testes Jest\n  conferem que o tema claro vale na primeira visita e com valor guardado\n  ausente, inválido ou ilegível (armazenamento bloqueado), que o botão troca e\n  guarda a escolha e que o script leva o nonce da requisição. Um teste Jest de\n  guarda, em cada app, confere que só o arquivo do script do tema usa\n  `dangerouslySetInnerHTML` e que o texto do script não mudou\n  [Q2, 261210-restyle-v2]. O spec novo da\n  fatia confere no navegador o tema escuro aplicado na primeira pintura e\n  nenhuma violação de CSP.\n- **Fontes nos testes** [C-06; 261210-restyle-v2; C-05,\n  261213-canvas-fidelity]: desde o defeito D-U1-1 do intent\n  `261210-restyle-v2`, as fontes são arquivos WOFF2 guardados em\n  `src/app/fonts/` de cada app, com a licença `OFL.txt`, e carregados por\n  `next/font/local`; o `jest.setup.ts` dos dois apps simula `next/font/local`\n  (o mock de `next/font/google` do texto anterior não existe mais), e o\n  `font-guard.test.ts` dos dois apps falha se algum módulo voltar a importar\n  `next/font/google`, se faltar um arquivo da lista fechada ou a licença, ou se\n  as cópias do admin divergirem das do web. O `theme.test.ts` espera a variável\n  da Plus Jakarta Sans em `--font-sans`. No intent `261213-canvas-fidelity`, a\n  JetBrains Mono 500 entra nos dois apps, e a lista fechada do\n  `font-guard.test.ts` e os pesos esperados pelo `layout.test.tsx` (hoje 400 e\n  600 da JetBrains Mono) mudam junto. Essas são mudanças de comportamento\n  decididas no canvas, não ajustes para fazer um teste passar.\n- **Capturas nos dois temas** [C-18, C-20; Q5, 261210-restyle-v2]: a suíte\n  `apps/web/e2e-captures/` tira cada tela nos dois temas num só run, em 1280 px\n  e 360 px, nos três motores, dentro do limite de 180 minutos do job; em 360 px a página não rola para o lado em nenhum\n  dos temas. A suíte continua fora do `verify.sh` e é a prova da revisão visual\n  do fundador no fim de cada parte. Desde o intent `261213-canvas-fidelity`, o\n  `apps/admin` também sai nos dois temas (hoje A01 a A17 saem só no claro), e a\n  suíte ganha a captura do detalhe do token, que espera o detalhe pronto pelo\n  `data-testid` dele antes da foto, e a da entrada do admin; tudo num só run,\n  desde a parte B1. O tempo do primeiro run fica registrado no resumo da Unit,\n  e se passar de 180 minutos a escolha de como dividir volta ao responsável com\n  o tempo medido [C-17, C-22, R-08; Q5, 261213-canvas-fidelity].\n- **Termos proibidos nos dois apps** [C-07, C-12; Q4, 261213-canvas-fidelity]:\n  decisão registrada do responsável para mudar o `prohibited-terms.test.ts`: a\n  varredura do `apps/web` passa a ler todos os catálogos de texto do app (o\n  catálogo principal e todos os `messages.ts` de feature, inclusive os sete que\n  hoje ficam fora); o `apps/admin` ganha o mesmo teste, lendo o catálogo do\n  admin e a mesma lista de termos do web (`content/prohibited-terms.json`); os\n  rótulos escritos direto no código (`aria-label=\"Paginação\"` no scanner e\n  `aria-label=\"Carteiras disponíveis\"` na entrada) vão para o catálogo. Nos\n  dois apps o teste continua falhando com um termo plantado.\n- **Busca de token: testes obrigatórios por risco** [C-08, R-06;\n  Q3, 261213-canvas-fidelity]: a busca na lista do scanner (começo do símbolo\n  ou mint exato) segue a ordem das demais camadas e inclui ou mantém verdes os\n  testes de:\n  - a lista fechada de parâmetros aceitos e o contrato (`openapi-guest.yaml`,\n    `GuestOpenApiContractTest`, tipos do `apps/web` gerados de novo e\n    `check:api`), e as listas de rotas antigas que o parâmetro alcança\n    (`U7ContractsTest`, `RouteRegistryTest`);\n  - o começo do símbolo e o mint exato, com cenários de resultado conhecido;\n  - termo vazio, longo demais ou com caracteres fora do formato recusado com\n    400 no formato `ProblemDetail` de hoje;\n  - o termo dentro da chave do cursor (`filtersDigest`), para a página seguinte\n    não misturar buscas;\n  - isolamento entre contas na rota;\n  - nenhum token com campo `unknown` tratado como achado só por casar com a\n    busca.\n- **Portão de carga da busca de token** [C-19, C-20, R-01, I-01;\n  Q1 da viabilidade, 261213-canvas-fidelity]: a busca entra no cenário de carga\n  do scanner (o cenário `charts` de `scripts/load/`, ampliado com a busca na\n  parte B2, com o seu teste `node:test`); o relatório registra as pausas do GC\n  e o heap usado, sem portão. Uma implantação com a busca só sai com um run\n  verde desse cenário no mesmo SHA, e o responsável põe o cenário no\n  `load-test.yml` a partir do texto pronto da B2.\n- **Séries do intent `261211-canvas-charts`: testes obrigatórios por risco**\n  [C-01, C-03, C-04, C-05, C-07, C-10, C-12, C-19; R-03, R-04;\n  Q1, 261211-canvas-charts]: toda mudança nas séries novas inclui ou mantém\n  verdes os testes de:\n  - a série do P&L é só PAPER: a tabela recusa outro modo e nenhuma rota, tela\n    ou relatório soma PAPER e REAL; as listas fechadas do\n    `NeverSumModesArchitectureTest` e do `ModeBoundaryArchitectureTest` não\n    ganham entrada sem decisão registrada do responsável;\n  - um ponto sem preço confiável (patrimônio vazio na marcação) vira lacuna\n    `unknown` na série, na rota e no gráfico, nunca zero nem uma linha ligando\n    os pontos vizinhos;\n  - o agrupamento do 30D em pontos de 4 h, com cenários determinísticos de\n    resultado conhecido em decimal exato, inclusive um grupo com hora `unknown`;\n  - o preço horário derivado das amostras de 5 min, a variação de 24 h e a\n    tendência, com cenários de resultado conhecido e `unknown` quando faltam\n    amostras; nenhuma chamada nova à CoinGecko;\n  - as purgas por retenção (31 dias dos retratos, 7 dias do preço horário, 24 h\n    das amostras de 5 min) apagam só o que passou do limite, em lotes, com o\n    relógio injetável;\n  - isolamento entre contas nas rotas novas: a série de outra conta nunca\n    aparece, e o job de retratos valida o tenant em cada conta;\n  - a anonimização e a exclusão de conta alcançam a tabela de retratos (C-19);\n  - \"histórico desde\" e \"Ainda não há histórico\" quando a conta ainda não tem\n    ponto (C-07, D-17).\n- **Testes do scanner com as colunas novas** [D-14; 261211-canvas-charts]: as\n  colunas \"24h\" e \"Tendência\" mudam a tabela que testes e specs leem; os testes\n  Jest e os specs de `apps/web/e2e` que contam colunas ou leem a ordem do Tab\n  são ajustados, cada ajuste confere o mesmo comportamento e é listado no\n  resumo da Unit, e as linhas do `verify.sh` não mudam por isso. Os demais\n  specs continuam sem mudança, e a referência de casos do `verify.sh` é medida\n  no commit de partida `c4b3d80`.\n- **Gráficos em SVG nos testes** [C-09, D-16; 261211-canvas-charts]: o cálculo\n  dos pontos do SVG (escala, caminho e lacunas) fica numa função pura testada\n  pelo Jest; os testes conferem o nome acessível com o período e a direção, a\n  troca 1D/7D/30D e 1h/4h/1D e a ausência do atributo `style`. O spec novo da\n  fatia falha em qualquer violação de CSP.\n- **Portão de carga das rotas novas** [C-08, R-01, R-02; D-13;\n  Q3, 261211-canvas-charts]: as rotas de série do P&L e do preço e a lista do\n  scanner com as colunas novas são leituras pesadas do servidor e entram num\n  cenário de carga novo (20 pessoas, p95 ≤ 1 s, contêiner abaixo de 900 MB),\n  entregue com a parte B1 e ampliado em B2 e B3; o relatório registra as pausas\n  do GC e o heap usado, sem portão. Uma implantação com essas rotas só sai com\n  um run verde desse cenário no mesmo SHA."
    },
    {
      "layer": "project",
      "text": "- Um spec de ponta a ponta que muda a conta do smoke (por exemplo, com uma operação PAPER) roda por último no verify.sh, com o prefixo `zz-` na pasta, porque o Playwright roda os arquivos em ordem alfabética e os specs anteriores esperam a conta sem essas operações. (learned 2026-11-22) \n\n- Todo cenário de carga da API registra no relatório, sem portão, as pausas do GC e o heap usado; num contêiner de 1 GB a JVM escolhe o GC serial, e uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo. (learned 2026-12-01) \n\n- Antes do push de uma Unit que cria rota, limpeza por retenção, migração ou arquivo copiado entre os apps, rodar os testes antigos com lista fechada que a mudança alcança (listas de rotas como `U7ContractsTest` e `RouteRegistryTest`, `RetentionEnforcerDeclarationTest`, as contagens de changesets dos `Migration00xxIT` e os testes de paridade entre `apps/web` e `apps/admin`), porque são eles que deixam a CI vermelha quando entra algo novo. (learned 2026-12-13)"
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
      "Custom ordering - No núcleo financeiro (limites de risco, ledger, P&L, inclusive a série horária do P&L PAPER, o agrupamento do 30D em 4 h e o ponto `unknown` como lacuna, e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos, inclusive o alcance da tabela de retratos), na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática, nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) e na derivação do preço horário, da variação de 24 h e da tendência e nas purgas por retenção das séries novas escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada, inclusive na busca de token da lista do scanner [Q1, 261211-canvas-charts; Q3, 261213-canvas-fidelity].",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:b3da65d4fd26bad5f0c9729b19fef8ede51eff73e7830dbf9e31ba432afd6256",
  "contract_sha256": "sha256:29450d7d63c5c1e8c184b46fead5c2b6b2e83858268b4f8ebb79623c24a2186b"
}
```

## Regras para todos os passos

- Código só em `apps/`; neste registro, só a marcação das caixas.
- Arquivos mudados no lugar, sem cópias com sufixo.
- Nenhum `style`, nenhum texto fora do catálogo, nenhum pacote novo, nenhuma edição em `.github/workflows/`, nas linhas de spec do `verify.sh`, em `real-lint.test.ts`, `lint-rules.test.ts`, `guest-bundle-test.mjs`, nos middlewares (só nos testes deles) nem no `ThemeScript.tsx`.
- Os `data-testid`, `data-status`, `data-state`, `data-deleted`, os `id` procurados, os papéis e a estrutura continuam iguais.
- Só o Jest roda na máquina local; o `verify.sh` e os specs de ponta a ponta rodam só na CI (`project.md`, 2026-12-12).
- Cada teste ajustado entra na lista do resumo da Unit.

## Passos

### Step 1 — Estrutura e conferência do executor de testes

- [x] Conferir que o Jest dos dois apps roda com os comandos de `unit-test-instructions.md` (`pnpm --dir apps/web exec jest <arquivos>` e `pnpm --dir apps/admin exec jest <arquivos>`) antes do primeiro teste. Nenhuma configuração muda: sem exclusão nova em `collectCoverageFrom` e sem mudar o `coverageThreshold`. (US1.6; BR7.9; NFR2.1)

### Step 2 — Tema: variáveis novas e tipografia (implementar)

- [x] `apps/web/src/app/theme.css` e `apps/admin/src/app/theme.css`:
  - `--hero`, `--hero-border`, `--row-selected`, `--segment-active`, `--option-selected` e `--trend-flat` nas duas paletas, com os mesmos nomes nos dois apps;
  - a escala tipográfica no `@theme`: h1 com peso 700 e −0,02em, texto-base de 15 px com altura de linha 1,5;
  - a cor grafite do admin continua a única diferença.
- [x] Ligar as variáveis novas ao `@theme` do Tailwind e, se o par for de texto, à lista de pares do teste de contraste.
- (US1.1, US1.6; BR1.1, BR1.2, BR6.1, BR6.2; C5)

### Step 3 — Tema: testes

- [x] `lib/theme/theme.test.ts` dos dois apps: as seis variáveis nas duas paletas, a paridade dos nomes e a escala tipográfica.
- [x] Teste de contraste: os pares das variáveis novas (texto 4,5:1; borda e anel 3:1) nas duas paletas, e o anel de foco do admin em grafite.
- [x] Rodar os dois e corrigir a cor reprovada só no `theme.css`, levando o caso ao fundador.
- (BR6.1, BR6.2, BR2.12; NFR9.1, NFR9.2)

### Step 4 — Fonte JetBrains Mono 500 (implementar)

- [x] Extrair `files/jetbrains-mono-latin-500-normal.woff2` do tarball `@fontsource/jetbrains-mono@5.3.0`, sem instalar o pacote, e guardar o arquivo igual em `apps/web/src/app/fonts/` e `apps/admin/src/app/fonts/`.
- [x] Registrar o `dist.integrity` do tarball (`npm view @fontsource/jetbrains-mono@5.3.0 dist.integrity`), o tamanho e o SHA-256.
- [x] No `OFL.txt` dos dois apps, acrescentar a linha `jetbrains-mono-latin-500-normal.woff2  <bytes> bytes  sha256:<64 hex>  @fontsource/jetbrains-mono@5.3.0  integrity:sha512-<base64>`.
- [x] No `layout.tsx` dos dois apps, acrescentar o peso 500 ao `localFont` da JetBrains Mono (400 e 600 continuam), com `display: 'swap'`.
- [x] Aplicar a família mono 500 aos números.
- (US1.1; BR1.3; NFR13.1, NFR13.2, NFR13.4, NFR13.5)

### Step 5 — Fontes: testes

- [x] `app/font-guard.test.ts` dos dois apps:
  - a lista fechada com o arquivo 500;
  - a soma dos bytes dos `.woff2` em no máximo 107 520;
  - cada `.woff2` listado no `OFL.txt`;
  - a linha do 500 conferida pela regex de `security-design.md`, com o tamanho e o SHA-256 do arquivo;
  - a paridade de bytes entre os apps.
- [x] `app/layout.test.tsx` dos dois apps: os pesos 400, 500 e 600.
- (US1.1; BR1.4; NFR13.1, NFR13.4, NFR13.5)

### Step 6 — `PageHeading` e `NavItem` (implementar)

- [x] `src/components/ui/page-heading.tsx`, igual nos dois apps. Recebe `id`, `children`, `tag?`, `testId?`, `focusKey?` e `focusable?`. O `tag` vai dentro do h1, depois do texto; `focusKey` dá `tabIndex=-1` e foco ao montar e a cada troca; `focusable` dá só `tabIndex=-1`. Sem texto próprio e sem `style`.
- [x] `src/components/ui/nav-item.tsx`, igual nos dois apps. Recebe `href`, `icon` (`LucideIcon` de 20 px, traço 1,8, `aria-hidden`), `label`, `current` (`aria-current="page"`) e `badge?`. Alvo de 44 px e anel de foco do tema.
- (US1.2; BR1.1, BR2.3, BR2.4, BR2.7, BR2.11, BR2.12; C3, C4)

### Step 7 — `PageHeading` e `NavItem`: testes e paridade

- [x] `components/ui/page-heading.test.tsx` nos dois apps, iguais, com 7 testes:
  - h1 com id e testid;
  - classe de título;
  - tag dentro do h1;
  - sem tag;
  - `focusKey` foca ao montar e na troca;
  - `focusable` só com `tabIndex=-1`;
  - nenhum `[style]`.
- [x] `components/ui/nav-item.test.tsx` nos dois apps, iguais, com 6 testes:
  - ícone `aria-hidden`;
  - nome acessível;
  - `aria-current` só no atual;
  - selo opcional;
  - `href`;
  - nenhum `[style]`.
- [x] Rodar `apps/admin/src/lib/theme/parity.test.ts`, que pega os dois arquivos pelo `readdirSync`.
- (BR2.3, BR2.4, BR2.11, BR2.12, BR6.3; NFR12.7, NFR1.3)

### Step 8 — Moldura do web: `AppShell` e `TopBar` (implementar)

- [x] `AppShell` ganha `title` (obrigatório), `titleTag?: ReactNode | null`, `focusTitleKey?` e `titleFocusable?`. O `TopBar` desenha o único h1 com `PageHeading`, e o `main` continua com `aria-labelledby`.
- [x] Regra do selo (BR2.7):
  - `undefined`: selo de modo da conta dentro do h1, com `app-simulated-badge` ou `app-mode-tags` e `app-real-badge`;
  - `null`: sem selo;
  - um elemento: o selo da tela.
- [x] Abaixo de 1280 px, o topo quebra em duas linhas, sem `sticky` e sem controle duplicado.
- (US1.2; BR2.1, BR2.2, BR2.3, BR2.7, BR2.9, BR2.11; C3)

### Step 9 — Menu do web: `PrimaryNav` e marca (implementar)

- [x] Cada item usa `NavItem` com ícone do `lucide-react`.
- [x] "Carteira do bot" aparece com o selo "REAL" só com o REAL ligado.
- [x] A marca é "MemeTrade".
- [x] O rodapé legal fica no `footer` do `SessionSiteFooter`.
- [x] O link "Pular para o conteúdo" é a primeira parada do Tab.
- (US1.2; BR2.4, BR2.5, BR2.6, BR2.8)

### Step 10 — Migração de todas as telas com sessão do web (implementar)

Cada tela passa o h1 de hoje como `title` e tira o h1 do conteúdo:
- [x] `ScannerScreen` (`scanner-title`).
- [x] `DashboardScreen` (`dashboard-title`): o h1 sai do `DashboardHeader`, e `dashboard-updated-at` fica no conteúdo; o foco no primeiro cartão continua.
- [x] `PnlScreen` (`pnl-title`, com `titleFocusable`).
- [x] `AccountScreen` (`account-title`, com `focusTitleKey`).
- [x] `BotsShell` (`<testId>-title`, com `focusTitleKey`), que repassa `tag` como `titleTag` e mantém o padrão "MODO PAPER (simulado)" e o `null`. Isso vale para `BotList` (`null`), `BotCreate` (`null`), `BotWizard` (carregando: padrão; pronto: `SimulatedBadge` ou `RealBadge` `wizard-mode-badge`) e `BotDetail` (carregando ou não encontrado: padrão; pronto: `SimulatedBadge` ou `RealBadge` `bot-mode-badge`).
- [x] `RealArea` (`RealBadge` `<titleId>-badge`), usado por `OverviewScreen`, `DepositWithdrawScreen`, `ModeScreen`, `OrdersScreen` e `ExitsScreens`.
- [x] `ActivationScreen` (`real-activation-badge`).

Ficam fora, com o próprio h1: `LoginScreen`, `InviteScreen`, `ReacceptanceScreen` e as páginas legais. (US1.2; BR2.1, BR2.2, BR2.7, BR2.11)

### Step 11 — Moldura do web: testes

- [x] `AppShell.test.tsx` com 8 testes:
  - um h1 em cada estado;
  - `aria-labelledby`;
  - selo da conta com `undefined`;
  - sem selo com `null`;
  - selo da tela com elemento;
  - nunca dois selos;
  - `focusTitleKey`;
  - `titleFocusable`.
- [x] `TopBar.test.tsx`: duas linhas abaixo de 1280 px, sem `sticky` nem controle duplicado; `app-simulated-badge` dentro do h1.
- [x] Guarda novo `components/shell/h1-guard.test.ts`, que reprova se algum arquivo de tela que monta `AppShell` escrever `<h1`.
- [x] Testes de menu: ícones `aria-hidden`, REAL condicional nos dois estados e marca "MemeTrade".
- [x] `SiteFooter.test.tsx`: o rodapé dentro do `footer`.
- [x] Ajustes de busca do h1 no `header`: `BotScreens.test.tsx` (`bots-title` sem `paperLabel`), `BotDetail.test.tsx` (REAL em `bot-title`), `BotWizard.test.tsx`, `AccountScreen.test.tsx` (foco), `PnlScreen.test.tsx`, `DashboardScreen.test.tsx` (foco no primeiro cartão e `dashboard-updated-at`), `ActivationScreen.test.tsx` e os testes das telas do REAL.
- (BR2.1 a BR2.9, BR2.11; NFR10.4)

### Step 12 — Moldura do admin: `AdminShell`, `AdminLayout` e `AdminNav` (implementar)

- [x] `AdminShell` recebe `title`, `titleId?`, `titleTag?` e `focusTitleKey?` e repassa ao `AdminLayout`. O `AdminLayout` desenha o h1 com `PageHeading` no topo, com "Administração" e a nota abaixo, e o topo em duas linhas abaixo de 1280 px.
- [x] `AdminNav` passa a usar `NavItem`.
- [x] As 15 rotas passam o título de BR2.10. `/pedidos/novo` ganha o id `data-request-new-title`.
- [x] `AdminDataRequestDetail` monta o próprio `AdminShell`, com `focusTitleKey` que muda quando o pedido carrega.
- [x] `RealSection` monta o próprio `AdminShell`, com `RealLabel` no `titleTag` e o id `<testId>-title`.
- [x] Cada componente de tela perde o h1.
- [x] `AdminSignIn`, `RestrictedAccess` e as páginas legais ficam fora da moldura.
- (US1.2; BR2.1, BR2.2, BR2.3, BR2.9, BR2.10, BR2.11; C4)

### Step 13 — Moldura do admin: testes

- [x] `AdminFrame.test.tsx` e `features/layout/layout.test.tsx` com 7 testes:
  - h1 no topo;
  - título dinâmico do pedido;
  - `RealLabel` dentro do h1;
  - foco do pedido ao carregar;
  - duas linhas abaixo de 1280 px;
  - `NavItem` com `aria-current`;
  - nenhum `[style]` no `AdminLayout` renderizado (NFR12.7).
- [x] Guarda novo `features/layout/h1-guard.test.ts`: nenhuma tela com `AdminShell` escreve `<h1`.
- [x] `routes.test.tsx`: o título de cada rota.
- (BR2.1, BR2.10, BR2.11, BR6.3; NFR12.7)

### Step 14 — Entrada do web (implementar)

- [x] `LoginScreen`:
  - `LoginHero` com `section` "Sobre o MemeTrade", frases e pílulas da prancheta `Entrar` e a marca "MemeTrade";
  - cartão com o único h1 "Entrar", com o foco ao abrir de hoje;
  - lista "Carteiras disponíveis" com `aria-label` vindo do catálogo;
  - "Conectar Phantom" sempre visível;
  - links `next/link` para `/termos` e `/privacidade`;
  - a frase "Ao entrar, você aceita…" sai;
  - em 360 px, o painel compacto em cima.
- (US1.4; BR4.1, BR4.2, BR4.3, BR2.8)

### Step 15 — Entrada do web: testes

- [x] `LoginScreen.test.tsx` com 7 testes:
  - o painel e o nome da `section`;
  - o único h1;
  - o `href` dos dois links;
  - sem a frase do aceite;
  - Phantom visível;
  - "Pular para o conteúdo" como primeira parada;
  - o número de paradas medido (NFR10.2).
- (BR4.1 a BR4.3, BR2.8; NFR10.1, NFR10.2, NFR15.3)

### Step 16 — Catálogos: textos novos e "desconhecido" nos dois apps (implementar)

- [x] Web `lib/i18n/messages.ts`:
  - `login` (painel, pílulas, "Carteiras disponíveis", links), `app` (marca e menu) e `scanner` ("Paginação");
  - "desconhecido" no lugar de `unknown` em todos os textos de tela: `columns.unknown`, `riskBand`/risco `unknown`, a frase dos tokens fora por dado ausente, "Dados parciais … campos unknown", `contributionUnknown` e a frase do não realizado.
- [x] Admin: o `text.unknown` do Estado do sistema.
- [x] Tirar do código `aria-label="Paginação"` e `aria-label="Carteiras disponíveis"`.
- [x] Os valores de código (`'unknown'`, `data-state="unknown"`) não mudam.
- (US1.3; BR3.1, BR3.2, BR5.1)

### Step 17 — Catálogos: testes que leem o texto

- [x] Ajustar para "desconhecido":
  - `AssessmentPanel.test.tsx` (linha 83);
  - `token-price-detail.test.tsx` (linhas 79 e 80, e a negação da linha 68 passa a negar "desconhecido");
  - `cells.test.tsx` (`'? desconhecido'` e as demais leituras literais);
  - `BotDetail.test.tsx` (linha 351, `'volume: desconhecido'`).
- [x] Rodar sem mudança de código `ScannerScreen.test.tsx`, `LastCycleTokens.test.tsx` e o `SystemStatusPage.test.tsx` do admin, que seguem `text.unknown`.
- [x] Listar cada ajuste no resumo.
- (BR3.1, BR3.3; NFR1.4)

### Step 18 — Varredura de termos proibidos: módulo puro e listas fechadas (implementar)

- [x] Criar `apps/web/src/lib/i18n/prohibited-terms-scan.ts`: `normalize`, `catalogTexts` e `findProhibited(texts, terms)`, com `terms` obrigatório e sem import de JSON.
- [x] `apps/web/src/content/prohibited-terms.ts` passa a importar o JSON, expor `prohibitedTerms()`, reexportar as funções puras e manter o padrão da lista do JSON. Os chamadores de hoje não mudam.
- [x] Copiar o módulo puro igual em `apps/admin/src/lib/i18n/prohibited-terms-scan.ts`.
- [x] No `apps/admin/src/lib/theme/parity.test.ts`, acrescentar à lista `RUNTIME` a linha `['lib/i18n/prohibited-terms-scan.ts', 'lib/i18n/prohibited-terms-scan.ts']`.
- (US1.6; BR5.1, BR5.2, BR5.3; NFR14.2, NFR14.3)

### Step 19 — Varredura: testes

- [x] `apps/web/src/content/prohibited-terms.test.ts`:
  - a lista fechada dos catálogos do web, o principal mais todos os `messages.ts` e `*-messages.ts` de feature, inclusive os sete de hoje fora dela;
  - o guarda que lista os `src/**/*messages.ts` que não são teste e compara o conjunto com a lista;
  - o termo plantado.
- [x] Novo `apps/admin/src/lib/i18n/prohibited-terms.test.ts`:
  - lê `apps/web/src/content/prohibited-terms.json` com `fs`, pelo caminho a partir da raiz do repositório;
  - varre `lib/i18n/messages.ts`, `features/real/messages.ts` e `features/legal/messages.ts`;
  - tem o mesmo guarda e o termo plantado.
- [x] Teste próprio do módulo puro, com 5 testes: `normalize`, `catalogTexts` com função, `findProhibited` com e sem achado, e acento e caixa.
- (BR5.2, BR5.3; NFR14.1 a NFR14.4)

### Step 20 — CSP: testes da string inteira

- [x] `apps/web/src/middleware.test.ts` e `apps/admin/src/middleware.test.ts`: um teste novo em cada um, que compara a CSP inteira, com o nonce trocado por um marcador, à string de hoje. No admin, o `style-src 'self' 'unsafe-inline'` de hoje está incluído.
- [x] Os middlewares não mudam.
- (BR6.3; NFR12.2)

### Step 21 — Specs de ponta a ponta que leem texto (ajustar)

- [x] `apps/web/e2e/u1-walking-skeleton/smoke.spec.ts` (linhas 38, 54 e 65): de `unknown` para "desconhecido".
- [x] `apps/web/e2e/zz-discovery-paper/discovery-paper.spec.ts` (linha 98): `not.toContainText('desconhecido')`.
- [x] `apps/web/e2e/u1-walking-skeleton/keyboard.spec.ts`: o número de paradas medido.
- [x] Os specs que buscam o h1 pelo `data-testid` continuam sem mudança, porque o testid é o mesmo.
- [x] Nenhum caso apagado.
- (US1.2, US1.3; BR2.8, BR3.3, BR7.8; NFR1.1, NFR1.4, NFR10.2)

### Step 22 — Spec da fatia (implementar)

- [x] Novo `apps/web/e2e/canvas-fidelity-slice/slice.spec.ts`, só de leitura, com uma única entrada da conta do smoke e a coleta de `securitypolicyviolation` e das mensagens de CSP do console do começo ao fim. O roteiro:
  1. tema claro: entrada com o painel e os dois links públicos;
  2. entrar;
  3. h1 no `header` com o selo de modo da conta dentro e a marca "MemeTrade";
  4. "desconhecido" no scanner;
  5. "Tema escuro", recarregar e repetir as conferências;
  6. sair e conferir a entrada no tema escuro;
  7. nenhuma violação de CSP.
- [x] O spec roda só na CI.
- (US1.5; BR7.1; NFR3.1, NFR12.6)

### Step 23 — Suíte de capturas (implementar)

- [x] `apps/web/e2e-captures/captures.spec.ts`:
  - o álbum `u4-admin` passa aos dois temas (`themesOf`);
  - entra a captura da entrada do admin;
  - o `RECORD` não muda.
- [x] O workflow não muda. O run roda na CI, por `workflow_dispatch`, pelo fundador.
- (US1.6; BR7.10; NFR4.2)

### Step 24 — Testes antigos de lista fechada antes do push

- [x] Rodar no Jest local:
  - `theme.test.ts` dos dois apps;
  - `apps/admin/src/lib/theme/parity.test.ts`;
  - `font-guard.test.ts` dos dois apps;
  - `real-lint.test.ts` dos dois apps, sem mudança;
  - os guardas de h1;
  - a varredura nos dois apps.
- [x] Depois, `pnpm --dir apps/web exec jest --coverage` e `pnpm --dir apps/admin exec jest --coverage`, para conferir o piso de 80%.
- [x] Rodar lint, `format:check` e `typecheck` dos dois apps.
- [x] O `verify.sh` não roda localmente.
- (US1.6; BR7.9, BR7.12; NFR1.3, NFR2.1, NFR15.1; `project.md`, 2026-12-13)

### Step 25 — Contagem de casos e causa de 110 × 125

- [x] `playwright test --list` sobre as pastas do `verify.sh`, sem rodar specs.
- [x] Contar contra a base de 110 do `0367a99`.
- [x] Comparar a lista do `6dab7e7` com a do `0367a99` para achar a causa da diferença para 125.
- [x] Registrar os dois resultados no resumo e levá-los ao fundador.
- (US1.5, US1.6; BR7.3, BR7.8; NFR1.1, NFR1.2)

### Step 26 — Texto pronto para o fundador e prova do ponto de controle

- [x] No resumo da Unit, entregar o texto pronto da linha do `verify.sh` (`e2e/canvas-fidelity-slice` depois de `e2e/theme-first-paint`) e do `timeout-minutes: 180` do `captures.yml`, como em `infrastructure-design/cicd-pipeline.md`, com a ordem obrigatória: o commit do código no remoto antes da linha.
- [ ] No ponto de controle:
  - conferir `git grep -q 'e2e/canvas-fidelity-slice' HEAD -- scripts/verify.sh`;
  - rodar `bash scripts/verify-checkpoint.sh`;
  - registrar o SHA, o run do `ci`, o run do `captures` (número, artefato e duração) e a comparação lado a lado de `Estilo`, `WebNav`, `WebTop` e `Entrar`.
- (US1.5, US1.6; BR7.1, BR7.2, BR7.4, BR7.5; NFR3.2, NFR4.1)

### Step 27 — Documentação e rastreio

- [x] Escrever o resumo da geração de código, com:
  - os ajustes de teste;
  - a contagem;
  - a causa de 110 × 125;
  - o tamanho, o SHA-256 e o `dist.integrity` da fonte;
  - a lista de telas migradas;
  - o texto pronto.
- [x] Escrever o `source-manifest.json` com todos os arquivos criados ou mudados em `apps/`.
- [x] Escrever o `traceability.json` da geração de código, com uma linha por AC e BR da Unit.
- (US1.6)

## Rastreio dos passos às histórias

| História | Passos |
|---|---|
| US1.1 | 2, 3, 4, 5 |
| US1.2 | 6, 7, 8, 9, 10, 11, 12, 13, 21 |
| US1.3 | 16, 17, 21 |
| US1.4 | 14, 15 |
| US1.5 | 22, 25, 26 |
| US1.6 | 1, 3, 18, 19, 20, 23, 24, 25, 26, 27 |

## Assumptions & Open Questions

None.
