# Plano de código — U4 `u4-admin`

## Summary

- Builds: o `apps/admin` no visual do canvas, nos dois temas: o tema com a marca grafite, o script do tema com o nonce, o botão "Tema escuro", o kit e o selo de seis variantes copiados do web, os estados nos selos (Q1), a moldura, a entrada, o acesso restrito e as telas A1 a A17
- Touches: `apps/admin/src` (`app/theme.css`, `app/layout.tsx`, `lib/theme/`, `components/ui/`, `components/screen-classes.ts`, `features/layout/`, `features/auth/`, as telas em `features/`), `apps/admin/eslint.config.mjs` (exceção da `react/no-danger` só para o script do tema) e o teste de paridade de `apps/web/src/lib/theme/theme.test.ts`; nada no código de produção do `apps/web`, no `middleware.ts`, nos pacotes nem na CI
- Tests: cerca de 70 testes Jest novos ou ajustados no admin (tema e contraste, script e botão, kit e selo, mapa de estados, moldura e cabeçalho, telas) e o ajuste da paridade no web; nenhum spec de ponta a ponta muda

Base:
- `construction/u4-admin/functional-design/`: `functional-spec.md`, `rules.md` (BR1.1 a BR6.1), `frontend-components.md` e `functional-design-questions.md` (Q1 a Q4);
- `construction/u4-admin/nfr-requirements/` e `nfr-design/`, com as revisões;
- `inception/contract-design/contract-summary.md` (C1 a C3);
- `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md` (US4.1 a US4.3);
- `inception/requirements-analysis/requirements.md`.

A metodologia é a do contrato de testes abaixo (`custom`). A U4 fica inteira nas "demais camadas" (interface): não muda regra de negócio, dado pessoal, REAL nem P&L; ela só desenha o estado que a API já entrega. Por isso cada camada é implementada e, em seguida, testada.

## Regras do trabalho

- **Testes:** os specs de ponta a ponta não mudam. Um teste Jest só é ajustado quando a marcação que ele lê muda, e o ajuste confere o mesmo comportamento. Cada ajuste entra no `code-summary.md`.
- **O que os testes leem fica igual:**
  - textos, `data-testid`, `id`, papéis, rótulos e estrutura;
  - o h1 de cada tela, com o `aria-labelledby` e o foco de hoje;
  - no topo: "Administração", `admin-no-personal-data`, `admin-menu-button`, `admin-menu-sheet`, o `KillSwitchBanner` e o rodapé;
  - no menu: `admin-navigation`, `admin-app-name` e o `textContent` dos links;
  - nas abas do REAL: `admin-real-nav-*`;
  - no kill switch REAL: `admin-real-kill-switch-state`;
  - no estado do sistema: o `dl`/`dt`/`dd` e a `div` com `data-state`.
- **Textos (Q3):** nenhum texto muda, mesmo onde a prancheta muda. A estrutura segue a prancheta só onde nenhum teste nem spec a lê. O que não entra vai para a lista do fundador.
- **Cópias do web (contratos C1 a C3):**
  - o `theme.css` só difere nas linhas `admin_*`;
  - o runtime do tema, o botão e os arquivos do kit são cópias byte a byte dos do web;
  - o código de produção do `apps/web` não muda.
- **O que não muda:**
  - nenhum pacote novo, nenhum `style=` e nenhuma cor fora do tema;
  - ficam como estão o `middleware.ts`, o `jest.config.ts`, o `package.json`, o lockfile, o `Dockerfile` e a CI.
- **Pastas do REAL:** nenhum `localStorage` nas pastas do REAL do admin. O runtime do tema fica em `lib/theme` e o botão em `features/layout`.
- **Commits:** vão para `main`, em inglês, com o prefixo do tipo e `u4-admin`, só quando o fundador pedir.

## Passos

### Step 1 — Conferir o executor de testes
- [x] Rodar o comando da Unit (`unit-test-instructions.md`) antes de mudar código, para ter a linha de base, e registrar o resultado no `code-summary.md`.

### Step 2 — Tema com o grafite, contraste e paridade (US4.1; BR1.1, BR1.2)
- [x] `apps/admin/src/app/theme.css`: só as linhas `admin_*` do C1. `--primary` e `--ring` passam a #0B0D12 no claro e #F2F3F5 no escuro, e `--muted` passa a #24262C no escuro.
- [x] `apps/admin/src/lib/theme/contrast.ts`: cópia do leitor do web, que lê as duas paletas.
- [x] `apps/admin/src/app/theme.test.ts`: nas duas paletas, os pares de hoje do web, mais:
  - o texto sobre a primária grafite;
  - o item ativo do menu (`--foreground` sobre `--muted`);
  - o anel de foco grafite;
  - `--accent-foreground` sobre `--accent`;
  - `--link` sobre `--background` e `--card`;
  - os pares das seis variantes do selo.

  A paridade entre as paletas continua. A paridade com o web passa a aceitar só a lista nomeada das linhas `admin_*`.
- [x] `apps/web/src/lib/theme/theme.test.ts`: a comparação do `theme.css` dos dois apps aceita a mesma lista nomeada e falha em qualquer outra diferença.
- [x] Uma cor que reprove no contraste é ajustada só no `theme.css` e entra na lista do fundador.

### Step 3 — Runtime do tema, script com o nonce e botão (US4.1; BR1.3 a BR1.6)
- [x] `apps/admin/src/lib/theme/`: `theme.ts`, `useTheme.ts` e `ThemeScript.tsx`, cópias byte a byte do web, com os testes do web copiados (`theme.test.ts` do runtime, `ThemeScript.test.tsx`, `theme-script-guard.test.ts`). A guarda varre o `src` do admin.
- [x] `apps/admin/src/features/layout/ThemeToggle.tsx`: cópia do `ThemeToggle` do web, com teste. O nome acessível vem do catálogo do admin, com o mesmo texto do web ("Tema escuro").
- [x] `apps/admin/src/app/layout.tsx`:
  - lê `(await headers()).get('x-nonce')`;
  - põe `<ThemeScript nonce={nonce} />` como primeiro filho de um `<head>` explícito;
  - leva `suppressHydrationWarning` no `<html>`, como o layout do web.

  O `app/layout.test.tsx` confere a leitura do nonce e o script.
- [x] `apps/admin/eslint.config.mjs`: um bloco depois do bloco `src/**`, com `files: ['src/lib/theme/ThemeScript.tsx']` e `react/no-danger: 'off'`, como no web.
- [x] Paridade do runtime: um teste no admin compara `theme.ts`, `useTheme.ts`, `ThemeScript.tsx` e `ThemeToggle.tsx` com os arquivos do web, byte a byte.
- [x] `middleware.ts` sem mudança; o `middleware.test.ts` continua verde.

### Step 4 — Kit, selo e cores do tema (US4.1, US4.2; BR2.1 a BR2.3)
- [x] `apps/admin/src/components/ui/`: cada arquivo que existe nos dois apps passa a ser a cópia do web. Em especial:
  - `badge.tsx`, com as seis variantes e o tamanho `highlight`; saem as variantes antigas;
  - `dialog.tsx`, com `bg-overlay` no lugar de `bg-black/60`.

  Um componente do web que uma tela do admin passe a usar entra copiado, com os testes do web.
- [x] `components/ui/badge-alert.test.tsx` do admin: passa às seis variantes, conferindo o mesmo comportamento.
- [x] Paridade do kit: um teste no admin compara os arquivos de `components/ui` com os do web, byte a byte.
- [x] Guarda de cor solta: um teste que varre o `src` do admin e falha em `bg-[#`, `text-[#`, `bg-black` e `bg-white`.
- [x] `components/screen-classes.ts`: só cores do tema. O `screen-classes.test.ts` acompanha, só onde a classe lida mudar.
- [x] `tsc --noEmit` no admin: nenhum uso restante de variante antiga.

### Step 5 — Mapa de estados para o selo (US4.2, US4.3; BR3.1 a BR3.8)
- [x] `apps/admin/src/lib/status-variants.ts`: funções puras, uma por família.
  - Convite, pedido LGPD (com o prazo), fonte de dados e meta: `Record<união do schema.d.ts, BadgeVariant>`.
  - Liberação do REAL e divergência: uma lista de chaves declarada no módulo.
  - Kill switch: um mapa de booleano para variante, no tamanho `highlight`.
  - Um valor fora do mapa vira `neutral`.
- [x] `status-variants.test.ts`: uma linha por chave de cada família e o valor fora do mapa. A lista da liberação e a da divergência são conferidas contra as chaves de `release` e `divergences.states` em `features/real/messages.ts`.

### Step 6 — Moldura, menu e telas sem moldura (US4.1, US4.2; BR4.1, BR4.2, BR4.4, BR5.2)
- [x] `features/layout/AdminLayout.tsx`, no topo da prancheta `AdminTop`:
  - entram o `ThemeToggle` e o visual novo;
  - ficam "Administração", `admin-no-personal-data`, o botão de menu e o `Sheet`, o `KillSwitchBanner` e o rodapé;
  - o h1 fica nas telas (Q2).
- [x] `features/layout/AdminNav.tsx`, na prancheta `AdminNav`:
  - item ativo em `--muted` com `--foreground` em negrito;
  - ícones do `lucide-react` com `aria-hidden` e sem texto;
  - o texto de `admin-app-name`, os links e o `aria-current` não mudam.
- [x] `features/layout/AdminEntryHeader.tsx` (novo): a marca "MemeTrade Admin" e o `ThemeToggle`. Entra acima do cartão central em `AdminSignIn` e em `RestrictedAccess` (Q4).
- [x] Testes:
  - `AdminEntryHeader.test.tsx`, novo;
  - casos novos em `AdminFrame.test.tsx` para o botão no topo e no cabeçalho;
  - ajustes em `layout.test.tsx`, só onde a marcação lida mudar.

### Step 7 — Telas A1 a A9 (US4.2; BR3.1 a BR3.3, BR3.6, BR3.7, BR3.9, BR5.1, BR5.3, BR5.4)
- [x] A1 `SystemStatusPage`:
  - cartões na superfície e no raio do kit;
  - selos na fonte de dados (BR3.6) e no kill switch (BR3.3, destaque);
  - ficam como hoje: o `dl`/`dt`/`dd`, a `div` com `data-state`, a ordem dos cartões e o texto do `unknown` com o motivo entre parênteses.
- [x] A2 convites: selo do estado (BR3.1); tabela no `TableScroll`.
- [x] A3 feedback, A4 filtro padrão, A5 metas (selo do resultado, BR3.7): visual da prancheta, com a estrutura de hoje onde um teste a lê.
- [x] A6 kill switch: o estado no selo de destaque (BR3.3), e o diálogo de confirmação de hoje.
- [x] A7 a A9 pedidos LGPD: o estado e o prazo nos selos (BR3.2); verificação e conta como texto (BR3.8); o foco no h1 do detalhe continua.
- [x] Símbolos: cada um segue a tabela de `nfr-design/security-design.md`, antes de sair:
  - procurar o literal e o escape Unicode nos testes e nos specs;
  - registrar no `code-summary.md` o destino de cada símbolo.
- [x] Testes: os ajustes dos testes das telas ficam só onde a marcação lida mudar. Casos novos conferem o selo de cada estado mostrado, em cada tela.

### Step 8 — Telas do REAL, A10 a A15 (US4.3; BR3.3 a BR3.5, BR4.3, BR5.1)
- [x] `features/real/components/RealSection.tsx`:
  - as abas viram um trilho de pílulas, com o item atual em destaque;
  - ficam como hoje o `aria-label`, os rótulos, a ordem, o `aria-current` e os `admin-real-nav-*`.
- [x] A10 e A11: a liberação no selo (BR3.4), com o texto de hoje ("Ativa"); as ordens REAL do detalhe ficam como texto (BR3.8).
- [x] A12 divergências: o estado no selo (BR3.5). O botão "Compensar" e a ordem das colunas lidas por teste ficam como estão.
- [x] A13 kill switch REAL: o selo de destaque envolve só a palavra do estado, dentro de `admin-real-kill-switch-state`, junto com o efeito.
- [x] A14 restauração e A15 tokens: visual da prancheta, com o texto de hoje.
- [x] Os valores continuam formatados pelo `features/real/money.ts` do admin, e o ESLint das pastas do REAL continua igual.
- [x] Testes: os ajustes em `real-admin.test.tsx` e nos testes das telas ficam só onde a marcação lida mudar. Casos novos conferem o trilho das abas e os selos.

### Step 9 — Termos e privacidade, A16 e A17 (US4.3; BR4.4, BR5.2)
- [x] `features/legal/LegalPage.tsx`:
  - o `AdminEntryHeader` fica acima do documento, no leiaute da prancheta `AdminTermos`;
  - continua sem o menu da moldura (`admin-navigation` com contagem 0);
  - o texto legal não muda;
  - A17 usa o mesmo leiaute.
- [x] Testes: casos novos para o cabeçalho nos documentos. Os ajustes nos testes de `features/legal` ficam só onde a marcação lida mudar.

### Step 10 — Configuração de build
- [x] Nada novo fica sem mudança: `package.json`, lockfile, `jest.config.ts`, `middleware.ts`, `Dockerfile` e CI. O `real-lint.test.ts` do admin continua igual. A única mudança de configuração é o bloco da exceção da `react/no-danger` (Step 3).
- [x] No `apps/admin`, rodar `tsc --noEmit`, `eslint .`, `prettier --check src` e a suíte Jest inteira com cobertura.
- [x] No `apps/web`, rodar o `theme.test.ts` e a suíte Jest inteira, para conferir a paridade.

### Step 11 — Documentação e rastreabilidade
- [x] `code-summary.md` com:
  - os arquivos criados e alterados;
  - as decisões e os desvios do plano;
  - os testes Jest ajustados, cada um com o motivo;
  - a cobertura medida;
  - os testes não executados, com o motivo;
  - a lista do fundador: o h1 no topo e as mudanças de texto e de estrutura das pranchetas que não entraram (Q2, Q3); os estados que ficam como texto; os símbolos mantidos; o azul de `--accent` e `--link` sob o grafite; o `'unsafe-inline'` do `style-src`; a falta de specs de CSP e de primeira pintura do admin no `verify.sh`; e a largura em 360 px no tema escuro, conferida nas capturas.
- [x] `traceability.json` e `source-manifest.json` da Unit, no formato do verificador.

## Rastreabilidade dos passos

| Passo | Histórias | Regras |
|---|---|---|
| Step 2 | US4.1 | BR1.1, BR1.2 |
| Step 3 | US4.1 | BR1.3, BR1.4, BR1.5, BR1.6 |
| Step 4 | US4.1, US4.2 | BR2.1, BR2.2, BR2.3 |
| Step 5 | US4.2, US4.3 | BR3.1 a BR3.8 |
| Step 6 | US4.1, US4.2 | BR4.1, BR4.2, BR4.4, BR5.2 |
| Step 7 | US4.2 | BR3.1, BR3.2, BR3.3, BR3.6, BR3.7, BR3.9, BR5.1, BR5.3, BR5.4 |
| Step 8 | US4.3 | BR3.3, BR3.4, BR3.5, BR4.3, BR5.1 |
| Step 9 | US4.3 | BR4.4, BR5.2 |
| Step 10 | US4.1 a US4.3 | BR1.6, BR2.3 |
| Step 11 | US4.1 a US4.3 | BR6.1 |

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
