# Requisitos de segurança — U1 `u1-base-comum`

Base: `nfr-requirements-questions.md` desta pasta [Q1] [Q2], `inception/requirements-analysis/requirements.md` (NFR12 a NFR15), `construction/u1-base-comum/functional-design/rules.md` (BR1.3, BR5.1 a BR5.3, BR6.3, BR7.12), `inception/contract-design/contract-summary.md` (C3 a C5), `team.md` (Code Style e Way of Working) e `project.md` (Forbidden e Mandated) [desc] [scope].

A U1 não toca autenticação, autorização, tenant, dados pessoais, REAL nem servidor. O login, o nonce, a sessão e o aceite explícito ficam como hoje. A superfície de segurança da Unit é o navegador (CSP, estilo, scripts e fontes), a cadeia de dependências e o texto que chega ao convidado.

As duas CSPs não são iguais: a do `apps/web` é estrita (`style-src 'self' 'nonce-…'`), e a do `apps/admin` (`apps/admin/src/middleware.ts`) tem hoje `style-src 'self' 'unsafe-inline'`. A U1 não muda nenhuma das duas: nada é apertado nem afrouxado. No admin, o controle contra `style` é só o ESLint e o teste Jest do NFR12.7, não a CSP.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] e [Q2]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## CSP e estilo (NFR12)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR12.2 | A CSP do `apps/web` não muda: `style-src 'self' 'nonce-…'`, `font-src 'self'`, sem `'unsafe-inline'`. Afrouxar exige decisão registrada do fundador (`project.md`, Forbidden). A CSP do `apps/admin` também não muda nesta Unit: continua a de hoje, com `style-src 'self' 'unsafe-inline'`, sem aperto e sem afrouxamento. | teste da CSP do middleware de cada app, sem mudança |
| NFR12.3 | Nenhum componente novo ou mudado (`PageHeading`, `NavItem`, `AppShell`, `TopBar`, `AdminLayout`, `LoginScreen`) usa ou gera o atributo `style`; ícones do `lucide-react` usam atributos SVG; valores calculados viram classe ou `data-*` (BR6.3). No web, a CSP estrita também bloqueia `style`; no admin, só o ESLint e o NFR12.7 o barram. | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`) nos dois apps |
| NFR12.4 | Nenhum `<style>` entra sem o nonce da requisição; o `Sheet` do menu continua com o nonce de hoje. | spec `csp-radix` e spec da fatia |
| NFR12.5 | O script do tema continua o único arquivo com `dangerouslySetInnerHTML` em cada app, com o texto fixo e o nonce; a U1 não muda o script. | teste de guarda do script do tema |
| NFR12.6 | O spec da fatia coleta violações de CSP do `apps/web` do começo ao fim, nos dois temas, e falha em qualquer uma (BR7.1). O spec só passa pelo web; o admin não tem coleta de CSP, porque a CSP dele aceita estilo inline. | spec `canvas-fidelity-slice` |
| NFR12.7 | Um teste Jest confere que nenhum elemento renderizado tem o atributo `style`: o `AdminLayout` (com o h1 e o menu) no admin, e o `PageHeading` e o `NavItem` nos dois apps. | `querySelectorAll('[style]')` vazio nos testes Jest dos três componentes |

## Dependências e fontes (NFR13)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR13.3 | Nenhum pacote novo de produção; a lista fechada do `real-lint.test.ts` não muda; o `lucide-react` 1.84.0 já é dependência dos dois apps (BR7.12). | `real-lint.test.ts` dos dois apps |
| NFR13.4 | A JetBrains Mono 500 entra como arquivo WOFF2 versionado (`jetbrains-mono-latin-500-normal.woff2`) em `src/app/fonts/` dos dois apps, sob a licença SIL OFL 1.1, com as cópias do admin iguais às do web; sem download no build nem em tempo de execução (BR1.3). O `OFL.txt` dos dois apps lista os arquivos um por um, e o arquivo novo é acrescentado a essa lista. | `font-guard.test.ts` (lista fechada, licença com o arquivo listado, paridade) |
| NFR13.5 | O arquivo vem do pacote `@fontsource/jetbrains-mono` na versão 5.3.0, recorte latino, peso 500, normal, baixado uma vez à mão e versionado (o pacote não entra em `package.json`). O tamanho em bytes e o SHA-256 do arquivo ficam no resumo da Unit e no `OFL.txt`, ao lado do nome. | resumo da Unit e `OFL.txt` |

## Texto que chega ao convidado (NFR14)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR14.1 | Todo texto novo ou mudado, inclusive `aria-label` ("Paginação", "Carteiras disponíveis") e o painel "Sobre o MemeTrade", fica no catálogo do app (BR5.1). | `prohibited-terms.test.ts` |
| NFR14.2 | A varredura do web lê a lista fechada de catálogos (o principal e todos os de feature), com o guarda que reprova um `*messages.ts` fora da lista (BR5.2). | teste de guarda |
| NFR14.3 | O admin ganha a mesma varredura, lendo `apps/web/src/content/prohibited-terms.json` pelo caminho, sobre `lib/i18n/messages.ts`, `features/real/messages.ts` e `features/legal/messages.ts`, com o mesmo guarda (BR5.3). | `prohibited-terms.test.ts` do admin |
| NFR14.4 | Nos dois apps, um termo plantado reprova o teste; nenhum texto promete lucro nem garantia (`project.md`, Forbidden). | teste com termo plantado |

## Testes de guarda e segredos (NFR15)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR15.1 | `real-lint.test.ts`, `lint-rules.test.ts` e `guest-bundle-test.mjs` continuam verdes e sem mudança; a única mudança decidida em teste de guarda é a da varredura (NFR14). | CI |
| NFR15.2 | Nenhum segredo entra no repositório; nada novo vai para variável `NEXT_PUBLIC_*`; o Gitleaks do pré-commit e do workflow `security` continua valendo. | Gitleaks |
| NFR15.3 | Os links legais da entrada levam às páginas públicas do próprio app (`/termos`, `/privacidade`), sem destino externo; o aceite explícito continua no convite e no novo aceite (BR4.2, BR4.3). | spec da fatia e `LoginScreen.test.tsx` |

## Ameaças consideradas

| Ameaça | Controle |
|---|---|
| Injeção de estilo ou script por um componente novo no web | CSP sem `'unsafe-inline'`, proibição de `style` no ESLint, script do tema único com nonce (NFR12.2 a NFR12.6) |
| Estilo inline no admin, cuja CSP aceita `'unsafe-inline'` | ESLint e o teste Jest sem atributo `style` (NFR12.3, NFR12.7); a CSP do admin não muda nesta Unit |
| Fonte ou pacote alterado na cadeia de suprimentos | fonte versionada com licença e paridade, sem download; nenhum pacote novo; lockfiles (NFR13.3 a NFR13.5) |
| Texto enganoso ao convidado | catálogo único com varredura nos dois apps (NFR14) |
| Regressão nos guardas do REAL | guardas sem mudança (NFR15.1) |

## Assumptions & Open Questions

None.
