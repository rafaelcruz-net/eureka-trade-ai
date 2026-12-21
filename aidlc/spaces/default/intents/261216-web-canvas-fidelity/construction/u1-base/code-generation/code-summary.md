# Resumo do código da U1 (u1-base)

**Commit:** `d69a7e0` em `main`, no remoto. Os runs `ci` (49966856810) e `security` (49966856844) desse SHA estavam em andamento quando este resumo foi escrito. O ponto de controle usa o run verde do `ci` (jobs `smoke` e `e2e`).

## Referência de casos do `verify.sh`

- Medida com `playwright test --list` sobre as 31 pastas do `verify.sh`, no commit de partida `6d0ecfc`: **112 casos em 33 arquivos**.
- Depois da U1: **116 casos em 33 arquivos**. São 4 casos novos no `canvas-fidelity-slice`, e nenhum caso foi perdido.
- Diferença 110/125, para o fundador: entre `6dab7e7` e `0367a99`, a pasta `apps/web/e2e` só ganhou linhas (332 inserções; as 2 remoções são no `verify.sh`). Nenhum caso foi apagado. O número 125 provavelmente não foi medido com `--list`.

## Arquivos criados ou alterados

São 76 arquivos de aplicação: 12 novos, 64 alterados e nenhum apagado. A lista completa está no `source-manifest.json`. Em resumo:

- **Tema e base:**
  - `theme.css` dos dois apps com as mesmas linhas novas: `--link-hover`, `--btn-border`, `--shadow-card-lg`, `--shadow-dialog`, mais raios, escala de texto e medidas no `@theme`.
  - `globals.css` do web igual ao do admin, só com `html`, `body`, `:focus-visible` e `h1`.
- **Fonte:**
  - Plus Jakarta Sans 500 (`plus-jakarta-sans-latin-500-normal.woff2`, 12.312 bytes, sha256 `bad081c8…79bffa`), do `@fontsource/plus-jakarta-sans@5.3.0`, nas pastas de fontes dos dois apps e no `OFL.txt` de ambos.
  - As fontes somam 113.420 bytes, dentro do teto de 122.880 bytes.
  - Só o `layout.tsx` do web carrega o peso 500.
- **Kit do canvas:** `apps/web/src/components/ui/canvas/` com `button`, `card`, `field` e `notice`, que existem só no web. O kit compartilhado não mudou, e a paridade do admin aceita esses 4 arquivos numa lista fechada.
- **Moldura:**
  - Menu com 232 px e "Carteira do bot" sempre presente.
  - Topo no padrão do WebTop.
  - Selo por tela: painel com os dois modos; P&L, bots e criação com "MODO PAPER (simulado)"; telas do REAL com "REAL"; scanner e conta sem selo.
  - O topo do scanner é compacto: só "Tema escuro" e a carteira.
- **Entrada:** "MemeTrade Analytics", cartão grande com a sombra do tema, aviso do canvas, "Conectar Phantom" com 52 px e a frase informativa de aceite com os dois links, vinda do catálogo. O login não registra aceite.
- **Links de texto:**
  - Os 28 links sem classe receberam `text-link underline hover:text-link-hover`. Também receberam essas classes 5 links que tinham classe mas não `text-link`.
  - As 3 listas que dependiam da regra de base receberam `bulletListClasses`.
- **Captures:** `e2e-captures/screens.ts` lê o filtro `CAPTURE_SCREENS`. Um nome inexistente falha antes de qualquer captura. `CAPTURES_RECORD_DIR` vazio cai no padrão. O `run-captures.sh` e o `README.md` foram atualizados.

## Decisões de implementação

- `ThemeToggle`, `nav-item.tsx` e `page-heading.tsx` não mudaram. São do kit compartilhado, e as classes do canvas chegam por `className`.
- `lib/utils.ts` mudou nos dois apps (paridade): o `twMerge` passou a conhecer os tokens novos de tamanho. O visual do admin não muda, porque o admin não usa esses nomes.
- `lib/theme/contrast.ts` mudou nos dois apps: `link-hover` entrou nos pares de 4,5:1, e `btn-border` ficou fora do 3:1 por decisão do fundador. O anel de foco continua com 3:1.
- A guarda de sombras barra `shadow-sm` a `shadow-2xl`, `shadow-[…]` e `[box-shadow:…]`. Ela tem uma lista fechada de 5 exceções: `ui/dialog.tsx`, `ui/sheet.tsx`, `features/bots/Dialog.tsx`, `features/scanner/MarketValueCell.tsx` e `features/bots/UndoToast.tsx`. Um teste confere que cada uma ainda é necessária.
- `jest.config.ts` passou a rodar `e2e-captures/screens.test.ts`. O `collectCoverageFrom` não ganhou nenhuma exclusão nova.

## Testes

| App | Suítes | Testes | Linhas |
|---|---|---|---|
| `apps/web` | 156 | 2057 | 95,11% |
| `apps/admin` | 52 | 844 | 92,99% |

- O kit do canvas e o `screens.ts` têm 100% de linhas.
- Lint, `format:check` e `typecheck` passaram limpos nos dois apps. O `format:check` do admin só acusa um arquivo de sessão do AI-DLC, que o git ignora.
- **Testes novos:** `canvas/button.test.tsx` (7), `card.test.tsx` (5), `field.test.tsx` (7), `notice.test.tsx` (5) e `e2e-captures/screens.test.ts` (11).
- **Testes ajustados:** cada ajuste confere o mesmo comportamento, nenhum apagou caso e nenhum baixou a cobertura.
  - `theme.test.ts`, `styles-guard.test.ts`, `font-guard.test.ts` (dois apps), `layout.test.tsx` e `parity.test.ts` (admin) mudaram por decisões do canvas.
  - `TopBar.test.tsx` e `AppShell.test.tsx` agora conferem "Carteira do bot" sempre presente e o selo por tela.
  - `LoginScreen.test.tsx` ganhou a marca, a frase de aceite e um caso que confere que o login não chama `acceptTerms`.
  - Em `AccountScreen.test.tsx`, os controles do REAL agora são procurados só dentro de `main`.
  - `BotScreens.test.tsx` confere o selo PAPER.
  - `ScannerScreen.test.tsx` confere a ordem do Tab sem "Enviar feedback" e sem "Sair".

### Testes escritos e não executados nesta etapa

- Os specs de ponta a ponta `canvas-fidelity-slice` (4 casos novos), `csp-radix` e `u8-admin-feedback` só foram listados com `--list`. Eles rodam na CI pelo `verify.sh` (jobs `smoke` e `e2e`), porque a máquina local não tem memória para o `verify.sh`.
- A suíte `e2e-captures` roda só no workflow manual `captures`.

## Desvios do plano

- **Specs fora do Step 17.**
  - O que mudou: `csp-radix` (2 casos) e `u8-admin-feedback` agora abrem "Enviar feedback" a partir do painel, não mais do scanner.
  - Por quê: o scanner perdeu essas ações (decisão do fundador). O comportamento conferido é o mesmo, e nenhum caso foi apagado.
- **Escritas pelo shell, só de processo.**
  - O que aconteceu: as linhas novas dos dois `theme.css` foram aplicadas por um script `node`, e um import do `PrimaryNav.tsx` foi removido com `sed -i`. O WOFF2 foi copiado com `cp`, porque a ferramenta de escrita não grava binário.
  - Conferência: os testes confirmaram o conteúdo final.
- **Selo das telas de bots e de criação.** As duas mostram "MODO PAPER (simulado)" (BR1.11), embora a lista tenha os dois modos. Vale citar na revisão.

## Correções da validação manual

- 2026-12-20, achado do fundador ("o rodapé das páginas está diferente do protótipo; no protótipo não existe"): as telas da moldura (`AppShell`: painel, scanner, bots, P&L, REAL, conta) deixam de ter rodapé, como nas pranchetas. Nas páginas públicas `/termos` e `/privacidade`, o rodapé segue a prancheta `WebTermos`: linha em cima, fundo dos cartões, 20 px por 32 px, 20 px entre os itens, 14 px na cor apagada, a marca "MemeTrade Analytics" primeiro e os links "Termos de uso" e "Política de privacidade" (antes "Privacidade") na cor de link. A "Versão aceita" sai do rodapé (o `SessionSiteFooter` deixa de existir). Isto muda o BR1.11 do intent `261109-termos-lgpd` ("rodapé em todas as telas"); o caminho aos documentos com sessão continua na tela de conta, com "Termos de uso (versão N)" e o link da privacidade, e a entrada mantém os dois links. Testes: `SiteFooter.test.tsx` refeito para o rodapé da prancheta (sem a versão), caso novo em `AppShell.test.tsx` (moldura sem rodapé); o spec `e2e/legal-documents` continua lendo o rodapé na página pública, sem mudança.
- 2026-12-20, pedido do fundador: o item "Carteira do bot" do menu deixa de ter o selo "REAL"; fica só o ícone e o nome, como os demais itens (o `PrimaryNav` não usa mais o `RealBadge`). Testes do `AppShell.test.tsx` e do `TopBar.test.tsx` ajustados para conferir a ausência do selo e o nome "Carteira do bot"; nenhum spec de ponta a ponta lia o selo.

## Pontos de atenção

- A captura `W03-scanner-unknown` espera o texto `unknown`, mas a tela mostra "desconhecido" desde o intent 261213. Ela pode ficar "não pronta" no run do `captures`. O problema já existia antes desta Unit.
- As pastas por Unit das capturas continuam com os nomes do intent 261206 (`u1-web-foundation` etc.).
- O `main` da moldura continua com `max-w-[75rem]`. A largura do conteúdo fica para as Units das telas.
- Os 99 `p` sem classe perderam a margem da regra de base. A revisão lado a lado das capturas confirma se alguma tela precisa de espaço.

## Texto pronto para o `captures.yml` (aplicado pelo fundador antes do run da B2)

```yaml
on:
  workflow_dispatch:
    inputs:
      screens:
        description: 'Capture names separated by commas (for example W02-painel,W03-scanner); empty = every screen of both apps'
        required: false
        default: ''
        type: string
      record:
        description: 'Record folder of the intent in progress, relative to the root of the repository'
        required: false
        default: 'aidlc/spaces/default/intents/261216-web-canvas-fidelity'
        type: string
# ... (passos sem mudança até o das capturas)
      - name: Captures in chromium, firefox and webkit
        env:
          IMAGE_TAG: ${{ github.sha }}
          BUILD_SHA: ${{ github.sha }}
          CAPTURE_SCREENS: ${{ inputs.screens }}
          CAPTURES_RECORD_DIR: ${{ inputs.record }}
        run: |
          case "$CAPTURES_RECORD_DIR" in
            *..*) echo 'record must not contain ..' >&2; exit 1 ;;
            aidlc/spaces/*/intents/*) ;;
            *) echo 'record must be a folder under aidlc/spaces/<space>/intents/' >&2; exit 1 ;;
          esac
          bash apps/web/e2e-captures/run-captures.sh
      - name: Collect the screenshots
        if: always()
        env:
          CAPTURES_RECORD_DIR: ${{ inputs.record }}
        run: |
          mkdir -p "$RUNNER_TEMP/screens"
          for dir in "$CAPTURES_RECORD_DIR"/construction/*/code-generation/screenshots; do
            if [ -d "$dir" ]; then
              cp -r --parents "$dir" "$RUNNER_TEMP/screens/"
            fi
          done
```

As entradas passam por `env`, nunca direto no shell. Para o run completo da B1 (app e admin), deixe `screens` vazio.
