# Plano de código — U1 `u1-web-foundation`

## Summary

Monta a base do novo visual no `apps/web`: Tailwind v4, tema único, componentes do shadcn/ui, diálogos base com o Radix, nonce da CSP até o Radix e a moldura nova.
Migra as telas entrar, painel e scanner sem mudar textos, rotas, `data-testid` nem comportamento; as outras 17 telas seguem com o CSS antigo, que passa a ler as variáveis novas.
Prova a CSP estrita com um teste do `buildCsp`, regras do ESLint com amostras e um spec novo de ponta a ponta, que o responsável acrescenta ao `verify.sh` antes do commit.

Base:

- `construction/u1-web-foundation/functional-design/`: `functional-spec.md`, `frontend-components.md`, `rules.md` (BR1.1 a BR1.24);
- `construction/u1-web-foundation/nfr-requirements/`: NFR3.x, NFR4.x, NFR6.1, NFR7.x, NFR8.1, NFR9.x, NFR10.1;
- `construction/u1-web-foundation/nfr-design/` e `infrastructure-design/`;
- `inception/contract-design/contract-summary.md`: C1 a C5;
- `inception/units-generation/unit-of-work-story-map.md`: US1.1 a US1.5, US5.1, US5.2.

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

**Ordem nesta Unit:** toda a U1 fica nas "demais camadas": interface, configuração e testes de segurança do código. Por isso cada camada é implementada e, em seguida, testada. Não há núcleo financeiro, dado pessoal, carteira nem regra de exclusão nesta Unit.

## Passos

### Passo 1 — Linha de base (antes de qualquer mudança)

- [x] Rodar `next build` no commit `182af9b` e guardar a coluna "First Load JS" das 20 rotas.
- [x] Contar os arquivos de spec e os casos (`playwright test --list`) e guardar a linha de base. O número 79 vem do intent anterior.

Esses números vão para o `code-summary.md`. *Histórias:* US5.2 (AC5.2.2), US1.5 (AC1.5.3); NFR9.1.

### Passo 2 — Confirmar o executor de testes

- [x] Rodar o comando Jest do `unit-test-instructions.md` com os testes de hoje das telas da U1 e confirmar que ele roda verde antes de qualquer mudança.

*Histórias:* US5.1 (AC5.1.2).

### Passo 3 — Dependências e lista fechada

- [x] Instalar com versões exatas, publicadas há mais de 5 dias, e o lockfile atualizado:
  - em `dependencies`: `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-slot`, `@radix-ui/react-label`, `@radix-ui/react-separator`, `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority` e `get-nonce` (na versão que o Radix resolve);
  - em `devDependencies`: `tailwindcss` (v4) e `@tailwindcss/postcss`.
- [x] Conferir que o `@tailwindcss/postcss` aceita o PostCSS 8.5.28 do `pnpm.overrides`. Se não aceitar, parar e levar a decisão ao fundador.
- [x] Atualizar a lista fechada do `src/features/real/real-lint.test.ts` com os nomes exatos.

*Histórias:* US1.2 (AC1.2.1, AC1.2.5); NFR4.1 a NFR4.4; BR1.6, BR1.10.

### Passo 4 — Tailwind, tema e convivência com o CSS antigo

- [x] Criar o `apps/web/postcss.config.mjs` com `@tailwindcss/postcss`.
- [x] Criar `src/app/theme.css` com:
  - as variáveis do contrato C1 (valores do `design-system-mapping.md`, com `--input: #66728a`);
  - `--font-sans` e `--font-mono`;
  - o mapa `@theme inline`;
  - a regra global de `prefers-reduced-motion`, que zera transição e animação, inclusive o pulso do `Skeleton`.
- [x] Reescrever `src/app/globals.css`: `@import "tailwindcss"`, o tema, e por último o `legacy.css`.
- [x] Mover para `src/app/legacy.css` as regras antigas que as 17 telas não migradas ainda usam, trocando as cores antigas pelas variáveis novas.
- [x] Remover o `tokens.ts` do web e o `:root` antigo.

*Histórias:* US1.1 (AC1.1.1); BR1.1, BR1.22; NFR7.2.

### Passo 5 — Testes do tema

- [x] `src/app/theme.test.ts`:
  - contraste de 4,5:1 nos pares de texto e de 3:1 em `--input` e `--ring`, sobre `background`, `card` e `popover`;
  - caso de paridade com o `apps/admin/src/app/theme.css`, que fica `it.todo('liga na U4: …')` enquanto o arquivo não existir.
- [x] Ajustar `src/lib/shell.test.tsx` e `src/features/real/components/base.test.tsx` para lerem o `theme.css` em vez do `tokens.ts`, conferindo o mesmo contraste.

*Histórias:* US1.1, US5.1 (AC5.1.4); BR1.2, BR1.3.

### Passo 6 — Fontes

- [x] Carregar Inter (400, 500, 600) e JetBrains Mono (400) por `next/font/google` no `layout.tsx`, com `display: swap`, subconjunto `latin` e as variáveis `--font-sans` e `--font-mono`.
- [x] Criar um mock de `next/font/google` no `jest.setup.ts`.
- [x] Classe utilitária para endereços: mono, com encurtamento no meio pelo formatador de hoje.

Uma falha de download de fonte no build da imagem conta como falha de infraestrutura: repete-se só o job. Se a falha se repetir, a saída é o `next/font/local`. *Histórias:* US1.1 (AC1.1.2); BR1.4; NFR9.4.

### Passo 7 — Nonce da CSP até o Radix

- [x] Criar `src/lib/csp/NonceProvider.tsx` (cliente):
  - recebe `nonce: string | null`;
  - chama `setNonce` do `get-nonce` uma vez, num efeito, só no navegador e nunca na renderização;
  - oferece o valor por `useNonce()`;
  - com o nonce ausente, não faz nada.
- [x] Mudar o `layout.tsx` para `async`: ele lê `(await headers()).get('x-nonce')` e envolve os providers de hoje no `NonceProvider`.
- [x] Testes: o `setNonce` é chamado uma vez com o nonce, nenhuma vez com `null`, e nenhuma vez em `renderToString`; o `useNonce()` devolve o valor.

*Histórias:* US1.5 (AC1.5.2); C5; BR1.19; NFR3.2, NFR3.3.

### Passo 8 — Política da CSP fixada em teste

- [x] Acrescentar casos ao `src/middleware.test.ts`:
  - o `buildCsp(nonce, origin, false)` contém `style-src 'self' 'nonce-<n>'` exato;
  - `style-src` e `script-src` não contêm `'unsafe-inline'`;
  - `'unsafe-eval'` continua só em desenvolvimento.

Nenhuma mudança na política. *Histórias:* US5.1 (AC5.1.3); NFR3.1.

### Passo 9 — ESLint contra estilo inline e HTML cru

- [x] Acrescentar ao `apps/web/eslint.config.mjs`, com nível de erro em `src/`:
  - `react/forbid-dom-props` e `react/forbid-component-props` com `forbid: ['style']`;
  - `react/no-danger`.
- [x] Acrescentar ao `real-lint.test.ts` amostras por stdin, com `<div style={{}}>`, `<Componente style={{}}>` e `dangerouslySetInnerHTML`, esperando cada regra.

*Histórias:* US1.2, US5.1 (AC5.1.3, AC5.1.9); BR1.7; NFR3.4, NFR3.5.

### Passo 10 — Componentes do shadcn/ui

- [x] Criar `src/lib/utils.ts` (`cn`) e, em `src/components/ui/`: `button`, `badge`, `alert`, `card`, `table`, `skeleton`, `sheet`, `dialog`, `alert-dialog`, `input`, `label`, `separator` e `native-controls.ts` (classes de `select`, `checkbox` e `radio` nativos).
- [x] Os componentes usam só classes, nunca `style`, e não trazem texto de interface.
- [x] Testes de 5 a 8 casos por componente: variantes, `asChild`, classes do anel de foco, `aria`, `Sheet` com foco preso e devolvido, e `Badge` `unknown` com ícone e texto.

*Histórias:* US1.2 (AC1.2.2, AC1.2.3), US5.1 (AC5.1.5); BR1.7, BR1.8.

### Passo 11 — Diálogos base com o Radix por dentro

- [x] Reescrever `src/features/bots/Dialog.tsx` e `src/features/real/components/ModalDialog.tsx` sobre o `Dialog` e o `AlertDialog` do Radix. Mantêm as mesmas propriedades, títulos, papel (`role`) e `data-testid`, o foco no primeiro elemento e a devolução a `returnFocusTo`.
- [x] Rodar os testes de hoje dos diálogos (bots, REAL, feedback) e ajustar só o que ler marcação que mudou, listando o ajuste.

Nenhum diálogo de tela muda. *Histórias:* US5.1 (AC5.1.5); C3; BR1.21.

### Passo 12 — Moldura

- [x] Reescrever `AppShell`, `PrimaryNav` e `NoticesRegion`, e criar `TopBar` e `Logo` em `src/components/shell/`:
  - barra lateral de 240 px a partir de 1280 px;
  - botão de menu com `Sheet` abaixo disso;
  - selo Simulado;
  - `WalletBadge` só com o visual novo e sem menu;
  - `SiteFooter` e `FeedbackButton` com o visual novo;
  - `DesktopOnlyNotice` em `Alert`;
  - ícone "M" da aba.
- [x] Manter `NAV_ITEMS`, `aria-current`, o item REAL condicional, o link de pular e todos os `data-testid`.
- [x] Testes: `aria-current`, item REAL, `Sheet` abaixo de 1280 px, foco devolvido, selo Simulado, logotipo.

*Histórias:* US1.1 (AC1.1.3), US1.3 (AC1.3.1 a AC1.3.4); C4; BR1.5, BR1.11 a BR1.14.

### Passo 13 — Telas W1 a W3

- [x] `LoginScreen` (W1): cartão centralizado, botões das carteiras, aviso de assinatura e erro `login-rejected` em `Alert`.
- [x] `DashboardScreen` (W2): `DashboardModeCards`, `BotsCard`, `CardError`, `PauseButton`, `DataNoticesBanner`, `LastTradeLine` e `ReconciliationLine`, com os cartões Simulado e Real separados.
- [x] `ScannerScreen` (W3): `DataSourceNotice`, `ScannerFiltersForm` com `<select>` nativos estilizados, `ScannerTable` com `TableScroll`, `MarketValueCell` e `RiskCell` com a dica própria, `AssessmentPanel` e selo `unknown`.
- [x] Estados por tela como na seção 2 do `functional-spec.md`: o elemento de hoje mais um `Skeleton` decorativo, sem temporizador, sem `correlationId` novo e sem ação nova.
- [x] Rodar os testes de hoje das três telas e ajustar o `features/dashboard/dashboard-layout.test.ts`, que lê o CSS antigo do painel, para conferir o mesmo comportamento em 360 px com as classes novas. O ajuste fica listado.

*Histórias:* US1.4 (AC1.4.1 a AC1.4.4), US1.2 (AC1.2.4); BR1.9, BR1.15 a BR1.18.

### Passo 14 — Spec novo da CSP e larguras

- [x] Criar `apps/web/e2e/csp-radix/csp.spec.ts`, que só lê e não usa o prefixo `zz-`. Ele:
  - entra com a conta do smoke e escuta `securitypolicyviolation` e os erros de CSP do console;
  - abre o diálogo de feedback e confere o nonce no `<style>` da trava de rolagem;
  - abre o menu a 390 px, que abre o `Sheet`, e confere o mesmo;
  - confere a duração das transições com `emulateMedia` (até 200 ms, e 0 com movimento reduzido);
  - abre W1 a W3 e procura `style=` no HTML entregue pelo servidor. Em W2 e W3, que dependem da sessão, o HTML lido é o da resposta do servidor depois do login, e a limitação fica escrita no próprio spec;
  - falha em qualquer violação.
- [x] Estender a conferência de largura em 360 px às telas W1 a W3.

*Histórias:* US1.5 (AC1.5.1), US5.1 (AC5.1.3, AC5.1.6, AC5.1.7); BR1.20, BR1.22, BR1.23; NFR3.6, NFR6.1, NFR7.1.

### Passo 15 — Verificação da Unit

- [x] Rodar os comandos do `unit-test-instructions.md` (Jest da Unit, lint, tipos, formatação) e o Jest completo do `apps/web` com cobertura, para conferir os 80%.
- [x] Rodar o `next build` e guardar a tabela "depois", explicando as rotas com aumento acima de 20%.

*Histórias:* US5.1 (AC5.1.2, AC5.1.9), US5.2 (AC5.2.2); NFR9.2, NFR9.3, NFR10.1.

### Passo 16 — Evidências do ponto de controle e documentação

- [ ] Gerar as capturas de W1 a W3 e de um erro, um vazio e um `unknown`, em 1280 px e 360 px.
- [x] Preparar a lista da conferência à mão no Firefox, no Safari, no Chrome do Android e no Safari do iPhone.
- [x] Escrever o `code-summary.md` com:
  - os arquivos;
  - os testes ajustados e o motivo de cada um;
  - as tabelas de tamanho;
  - a contagem de specs;
  - o pedido ao responsável para acrescentar `e2e/csp-radix` ao `scripts/verify.sh` antes do commit.
- [x] Escrever o `traceability.json` com os ACs da Unit.

*Histórias:* US5.2 (AC5.2.1, AC5.2.3), US1.5 (AC1.5.3); BR1.24.

## Fora deste plano

- As outras 17 telas (U2 e U3) e o `apps/admin` (U4).
- O Select, o Tooltip, as Tabs e o DropdownMenu do Radix entram na Unit que os usar.
- Os workflows da CI e o `scripts/verify.sh` são do responsável.
