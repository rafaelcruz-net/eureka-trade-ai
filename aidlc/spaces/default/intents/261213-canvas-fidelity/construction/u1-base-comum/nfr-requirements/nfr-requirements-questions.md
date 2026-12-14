# Requisitos não funcionais — U1 `u1-base-comum` — Perguntas

Base: `construction/u1-base-comum/functional-design/` (`rules.md` BR1.1 a BR7.12, `functional-spec.md`, `frontend-components.md`), `inception/requirements-analysis/requirements.md` (NFR1 a NFR15), `inception/contract-design/contract-summary.md` (C3 a C5), `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md` e o código de hoje (`apps/web/src/app/layout.tsx`, `src/app/fonts/` dos dois apps, `middleware.ts` com a CSP) [desc] [scope].

As respostas seguem a opção recomendada, por pedido do fundador de 2026-12-14 ("Faça sempre todas as recomendadas") [desc]. A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As restrições citadas (C-xx) são as de `ideation/feasibility/constraint-register.md`.

## Assumptions & Open Questions

None.

## Já decidido

A U1 é só de interface: não muda API, worker, TxSigner, banco nem AWS, e não aciona o portão de carga (`team.md`, "Fidelidade ao canvas e publicação"). A CSP estrita, a ausência de `style`, o script do tema com nonce, a lista fechada de dependências, as fontes como arquivo e a varredura de termos nos dois apps vêm dos requisitos (NFR12 a NFR15) e não voltam a ser perguntados. Faltam só duas escolhas sobre as fontes.

## Q1. [Fontes] A JetBrains Mono 400 e 600 continuam ao lado da 500?

Hoje os dois apps carregam a JetBrains Mono 400 (21 KB) e 600 (22 KB). O canvas usa a 500 nos números.

A. A 500 entra e a 400 e a 600 continuam, porque o código de hoje ainda usa `font-semibold` e o peso normal em números fora das pranchetas da B1; o `font-guard.test.ts` passa a esperar os três arquivos. A troca dos pesos que sobrarem sem uso fica para o fim do intent, com a busca do uso feita na B5 (Recomendada: nenhum número fica num peso que o navegador sintetiza; o custo é um arquivo de cerca de 22 KB a mais)
B. A 500 substitui a 400 e a 600 já na U1
X. Other (please specify)

[Answer]: A

## Q2. [Desempenho] A fonte nova é pré-carregada?

A. Fica o padrão de hoje do `next/font/local` (pré-carga dos arquivos declarados e `display: 'swap'`), igual às outras fontes; sem pedido à rede fora do próprio site (Recomendada: mesmo comportamento das fontes de hoje; a CSP `font-src 'self'` não muda)
B. Sem pré-carga só para a 500
X. Other (please specify)

[Answer]: A
