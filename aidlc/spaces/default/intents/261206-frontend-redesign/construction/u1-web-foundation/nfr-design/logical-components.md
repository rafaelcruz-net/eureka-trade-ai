# Componentes lógicos — U1 `u1-web-foundation`

Base: `security-design.md`, `performance-design.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` e `construction/u1-web-foundation/functional-design/frontend-components.md`.

A Unit roda inteira dentro do contêiner `web` do Docker Compose (Next.js) e no navegador. Não há serviço, fila nem banco novos.

| Componente lógico | Onde roda | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| `middleware.ts` (CSP e nonce) | servidor Next (`web`) | pedido | todas as páginas do `apps/web` ficam sem CSP ou sem nonce | teste do `buildCsp` na CI; nenhuma mudança na lógica de hoje além do layout ler `x-nonce` |
| `layout.tsx` + `NonceProvider` | servidor e navegador | página | os `<style>` do Radix são bloqueados, e diálogos e o menu perdem a trava de rolagem | provider sem efeito com nonce ausente; spec da CSP |
| `theme.css` + `legacy.css` + Tailwind | build do `web` | build | visual quebrado em todas as telas; nenhum efeito em dados | teste de contraste; specs de largura; capturas no ponto de controle |
| `src/components/ui` (shadcn/Radix) | navegador | componente | uma tela ou um diálogo sem visual ou sem foco preso | testes Jest de hoje dos diálogos; lista fechada de dependências |
| `AppShell` e navegação | navegador | página | navegação quebrada em todas as telas logadas | testes do `AppShell`; specs de navegação de hoje |
| Telas W1 a W3 | navegador | tela | uma das três telas | specs de hoje sem mudança |
| `real-lint.test.ts` | Jest (CI) | build | pacote indevido no navegador | falha a CI |

## Recursos compartilhados

- **`globals.css`:** é a entrada única de estilo, importada pelo layout, e é compartilhada por todas as telas, inclusive as não migradas até a U3.
- **`NAV_ITEMS`:** a lista de navegação de hoje, sem mudança.

## Fronteira com as outras Units

- **U2 e U3** consomem os componentes base, a moldura e o tema (contratos C1 a C4).
- **U4** copia o `theme.css` e liga o teste de paridade.
