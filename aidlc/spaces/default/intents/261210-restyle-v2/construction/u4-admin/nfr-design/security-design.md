# Desenho de segurança — U4 `u4-admin`

Base:
- `construction/u4-admin/nfr-requirements/security-requirements.md`: NFR1.1, NFR2.1, NFR3.1, NFR3.2, NFR5.1, NFR5.2, NFR8.1, NFR9.1, NFR10.1, NFR11.1 e NFR13.1.
- `construction/u4-admin/functional-design/rules.md`: BR1.1 a BR1.6, BR2.1 a BR2.3, BR3.1 a BR3.9, BR4.1 a BR4.4 e BR5.3.
- `inception/contract-design/contract-summary.md`: C1, C2 e C3.
- As regras do projeto, em `project.md` e `team.md`.

## Script do tema sob a CSP (NFR3.1, NFR11.1)

- O `middleware.ts` do admin não muda. Ele já gera o nonce por requisição, já o põe no `script-src` com `'strict-dynamic'` e já o repassa em `x-nonce`. O script do tema usa esse nonce.
- O `ThemeScript.tsx` do admin é byte a byte o do web, e o teste de paridade compara os dois. O texto do script é constante no módulo. O valor guardado só é comparado com `'dark'`, dentro de `try/catch`, e nunca é escrito no documento. Nenhum valor da requisição entra no texto.
- A exceção da `react/no-danger` entra no `eslint.config.mjs` do admin num bloco próprio, com `files` apontando só para `src/lib/theme/ThemeScript.tsx`, como no web. O bloco geral e o das pastas do REAL continuam com a regra em `error`.
- O teste de guarda copiado do web varre o `src` do admin e confere que só o `ThemeScript.tsx` usa `dangerouslySetInnerHTML` e que o texto do script é o aprovado.
- A proibição de `localStorage` do ESLint do admin vale só nas pastas do REAL. O runtime fica em `src/lib/theme` e o botão em `features/layout`, fora delas.
- O `'unsafe-inline'` do `style-src` de hoje fica e entra na lista de pendências do fundador (NFR3.2).

## Tema, contraste e paridade (NFR1.1, NFR2.1, NFR13.1)

- O `theme.css` do admin recebe só as linhas `admin_*` do contrato C1: `--primary` e `--ring` em #0B0D12 no claro e #F2F3F5 no escuro, e `--muted` em #24262C no escuro.
- O `lib/theme/contrast.ts` do admin passa a ser a cópia do web, que lê as duas paletas. O `app/theme.test.ts` do admin passa a conferir, nas duas paletas, os mesmos pares do web, mais o texto sobre a primária grafite, o item ativo do menu sobre `--muted` e o anel de foco grafite.
- `--accent`, `--accent-foreground` e `--link` continuam azuis no admin, porque o contrato C1 só aceita as linhas `admin_*` como diferença. Por isso o hover dos botões `outline` e `ghost` do kit fica azul sob a marca grafite. O caso vai para a lista do fundador, e só uma nova linha `admin_*` no C1, decidida por ele, mudaria isso. O teste de contraste do admin confere também `--accent-foreground` sobre `--accent` e `--link` sobre `--background` e `--card`, nas duas paletas.
- Os testes de paridade dos dois apps comparam o `theme.css` linha a linha, com uma lista nomeada das variáveis que podem diferir e do bloco em que diferem. Qualquer outra diferença falha. O mesmo teste compara, byte a byte, `ThemeScript.tsx`, `theme.ts`, `useTheme.ts`, o `ThemeToggle` e os arquivos do kit.

## Selo e estados (NFR8.1, NFR10.1)

- **Selo:** o `components/ui/badge.tsx` do admin passa a ser a cópia do selo do web, com as seis variantes e o tamanho `highlight`. As variantes antigas saem no mesmo commit, junto com o ajuste do `badge-alert.test.tsx`. O `tsc --noEmit` sobre todo o `apps/admin` acusa qualquer uso restante.
- **Mapa de estados:** um módulo de funções puras, uma por família. Um valor fora do mapa vira `neutral` com o texto cru, nunca `success`. As famílias se dividem pelo que o `schema.d.ts` dá:
  - **Convite, pedido LGPD, fonte de dados e meta** têm união gerada no `schema.d.ts`. O mapa é um `Record<união, BadgeVariant>`, e o `tsc` acusa uma chave que falte ou não exista.
  - **Liberação do REAL e divergência** têm `state` como `string` no `schema.d.ts`. O módulo declara a lista de chaves (`NONE`, `QUARANTINE`, `ACTIVE`, `BLOCKED`, `REVOKED`; `OPEN`, `COMPENSATED`, `RESOLVED`), e um teste Jest confere que ela é igual às chaves dos catálogos `release` e `divergences.states` de `features/real/messages.ts`. Um estado novo da API fica `neutral` até entrar no catálogo e no mapa.
- **Texto e símbolo:** o selo de cada estado mostra o texto do catálogo de mensagens de hoje. Nenhum símbolo novo entra. Cada símbolo de hoje tem um destino:

  | Símbolo | Onde | Destino |
  |---|---|---|
  | "◆" | `RealLabel` | fica, porque `real-admin.test.tsx` lê "◆ REAL" |
  | "⊘" | `AccountState` | fica, porque `AccountState.test.tsx` exige o `aria-hidden` |
  | o símbolo do prazo | `DeadlineAlert` | fica, porque `AdminDataRequests.test.tsx` exige o `aria-hidden` |
  | o símbolo do erro | anonimização | fica, porque `AnonymizeAccount.test.tsx` exige o `aria-hidden` |
  | "🛑" | `KillSwitchBanner` | fica, porque `layout.test.tsx` lê o aviso |
  | "⛔" | `RestrictedAccess` | fica no h1, porque `mockups.md` (seção 5) o decidiu |
  | "✅" e "🛑" | estado do kill switch em `KillSwitchPage` | saem: o selo de destaque diz o estado em texto |
  | "⛔" e "○" | estado do kill switch em `RealKillSwitchScreen` | saem: o selo de destaque diz o estado em texto |
  | "?" | `unknown` do estado do sistema | fica, porque é texto e não selo (BR3.8) |

  Antes de tirar um símbolo, a geração de código procura o literal e o escape Unicode dele nos testes Jest do admin e nos specs. Se algum teste o lê, ele fica. Cada símbolo mantido vai para a lista do fundador.
- **Kill switch REAL:** o estado e o efeito continuam no mesmo elemento `admin-real-kill-switch-state`. O selo de destaque envolve só a palavra do estado, dentro desse elemento.

## Kit e estilo (NFR10.1)

- Os componentes de `components/ui` do admin passam a ser cópias dos do web. A sobreposição dos diálogos passa de `bg-black/60` para `bg-overlay`.
- Nenhum `style=`: as regras `react/forbid-dom-props` e `react/forbid-component-props` já estão em `error` no admin.
- O `globals.css` continua com o conteúdo que o `styles.test.ts` trava. As constantes de `components/screen-classes.ts` passam a usar só cores do tema, e o `screen-classes.test.ts` acompanha.
- Uma guarda Jest no admin, copiada da guarda de cor solta do web, varre o `src` e falha em classe com cor literal (`bg-[#`, `text-[#`, `bg-black`, `bg-white`).

## Textos e marcadores lidos pelos testes (NFR5.1, NFR5.2)

- O h1 de cada tela, com o `aria-labelledby` e o foco de hoje, fica na tela.
- O topo mantém "Administração", `admin-no-personal-data`, `admin-menu-button`, `admin-menu-sheet`, o `KillSwitchBanner` e o rodapé.
- O `AdminNav` mantém o texto de `admin-app-name`, o `textContent` dos links e o `aria-current`. Os ícones são `aria-hidden` e não têm texto.
- As abas do REAL mantêm o `aria-label`, os rótulos e os `data-testid` `admin-real-nav-*`.
- O estado do sistema mantém o `dl`/`dt`/`dd`, a `div` própria com `data-state` e o texto do `unknown` com o motivo entre parênteses.
- A16 e A17 continuam sem `admin-navigation`.
- **Prova:** o `verify.sh` inteiro no ponto de controle da U4, pelo run do `ci` do commit. Um teste Jest só é ajustado quando a marcação que ele lê muda. O ajuste confere o mesmo comportamento e entra no resumo da U4.

## Pacotes (NFR9.1)

Nenhum pacote novo. O `real-lint.test.ts` do admin, lista fechada das `dependencies`, não muda, e o `lucide-react` já está nela.

## Assumptions & Open Questions

None.
