# Plano de código — U4 `u4-admin`

## Summary

Leva ao `apps/admin` a base que a U1 montou no web: tema copiado (com paridade ligada nos dois apps), Tailwind v4, componentes do shadcn/ui copiados, fontes por `next/font`, ESLint sem `style` e lista fechada nova.
Reescreve a moldura do admin e os dois diálogos com o Radix por dentro e migra as 17 telas sem mudar textos, rotas, chamadas à API, `data-testid` nem comportamento; o CSS antigo do admin sai.
Prova a largura em 360 px e a CSP no navegador com o spec novo `e2e/u4-admin-width`, que o responsável acrescenta ao `verify.sh` logo depois de `e2e/u8-admin-feedback`.

Base:

- `construction/u4-admin/functional-design/`: `functional-spec.md`, `frontend-components.md`, `rules.md` (BR4.1 a BR4.23);
- `construction/u4-admin/nfr-requirements/`: NFR2.2, NFR3.9, NFR3.10, NFR4.7 a NFR4.10, NFR5.2, NFR6.3, NFR7.4, NFR8.3, NFR9.8 a NFR9.11, NFR10.4;
- `construction/u4-admin/nfr-design/` e `infrastructure-design/`;
- `inception/contract-design/contract-summary.md`: C1 a C4;
- `inception/units-generation/unit-of-work-story-map.md`: US4.1 a US4.4, US5.1, US5.2.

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
      "text": "- **Methodology**: custom\n- **Ordering**: No núcleo financeiro (limites de risco, ledger, P&L e deduplicação), na lógica de dados pessoais (anonimização, exclusão, novo aceite dos termos e expurgos) e na lógica da carteira do bot, do saque e da política de assinatura do TxSigner (inclusive os estados e a idempotência das ordens REAL), na seleção de tokens da descoberta automática e nas regras de exclusão do bot (REAL só parado e sem posição aberta, recusa com fechamento pendente e apagamento de verdade só do rascunho que nunca operou) escrevemos os testes antes do código a partir da regra de negócio, e em todas as demais camadas implementamos cada camada testável e, em seguida, escrevemos e executamos os testes dessa camada.\n- **Methodology evidence**: decisão do responsável do projeto na entrevista\n  (Q10, opção A). TDD no núcleo financeiro porque código gerado com IA tende a\n  passar em testes escritos depois sobre o próprio código; com o teste escrito\n  antes, ele valida o requisito e não a implementação. Test-after no restante\n  (UI, adaptadores, configuração) mantém o ritmo de um desenvolvedor solo. No\n  intent `261109-termos-lgpd` (Q5, opção A), a ordem de testes antes do código\n  foi estendida à lógica de dados pessoais. No intent `261113-trading-real-bot`,\n  o NFR8 estendeu a ordem à lógica de carteira e saque, e o plano de Bolts pediu\n  os testes de ataque da política do TxSigner (B1) e os de estados e\n  idempotência da execução REAL (B4) antes do código. No intent\n  `261121-paper-real-unico`, o P&L REAL por bot (custo médio por bot e rateio\n  das vendas sem bot) já está dentro de \"P&L\" no núcleo financeiro, e os\n  cenários são escritos antes do código (CT-15 do registro de restrições). O\n  intent `261201-mainnet-beta-launch` (escopo `infra`) não muda a metodologia: a\n  decisão de não ter devnet muda onde a implantação é provada, não como os\n  testes são escritos. No intent `261201-bot-delete-discovery` (Q2, opção A), a\n  ordem de testes antes do código foi estendida à seleção de tokens da descoberta\n  automática, porque ela decide sozinha o que um bot REAL compra (risco R1,\n  aceito pelo fundador), e às regras de exclusão do bot, que protegem o\n  histórico financeiro. O intent\n  `261206-frontend-redesign` (escopo `mvp`) não muda a metodologia: é uma\n  mudança só de visual, sem regra de negócio nem contrato novo, e fica inteira\n  nas \"demais camadas\" (implementar a camada e, em seguida, escrever e executar\n  os testes dela).\n- **Volume de testes**: o volume do projeto continua `Comprehensive`; cada intent\n  segue a Test Strategy que o próprio estado registra (o intent\n  `261121-paper-real-unico` registra `Standard`; o `261201-mainnet-beta-launch`\n  e o `261201-bot-delete-discovery` também registram `Standard`) [Q8]. O piso\n  de cobertura abaixo é somado à estratégia e nunca a substitui. O intent\n  `261206-frontend-redesign` também registra `Standard`.\n- **Piso de cobertura**: 80% de cobertura de linhas, medido separadamente no\n  backend (JaCoCo, unitários e integração mesclados), no TxSigner (JaCoCo) e em\n  cada app web (Jest, `coverageThreshold.global.lines = 80`). As exclusões ficam\n  listadas na configuração da ferramenta, nunca decididas na hora. A ferramenta\n  falha o build abaixo do piso. O piso não pode ser reduzido para fazer uma etapa\n  passar.\n- **Testes obrigatórios por risco**: toda mudança que toque essas áreas inclui ou\n  mantém verdes os testes de:\n  - isolamento entre contas (tenants), inclusive acesso a recurso de outra conta\n    por ID (devolve 403 ou 404 e nunca o dado) e tarefas em segundo plano que\n    também validam o tenant;\n  - separação entre REAL e PAPER (saldo, ordens, ledger, posições e P&L),\n    inclusive na visão única: cada bloco e cada total por modo mostram só o\n    próprio modo, e os modos nunca são somados [Q8];\n  - deduplicação por chave de idempotência;\n  - violação de limites autorizados e controles de risco;\n  - dado de mercado ausente vira `unknown`, nunca zero;\n  - pausa do bot impede novas operações;\n  - ledger sem edição: UPDATE ou DELETE em lançamento falha e a correção só\n    acontece por lançamento compensatório;\n  - P&L com cenários determinísticos de resultado conhecido, em aritmética\n    decimal e unidades de token;\n  - REAL desligado por padrão: com a configuração padrão (API, worker e\n    TxSigner), nenhuma carteira do bot é criada, nenhum caminho assina ou envia\n    transação e nenhuma assinatura é pedida ao KMS;\n  - login sem reutilização de assinatura: nonce reutilizado ou assinatura\n    expirada são rejeitados, e a assinatura de login não serve para autorizar\n    trading;\n  - a anonimização não deixa o endereço da carteira em nenhuma tabela nem log\n    consultável;\n  - a versão nova dos termos exige novo aceite antes de qualquer outra rota,\n    **exceto** a leitura da carteira do bot (`GET /api/v1/real/bot-wallet`) e as\n    rotas de saque (`/api/v1/real/bot-wallet/withdrawals` e\n    `/api/v1/real/bot-wallet/withdrawals/{withdrawalId}`), que continuam\n    disponíveis sem o novo aceite para o usuário sempre poder tirar o próprio\n    dinheiro; o teste cobre as duas metades: as rotas da exceção respondem sem o\n    novo aceite e todas as demais respondem `403 TERMS_REACCEPTANCE_REQUIRED`;\n  - saque só para a carteira principal registrada: qualquer outro destino é\n    recusado pela API e pelo TxSigner, e o saque continua disponível com o kill\n    switch acionado, com o REAL desligado e sem a liberação vigente;\n  - a política de conteúdo do TxSigner (ADR-004) recusa toda transação fora da\n    lista: programa fora da lista, assinante ou pagador diferente da carteira do\n    bot, destino fora da carteira do bot ou da carteira principal, saída mínima\n    abaixo da cotação menos a derrapagem, troca de autoridade, fechamento de\n    conta para terceiros e valor acima do teto autorizado; cada recusa registra o\n    motivo;\n  - uma única transação por ordem REAL: repetir a ordem com a mesma\n    `Idempotency-Key`, reprocessar a decisão da fila ou repetir depois de uma\n    ordem ambígua nunca gera segunda transação;\n  - excluir um bot nunca altera nem apaga lançamento do ledger PAPER ou REAL, e o\n    bot excluído continua nas linhas de P&L do próprio modo\n    [Q3, 261201-bot-delete-discovery];\n  - só o rascunho que nunca operou é apagado de verdade; qualquer outro bot é só\n    marcado como excluído;\n  - bot REAL só é excluído parado e sem posição aberta; nos demais estados a\n    exclusão é recusada com erro de domínio auditado;\n  - bot excluído não roda ciclo nem gera ordem;\n  - excluir, desfazer ou listar um bot de outra conta responde 404 e nunca o\n    dado;\n  - a descoberta automática nunca escolhe token com campo do filtro `unknown` e\n    nunca passa de 10 tokens por ciclo, no PAPER e no REAL;\n  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la.\n- **Defeitos**: todo defeito corrigido ganha um teste de regressão que o\n  reproduz.\n- **Acessibilidade**: sem portão automático de acessibilidade na CI por enquanto.\n  Os critérios básicos de acessibilidade do beta definidos em `project.md`\n  continuam valendo.\n- **Determinismo**: relógio injetável (sem `now()` direto no domínio), seeds\n  fixas e nenhum acesso de rede real nos testes; adaptadores de mercado usam\n  fixtures gravadas. Testes de integração usam as mesmas migrações da aplicação\n  sobre PostgreSQL real em contêiner (Testcontainers) e não dependem de estado\n  compartilhado nem da ordem de execução. Fixtures nunca usam carteira, mint ou\n  dados pessoais reais. No REAL, a rede é o validador Solana local (com contas\n  clonadas para os swaps), o KMS é simulado no ambiente local e as respostas da\n  Jupiter e do RPC usadas em testes de unidade são gravadas; nenhum teste da CI\n  usa devnet, mainnet, KMS real ou chave real.\n- **Ambientes de teste**: a CI roda em Linux; o desenvolvimento local é no\n  Windows. O fim de linha é padronizado em LF por `.gitattributes` e\n  `.editorconfig` para que os testes deem o mesmo resultado nos dois ambientes.\n  **Sem devnet** [Q3, 261201]: a pré-produção é o ambiente local (Docker Compose\n  com o validador Solana local e o KMS simulado), a CI e o workflow `load-test`;\n  não existe ambiente de teste na nuvem além da própria mainnet, usada antes dos\n  convites como descrito em `## Deployment`.\n- **Frequência**: em toda mudança e no push para `main` rodam os testes de\n  unidade e de integração de todas as partes (backend, TxSigner, `apps/web` e\n  `apps/admin`), com o piso de cobertura, e mais o `scripts/verify.sh`. O\n  `verify.sh` com todos os specs de ponta a ponta é a suíte completa; no push\n  para `main` o job `e2e` roda a mesma suíte uma segunda vez, depois dos demais\n  jobs verdes.\n- **Testes da IaC**: os testes do Terraform (`infra/terraform/tests/`), o\n  `terraform validate` e o Checkov existem e rodam à mão; levá-los para a CI é\n  pendência do responsável [Q5]. Antes do primeiro `apply` da mainnet, os testes\n  do Terraform rodam com as raízes já sem a conta devnet e passam\n  [Q1, 261201].\n- **Testes instáveis**: teste instável é tratado como defeito e nunca é ignorado\n  em silêncio.\n- **Ferramentas**: JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend e no\n  TxSigner; Jest com Testing Library nos dois apps; Playwright para ponta a ponta;\n  `node:test` nos cenários de carga.\n- **Desempenho**: nenhum portão de desempenho ou carga até que os requisitos não\n  funcionais definam metas numéricas; o workflow `load-test` é manual. Sem a\n  devnet, uma implantação na mainnet que mude código do REAL, do TxSigner ou de\n  uma leitura pesada (P&L, posições) só sai com um run verde do `load-test`\n  (cenário `real` ou o cenário da área) do mesmo SHA [Q4, 261201].\n- **Troca de visual nos apps web: o que não muda** [C-05, C-06, C-08, C-15;\n  Q6, 261206-frontend-redesign]: uma troca de visual nos apps web mantém os 79\n  specs de ponta a ponta sem mudança. Os `data-testid`, os\n  atributos `data-status` e `data-deleted`, os `id` que os specs procuram, os\n  papéis, os rótulos, os textos e a estrutura que os specs leem (tabelas com\n  `tbody`, `tr` e `td`, título h1 por tela, diálogos com nome acessível,\n  `columnheader`, `listitem`) continuam iguais. O piso de 80% do Jest continua\n  em cada app, os componentes copiados para `src/components/ui` contam na\n  cobertura (sem exclusão nova no `collectCoverageFrom`) e cada componente\n  copiado que uma tela usa ganha testes. Os testes de contraste continuam e\n  passam a ler o tema novo. Os specs que medem a rolagem lateral em 320 px e\n  360 px continuam valendo. Os testes de segurança que leem o código\n  (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`,\n  `guest-bundle-test.mjs`) continuam verdes, e qualquer mudança neles exige\n  decisão registrada do responsável.\n- **Testes Jest numa troca de visual** [Q6, 261206-frontend-redesign]: os specs\n  de ponta a ponta não mudam. Um teste Jest só é ajustado quando o componente\n  novo muda a marcação que ele lê; o ajuste confere o mesmo comportamento, não\n  baixa a cobertura e é listado no resumo da Unit.\n- **Lista fechada de dependências** [Q1, 261206-frontend-redesign]: o teste\n  `features/real/real-lint.test.ts` dos dois apps (U6-NFR1.3) continua sendo\n  uma lista fechada das `dependencies`. Ela passa a aceitar, pelo nome exato,\n  os pacotes de interface que os apps usam (os pacotes do Radix usados,\n  `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`); o SDK\n  Solana e qualquer biblioteca de transação continuam proibidos. Um pacote novo\n  de produção entra na lista só com decisão registrada do responsável.\n- **Controles que os testes dirigem** [Q2, Q3, Q4, Q5, 261206-frontend-redesign]:\n  - `<select>`, rádio e caixa de seleção que um spec (`selectOption`, `check()`)\n    ou um teste Jest (`selectOptions`) dirige continuam elementos nativos, com o\n    visual do Tailwind; o `Select`, o `RadioGroup`, o `Checkbox` e o `Switch` do\n    Radix só entram onde nenhum teste dirige o campo;\n  - a dica própria de `MarketValueCell` e de `RiskCell` (`role=\"tooltip\"` filho\n    da célula, escondida por `hidden`) continua, só com o visual novo; o\n    `Tooltip` do Radix só entra em dicas que nenhum spec lê, como o ícone de\n    cobertura do scanner;\n  - o elemento do `SystemStatusPage` do admin que leva\n    `data-state=\"known|unknown\"` nunca vira componente do Radix (que escreve o\n    próprio `data-state`), e um teste Jest confere esse atributo."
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
  "input_sha256": "sha256:aeaa16c8bb94a72ee1400793140211e3b9fe26a06cde6f5ae45fc35c8acb7f83",
  "contract_sha256": "sha256:7a70c866d83506b9ab92ab2f609b7f25b9fe62cdb14c300f2d7eea25a3831cfb"
}
```

**Ordem nesta Unit:** toda a U4 fica nas "demais camadas" (interface, configuração e testes do admin), então cada camada é implementada e, em seguida, testada. As telas de anonimização e de ações do REAL só trocam o visual e continuam chamando a API de hoje, cujas regras já têm os testes de hoje.

## Passos

### Passo 1 — Linha de base (antes de qualquer mudança no `apps/admin`)

- [x] Rodar `docker build --target build` do `apps/admin/Dockerfile` no commit de partida e guardar a coluna "First Load JS" de todas as rotas do admin.
- [x] Rodar o Jest do admin com cobertura e guardar os números de partida.

*Histórias:* US5.2 (AC5.2.2); NFR9.8.

### Passo 2 — Confirmar o executor de testes

- [x] Rodar o comando Jest do `unit-test-instructions.md` com os testes de hoje do admin e confirmar que passa antes de qualquer mudança.

*Histórias:* US5.1 (AC5.1.2).

### Passo 3 — Dependências e lista fechada

- [x] Instalar no admin, com as mesmas versões exatas do `apps/web/package.json` e o lockfile do admin atualizado:
  - em `dependencies`: `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-slot`, `@radix-ui/react-label`, `@radix-ui/react-separator`, `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority` (sem `get-nonce`);
  - em `devDependencies`: `tailwindcss` e `@tailwindcss/postcss`.
- [x] Atualizar a lista fechada do `apps/admin/src/features/real/real-lint.test.ts` com esses nomes exatos.

*Histórias:* US4.1; NFR4.7 a NFR4.9; BR4.2, BR4.4.

### Passo 4 — Tailwind, tema e fontes

- [x] Criar `apps/admin/postcss.config.mjs` igual ao do web.
- [x] Copiar `apps/web/src/app/theme.css` para `apps/admin/src/app/theme.css`, byte a byte.
- [x] Reescrever `apps/admin/src/app/globals.css` só com `@import "tailwindcss"`, o tema e a camada base, levando as regras antigas para classes nos componentes, à medida que cada tela migra (passos 8 e 9). No fim, nenhuma regra escrita à mão fica.
- [x] Remover `src/lib/theme/tokens.ts` e o `:root` antigo. Os testes de contraste passam a ler o `theme.css`, com 4,5:1 nos pares de texto e 3:1 em `--input` e `--ring`.
- [x] Ligar o teste de paridade nos dois apps: o `it.todo` do `apps/web/src/app/theme.test.ts` vira caso real, e o admin ganha o mesmo teste.
- [x] Carregar Inter e JetBrains Mono por `next/font/google` no `layout.tsx` do admin, com as variáveis do web, e acrescentar o mock de `next/font/google` ao `jest.setup.ts` do admin.

*Histórias:* US4.1 (AC4.1.1), US5.1 (AC5.1.4); BR4.1, BR4.21; NFR5.2, NFR9.11.

### Passo 5 — ESLint sem `style` e sem HTML cru

- [x] Acrescentar ao `apps/admin/eslint.config.mjs`, como no web: `react/forbid-dom-props` e `react/forbid-component-props` com `forbid: ['style']`, e `react/no-danger`.
- [x] Acrescentar ao `real-lint.test.ts` do admin as amostras por stdin, esperando cada regra.

*Histórias:* US5.1 (AC5.1.3); BR4.5; NFR3.9.

### Passo 6 — Componentes copiados

- [x] Copiar do web `src/lib/utils.ts` e, em `src/components/ui/`, só os componentes que as telas do admin usam (`button`, `badge`, `alert`, `card`, `table`, `skeleton`, `sheet`, `dialog`, `alert-dialog`, `input`, `label`, `separator`, `native-controls.ts`), com o mesmo código.
- [x] Copiar os testes desses componentes, ajustando só os caminhos de import.
- [x] Reescrever `src/components/TableScroll.tsx` com as classes do tema e `relative`.

*Histórias:* US4.1 (AC4.1.1); BR4.3, BR4.10.

### Passo 7 — Diálogos com o Radix por dentro

- [x] Reescrever `src/components/Dialog.tsx` sobre o `Dialog` do Radix e o `AdminActionDialog` sobre o `AlertDialog`, mantendo:
  - as mesmas propriedades, títulos, papéis, textos e `data-testid`;
  - o foco inicial e a devolução a `returnFocusTo`;
  - o Esc sem efeito onde fecha hoje;
  - o clique fora sem fechar.
- [x] Testes: título como nome acessível, foco inicial, Esc, clique fora sem fechar e foco devolvido. Rodar os testes de hoje dos diálogos e ajustar só os que liam o atributo `open` nativo, listando cada ajuste.

*Histórias:* US4.3 (AC4.3.1); BR4.9.

### Passo 8 — Moldura do admin

- [x] Reescrever `AdminLayout` e `KillSwitchBanner` e ajustar `AdminShell`, `AdminSignIn` e `RestrictedAccess`:
  - barra lateral a partir de 1280 px, com os itens e a ordem de hoje e `aria-current`;
  - botão de menu com `Sheet` abaixo disso;
  - topo com `admin-app-name` ("MemeTrade Admin"), "Administração", `admin-no-personal-data`, a carteira e `admin-sign-out`;
  - `SiteFooter` no fim e o link `admin-skip-to-content` com classes do Tailwind;
  - nenhum aviso de computador.
- [x] Testes: `aria-current`, `Sheet` com foco devolvido, nome do app, "Sair", nota de dados, rodapé e pular para o conteúdo.

*Histórias:* US4.1 (AC4.1.2, AC4.1.3); BR4.7, BR4.8.

### Passo 9 — Telas A1 a A17

- [x] **A1** `SystemStatusPage`: cartões de estado, com o elemento de `data-state` simples.
- [x] **A2** a **A15**: tabelas densas no `TableScroll` com cabeçalho fixo, formulários em `Card` com `Label` e `Input`, controles dirigidos por testes nativos, kill switch com o estado em texto e filtro padrão com os pisos em `aria-describedby` e o histórico ao lado a partir de 1280 px.
- [x] **A16** e **A17**: leitura fora da moldura.
- [x] Estados de carregando, erro e vazio como hoje.
- [x] Rodar os testes de hoje de cada tela e ajustar só o necessário, listando cada ajuste.

*Histórias:* US4.2 (AC4.2.1, AC4.2.2), US4.3 (AC4.3.1, AC4.3.2); BR4.10 a BR4.15.

### Passo 10 — Fim do CSS antigo e teste das durações

- [x] Conferir que o `globals.css` do admin só tem o `@import`, o tema e a camada base, e que nenhuma classe antiga ficou em `src`.
- [x] Copiar do web o teste das durações (classes `duration-` acima de 200, inclusive `duration-[...]`) para o admin.

*Histórias:* US4.4 (AC4.4.1), US5.1 (AC5.1.7); BR4.16, BR4.19; NFR7.4.

### Passo 11 — Spec novo `e2e/u4-admin-width`

- [x] Conferir o limite do endpoint de renovação da sessão do admin e escolher a navegação: `goto` por tela, ou o menu em painel se 17 renovações passarem do limite.
- [x] Criar `apps/web/e2e/u4-admin-width/admin-width.spec.ts` como na seção 1 do `nfr-design/security-design.md`:
  - `test.describe.serial` e entrada com a carteira de administrador;
  - ouvintes de CSP e `afterEach` que esvazia a lista e falha em qualquer violação;
  - espera por um `data-testid` antes de medir 360 px em A1 a A17;
  - telas de detalhe pelo primeiro item da lista, falhando com "sem item para medir";
  - menu em painel com foco devolvido;
  - a dependência de ordem escrita no cabeçalho.
- [x] Pedir ao responsável para acrescentar `e2e/u4-admin-width` ao `scripts/verify.sh`, logo depois de `e2e/u8-admin-feedback`, antes do commit.

*Histórias:* US4.1 (AC4.1.3), US5.1 (AC5.1.3, AC5.1.6); BR4.17; NFR6.3.

### Passo 12 — Verificação da Unit

- [x] Rodar os comandos do `unit-test-instructions.md` (Jest do admin, lint, tipos, formatação e `check:api`) e o Jest completo do admin com cobertura, conferindo os 80%.
- [x] Rodar o Jest do web (`theme.test.ts`) para o caso de paridade agora ligado.
- [x] Rodar o `docker build --target build` do admin e guardar a tabela "depois", explicando as rotas com aumento acima de 20%.

*Histórias:* US5.1 (AC5.1.2, AC5.1.9), US5.2 (AC5.2.2); BR4.18, BR4.22, BR4.23; NFR2.2, NFR9.9, NFR10.4.

### Passo 13 — Evidências e documentação

- [x] Gerar as capturas de A1 a A17 em 1280 px e 360 px, quando o ambiente local estiver de pé; senão, marcar pendente com o motivo.
- [x] Preparar a lista da conferência à mão no Firefox e no Safari.
- [x] Escrever o `code-summary.md` (arquivos, testes ajustados e motivo, tabelas de tamanho, contagem de specs, regras de CSS removidas e o pedido do `verify.sh`).
- [x] Escrever o `traceability.json` com os ACs da Unit.

*Histórias:* US5.2 (AC5.2.1, AC5.2.3), US5.1 (AC5.1.8); BR4.20.

## Fora deste plano

- As telas do REAL do web e a remoção do CSS antigo do web (U3).
- A CSP do admin e os workflows da CI.
- O `scripts/verify.sh`, que é do responsável.
