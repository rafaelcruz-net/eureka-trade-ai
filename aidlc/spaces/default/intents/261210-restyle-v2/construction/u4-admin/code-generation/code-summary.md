# Resumo do código — U4 `u4-admin`

Base: `code-generation-plan.md` (Steps 1 a 11, aprovado), `unit-test-instructions.md`, `functional-design/` (BR1.1 a BR6.1, Q1 a Q4), `nfr-requirements/` e `nfr-design/` desta Unit, contratos C1 a C3.

Metodologia: `custom` (contrato de testes `sha256:f26cb05d…`). A U4 fica inteira nas "demais camadas" (interface): cada camada foi implementada e, em seguida, os testes dela foram escritos e executados.

## Linha de base (Step 1)

Comando da Unit, antes de qualquer mudança. O `corepack pnpm` desta máquina recusa o `packageManager` fixado (pnpm 12 contra 10.18.3), então os comandos rodaram por `apps/admin/node_modules/.bin/` e `apps/web/node_modules/.bin/`, como as instruções preveem:

```
apps/admin/node_modules/.bin/jest src/app src/components src/lib src/features
```

Resultado: 34 suítes, 364 testes, todos verdes.

## Resultado final (Step 10)

| Verificação | Resultado |
|---|---|
| `tsc --noEmit` (admin) | sem erro; nenhum uso restante de variante antiga do selo |
| `eslint .` (admin) | sem erro nem aviso |
| `prettier --check src` (admin) | limpo |
| Jest do admin, suíte inteira com cobertura | 42 suítes, 609 testes verdes |
| Cobertura de linhas do admin (piso 80%) | **91,28%** (2.115 de 2.317 linhas); instruções 90,64%, funções 82,05%, ramos 84,82% |
| `jest src/app/theme.test.ts` (web, paridade) | 124 testes verdes |
| Jest do web, suíte inteira | 126 suítes, 1.543 testes verdes |
| `prettier --check` e `eslint` no `theme.test.ts` do web | limpos |

Nenhum alvo foi relaxado: o `coverageThreshold`, o `collectCoverageFrom`, o `jest.config.ts`, os limites de contraste (4,5:1 e 3:1) e os testes de paridade ficaram como estão ou mais estritos.

## Arquivos

### Criados (código de produção)

- `apps/admin/src/lib/theme/theme.ts`, `useTheme.ts`, `ThemeScript.tsx`: cópias byte a byte do web (C2).
- `apps/admin/src/features/layout/ThemeToggle.tsx`: cópia byte a byte do `components/shell/ThemeToggle.tsx` do web.
- `apps/admin/src/features/layout/AdminEntryHeader.tsx`: `BrandMark` (o "M" grafite, `aria-hidden`) e o cabeçalho das telas sem moldura (marca e "Tema escuro"; na página legal, o link da marca e o "Entrar" de hoje).
- `apps/admin/src/lib/status-variants.ts`: o mapa de estados da Q1, uma função pura por família, `neutral` fora do mapa.

### Criados (testes)

- `apps/admin/src/lib/theme/theme.test.ts`, `ThemeScript.test.tsx`, `theme-script-guard.test.ts`: os casos do web, a guarda varrendo o `src` do admin e o `eslint.config.mjs` do admin.
- `apps/admin/src/lib/theme/parity.test.ts`: paridade byte a byte com o web de `theme.ts`, `useTheme.ts`, `ThemeScript.tsx`, `contrast.ts`, `lib/utils.ts`, `ThemeToggle.tsx` e de todo arquivo de `components/ui`.
- `apps/admin/src/features/layout/ThemeToggle.test.tsx` e `AdminEntryHeader.test.tsx`.
- `apps/admin/src/lib/status-variants.test.ts`.

### Alterados

- Tema: `apps/admin/src/app/theme.css` (só as cinco linhas `admin_*` do C1), `apps/admin/src/lib/theme/contrast.ts` (cópia do web), `apps/admin/src/app/layout.tsx` (lê `x-nonce`, `ThemeScript` no `<head>`, `suppressHydrationWarning` no `<html>`), `apps/admin/eslint.config.mjs` (último bloco: `react/no-danger` desligada só em `src/lib/theme/ThemeScript.tsx`), `apps/admin/src/lib/i18n/messages.ts` (chave `theme.darkToggle: 'Tema escuro'`, igual à do web).
- Kit (agora igual ao do web): `components/ui/alert.tsx`, `badge.tsx`, `button.tsx`, `card.tsx`, `dialog.tsx` (`bg-overlay`), `input.tsx`, `sheet.tsx`, `table.tsx`.
- Moldura e entrada: `features/layout/AdminLayout.tsx`, `AdminNav.tsx`, `features/auth/AdminSignIn.tsx`, `RestrictedAccess.tsx`.
- Telas: `features/status/SystemStatusPage.tsx` (A1), `features/invites/InvitesPage.tsx` (A2), `features/beta-goals/BetaGoalsPage.tsx` (A5), `features/killswitch/KillSwitchPage.tsx` (A6), `features/data-requests/AdminDataRequestList.tsx`, `AdminDataRequestDetail.tsx` e `DeadlineAlert.tsx` (A7 a A9), `features/real/components/RealSection.tsx`, `features/real/screens/RealUsersScreen.tsx`, `RealUserDetailScreen.tsx`, `RealDivergencesScreen.tsx` e `RealKillSwitchScreen.tsx` (A10 a A13), `features/legal/LegalPage.tsx` (A16, A17).
- Testes com casos novos ou ajustados: ver as duas seções abaixo.
- Web: só `apps/web/src/app/theme.test.ts` (o caso de paridade). Nenhum código de produção do web mudou.

Sem mudança, como o plano manda: `middleware.ts` (o `middleware.test.ts` continua verde), `jest.config.ts`, `jest.setup.ts`, `package.json`, lockfile, `Dockerfile`, `.github/`, `globals.css`, `components/screen-classes.ts`, `features/real/money.ts`, o `real-lint.test.ts` do admin e os testes de segurança do web.

## Decisões

- **Paridade do tema linha a linha (BR1.1).** Os dois `theme.test.ts` comparam os arquivos linha a linha e exigem exatamente a lista nomeada `(paleta, variável, valor no web, valor no admin)` das cinco linhas `admin_*`; qualquer outra diferença (valor, comentário, linha a mais) falha e é nomeada. O teste do admin tem um caso que prova isso com um arquivo de exemplo.
- **Contraste do grafite (BR1.2).** O teste do admin roda todos os pares do web nas duas paletas, os seis pares do selo, e acrescenta: `--foreground` sobre `--muted` (item ativo), `--primary-foreground` sobre `--primary`, `--accent-foreground` sobre `--accent`, `--link` sobre `--background` e `--card`, e `--ring` sobre `--muted` (3:1). Todas as cores do C1 passaram sem ajuste; menor folga: `--muted-foreground` sobre o `--muted` escuro #24262C, 5,29:1.
- **Mapa de estados (BR3.1 a BR3.7).** `Record<união do schema.d.ts, BadgeVariant>` para convite, pedido LGPD, fonte e meta; lista declarada (`RELEASE_STATES`, `DIVERGENCE_STATES`) para liberação e divergência, conferida contra os catálogos `release` e `divergences.states`. O teste confere também as chaves de convite, pedido, fonte e meta contra os catálogos que as telas imprimem, e que valores como `toString`, `__proto__` e `constructor` caem em `neutral` (a busca usa `hasOwnProperty`). O prazo do pedido é `deadlineVariant` (vencido `error`, perto `warning`, senão sem selo). O kill switch é `killSwitchVariant` com `KILL_SWITCH_BADGE_SIZE = 'highlight'`.
- **Selos com o texto de hoje (BR3.9).** Cada selo envolve o texto do catálogo; os `data-testid` de hoje continuam nos mesmos elementos (o selo fica dentro da célula ou do parágrafo que o teste lê). Entraram `data-testid` novos, só acrescentados: `status-kill-switch-badge`, `status-source-<id>-badge`, `kill-switch-state-badge`, `admin-real-kill-switch-badge`, `admin-real-divergence-state-<id>`, `admin-entry-header`, `admin-brand-mark`.
- **Kill switch REAL (BR3.3).** O selo de destaque envolve só a palavra ("Ligado"/"Desligado") dentro de `admin-real-kill-switch-state`; o efeito fica no mesmo elemento, e o `textContent` continua "Ligado · Novas ordens REAL…".
- **Kill switch PAPER (BR3.3).** `kill-switch-state` continua com o texto "Estado: ACIONADO"/"Estado: DESLIGADO" (o `textContent` é exatamente `text.state(...)`), com a palavra no selo de destaque.
- **Moldura (BR4.1, BR4.2, Q2).** O h1 fica nas telas. O topo ganha a superfície do `AdminTop`, o "Tema escuro", o chip da carteira e o "Sair" fantasma; ficam "Administração" (`admin-area`), `admin-no-personal-data`, o botão de menu e o `Sheet`, o `KillSwitchBanner` e o rodapé. A barra lateral tem 232 px (`w-58`), o "M" grafite ao lado de `admin-app-name` (texto só "MemeTrade Admin") e "Administração" abaixo. O menu: itens de 44 px, ativo em `--muted` com `--foreground` em negrito, demais em `--text-secondary`, ícones `lucide-react` `aria-hidden` (Activity, Mail, Power, Wallet, MessageSquare, FileText, Filter, Target). A ordem de tabulação continua começando pelo menu.
- **Telas sem moldura (BR4.4, Q4).** A entrada e o acesso restrito ficam dentro de um `div` com o `AdminEntryHeader` antes do `<main>`; o `<main>` mantém `id="conteudo"` e o `data-testid` de hoje. A16 e A17 usam o mesmo cabeçalho com o link da marca (`legal-brand-link`) e o "Entrar" (`legal-sign-in-link`) de hoje; a coluna de leitura e o texto legal não mudaram, e `admin-navigation` continua ausente.
- **Abas do REAL (BR4.3).** Trilho de pílulas em `--muted`, item atual em `--card`; `aria-label`, rótulos, ordem, `aria-current` e `admin-real-nav-*` iguais.
- **Estado do sistema (BR5.3).** A `div` com `data-state`, o `dl`/`dt`/`dd`, a ordem e o texto do `unknown` ficaram; os números passaram a JetBrains Mono grandes; o `unknown` continua texto, nunca selo.
- **Formatação.** O `prettier --write` do projeto foi aplicado aos oito arquivos que o `prettier --check` apontou e ao `theme.test.ts` do web; só mudou a quebra de linhas.

## Testes Jest ajustados (a marcação lida mudou)

| Teste | Ajuste | Motivo |
|---|---|---|
| `apps/admin/src/app/layout.test.tsx` | o layout é aguardado (`await RootLayout`) num `beforeAll`; o `<body>` é achado pelo tipo; mock de `next/headers` com o nonce; casos novos do `<head>`, do nonce ausente e do `suppressHydrationWarning` | o layout ficou `async` para ler `x-nonce`, e o `<head>` explícito passou a ser o primeiro filho do `<html>` (BR1.4). O caso do link de pular continua conferindo o mesmo comportamento |
| `apps/admin/src/app/theme.test.ts` | lê as duas paletas; pares do web e do grafite; paridade pela lista nomeada `admin_*` em vez da igualdade byte a byte; guarda de cor solta acrescentada | o `theme.css` do admin passa a diferir do web nas linhas `admin_*` (BR1.1, BR1.2) |
| `apps/web/src/app/theme.test.ts` | o caso "is equal to the theme of apps/admin" virou "differs … only in the admin_* lines of C1", com a mesma lista nomeada | mesmo motivo; qualquer outra diferença continua falhando |
| `apps/admin/src/components/ui/badge-alert.test.tsx` | as variantes `simulated`, `real` antigo, `unknown` e `state` deram lugar às seis; mesmos comportamentos conferidos (span só de exibição, variante padrão, classes de cada variante, texto da tela sem ícone próprio, símbolo oculto da tela) e o caso do `Alert` de aviso | o selo do admin passou a ser a cópia do selo de seis variantes (BR2.1) |
| `apps/admin/src/components/ui/button.test.tsx` | `h-9` → `h-11` no caso de sobreposição de classe; tamanhos `h-10`, `h-13` e `size-11`; caso novo da pílula | o `Button` do admin passou a ser a cópia do web (BR2.2) |
| `apps/admin/src/features/real/real-admin.test.tsx` | o caso "the REAL label keeps 4.5:1" passou de `--background` sobre `--real` para `--badge-real-fg` sobre `--badge-real-bg`, nas duas paletas | o `RealLabel` agora é a variante `real` do selo novo, que imprime esse par (BR2.1); o limite continua 4,5:1 |

Os demais testes de telas não foram ajustados: só ganharam casos novos (`AdminFrame.test.tsx`, `SystemStatusPage.test.tsx`, `InvitesPage.test.tsx`, `BetaGoalsPage.test.tsx`, `KillSwitchPage.test.tsx`, `AdminDataRequests.test.tsx`, `LegalPage.test.tsx`, `fields.test.tsx`, `layout-parts.test.tsx`, `overlays.test.tsx`). `layout.test.tsx` (de `features/layout`), `auth.test.tsx`, `AccountState.test.tsx` e `AnonymizeAccount.test.tsx` ficaram sem mudança e verdes.

## Símbolos (security-design.md, tabela de símbolos)

Antes de tirar cada símbolo, procurei o literal e o escape Unicode (`✅`, `1F6D1`, `D83D`, `⛔`, `○`, `2705`, `26d4`, `25cb`) em `apps/admin/src` e `apps/web/e2e`.

| Símbolo | Onde | Destino |
|---|---|---|
| "◆" | `RealLabel` | fica, `aria-hidden`; `real-admin.test.tsx` lê "◆ REAL" |
| "⊘" | `AccountState` | fica; `AccountState.test.tsx` exige o `aria-hidden` |
| "⚠" e "⏰" | `DeadlineAlert` | ficam, `aria-hidden`, dentro do selo; `AdminDataRequests.test.tsx` lê o `aria-hidden` |
| símbolo do erro | anonimização | fica; `AnonymizeAccount.test.tsx` exige o `aria-hidden` |
| "🛑" | `KillSwitchBanner` | fica; `layout.test.tsx` lê o aviso com o símbolo |
| "⛔" | h1 de `RestrictedAccess` | fica, `aria-hidden` (mockups.md, seção 5) |
| "✅" e "🛑" | estado em `KillSwitchPage` | **saem**: nenhum teste nem spec os lê; o selo de destaque diz o estado em texto |
| "⛔" e "○" | estado em `RealKillSwitchScreen` | **saem**: nenhum teste nem spec os lê; o selo de destaque diz o estado em texto |
| "?" | `unknown` do estado do sistema | fica, texto e não selo (BR3.8) |

## Testes escritos mas não executados aqui

- Specs de ponta a ponta que tocam o admin (`e2e/u4-admin-width`, `e2e/u8-admin-feedback`, `e2e/real-ui`, `e2e/legal-documents`, `e2e/data-requests`, `e2e/anonymization`, e o `zz-admin-default-filter`, que fica fora do `verify.sh`): nenhum foi alterado, mas não rodaram nesta máquina, porque precisam do ambiente Docker do `scripts/verify.sh`, que não foi subido por falta de memória (orientação do brief). A prova do ponto de controle é o run verde do `ci` do commit.
- O workflow `captures` da parte B4 nos dois temas (BR6.1): manual, depois do `timeout-minutes: 180` no `captures.yml` (pendência do responsável).

## Desvios do plano

- **Arquivo do teste de paridade no web.** O plano cita `apps/web/src/lib/theme/theme.test.ts`, mas lá fica o teste do runtime do tema; o caso de paridade com o `theme.css` do admin está em `apps/web/src/app/theme.test.ts`, e foi esse que mudou. O mesmo nome aparece em `nfr-requirements/security-requirements.md` (NFR2.1).
- **Catálogo do admin.** Entrou a chave `messages.theme.darkToggle` ("Tema escuro") no `lib/i18n/messages.ts` do admin, para que o `ThemeToggle` seja cópia byte a byte do web; é um texto novo de catálogo, o mesmo do web, não a mudança de um texto existente.
- **Paridade além do plano.** O `parity.test.ts` compara também `contrast.ts` e `lib/utils.ts`, que o plano já manda serem cópias.
- **`screen-classes.ts` sem mudança.** O arquivo já usava só cores do tema (a guarda de cor solta passa), então nem ele nem o `screen-classes.test.ts` mudaram.
- **A3, A4, A14 e A15 sem mudança de estrutura.** Ganham o visual pelo kit copiado (botões, campos, cartões, tabelas). A prancheta `AdminFeedback` troca a tabela por cartões, o que tiraria os cabeçalhos "Origem" e "Comentário" (texto que a tela mostra hoje); pela Q3 ficou a tabela, e o caso vai para a lista do fundador.
- **Chip "Administração" na entrada e subtítulo na barra lateral.** A prancheta `AdminEntrar` tem o chip e a `AdminNav` tem "Administração" abaixo do nome; os dois usam o texto existente `messages.app.area`, em lugares novos. Nenhum teste nem spec lê "Administração" fora do topo.
- **Processo em segundo plano.** Uma checagem de `python3` ficou presa no shell (o atalho da Microsoft Store) e foi para segundo plano; não escreveu nada no repositório.

## Lista do fundador (Q2, Q3; BR6.1)

1. **h1 no topo (Q2).** A prancheta `AdminTop` põe o título da tela no topo; o h1 ficou em cada tela, com o `aria-labelledby` e o foco de hoje.
2. **Textos e estruturas das pranchetas que não entraram (Q3):** "Vigente" (fica "Ativa"), "Resolver" (fica "Compensar"), "Compra" e "Confirmada" nas ordens REAL (ficam os valores de hoje), o motivo do `unknown` numa linha própria (fica entre parênteses), as abas "Termos de uso"/"Política de privacidade" no topo de `AdminTermos`, os cartões de `AdminFeedback` no lugar da tabela, e a entrada com o texto de introdução e o aviso de hoje (a prancheta encurta os dois).
3. **Estados que ficam como texto (BR3.8):** a verificação do pedido (`VerificationPanel`), as ordens REAL recentes do detalhe do usuário e os valores `unknown` do estado do sistema.
4. **Símbolos mantidos:** "◆" (REAL), "⊘" (conta anonimizada), "⚠" e "⏰" (prazo, agora dentro do selo), o símbolo de erro da anonimização, "🛑" do aviso do kill switch, "⛔" do acesso restrito e "?" do `unknown`.
5. **Azul sob o grafite.** `--accent`, `--accent-foreground` e `--link` continuam azuis no admin, porque o C1 só aceita as linhas `admin_*`; o hover dos botões `outline` e `ghost` do kit fica azul. Passam no contraste (8,64:1 e 8,14:1 no `--accent`; `--link` acima de 6,4:1). Só uma nova linha `admin_*` decidida pelo fundador muda isso.
6. **`'unsafe-inline'` no `style-src` do admin** (AC4.1.4, NFR3.2): continua; a CSP do admin não ficou mais frouxa.
7. **Sem specs de CSP e de primeira pintura do admin no `verify.sh`:** o `e2e/theme-first-paint` cobre só o web; a primeira pintura escura do admin fica provada pelos testes Jest do script e pelas capturas.
8. **360 px no tema escuro:** o `u4-admin-width` mede a largura no claro; o escuro é conferido nas capturas da parte B4.

## Assumptions & Open Questions

None.
