# Resumo do código — U1 `u1-theme-base`

Base: `code-generation-plan.md` (passos 1 a 13), `unit-test-instructions.md`, `functional-design/` (BR1.1 a BR7.3), `nfr-design/` e `inception/contract-design/contract-summary.md` (C1 a C3). Metodologia do contrato de testes: `custom`; a Unit fica inteira nas "demais camadas", então cada camada foi implementada e, em seguida, testada.

## Linha de base (passo 2)

Antes de mudar código, o comando da Unit (`pnpm --dir apps/web exec jest src/app/theme.test.ts src/lib/theme src/components/shell src/components/ui src/lib/shell.test.tsx src/features/auth src/features/dashboard src/features/scanner`) deu **31 suítes e 443 testes, todos verdes**.

## Resultado

| Comando | Resultado |
|---|---|
| Comando da Unit no `apps/web` (o mesmo da linha de base) | 35 suítes, 586 testes, todos verdes |
| `jest --coverage` do `apps/web` inteiro | 120 suítes, 1457 testes verdes; linhas 94,7% (piso de 80%) |
| `pnpm --dir apps/admin exec jest src/app/theme.test.ts` | 1 suíte, 43 testes verdes |
| `jest --coverage` do `apps/admin` inteiro | 34 suítes, 363 testes verdes; linhas 90,82% |
| `tsc --noEmit` e `eslint` (web: `eslint .`; admin: `eslint src`) | sem erro |
| `prettier --check` dos arquivos mudados | sem diferença |
| `playwright test e2e/theme-first-paint` | 1 de 1 verde contra um `next start` local do build de produção (sem API e sem Docker); falta rodar no ambiente do `verify.sh` |

Cobertura dos módulos novos: `ThemeScript.tsx`, `useTheme.ts`, `ThemeToggle.tsx` e `theme.ts` com 100% das linhas; `contrast.ts` com 97,9%; `badge.tsx` com 100%.

## Arquivos

Criados:
- `apps/web/src/lib/theme/theme.ts`, `useTheme.ts`, `ThemeScript.tsx`
- `apps/web/src/components/shell/ThemeToggle.tsx`
- `apps/web/src/lib/theme/theme.test.ts`, `ThemeScript.test.tsx`, `theme-script-guard.test.ts`
- `apps/web/src/components/shell/ThemeToggle.test.tsx`
- `apps/web/e2e/theme-first-paint/theme-first-paint.spec.ts`

Alterados no `apps/web`:
- configuração: `eslint.config.mjs` (último bloco, exceção da `react/no-danger` só para `ThemeScript.tsx`), `jest.setup.ts` (mock com `Plus_Jakarta_Sans`)
- tema e raiz: `src/app/theme.css`, `src/app/layout.tsx`, `src/app/icon.svg`, `src/lib/theme/contrast.ts`, `src/lib/i18n/messages.ts` (`messages.theme.darkToggle`)
- kit: `src/components/ui/{badge,button,input,card,dialog,sheet,table,alert}.tsx` (o `alert-dialog.tsx` e o `native-controls.ts` herdam a sobreposição e o campo novos sem mudar de arquivo)
- moldura: `src/components/shell/{AppShell,TopBar,PrimaryNav,Logo,WalletBadge}.tsx`, `src/components/DesktopOnlyNotice.tsx`, `src/components/SimulatedBadge.tsx`, `src/features/real/components/RealBadge.tsx` (só o comentário; o selo já usava `real`)
- telas: `src/features/auth/LoginScreen.tsx`, `src/features/auth/InviteScreen.tsx` (só o cabeçalho com o botão), `src/features/dashboard/{DashboardHeader,BotsCard,BotRow,DashboardModeCards}.tsx`, `src/features/scanner/{ScannerScreen,ScannerFiltersForm,MarketValueCell,AssessmentPanel}.tsx`
- capturas: `e2e-captures/captures.spec.ts`, `e2e-captures/README.md`
- testes: `src/app/theme.test.ts`, `src/components/ui/{badge-alert,button,fields,layout-parts,overlays}.test.tsx`, `src/components/shell/TopBar.test.tsx`, `src/features/scanner/{cells,ScannerScreen}.test.tsx`, `src/features/real/real-look.test.tsx`

Alterados no `apps/admin`:
- `src/app/theme.css` (cópia igual byte a byte do web), `src/app/layout.tsx` (Plus Jakarta Sans), `jest.setup.ts` (mock), `src/app/theme.test.ts`, `src/app/layout.test.tsx`

Sem mudança: `package.json`, lockfiles, `Dockerfile`, `middleware.ts` (CSP), `.github/workflows/`, `scripts/verify.sh`. O `real-lint.test.ts` continua verde com a mesma lista de pacotes.

## Testes Jest ajustados e por quê

Cada ajuste confere o mesmo comportamento sobre a marcação nova; nenhum limite foi baixado.

| Teste | Ajuste | Motivo |
|---|---|---|
| `apps/web/src/app/theme.test.ts` | reescrito para as duas paletas: contraste de texto, dos seis selos, de borda e anel nas duas; mesmas variáveis; `color-scheme`; `--input` aprovado; raios fixos; Plus Jakarta Sans; guarda de cor solta; paridade com o admin | o arquivo de tema mudou (C1) |
| `badge-alert.test.tsx` | variantes `simulated`/`real`/`state`/`unknown` → as seis novas, padrão `neutral`, `highlight`, sem ícone, sinônimos; caso novo do `Alert` de aviso | selo de seis variantes (C3) e cores de aviso |
| `button.test.tsx` | altura padrão `h-9` → `h-11`; tamanhos `sm` `h-8` → `h-10`, `icon` `size-9` → `size-11`; caso novo da pílula | botão do canvas (44 px, pílula) |
| `fields.test.tsx`, `layout-parts.test.tsx`, `overlays.test.tsx` | só casos novos (campo de 44 px, cartão sem sombra, divisória da tabela, sobreposição `bg-overlay`) | kit do canvas |
| `TopBar.test.tsx` | barra lateral `w-60` → `w-58` (240 → 232 px); caso novo do botão "Tema escuro" no topo, selo `paper` e item ativo em `--accent` | menu do canvas e botão novo |
| `features/scanner/cells.test.tsx` | o selo de `unknown` lê `bg-badge-neutral-bg`/`text-badge-neutral-fg` em vez de `text-unknown` | `unknown` passa ao selo `neutral` |
| `features/scanner/ScannerScreen.test.tsx` | a ordem do Tab ganha a parada `theme-toggle` entre o botão do menu e "Feedback" | o botão novo do topo é focável |
| `features/real/real-look.test.tsx` | o `RealBadge` lê `bg-badge-real-bg`/`text-badge-real-fg` em vez de `bg-real` | `bg-real` como fundo troca para o par do selo REAL |
| `apps/admin/src/app/theme.test.ts` | `--font-inter` → `--font-plus-jakarta-sans`; `--input` `#66728a` → `#868c9c`; `--radius: 0.5rem` → sem `--radius` e `--radius-md: 12px` (e `radius` sai da lista de variáveis) | cópia igual do tema novo (ver desvios) |
| `apps/admin/src/app/layout.test.tsx` | `--font-inter` → `--font-plus-jakarta-sans` | troca da fonte |

## Usos de selo trocados

| Arquivo | Antes | Depois |
|---|---|---|
| `components/shell/TopBar.tsx` (dois selos do modo) | `simulated` | `paper` |
| `components/SimulatedBadge.tsx` | `simulated` | `paper` (texto "◇ SIMULADO" e `data-testid` iguais) |
| `features/real/components/RealBadge.tsx` | `real` (fundo `bg-real`) | `real` (par violeta do tema; texto "◆ REAL" igual) |
| `features/dashboard/BotsCard.tsx` | `simulated` | `paper` |
| `features/scanner/MarketValueCell.tsx` | `unknown` | `neutral` (o "?" fica, `aria-hidden`) |
| `features/scanner/AssessmentPanel.tsx` | `unknown` | `neutral` (o "?" fica, `aria-hidden`) |

Ficam para as Units donas das telas, ainda nos sinônimos transitórios: `features/bots/BotsShell.tsx`, `features/pnl/{BotTradesTable,LedgerList,PnlDeletedRow,PnlScreen}.tsx` e `features/real/components/OrderStateBadge.tsx` (`state`).

## Lista do fundador

- **`--input` ajustado** (aprovado): borda de botão e campo `#868C9C` no claro e `#666C7A` no escuro, no lugar dos `#D5D9E2`/`#33363D` do canvas, para passar de 3:1. Nenhuma outra cor do canvas reprovou no contraste.
- **Selos com símbolo lido por teste**: "◇ SIMULADO" e "◆ REAL" (specs e testes Jest leem o texto) e o "? unknown" do scanner (`cells.test.tsx` lê `? unknown`) ficaram com o símbolo, escondido do leitor de tela.
- **`icon.svg`** ficou neutro nos dois temas: "M" claro sobre grafite.

## Ações do fundador

1. Acrescentar ao `scripts/verify.sh` a linha do spec novo `e2e/theme-first-paint` (só leitura, sem prefixo `zz-`).
2. Subir o `timeout-minutes` do job do `captures.yml` de 90 para 180 antes do primeiro run nos dois temas.

## Desvios do plano

- **W2, "variação com seta e sinal"**: não aplicada. Os valores do P&L do painel são escritos por `PnlModeBlock` e `SignedValue` (`features/pnl`, Unit dona U3), e uma seta no texto mudaria o texto que specs e testes leem. A caixa do W2 ficou sem marca no plano; o caso vai para a U3, com a conferência dos specs.
- **Admin além da fonte**: copiar o `theme.css` igual byte a byte quebra duas expectativas do `apps/admin/src/app/theme.test.ts` que não são de fonte (`--input` `#66728a` e `--radius: 0.5rem`). Foram trocadas pelos valores aprovados no C1, sem baixar limite; o `layout.test.tsx` do admin também mudou para a fonte nova.
- **`<head>`**: o Next.js 15 põe a `<link rel="stylesheet">` e as `<meta>` antes do primeiro filho do `<head>`. O script do tema é o primeiro elemento que o layout escreve no `<head>` e roda antes do `<body>`, que é o que garante a primeira pintura (confirmado pelo spec).
- **Capturas**: as telas do `apps/admin` continuam só no tema claro até a U4 levar o script ao admin. O `RECORD` padrão da suíte ainda aponta para o intent `261206-frontend-redesign`; o run deste intent precisa de `CAPTURES_RECORD_DIR` (e os nomes de Unit da suíte são os do intent anterior).
- **Kit igual nos dois apps (AC1.5.3)**: na U1 o kit do admin não muda; a cópia entra na U4.

## Correção D-U1-1 (fontes locais)

Passo 14 do plano (US1.4; BR4.1).

**Causa.** No run `ci` 48634664937, job `e2e`, o build da imagem do `apps/web` e do `apps/admin` falhou em `next/font/google` com `TypeError: Cannot read properties of null (reading '1')` em `next/dist/compiled/@next/font/dist/google/loader.js:122`. O Google Fonts devolveu, para a Plus Jakarta Sans, endereços de arquivo sem a extensão `.woff2`/`.woff`, e a expressão regular do carregador devolveu `null`. O build dependia da rede e do formato da resposta do Google.

**Correção (decisão do fundador: fontes locais).**
- Os arquivos `.woff2` ficam no repositório, em `apps/web/src/app/fonts/` e `apps/admin/src/app/fonts/` (cópias iguais byte a byte): Plus Jakarta Sans 400, 600 e 700 e JetBrains Mono 400 e 600, subconjunto latin (o mesmo `subsets: ['latin']` de antes), estáticos por peso. Origem: os pacotes oficiais do Fontsource `@fontsource/plus-jakarta-sans` e `@fontsource/jetbrains-mono` na versão 5.3.0 (de julho de 2026; a 5.3.1 tinha 4 dias e ficou de fora), baixados como tarball do registro npm, com o `sha512` conferido com o `dist.integrity` do registro; só os cinco `.woff2` e a licença foram extraídos, sem executar nada do pacote, e a pasta de download foi apagada. Nenhum pacote entrou no `package.json` nem no lockfile.
- Licença SIL OFL 1.1 ao lado, em `fonts/OFL.txt`, com os avisos de copyright dos dois projetos e o texto integral da licença.
- `layout.tsx` dos dois apps: `next/font/local` no lugar de `next/font/google`, com as mesmas variáveis (`--font-plus-jakarta-sans`, `--font-jetbrains-mono`) e `display: 'swap'`. O web carrega a JetBrains Mono em 400 e 600; o admin continua só com a 400, como antes (o arquivo 600 fica na pasta do admin para as duas pastas serem iguais).
- `jest.setup.ts` dos dois apps: o mock passa a ser de `next/font/local` (um `jest.fn`, para os testes de layout lerem as opções); o mock de `next/font/google` saiu, porque nenhum módulo o importa mais.
- O `theme.css` não mudou (o `theme.test.ts` da paridade continua verde), a CSP `font-src 'self'` não mudou, e o `real-lint.test.ts` continua com a mesma lista fechada.

**Arquivos.**
- Criados: `apps/web/src/app/fonts/{plus-jakarta-sans-latin-400-normal,plus-jakarta-sans-latin-600-normal,plus-jakarta-sans-latin-700-normal,jetbrains-mono-latin-400-normal,jetbrains-mono-latin-600-normal}.woff2` e `OFL.txt`; os mesmos seis em `apps/admin/src/app/fonts/`; `apps/web/src/app/layout.test.tsx`; `apps/web/src/app/font-guard.test.ts`; `apps/admin/src/app/font-guard.test.ts`.
- Alterados: `apps/web/src/app/layout.tsx`, `apps/web/jest.setup.ts`, `apps/admin/src/app/layout.tsx`, `apps/admin/jest.setup.ts`, `apps/admin/src/app/layout.test.tsx`.

**Testes (regressão do defeito).**
- `apps/web/src/app/layout.test.tsx` (novo; o web não tinha teste do layout): as duas variáveis no `<html>`; exatamente duas fontes locais, as duas com `swap`; os pesos 400, 600 e 700 e 400 e 600; cada `src` aponta para um `.woff2` que existe em `src/app/fonts`; o `ThemeScript` com o nonce da requisição continua o primeiro filho do `<head>`.
- `apps/admin/src/app/layout.test.tsx`: os mesmos casos de fonte (JetBrains Mono só em 400); os casos de hoje continuam.
- `font-guard.test.ts` (um por app): falha se qualquer módulo do app, o `layout.tsx` incluído, importar `next/font/google` (import, re-export, `require` ou `import()`; um caso confere que a expressão reconhece cada forma); confere que o layout usa `next/font/local`, que a pasta tem exatamente os cinco `.woff2` (cabeçalho `wOF2`) e o `OFL.txt`; o do web confere também que as cópias do admin são iguais byte a byte.

**Resultados.**

| Comando | Resultado |
|---|---|
| Comando da Unit no `apps/web` mais `src/app/layout.test.tsx` e `src/app/font-guard.test.ts` | 37 suítes, 596 testes verdes |
| `jest src/app/theme.test.ts src/app/layout.test.tsx src/app/font-guard.test.ts` no `apps/admin` | 3 suítes, 53 testes verdes |
| `jest --coverage` do `apps/web` inteiro | 122 suítes, 1467 testes verdes; linhas 94,7% (piso de 80%) |
| `jest --coverage` do `apps/admin` inteiro | 35 suítes, 370 testes verdes; linhas 90,82% |
| `tsc --noEmit` e `eslint .` nos dois apps | sem erro |
| `prettier --check` dos arquivos mudados (TS e TSX) | sem diferença |
| `pnpm build` do `apps/web` e do `apps/admin` | compilação, tipos e páginas sem erro, sem acesso ao Google; as fontes saem em `.next/static/media` (5 no web, 4 no admin) e o CSS gerado não cita `fonts.googleapis`/`fonts.gstatic`. O passo final de cópia do `standalone` falha só no Windows com `EPERM` ao criar symlink, depois da compilação; no Linux da CI esse passo não cria symlink proibido |

Falta a prova no ambiente da CI: o build das imagens no job `e2e` do próximo run do `ci`.

**Defeito de infraestrutura no mesmo run.** 429 do Maven Central no job `e2e` do run 48634664937, repetido só o job. Pela regra do `project.md`, é falha de infraestrutura: o código não muda para contorná-la.

**Para o fundador.** A prática "Fontes nos testes" do `team.md` ainda fala do mock de `next/font/google`; desde esta correção o mock é de `next/font/local`. O texto da prática pode ser atualizado no ritual de aprendizados.

## Assumptions & Open Questions

None.
