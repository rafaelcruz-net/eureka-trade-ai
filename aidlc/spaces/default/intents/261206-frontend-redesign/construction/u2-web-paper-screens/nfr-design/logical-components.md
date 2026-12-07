# Componentes lógicos — U2 `u2-web-paper-screens`

Base: `security-design.md`, `performance-design.md`, `inception/domain-design/components.md` e `construction/u2-web-paper-screens/functional-design/frontend-components.md`.

A Unit roda inteira no contêiner `web` (Next.js) e no navegador. Não há serviço, fila nem banco novos, e nenhuma chamada à API muda.

| Componente lógico | Onde roda | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| Telas de bots (W4 a W7) e `DetailShortcuts` | navegador | tela | lista, criação ou detalhe sem visual, sem foco ou sem atalho | testes Jest das telas; specs de hoje sem mudança; spec `zz-u2-screen-width` |
| P&L (W8) | navegador | tela | blocos por modo mal mostrados | testes de hoje do P&L (separação dos modos); spec `zz-paper-real-unico` |
| Conta, convite e novo aceite (W9 a W12) | navegador | tela | formulário sem visual ou sem rótulo | testes Jest de hoje; spec `zz-u2-screen-width` |
| Termos e privacidade (W13, W14) | servidor e navegador | tela | leitura sem índice ou com rolagem lateral | spec `legal-documents` de hoje |
| `legacy.css` (blocos sem uso removidos) | build do `web` | build | tela da U3 perdendo um estilo que ainda usava | remoção só do que a busca em `src` mostra sem uso; specs das telas do REAL |
| Spec `e2e/zz-u2-screen-width` | Playwright (`verify.sh`) | execução do spec | rascunho deixado na conta do smoke se o spec parar no meio | exclusão no `finally`; o spec roda por último (`zz-`) |

## Recursos compartilhados

- **Componentes da U1:** `src/components/ui`, `theme.css` e `AppShell`, sem mudança.
- **Conta do smoke:** usada pelo spec novo só por leitura, mais um rascunho criado e apagado.

## Fronteira com as outras Units

- **U3:** recebe o `legacy.css` só com os blocos que ainda usa e remove o resto.
- **U4:** não depende da U2.
