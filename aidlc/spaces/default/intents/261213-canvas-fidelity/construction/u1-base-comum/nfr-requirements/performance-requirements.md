# Requisitos de desempenho e qualidade — U1 `u1-base-comum`

Base: `nfr-requirements-questions.md` desta pasta (Q1 e Q2 com A) [Q1] [Q2], `inception/requirements-analysis/requirements.md` (NFR1 a NFR4, NFR9 a NFR11), `construction/u1-base-comum/functional-design/rules.md` (BR1.3, BR2.8 a BR2.12, BR7.1 a BR7.12) e `team.md` (Testing Posture) [desc] [scope].

A U1 é só de interface. Não há rota, consulta nem job novo, e por isso não há meta de latência de servidor nem portão de carga (`team.md`, "Desempenho"; NFR7). As metas abaixo são de carga da página, da suíte de provas e de qualidade conferida na CI. Cada requisito herda o ID do NFR da concepção.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] e [Q2]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Carga da página

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR13.1 | As fontes de cada app somam no máximo 105 KB (107 520 bytes) em WOFF2: as de hoje (79 276 bytes nos cinco arquivos) mais a JetBrains Mono 500 (cerca de 22 KB). Nenhum peso novo além do 500 entra [Q1]. | asserção nova no `font-guard.test.ts` dos dois apps que soma os bytes dos arquivos `.woff2` de `src/app/fonts/` e reprova acima de 107 520 bytes, além da lista fechada de arquivos |
| NFR13.2 | A fonte nova usa o padrão do `next/font/local` (pré-carga e `display: 'swap'`), sem pedido à rede fora do próprio site e sem bloquear a primeira pintura [Q2]. | `layout.test.tsx` e spec da fatia sem violação de CSP |
| NFR12.1 | O tema escolhido continua aplicado na primeira pintura, sem piscar o claro, com o script do tema de hoje; a U1 não acrescenta nada que rode antes da pintura. | spec `theme-first-paint` e spec da fatia (troca de tema e recarga) |

## Suíte de provas

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR3.1 | O spec da fatia faz uma única entrada da conta do smoke, por causa do limite de 10 entradas por minuto por IP (429), e passa pelos dois temas na mesma sessão (BR7.1). | spec `canvas-fidelity-slice` verde no `ci` |
| NFR3.2 | A prova do ponto de controle é o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto (BR7.2). | o run verde do `ci` do commit no GitHub Actions, esperado e conferido pelo `bash scripts/verify-checkpoint.sh`; o `verify.sh` não roda na máquina local, e o Jest antes do push (NFR1.3) é permitido |
| NFR4.1 | O fundador sobe o `timeout-minutes` do `captures.yml` de 90 para 180 antes do run da U1; sem isso a U1 não fecha (BR7.4). | `captures.yml` no commit do run |
| NFR4.2 | O primeiro run do `captures` nos dois temas, com o admin nos dois temas e a entrada do admin, cabe em 180 minutos; o tempo medido vai para o resumo da Unit, e acima de 180 minutos a divisão volta ao fundador (BR7.4, BR7.10). | duração do run do `captures` |

## Qualidade conferida na CI

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR1.1 | Os casos do `verify.sh` contados com `playwright test --list` são pelo menos 110, e nenhum caso da base do `0367a99` é apagado (BR7.8). | contagem no resumo da Unit |
| NFR1.2 | A causa da diferença entre 110 e 125 casos é apurada e levada ao fundador (BR7.3). | resumo da Unit |
| NFR1.4 | Os ajustes de texto em testes (lista em `frontend-components.md`) conferem o mesmo comportamento, as asserções negativas passam a negar "desconhecido" e cada ajuste entra no resumo (BR3.3). | revisão do diff e resumo da Unit |
| NFR1.3 | Antes do push, rodam os testes de paridade entre os apps que a U1 alcança (`theme.test.ts`, `lib/theme/parity.test.ts`, `font-guard.test.ts` e a paridade nova de `PageHeading`, `NavItem` e `prohibited-terms.ts`) (`project.md`, 2026-12-13). | Jest local antes do push e CI |
| NFR2.1 | Jest de `apps/web` e de `apps/admin` com pelo menos 80% de linhas, contando `PageHeading` e `NavItem` em `src/components/ui` (BR7.9). | `coverageThreshold` na CI |
| NFR9.1 | Os pares das seis variáveis novas passam no contraste nas duas paletas (texto 4,5:1; borda e anel 3:1) antes de qualquer tela usá-las (BR6.2). | teste de contraste dos dois apps |
| NFR9.2 | As duas paletas dos dois apps declaram as mesmas variáveis, inclusive as novas (BR6.1). | `theme.test.ts` |
| NFR10.1 | "Pular para o conteúdo" é a primeira parada do Tab nos dois apps (BR2.8). | `keyboard.spec.ts`, `LoginScreen.test.tsx`, teste Jest do admin |
| NFR10.2 | `keyboard.spec.ts` e `LoginScreen.test.tsx` passam a esperar o número de paradas do caminho novo, medido na U1, listado no resumo (BR2.8). | os dois testes |
| NFR10.3 | Se o número novo for maior que o de hoje (10 até conectar, 30 até o primeiro valor do scanner, 1 do h1 ao botão no login), a diferença vira linha da comparação lado a lado ao fundador (BR2.8). | comparação da U1 |
| NFR10.4 | O foco de hoje se mantém (h1 de `AccountScreen`, `BotsShell` e `AdminDataRequestDetail`; `tabIndex=-1` do `PnlScreen`; primeiro cartão do painel), com o anel visível nos dois temas (BR2.11, BR2.12). | testes Jest de foco |
| NFR11.1 | Em 320 e 360 px nenhuma tela rola para o lado nos dois temas; o topo em duas linhas abaixo de 1280 px não duplica controle (BR2.9, BR7.11). | specs de largura e capturas em 360 px |

## Assumptions & Open Questions

None.
