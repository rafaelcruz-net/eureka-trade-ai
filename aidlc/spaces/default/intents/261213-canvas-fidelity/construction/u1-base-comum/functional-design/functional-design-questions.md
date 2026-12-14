# Desenho funcional — U1 `u1-base-comum` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U1, com a tabela de donos) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US1.1 a US1.6), `inception/requirements-analysis/requirements.md` (FR1 a FR6; NFR1 a NFR4, NFR9 a NFR15), `inception/domain-design/components.md` e `decisions.md`, `inception/contract-design/contract-summary.md` (C3, C4, C5), `inception/refined-mockups/` e o código de hoje (`AppShell.tsx`, `TopBar.tsx`, `PrimaryNav.tsx`, `AdminShell.tsx`, `AdminLayout.tsx`, as 15 rotas do admin que montam `AdminShell`, `LoginScreen.tsx`, `lib/i18n/messages.ts` dos dois apps, `src/app/fonts/` dos dois apps) [desc] [scope].

As respostas seguem a opção recomendada, por pedido do fundador de 2026-12-14 ("Faça sempre todas as recomendadas") [desc]. A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn do desenho do domínio", "Qn dos contratos" e "Qn das práticas", todas respondidas.

## Assumptions & Open Questions

None.

## Já decidido

- h1 por propriedade da moldura, obrigatório desde a U1 em toda tela com sessão dos dois apps, sem fase de transição (Q3 do desenho do domínio; C3/C4).
- Segunda linha do topo abaixo de 1280 px, sem `sticky` (Q4 do desenho do domínio).
- Textos só nos catálogos que já existem, lista fechada de catálogos com teste de guarda, admin lendo a lista de termos do web (Q5 do desenho do domínio).
- `PageHeading` e `NavItem` iguais nos dois apps, com paridade (Q6 do desenho do domínio).
- Spec da fatia só de leitura, sem `zz-`, acrescentado ao `verify.sh` pelo fundador (Q2 das práticas).

## Q1. [Alcance] Onde o texto "desconhecido" entra já na U1?

O catálogo do web tem hoje `unknown` em rótulos curtos (`columns.unknown`, o selo) e dentro de frases ("campos unknown", "fica unknown até o preço voltar", "unknown (conta como risco máximo)"); o admin tem `unknown` no Estado do sistema.

A. Em todos os textos de tela dos dois apps, rótulos e frases, numa passada só na U1 ("desconhecido" no selo neutro; nas frases, a palavra em português concordando com a frase). Os valores de código (`'unknown'` como tipo, `data-state="unknown"`, enums da API) não mudam. Os testes Jest e os specs que liam `unknown` na tela passam a ler "desconhecido" e entram na lista do resumo da Unit (Recomendada: o FR5 vale para "qualquer tela dos dois apps", e uma passada só evita duas mudanças nos mesmos testes)
B. Só no scanner na U1; as outras telas mudam na Unit de cada parte
X. Other (please specify)

[Answer]: A

## Q2. [Admin] Que peça do admin desenha o h1 no topo?

Hoje cada rota do admin monta `<AdminShell>` (que confere a sessão) e, dentro dele, o `AdminLayout` desenha a barra lateral e o topo; o h1 fica no componente da tela.

A. O `AdminShell` recebe `title`, `titleId` e `titleTag` e repassa ao `AdminLayout`, que desenha o único h1 com `PageHeading` no topo. Cada rota passa o título de hoje da tela; os títulos dinâmicos (detalhe do pedido, telas do REAL) são calculados no componente da tela, que passa a montar o próprio `AdminShell`. "Administração" e a nota sem acesso a dado dos convidados ficam no topo, abaixo do h1 (Recomendada: uma peça só desenha o h1, como no web, e a prancheta `AdminTop` mostra o título da tela no topo)
B. O `AdminLayout` lê o título de um contexto preenchido pela tela
X. Other (please specify)

[Answer]: A

## Q3. [Fatia] Como o spec da fatia passa pelos dois temas?

A. Um arquivo novo em `apps/web/e2e/canvas-fidelity-slice/` que passa pelos dois temas com uma única entrada da conta do smoke: confere a entrada e a sessão no tema claro, troca para o tema escuro na sessão pelo botão "Tema escuro", recarrega e confere de novo, e sai para conferir a entrada no escuro; só leitura, com a coleta de violações de CSP ligada do começo ao fim. Uma entrada só, por causa do limite de 10 entradas por minuto por IP (429) que os outros specs também consomem (Recomendada: segue o spec `theme-first-paint`, que já troca o tema pelo botão; sem prefixo `zz-`, porque não muda a conta). Nota da revisão: a versão anterior desta opção entrava duas vezes, uma por tema; foi trocada pela entrada única por causa do limite de 429
B. Dois arquivos, um por tema
X. Other (please specify)

[Answer]: A
