# Requisitos de desempenho — U4 `u4-admin`

Base: `inception/requirements-analysis/requirements.md` (NFR6 a NFR9), `construction/u4-admin/functional-design/functional-spec.md` e `rules.md` (BR4.17, BR4.19 a BR4.21), e `aidlc/spaces/default/memory/team.md` (Testing Posture, "Desempenho": nenhum portão de desempenho até haver metas numéricas).

A U4 não muda nenhuma chamada à API. O desempenho aqui é o do navegador nas telas A1 a A17.

| ID | Requisito | Meta | Como medir | Portão? |
|---|---|---|---|---|
| NFR9.8 | Tamanho "antes" das rotas do admin | tabela "antes" com todas as rotas do `apps/admin`, do `next build` do estágio `build` do `apps/admin/Dockerfile`, no último commit verde antes da U4 | saída do `next build` (coluna "First Load JS") | não |
| NFR9.9 | Tamanho "depois" e explicação | tabela "depois" das mesmas rotas e uma linha de explicação por rota que subir mais de 20% | `next build` do commit final da U4 | não (registro no resumo da Unit) |
| NFR9.10 | Só os componentes e ícones usados | nenhum componente copiado sem uso; `lucide-react` importado por ícone | revisão e `next build` | não |
| NFR9.11 | Fontes do admin | Inter (400, 500, 600) e JetBrains Mono (400) por `next/font`, servidas pelo próprio app, com `display: swap` | revisão; teste Jest do layout com o mock de `next/font/google` | não |
| NFR7.4 | Transições e movimento reduzido no admin | diálogos e `Sheet` com no máximo 200 ms; nenhuma animação com `prefers-reduced-motion: reduce`, pela regra global do `theme.css` copiado | `theme.test.ts` do admin (regra global) e teste Jest das durações, como no web | sim, falha o teste |
| NFR6.3 | Sem rolagem lateral em 360 px nas telas A1 a A17 | `scrollWidth <= clientWidth`; as tabelas rolam dentro do `TableScroll` | spec novo `e2e/u4-admin-width` | sim, falha o spec |
| NFR8.3 | Navegadores | os mesmos da U1 (NFR8.1) para A1 a A17 | specs no Chromium; conferência à mão no Firefox e no Safari | não (registro no resumo) |

Não há meta de tempo de resposta nem de taxa de requisições: a Unit não muda chamada à API.
