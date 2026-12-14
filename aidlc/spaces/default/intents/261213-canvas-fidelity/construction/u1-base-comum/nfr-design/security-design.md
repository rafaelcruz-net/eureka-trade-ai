# Desenho de segurança — U1 `u1-base-comum`

Base: `construction/u1-base-comum/nfr-requirements/security-requirements.md` (NFR12.2 a NFR12.7, NFR13.3 a NFR13.5, NFR14.1 a NFR14.4, NFR15.1 a NFR15.3), `functional-design/rules.md` (BR5.1 a BR5.3, BR6.3, BR7.1, BR7.12), `inception/contract-design/contract-summary.md` (C3 a C5) e o código de hoje (`apps/web/src/middleware.ts` e `apps/admin/src/middleware.ts` com os seus testes, `eslint.config.mjs` dos dois apps, `lib/theme/theme-script-guard.test.ts`, `app/font-guard.test.ts`, `content/prohibited-terms.test.ts`) [desc] [scope].

A U1 não toca autenticação, autorização, tenant, sessão nem servidor. O desenho abaixo diz como cada requisito de segurança do navegador, da cadeia de dependências e do texto é garantido, e por qual teste ou regra.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Cabeçalhos de segurança (CSP)

| Requisito | Desenho | Controle |
|---|---|---|
| NFR12.2 | `apps/web/src/middleware.ts` não muda: `style-src 'self' 'nonce-…'`, `font-src 'self'`, sem `'unsafe-inline'`. `apps/admin/src/middleware.ts` também não muda: continua com `style-src 'self' 'unsafe-inline'`, como hoje. A U1 não aperta nem afrouxa nenhuma das duas. | teste novo em cada `middleware.test.ts`: compara a CSP inteira (com o nonce trocado por um marcador) com a string esperada de hoje, e qualquer diretiva mudada reprova; hoje o teste do admin só confere que `'unsafe-inline'` continua no `style-src` |
| NFR12.4 | O `Sheet` do menu continua recebendo o nonce do `x-nonce`, como hoje; nenhum `<style>` novo. | spec `csp-radix`, sem mudança |
| NFR12.5 | `ThemeScript.tsx` não muda; continua o único arquivo com `dangerouslySetInnerHTML`, com o texto fixo e o nonce. | `theme-script-guard.test.ts` dos dois apps, sem mudança |
| NFR12.6 | O spec `canvas-fidelity-slice` registra `securitypolicyviolation` e as mensagens de CSP do console do `apps/web` do começo ao fim, nos dois temas, e falha se houver qualquer uma. O admin fica fora dessa coleta, porque a CSP dele aceita estilo inline. | spec da fatia no `verify.sh` |

## Estilo inline

| Requisito | Desenho | Controle |
|---|---|---|
| NFR12.3 | As regras `react/forbid-dom-props` e `react/forbid-component-props` com `style`, que já existem no `eslint.config.mjs` dos dois apps, cobrem os arquivos novos e mudados. Valores calculados viram classe ou `data-*`; ícones usam atributos SVG. No web, a CSP estrita também barra estilo; no admin, só o ESLint e o teste abaixo. | `pnpm lint` dos dois apps na CI |
| NFR12.7 | Teste Jest novo: renderiza o `AdminLayout` (com h1, selo, menu e topo em duas linhas), o `PageHeading` e o `NavItem`, e confere `container.querySelectorAll('[style]').length === 0`. O teste do `PageHeading` e o do `NavItem` são iguais nos dois apps e entram na paridade. | Jest dos dois apps |

## Dependências e fontes

| Requisito | Desenho | Controle |
|---|---|---|
| NFR13.3 | Nenhuma linha nova em `dependencies` dos dois `package.json`; o `lucide-react` 1.84.0 já está lá. | `real-lint.test.ts` dos dois apps, sem mudança |
| NFR13.4 | `jetbrains-mono-latin-500-normal.woff2` entra em `src/app/fonts/` dos dois apps, com bytes iguais, e é acrescentado à lista de arquivos do `OFL.txt` dos dois apps. | `font-guard.test.ts` dos dois apps: a lista fechada ganha o arquivo; um teste novo confere que cada `.woff2` da pasta aparece no `OFL.txt`; a paridade confere os bytes iguais entre os apps |
| NFR13.5 | O arquivo é extraído do tarball do `@fontsource/jetbrains-mono@5.3.0` (`files/jetbrains-mono-latin-500-normal.woff2`), sem instalar o pacote. A origem fica provada pelo próprio npm: o resumo da Unit registra o `dist.integrity` do tarball (`npm view @fontsource/jetbrains-mono@5.3.0 dist.integrity`, um `sha512-…`) e os comandos usados, e qualquer pessoa repete a extração e compara. O `OFL.txt` dos dois apps ganha uma linha neste formato: `jetbrains-mono-latin-500-normal.woff2  <bytes> bytes  sha256:<64 hex>  @fontsource/jetbrains-mono@5.3.0  integrity:sha512-<base64>`. | teste novo no `font-guard.test.ts` dos dois apps: lê a linha com a regex `/^jetbrains-mono-latin-500-normal\.woff2\s+(\d+) bytes\s+sha256:([0-9a-f]{64})\s+@fontsource\/jetbrains-mono@5\.3\.0\s+integrity:sha512-[A-Za-z0-9+/=]+$/m`, confere o tamanho e o SHA-256 do arquivo e falha sem a linha. O teste não acessa a rede (determinismo); a ligação do SHA-256 com o tarball do npm é conferida na revisão, repetindo a extração |
| NFR13.1 | Soma dos bytes dos `.woff2` de `src/app/fonts/` de cada app de no máximo 107 520. | asserção nova no `font-guard.test.ts` dos dois apps |

## Texto que chega ao convidado

| Requisito | Desenho | Controle |
|---|---|---|
| NFR14.1 | Textos novos e `aria-label` no catálogo: `messages.login` (painel "Sobre o MemeTrade", pílulas, "Carteiras disponíveis", links legais), `messages.app` (marca e menu), `messages.scanner` ("Paginação" e "desconhecido"); "desconhecido" também no catálogo do admin. | `prohibited-terms.test.ts` dos dois apps |
| NFR14.2 | No web, `prohibited-terms.test.ts` lê uma constante com a lista fechada de catálogos (`lib/i18n/messages.ts` e todos os `messages.ts` e `*-messages.ts` de feature, inclusive os sete que hoje ficam fora). Um teste de guarda lista os arquivos `src/**/*messages.ts` que não são teste e confere que o conjunto é igual à lista. | Jest do web |
| NFR14.3 | Hoje o `apps/web/src/content/prohibited-terms.ts` importa `@/content/prohibited-terms.json`, e o admin não tem `src/content`, então uma cópia igual não resolveria. A U1 refatora o web: as funções de varredura (`normalize`, `catalogTexts` e `findProhibited(texts, terms)`, agora com a lista de termos como parâmetro obrigatório) vão para um módulo puro novo, `apps/web/src/lib/i18n/prohibited-terms-scan.ts`, sem nenhum import de JSON. O `content/prohibited-terms.ts` do web continua: importa o JSON, expõe `prohibitedTerms()` e reexporta as funções puras, e o `findProhibited` dele mantém a lista do JSON como padrão; assim os chamadores de hoje (`prohibited-terms.test.ts`, `DashboardScreen.test.tsx`, `pnl-chart-view.test.ts`) não mudam, e o teste do web continua falhando com um termo plantado. O módulo puro é copiado igual em `apps/admin/src/lib/i18n/prohibited-terms-scan.ts`. O `apps/admin/src/lib/i18n/prohibited-terms.test.ts` novo carrega a lista com `fs`, lendo `apps/web/src/content/prohibited-terms.json` pelo caminho relativo à raiz do repositório, e varre a lista fechada `lib/i18n/messages.ts`, `features/real/messages.ts` e `features/legal/messages.ts`, com o mesmo guarda. O admin não guarda cópia do JSON. | Jest dos dois apps; paridade do módulo puro no `apps/admin/src/lib/theme/parity.test.ts`, cuja lista `RUNTIME` ganha a linha `['lib/i18n/prohibited-terms-scan.ts', 'lib/i18n/prohibited-terms-scan.ts']` (o arquivo de paridade é editado) |
| NFR14.4 | Nos dois apps, um caso planta um termo da lista num catálogo em memória e confere que a varredura reprova. | Jest dos dois apps |

## Guardas e segredos

| Requisito | Desenho | Controle |
|---|---|---|
| NFR15.1 | `real-lint.test.ts`, `lint-rules.test.ts` e `guest-bundle-test.mjs` não são editados. | só revisão humana do diff: nenhum teste reprova uma edição desses arquivos, e a Unit aceita esse controle como de revisão (a CI verde mostra que continuam passando, não que não mudaram) |
| NFR15.2 | Nenhuma variável nova, nenhum `NEXT_PUBLIC_*` novo, nenhum segredo. | Gitleaks no pré-commit e no workflow `security` |
| NFR15.3 | Os links da entrada usam as rotas internas `/termos` e `/privacidade` (`next/link`), sem destino externo; o aceite explícito do convite e do novo aceite não muda. | `LoginScreen.test.tsx` (`href` dos dois links) e spec da fatia |

## Controles só de revisão

- **NFR15.1:** a ausência de edição nos três testes de guarda é conferida só na revisão humana do diff da Unit.
- **NFR13.5:** a ligação do SHA-256 do arquivo com o tarball do npm é conferida na revisão, repetindo a extração. O teste confere o arquivo contra o `OFL.txt`, mas não contra o npm, porque não acessa a rede.
- Os demais controles desta página têm um teste que reprova.

## Assumptions & Open Questions

None.
