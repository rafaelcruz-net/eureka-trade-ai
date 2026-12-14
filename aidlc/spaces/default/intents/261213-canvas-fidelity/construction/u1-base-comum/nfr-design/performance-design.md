# Desenho de desempenho e qualidade — U1 `u1-base-comum`

Base: `construction/u1-base-comum/nfr-requirements/performance-requirements.md` (NFR1.1 a NFR1.4, NFR2.1, NFR3.1, NFR3.2, NFR4.1, NFR4.2, NFR9.1, NFR9.2, NFR10.1 a NFR10.4, NFR11.1, NFR12.1, NFR13.1, NFR13.2), `tech-stack-decisions.md` e `functional-design/functional-spec.md` [desc] [scope].

A U1 não tem cache, fila, pool nem rota nova. O desenho trata do orçamento de fontes, da primeira pintura, da suíte de provas e das conferências de qualidade na CI.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Carga da página

| Requisito | Desenho | Controle |
|---|---|---|
| NFR13.1 | Orçamento de 107 520 bytes de WOFF2 por app; hoje são 79 276, e a JetBrains Mono 500 soma cerca de 22 KB. | soma dos bytes no `font-guard.test.ts` dos dois apps |
| NFR13.2 | `layout.tsx` dos dois apps acrescenta `{ path: './fonts/jetbrains-mono-latin-500-normal.woff2', weight: '500', style: 'normal' }` ao `localFont` da JetBrains Mono, com `display: 'swap'` e a pré-carga padrão. O arquivo é servido pelo próprio app (`font-src 'self'`). | `layout.test.tsx` dos dois apps (pesos 400, 500 e 600) |
| NFR12.1 | Nada novo roda antes da primeira pintura: o `ThemeScript` não muda, e as variáveis novas ficam no `theme.css`. | spec `theme-first-paint` e spec da fatia (troca de tema e recarga) |

## Suíte de provas

| Requisito | Desenho | Controle |
|---|---|---|
| NFR3.1 | O spec da fatia faz uma única entrada da conta do smoke: confere a entrada e a sessão no tema claro, troca para o escuro na sessão, recarrega, confere de novo e sai. Assim fica longe do limite de 10 entradas por minuto por IP. | spec `canvas-fidelity-slice` |
| NFR3.2 | O commit vai para `main`, o `ci` roda `smoke` e `e2e`, e o `bash scripts/verify-checkpoint.sh` espera o run verde do commit. O `verify.sh` e os specs de ponta a ponta não rodam na máquina local; o Jest antes do push é permitido (NFR1.3). | run do `ci` do commit |
| NFR4.1 | O fundador sobe o `timeout-minutes` do `captures.yml` para 180 antes do run. | `captures.yml` |
| NFR4.2 | A suíte `apps/web/e2e-captures/` ganha o admin nos dois temas e a entrada do admin, tudo num só run. A duração do run vai para o resumo da Unit. | duração do run |

## Qualidade na CI

| Requisito | Desenho | Controle |
|---|---|---|
| NFR1.1 | `playwright test --list` sobre as pastas do `verify.sh`, no fim da Unit, comparado à base de 110 casos do `0367a99`. | contagem no resumo |
| NFR1.2 | A lista de casos do `6dab7e7` é comparada à do `0367a99` com `git` e `playwright test --list`, e a diferença vai ao resumo e ao fundador. | resumo da Unit |
| NFR1.3 | Antes do push, só Jest na máquina local (permitido; o que não roda localmente é o `verify.sh`): Jest de `theme.test.ts`, `lib/theme/parity.test.ts` do admin, `font-guard.test.ts` e a paridade nova de `PageHeading`, `NavItem` e `lib/i18n/prohibited-terms-scan.ts`. | Jest local e CI |
| NFR1.4 | Cada teste ajustado (lista em `frontend-components.md`) troca só o texto e nega "desconhecido" onde negava `unknown`. | revisão do diff; resumo |
| NFR2.1 | `PageHeading` e `NavItem` ganham testes próprios, e o piso de 80% continua sem exclusão nova. | `coverageThreshold` |
| NFR9.1, NFR9.2 | `--hero`, `--hero-border`, `--row-selected`, `--segment-active`, `--option-selected` e `--trend-flat` entram nas duas paletas dos dois `theme.css`; os pares de texto e de borda entram na lista do teste de contraste. | teste de contraste e `theme.test.ts` |
| NFR10.1, NFR10.2, NFR10.3 | O link de pular é o primeiro elemento focável da moldura e da entrada; `keyboard.spec.ts` e `LoginScreen.test.tsx` passam a esperar o número medido, e um número maior vira linha da comparação. | os dois testes e a comparação |
| NFR10.4 | `focusTitleKey` e `titleFocusable` reproduzem o foco de hoje (BR2.11); o anel de foco vem do tema. | testes Jest de foco |
| NFR11.1 | Topo em duas linhas abaixo de 1280 px com `flex-wrap`, sem `sticky` e sem controle duplicado. | specs de 320 e 360 px; capturas |

## Assumptions & Open Questions

None.
