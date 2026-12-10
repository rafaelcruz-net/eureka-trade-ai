# Requisitos de desempenho — U1 `u1-theme-base`

Base: `construction/u1-theme-base/functional-design/functional-spec.md`, `inception/requirements-analysis/requirements.md` (NFR4, NFR6, NFR7, NFR12), `inception/contract-design/contract-summary.md` (C2), `technology-stack.md` da base de conhecimento do código, `nfr-requirements-questions.md` (Q2) e `team.md` (Testing Posture, Desempenho: sem portão sem meta numérica).

A U1 roda no navegador e no servidor Next.js de hoje, sem chamada nova à API. Não há meta numérica de tempo de carga no projeto, então nenhum portão novo de desempenho entra (Q2).

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR4.1 | A primeira pintura de uma página com a escolha `dark` guardada já é escura: o script do `<head>` roda antes da pintura e não espera rede | spec novo de ponta a ponta confere a classe `dark` no `<html>` no `DOMContentLoaded`, antes da hidratação |
| NFR4.2 | O texto do script do tema tem até 1 KB e não faz nenhum pedido à rede | teste Jest de guarda mede o tamanho e procura `fetch`, `import` e `src` no texto |
| NFR4.3 | A troca pelo botão é imediata, sem transição de cor | teste Jest do `ThemeToggle` confere a classe no mesmo tique; o `durations.test.ts` de hoje continua |
| NFR6.1 | O Jest do `apps/web` fica com 80% ou mais de linhas, com `ThemeScript`, `theme.ts`, `useTheme`, `ThemeToggle` e o `badge` cobertos | `coverageThreshold.global.lines = 80` |
| NFR7.1 | Em 320 e 360 px nada rola para o lado em W1 a W3 e na moldura, nos dois temas | specs de largura de hoje e capturas em 360 px |
| NFR12.1 | O run do `captures` nos dois temas cabe no limite de 180 minutos | duração do run; se passar, vai ao fundador |
| NFR12.2 | As fontes são servidas pelo próprio app (`next/font`, `display: swap`), sem pedido a outro site | CSP `font-src 'self'` de hoje e o `layout.tsx` |

## Assumptions & Open Questions

None.
