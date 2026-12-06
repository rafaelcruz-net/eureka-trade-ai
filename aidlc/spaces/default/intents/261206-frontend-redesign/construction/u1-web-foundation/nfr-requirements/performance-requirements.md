# Requisitos de desempenho — U1 `u1-web-foundation`

Base: `inception/requirements-analysis/requirements.md` (NFR6, NFR7, NFR8, NFR9), `construction/u1-web-foundation/functional-design/functional-spec.md` e `rules.md` (BR1.22 a BR1.24), e `aidlc/spaces/default/memory/team.md` (Testing Posture, "Desempenho": nenhum portão de desempenho até haver metas numéricas).

Esta Unit não muda nenhuma chamada à API nem leitura pesada. O desempenho aqui é o do navegador: o tamanho do JavaScript, o movimento e as telas estreitas.

| ID | Requisito | Meta | Como medir | Portão? |
|---|---|---|---|---|
| NFR9.1 | Registrar o tamanho do JavaScript de primeira carga de cada rota do `apps/web` antes da U1 | tabela "antes" com todas as 20 rotas, tirada do `next build` do commit de partida (`182af9b` ou o de início da U1) | saída do `next build` (coluna "First Load JS") | não |
| NFR9.2 | Registrar o mesmo tamanho depois da U1 e explicar qualquer aumento acima de 20% numa rota | tabela "depois" e uma linha de explicação por rota que passar de 20% | `next build` do commit final da U1 | não (registro no resumo da Unit) |
| NFR9.3 | Só os componentes usados entram no pacote | nenhum componente do shadcn/ui copiado sem uso; o `lucide-react` importado por ícone, nunca o pacote inteiro | revisão do código e saída do `next build` | não |
| NFR7.1 | Duração das transições | no máximo 200 ms em diálogos, menus e no `Sheet` | spec da CSP com `emulateMedia({ reducedMotion: 'no-preference' })` (BR1.22) | sim, falha o spec |
| NFR7.2 | Movimento reduzido | duração 0 em transições e no pulso do `Skeleton` com `prefers-reduced-motion: reduce` | o mesmo spec com `reducedMotion: 'reduce'` | sim, falha o spec |
| NFR6.1 | Sem rolagem lateral em 360 px | largura do documento igual à da janela nas telas W1 a W3 | spec de largura de hoje, estendido às três telas | sim, falha o spec |
| NFR8.1 | Navegadores | as duas versões mais recentes de Chrome, Edge, Firefox e Safari no computador; Chrome e Safari no celular | specs no Chromium; conferência à mão no Firefox, no Safari, no Chrome do Android e no Safari do iPhone | não (registro no resumo) |
| NFR9.4 | Fontes | Inter e JetBrains Mono por `next/font`, servidas pelo próprio app, com `display: swap` e só os pesos usados (400, 500, 600 para a Inter; 400 para a JetBrains Mono) | revisão do código | não |

Não há meta de tempo de resposta nem de taxa de requisições: a Unit não muda chamada à API.
