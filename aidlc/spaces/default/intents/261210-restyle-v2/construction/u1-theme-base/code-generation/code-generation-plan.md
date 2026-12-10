# Plano de código — U1 `u1-theme-base`

## Summary

- Builds: as duas paletas do canvas, o script e o botão do tema, a Plus Jakarta Sans, o selo de seis variantes, o kit e a moldura no visual novo, e as telas entrar, painel e scanner no `apps/web`
- Touches: `apps/web/src/app/{theme.css,layout.tsx,icon.svg}`, `apps/web/src/lib/theme/`, `apps/web/src/components/{ui,shell}/`, `SimulatedBadge`, as telas W1 a W3, `eslint.config.mjs`, `jest.setup.ts`; no `apps/admin`, só o `theme.css` (cópia igual) e a fonte (`layout.tsx`, `jest.setup.ts`, `theme.test.ts`)
- Tests: cerca de 45 testes Jest novos ou ajustados (tema, contraste, guarda do script, botão, selo, moldura) e 1 spec de ponta a ponta novo de primeira pintura e CSP

Base: `construction/u1-theme-base/functional-design/` (`functional-spec.md`, `rules.md` BR1.1 a BR7.3, `frontend-components.md`), `construction/u1-theme-base/nfr-requirements/` e `nfr-design/` (com as revisões), `inception/contract-design/contract-summary.md` (C1 a C3), `inception/domain-design/components.md`, `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md` (US1.1 a US1.7) e `inception/requirements-analysis/requirements.md`.

A metodologia é a do contrato de testes abaixo (`custom`): esta Unit fica inteira nas "demais camadas" (interface), então cada camada é implementada e, em seguida, testada.

## Regras do trabalho

- Os specs de ponta a ponta de hoje não mudam. Um teste Jest só é ajustado quando a marcação que ele lê muda, conferindo o mesmo comportamento; cada ajuste entra no `code-summary.md`.
- Nenhum pacote novo de produção, nenhum `style=`, nenhum `<style>` sem nonce, nenhuma cor fora do `theme.css`.
- Os commits vão para `main`, em inglês, com o prefixo do tipo e `u1-theme-base` (por exemplo, `feat: restyle-v2 u1-theme-base - ...`), só quando o fundador pedir.
- Valores do canvas com o ajuste aprovado: `--input` `#868C9C` (claro) e `#666C7A` (escuro).

## Passos

### Step 1 — Estrutura e configuração de produção (US1.1, US1.3, US1.4)
- [ ] `eslint.config.mjs` do web: bloco novo, o último, com `files: ['src/lib/theme/ThemeScript.tsx']` e `react/no-danger: 'off'` (BR3.3, NFR11.2).
- [ ] `lib/i18n/messages.ts` do web: texto "Tema escuro" (`messages.theme.darkToggle`).

### Step 2 — Conferir o executor de testes
- [ ] Rodar o comando da Unit (`unit-test-instructions.md`) antes de mudar código, para ter a linha de base, e registrar o resultado no `code-summary.md`.

### Step 3 — Tema: paletas e contraste (US1.1; BR1.1 a BR1.5; C1)
- [ ] `src/app/theme.css`: paleta clara no `:root` e escura no `:root.dark`, mesmas variáveis (nomes de hoje e acréscimos do C1); `color-scheme` em cada bloco; `@custom-variant dark (&:where(.dark, .dark *))`; 12 pares `--badge-*-fg/bg` por paleta; `--text-secondary`, `--divider`, `--link`, `--warning-background`, `--warning-border`, `--overlay`; os `--color-*` correspondentes no `@theme`; `--radius` sai e os raios ficam fixos (6, 12, 20, 24 px); `--real` vira cor de texto; `--font-sans` aponta para a variável da Plus Jakarta Sans.
- [ ] `src/lib/theme/contrast.ts`: lê o bloco claro e o escuro; pares de texto (4,5:1), de borda de campo e anel (3:1) e dos seis selos.
- [ ] Testes: `src/app/theme.test.ts` (contraste nas duas paletas, mesmas variáveis nas duas, `--input` ajustado, `--font-sans` na Plus Jakarta Sans, paridade com o admin byte a byte como hoje).
- [ ] Copiar o `theme.css` novo para `apps/admin/src/app/theme.css`, igual byte a byte (a cor grafite entra na U4).

### Step 4 — Fontes (US1.4; BR4.1)
- [ ] `src/app/layout.tsx` do web: `Plus_Jakarta_Sans` no lugar de `Inter` (pesos 400, 600, 700; `display: 'swap'`), mesma variável que o `theme.css` lê.
- [ ] `jest.setup.ts` do web: o mock de `next/font/google` conhece `Plus_Jakarta_Sans`.
- [ ] No admin, só a fonte: `apps/admin/src/app/layout.tsx`, `apps/admin/jest.setup.ts` e a expectativa de `--font-sans` em `apps/admin/src/app/theme.test.ts`.

### Step 5 — Módulo e script do tema (US1.2, US1.3; BR2.2, BR2.3, BR3.1 a BR3.5; C2)
- [ ] `src/lib/theme/theme.ts`: `THEME_STORAGE_KEY = 'memetrade.theme'`, `Theme`, `readTheme`, `applyTheme`, `saveTheme` (falha engolida; aviso só fora de produção).
- [ ] `src/lib/theme/useTheme.ts`: estado lido do `<html>` na montagem e `toggle()` síncrono.
- [ ] `src/lib/theme/ThemeScript.tsx`: `<script nonce>` com o texto fixo do `security-design.md`; devolve `null` sem nonce.
- [ ] `src/app/layout.tsx`: `<html lang="pt-BR" suppressHydrationWarning>`, `<head>` explícito com o `ThemeScript` como primeiro filho, nonce de `x-nonce`.
- [ ] Testes: `src/lib/theme/theme.test.ts` (claro sem valor, com valor inválido e com armazenamento bloqueado; `dark` aplica a classe; gravar e falhar ao gravar), `src/lib/theme/ThemeScript.test.tsx` (nonce, `null` sem nonce, texto fixo), `src/lib/theme/theme-script-guard.test.ts` (só o `ThemeScript.tsx` tem o atributo JSX `dangerouslySetInnerHTML=` nos `*.ts`/`*.tsx` fora de `*.test.*`; texto igual ao aprovado; menos de 1 KB; sem `src`, `import` nem `fetch`).

### Step 6 — Botão "Tema escuro" (US1.2; BR2.1, BR2.4)
- [ ] `src/components/shell/ThemeToggle.tsx`: `<button aria-pressed>`, ícone `Moon` com `aria-hidden`, texto do catálogo, foco no anel do tema.
- [ ] `TopBar` (telas com sessão) e o cabeçalho das telas sem sessão (`LoginScreen` e as demais que usam o mesmo cabeçalho) recebem o `ThemeToggle`.
- [ ] Testes: `src/components/shell/ThemeToggle.test.tsx` (alterna, `aria-pressed`, grava, teclado, texto fixo) e ajuste do `TopBar.test.tsx` se a marcação lida mudar.

### Step 7 — Selo e kit (US1.4, US1.5; BR4.2 a BR4.5, BR5.3, BR5.4; C3)
- [ ] `components/ui/badge.tsx`: variantes `paper`, `real`, `success`, `warning`, `error`, `neutral`, `size` `default` e `highlight`, padrão `neutral`, só classes `badge-*`; as variantes antigas como sinônimos transitórios (removidos pela última Unit que as trocar).
- [ ] `SimulatedBadge` e `RealBadge`: `Badge` `paper` e `real`, mesmo texto e `data-testid`, glifo `aria-hidden`.
- [ ] `button`, `input`, `native-controls`, `card`, `dialog`, `alert-dialog`, `sheet`, `table`, `alert`: medidas e cores do canvas (pílula de 44 px, campo de 12 px e 44 px, cartão de 20 px sem sombra, sobreposição `--overlay`, anel de 2 px com 2 px de afastamento).
- [ ] Testes: `badge-alert.test.tsx` (seis variantes, padrão, tamanho, sem ícone), `button.test.tsx`, `fields.test.tsx`, `layout-parts.test.tsx` e `overlays.test.tsx` ajustados ao visual novo, com o mesmo comportamento.

### Step 8 — Moldura (US1.5; BR5.1, BR5.2)
- [ ] `AppShell`, `PrimaryNav`, `TopBar`, `Logo`: menu de 232 px a partir de 1280 px, item ativo em `--accent`, topo do canvas; painel abaixo de 1280 px; `DesktopOnlyNotice` com as cores de aviso; `icon.svg` com cores neutras.
- [ ] Testes: `AppShell.test.tsx` e `lib/shell.test.tsx` seguem verdes (ajustes listados).

### Step 9 — Telas W1 a W3 (US1.6; BR6.1 a BR6.5)
- [ ] W1 (`features/auth/LoginScreen`): cartão central do canvas, botão em pílula.
- [ ] W2 (`features/dashboard`): cartões do canvas; variação com seta e sinal; `BotsCard` com os selos novos.
- [ ] W3 (`features/scanner`): filtros em campos do canvas, tabela em cartão no `TableScroll`; `MarketValueCell` e `AssessmentPanel` com o selo `neutral` para `unknown`, sem mudar a dica própria (`role="tooltip"`).
- [ ] Estados carregando, vazio, erro e não encontrado no guia de estilo, com texto e `data-testid` de hoje.
- [ ] Testes: os testes Jest de hoje dessas features seguem verdes (ajustes listados).

### Step 10 — Spec de primeira pintura e CSP (US1.3; BR3.1, NFR4.1)
- [ ] `apps/web/e2e/theme-first-paint/theme-first-paint.spec.ts` (só leitura, sem prefixo `zz-`): `addInitScript` que observa `document` com `subtree: true` e `attributeFilter: ['class']` e registra se a classe `dark` apareceu no `<html>` com `document.body` ainda nulo; escuta `securitypolicyviolation`; troca pelo botão, recarrega e falha sem o registro ou com violação.
- [ ] O fundador acrescenta a linha do spec ao `scripts/verify.sh`.

### Step 11 — Capturas nos dois temas (US1.7; BR7.1 a BR7.3)
- [ ] `apps/web/e2e-captures/`: cada tela fotografada duas vezes, uma por tema, gravando a escolha antes de cada passada.
- [ ] O fundador sobe o `timeout-minutes` do `captures.yml` para 180.

### Step 12 — Configuração de build
- [ ] Nada novo: `package.json`, lockfile, `Dockerfile` e CI sem mudança; o `real-lint.test.ts` continua com 17 pacotes.

### Step 13 — Documentação e rastreabilidade
- [ ] `code-summary.md`: arquivos mudados, testes ajustados e por quê, usos de selo trocados, a troca do `--input` para a lista do fundador, as duas ações do fundador.
- [ ] `traceability.json` da Unit no formato do verificador.

### Step 14 — Correção: fontes locais (US1.4; BR4.1; defeito D-U1-1)
O build da imagem na CI falhou em `next/font/google`: o Google devolveu endereços de arquivo sem extensão para a Plus Jakarta Sans e o carregador quebrou (`loader.js:122`, run `ci` 48634664937, job `e2e`). Decisão do fundador: fontes locais.
- [x] Versionar os arquivos `.woff2` da Plus Jakarta Sans (400, 600, 700) e da JetBrains Mono (400, 600), licença SIL OFL 1.1, em `apps/web/src/app/fonts/` e `apps/admin/src/app/fonts/`, com o texto da licença ao lado.
- [x] `layout.tsx` dos dois apps: `next/font/local` no lugar de `next/font/google`, com as mesmas variáveis CSS (`--font-plus-jakarta-sans`, `--font-jetbrains-mono`) e `display: 'swap'`; o `theme.css` não muda.
- [x] `jest.setup.ts` dos dois apps: mock de `next/font/local`.
- [x] Testes: os testes de layout dos dois apps conferem as variáveis; um teste confere que nenhum `layout.tsx` importa `next/font/google`.
- [x] O build das imagens não depende mais da rede para as fontes; a CSP `font-src 'self'` não muda; nenhum pacote novo.

## Rastreabilidade dos passos

| Passo | Histórias |
|---|---|
| 1, 3 | US1.1 |
| 5, 6 | US1.2, US1.3 |
| 4, 7 | US1.4 |
| 7, 8 | US1.5 |
| 9 | US1.6 |
| 10 | US1.3 |
| 11 | US1.7 |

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

None. As duas ações do fundador (linha do spec no `verify.sh` e `timeout-minutes` de 180 no `captures.yml`) estão nos passos 10 e 11.
