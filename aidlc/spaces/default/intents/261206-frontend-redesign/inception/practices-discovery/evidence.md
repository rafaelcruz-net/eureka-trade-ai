# Evidências da descoberta de práticas (intent 261206-frontend-redesign)

Rodada: re-run, brownfield, só o líder (`aidlc-pipeline-deploy-agent`); sem
revisores de apoio (Collaborators: off no escopo `mvp`) e, portanto, sem
arquivos de contribuição. Commit de referência: `182af9b`. Data: 2026-12-06.
Rascunho do líder, entrevista com o fundador
(`practices-discovery-questions.md`, Q1 a Q11) e integração final pelo líder.

## O que foi inspecionado

### Base afirmada (re-run)

- `aidlc/spaces/default/memory/team.md`: as cinco seções (`## Way of Working`,
  `## Walking Skeleton`, `## Testing Posture`, `## Deployment`, `## Code Style`)
  foram copiadas sem mudança para o `team-practices.md`, inclusive a linha
  aprendida com o marcador `cid:261121-paper-real-unico:functional-design:…` no
  fim de `## Code Style`.
- `aidlc/spaces/default/memory/project.md` e `org.md`: nenhuma regra deles
  contradiz os acréscimos propostos. O `project.md` já traz, em `## Code Style`,
  o `TableScroll` em 360 px; em `## Forbidden`, nada de segredo em `NEXT_PUBLIC_*`
  e nada de soma de PAPER com REAL; e, em `## Corrections`, a acessibilidade
  básica do beta.

### Artefatos do intent (upstream)

- `ideation/intent-capture/intent-statement.md`: Tailwind CSS e shadcn/ui nos
  dois apps; 79 specs verdes; acessibilidade básica; nada rola para o lado em
  360 px; sem mudança de regra, contrato, rota ou texto legal.
- `ideation/feasibility/constraint-register.md` (C-01 a C-20) e
  `feasibility-questions.md` (Q1 a Q6, todas com a opção A). A Q2 ("manter a CSP
  estrita; qualquer afrouxamento volta para você decidir") é a origem da regra
  proposta em `discovered-rules.md`. O `raid-log.md` traz os riscos R-1
  (CSP com estilo inline), R-2 (atributo de spec perdido), R-3 (cobertura) e a
  suposição A-1 (estilo aplicado por JavaScript é aceito pela CSP).
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md`: partes B1
  a B4 (Must), B5 (Should), B6 (Could); a B1 é a base com as telas entrar,
  painel e scanner e prova a CSP.
- `ideation/rough-mockups/wireframes.md`: paleta, Inter e JetBrains Mono por
  `next/font`, lista de componentes base (Button, Card, Table, Badge, Dialog,
  AlertDialog, Input, Select, Checkbox, Switch, Tabs, Tooltip, DropdownMenu,
  Sheet, Skeleton, Alert, Separator, Toast).

### Base de código (reverse-engineering, `codekb/eureka-trader-ai/`)

- `code-quality-assessment.md`: seção "Área dos frontends (2026-12-06)" e os 14
  itens de "Riscos para o intent 261206-frontend-redesign" (CSP, lista fechada de
  dependências, PostCSS, estrutura lida pelos specs, dica na célula, `<select>`
  nativo, `data-state`, rádios do modo REAL, largura, contraste, cobertura,
  ESLint por pasta, fontes e ícones, textos do catálogo).
- `architecture.md`: seção "Frontends: moldura visual e travas do redesenho"
  (moldura de cada app, `tokens.ts` mais `:root`, três diálogos no web e dois no
  admin, `TableScroll`, nonce repassado pelo middleware em `x-nonce`).
- `technology-stack.md`: "Atualização de 2026-12-06": dependências de produção
  iguais nos dois apps, `postcss` 8.5.28 por `pnpm.overrides`, sem Tailwind,
  shadcn/ui, Radix, lucide, `clsx`, `tailwind-merge` nem `cva`; fontes do
  sistema; ícones Unicode.
- `dependencies.md`, `code-structure.md` e `business-overview.md` (seção
  "Contexto do intent `261206-frontend-redesign`"): confirmam o mesmo quadro;
  nenhum dado novo além do que está acima.

### Arquivos lidos direto no repositório

- `apps/web/package.json` e `apps/admin/package.json`: `dependencies` com 7
  pacotes; versões exatas; `pnpm.overrides` com `postcss` 8.5.28.
- `apps/web/src/features/real/real-lint.test.ts`, linhas 118 a 132: o teste
  "the dependencies of the app are the allowed list" (U6-NFR1.3) compara a lista
  exata; o mesmo teste existe no `apps/admin`.
- `apps/web/src/middleware.ts`: `style-src 'self' 'nonce-${nonce}'`;
  `apps/admin/src/middleware.ts`: `style-src 'self' 'unsafe-inline'` (R-07).
- `apps/web/jest.config.ts`: `collectCoverageFrom` `src/**/*.{ts,tsx}` com 4
  exclusões fixas e piso global de 80% de linhas.
- `apps/web/.prettierrc.json`: aspas simples, vírgula final, 100 colunas, LF.
- `apps/web/eslint.config.mjs`: blocos por pasta (scanner, P&L, painel, REAL,
  `money.ts`); nenhum bloco para `src/components/`.
- `apps/web/src/features/scanner/ScannerFiltersForm.tsx`: os filtros do scanner
  são hoje 4 `<select>` nativos e um `<input>`; `MarketValueCell.tsx` e
  `RiskCell.tsx` têm `role="tooltip"` dentro da célula.
- `apps/web/Dockerfile` e `apps/admin/Dockerfile`: `pnpm install
  --frozen-lockfile` com todas as dependências e `pnpm build` na etapa de build,
  então pacotes de `devDependencies` (Tailwind, plugin do PostCSS) estão
  disponíveis no build da imagem.
- `scripts/verify.sh`, linha 161: lista explícita das pastas de specs; um spec
  novo só roda depois que o responsável o acrescenta ali.
- `.github/workflows/`: `ci.yml` (jobs `backend`, `frontend`, `contract`,
  `smoke`, `admin`, `txsigner` e `e2e`), `security.yml` e `load-test.yml`; nenhum
  `deploy.yml` ainda.
- `git log` (30 commits mais recentes, de 2026-11-29 a 2026-12-05): commits
  direto em `main`, prefixos `feat:`, `fix:`, `test:`, `docs:`, `ci:`, citando o
  intent e a Unit, correções de CI vermelha no commit seguinte ("red ci <sha>").
  Confirma o `## Way of Working` atual sem mudança.

## O que foi inferido

- **Way of Working**: nada muda. O trabalho segue em `main`, commit a pedido do
  fundador, CI vermelha corrigida no commit seguinte (C-18). O redesenho não pede
  mudança em `.github/workflows/` (C-04): os jobs `frontend` e `admin` já rodam
  lint, formatação, tipos e Jest com o piso, e o `smoke`/`e2e` rodam o
  `verify.sh`. Os pacotes novos entram no Dependabot (npm dos dois apps) e no
  `pnpm audit` do `security` sem configuração nova.
- **Deployment**: nada muda. A fase de operação está pulada neste intent; o
  trabalho termina antes da publicação na AWS (C-16), então nenhuma implantação
  acontece dentro dele.
- **Walking Skeleton**: a fatia natural é a parte B1 do backlog, que o
  `scope-document.md` já escolheu para provar a CSP (R-1).
- **Testing Posture**: a metodologia não muda; o redesenho cai nas "demais
  camadas" (test-after). Os limites de C-05, C-06, C-08 e C-15 viram prática do
  time para trocas de visual. Seis pontos ficam para a entrevista (abaixo).
- **Code Style**: as convenções de Tailwind e shadcn/ui são propostas a partir
  de C-01 a C-04, C-14 e dos riscos 1, 3, 10, 13 e 14 do
  `code-quality-assessment.md`.
- **Risco técnico a registrar para a B1**: os componentes do Radix que travam a
  rolagem do corpo (Dialog, AlertDialog, Sheet, Select, DropdownMenu) usam uma
  biblioteca que injeta um elemento `<style>` no documento. Sob a CSP estrita do
  `apps/web`, esse elemento precisa do nonce da requisição (o middleware já o
  repassa em `x-nonce`), senão o navegador o bloqueia em silêncio. A suposição
  A-1 do `raid-log.md` cobre o estilo aplicado por JavaScript em propriedades,
  não esse elemento. A prova da fatia precisa incluir um desses componentes
  aberto e escutar as violações de CSP.

## Decisões da entrevista

O fundador respondeu às 11 perguntas de `practices-discovery-questions.md` e
escolheu a opção A (a recomendada) em todas. A confirmação do resumo foi
"Looks correct". Onde cada decisão foi parar:

| Pergunta | Decisão (opção A) | Onde ficou |
|---|---|---|
| Q1 | A lista fechada de `dependencies` do `real-lint.test.ts` (dois apps) aceita os pacotes de interface pelo nome exato; o SDK Solana e as bibliotecas de transação continuam proibidos | `team-practices.md`, Testing Posture, "Lista fechada de dependências" |
| Q2 | `<select>` nativo com o visual do Tailwind onde um spec ou teste dirige o campo; o `Select` do Radix só nos demais | Testing Posture, "Controles que os testes dirigem" |
| Q3 | A dica própria dentro da célula de `MarketValueCell`/`RiskCell` continua; o `Tooltip` do Radix só onde nenhum spec lê (ícone de cobertura) | Testing Posture, "Controles que os testes dirigem"; Walking Skeleton, fatia 261206 |
| Q4 | Rádios e caixas de seleção nativos onde um spec dirige o campo; Radix só nos demais | Testing Posture, "Controles que os testes dirigem" |
| Q5 | O elemento com `data-state="known\|unknown"` do `SystemStatusPage` nunca vira componente do Radix; um teste Jest confere o atributo | Testing Posture, "Controles que os testes dirigem" |
| Q6 | Specs de ponta a ponta sem mudança; teste Jest ajustado só quando a marcação muda, com o mesmo comportamento, sem baixar a cobertura e listado no resumo da Unit | Testing Posture, "Troca de visual…" e "Testes Jest numa troca de visual" |
| Q7 | Um único arquivo de tema com variáveis CSS, igual nos dois apps, lido pelos testes de contraste; o `tokens.ts` sai | Code Style, "Tema num lugar só" |
| Q8 | Esqueleto: a parte B1, com um spec novo só de leitura que abre o Select, a dica e um diálogo e falha em qualquer violação da CSP; o responsável o acrescenta ao `verify.sh` | Walking Skeleton, fatia do intent 261206 (com o risco do `<style>` sem nonce) |
| Q9 | O ESLint dos dois apps proíbe `style` por `react/forbid-dom-props` e `react/forbid-component-props` | Code Style, "Sem estilo inline" |
| Q10 | A CSP do `apps/web` só é afrouxada com decisão registrada do fundador, como regra NEVER do `project.md` | `discovered-rules.md`, `## Forbidden`; Code Style, "Sem estilo inline" |
| Q11 | Way of Working e Deployment ficam como estão | Seções sem acréscimo |

## Pontos levados à entrevista (com a recomendação do líder no rascunho)

Os itens abaixo foram para a entrevista; todos foram decididos com a opção
recomendada (ver a tabela acima).

1. **Lista fechada de dependências** (`real-lint.test.ts` nos dois apps,
   U6-NFR1.3). Recomendação: **ampliar a lista fechada com os nomes exatos** dos
   pacotes de interface (os do Radix que forem usados, `lucide-react`, `clsx`,
   `tailwind-merge`, `class-variance-authority`), mantendo o teste como lista
   fechada e a proibição do SDK Solana e de biblioteca de transação, com a
   decisão registrada do fundador. Alternativas: trocar por uma lista de pacotes
   proibidos (mais fraca); não usar Radix (contraria C-01); pôr os pacotes em
   `devDependencies` (errado, eles vão para o navegador).
2. **Campos `<select>` que os specs e o Jest dirigem.** Recomendação: **manter
   `<select>` nativo, com o visual do Tailwind**, onde algum spec usa
   `selectOption` ou algum teste Jest usa `selectOptions`; o `Select` do Radix só
   onde nenhum teste dirige o campo. Alternativas: trocar tudo pelo `Select` do
   Radix e mudar os specs (contraria C-05).
3. **Dica dentro da célula do scanner** (`MarketValueCell` e `RiskCell`, lida
   por `u1-walking-skeleton/smoke.spec.ts` e `keyboard.spec.ts`).
   Recomendação: **manter a dica própria (`role="tooltip"` filho da célula),
   só com o visual novo**, e usar o `Tooltip` do Radix em dicas que nenhum spec
   lê (por exemplo, o ícone de cobertura do scanner), que então prova a CSP.
   Alternativa: o `Tooltip` do Radix montado sempre e sem portal (frágil, foge do
   padrão do shadcn/ui).
4. **Rádios e caixas de seleção marcados com `check()`** (25 usos; rótulos
   "Assinada", "Automática total", "Automática nas saídas"; `aria-disabled` em
   `mode-REAL`). Recomendação: **manter `<input type="radio|checkbox">` nativo
   com o visual do Tailwind** nos campos que os specs dirigem; `Checkbox`,
   `RadioGroup` e `Switch` do Radix só onde nenhum spec os dirige.
5. **Colisão de `data-state`** (`SystemStatusPage` do admin, conferido por
   `u8-admin-feedback/smoke.spec.ts`). Recomendação: **o elemento que leva
   `data-state="known|unknown"` nunca vira um componente do Radix** (o Badge do
   shadcn/ui é um `span` comum, sem `data-state`), e um teste Jest confere o
   atributo.
6. **Testes Jest que leem a marcação.** Recomendação: **os specs de ponta a ponta
   não mudam; um teste Jest pode ser ajustado só quando o componente novo muda
   a marcação que ele lê, mantendo o mesmo comportamento conferido e sem baixar
   a cobertura**, e cada ajuste é listado no resumo da geração de código.
7. **Tema num lugar só.** Recomendação: **um arquivo de tema com variáveis CSS,
   igual nos dois apps, lido pelos testes de contraste**; o `tokens.ts` sai.
   Alternativa: manter o `tokens.ts` como fonte tipada e gerar ou conferir o CSS
   a partir dele por teste (duas fontes, mas protegidas).
8. **Spec novo da prova da CSP na fatia.** Recomendação: **um spec novo, sem o
   prefixo `zz-` (só lê), que abre o Select, a dica e um diálogo no scanner e no
   painel e falha em qualquer violação de CSP**, acrescentado ao `verify.sh`
   pelo responsável. Alternativa: só conferir à mão no navegador (não fica
   provado na CI).
9. **Regra de ESLint contra `style`.** Recomendação: **proibir a propriedade
   `style` nos dois apps pelo ESLint** (`react/forbid-dom-props` e
   `react/forbid-component-props`), para a CSP não quebrar em silêncio.
   Alternativa: só a revisão e o spec da CSP.
10. **Regra firme da CSP.** Recomendação: **gravar no `project.md` a regra
    Forbidden de `discovered-rules.md`** ("NEVER afrouxar a CSP do `apps/web`
    sem decisão registrada do fundador"), que vem da Q2 do Feasibility.
    Alternativa: deixar só no registro de restrições deste intent.

## Incertezas que continuam

- O número 79 (specs de ponta a ponta) vem do `intent-statement.md`; a varredura
  conta 27 arquivos de spec. Os 79 são casos de teste dentro desses arquivos; não
  foram recontados. A geração de código da B1 deve registrar a contagem real
  antes da mudança, como linha de base.
- Se o `Tooltip`, o `Select` e os diálogos do Radix funcionam sob a CSP estrita
  (inclusive o `<style>` da trava de rolagem, que precisa do nonce) só fica
  provado na fatia B1, no navegador, pelo spec novo da Q8.
- A lista exata de pacotes do Radix depende de quais componentes cada tela usa;
  ela é fechada na geração de código da B1 (e ampliada na B4 do admin, se for o
  caso).
