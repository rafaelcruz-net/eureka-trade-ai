# Decisões de tecnologia — U1 `u1-base-comum`

Base: `nfr-requirements-questions.md` desta pasta (Q1 e Q2 com A) [Q1] [Q2], `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md`, os `package.json` dos dois apps, `inception/domain-design/decisions.md` e `team.md` (Code Style) [desc] [scope].

A U1 não traz tecnologia nova. Tudo abaixo já está no repositório, e a única peça nova é um arquivo de fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] e [Q2]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Decisões

| Área | Escolha | Motivo | Alternativa rejeitada |
|---|---|---|---|
| Fonte dos números | JetBrains Mono 500, arquivo WOFF2 latino tirado do `@fontsource/jetbrains-mono` 5.3.0 (só o arquivo, sem o pacote; tamanho e SHA-256 no `OFL.txt` e no resumo), em `src/app/fonts/` dos dois apps, por `next/font/local`, com `display: 'swap'` e a pré-carga padrão [Q2]; 400 e 600 continuam [Q1] | a CSP só aceita fonte do próprio site, e o build não depende da rede (`team.md`, "Ícones e fontes"); a mesma origem e licença das fontes de hoje | `next/font/google` (proibido pelo `font-guard.test.ts`); um pacote de fonte (pacote novo de produção) |
| Ícones do menu do web | `lucide-react` 1.84.0, já dependência dos dois apps, em 20 px e traço 1,8, com `aria-hidden` | o admin já usa; a lista fechada do `real-lint.test.ts` não muda | outro pacote de ícones; SVG escrito à mão |
| Componentes compartilhados | `PageHeading` e `NavItem` copiados iguais em `src/components/ui` dos dois apps, com paridade em `lib/theme/parity.test.ts` | segue a prática de cópia com paridade; não há workspace pnpm nem pacote compartilhado (`team.md`, Code Style) | pacote interno compartilhado |
| Estilo | Tailwind CSS 4.3.5 pelas classes, variáveis no `theme.css` (seis novas nas duas paletas) e escala tipográfica no `@theme` | tema num lugar só; sem CSS escrito à mão | `style` inline (proibido pela CSP) |
| Textos | catálogos que já existem (`lib/i18n/messages.ts` e os `messages.ts` de feature) | varredura de termos nos dois apps | catálogo novo por feature |
| Testes | Jest com Testing Library nos dois apps; Playwright no spec da fatia e nas capturas | ferramentas de hoje (`team.md`, Testing Posture) | — |
| Plataforma | Next.js 15.5.28 e React 19.2.9, sem troca de versão | a U1 não precisa de versão nova | — |

## Assumptions & Open Questions

None.
