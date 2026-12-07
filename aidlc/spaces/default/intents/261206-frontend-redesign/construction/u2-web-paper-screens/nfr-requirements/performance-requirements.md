# Requisitos de desempenho — U2 `u2-web-paper-screens`

Base: `inception/requirements-analysis/requirements.md` (NFR6 a NFR9), `construction/u2-web-paper-screens/functional-design/functional-spec.md` e `rules.md` (BR2.17 a BR2.19), e `aidlc/spaces/default/memory/team.md` (Testing Posture, "Desempenho": nenhum portão de desempenho até haver metas numéricas).

A U2 não muda nenhuma chamada à API nem leitura pesada. O desempenho aqui é o do navegador nas telas W4 a W14.

| ID | Requisito | Meta | Como medir | Portão? |
|---|---|---|---|---|
| NFR9.5 | Tamanho "antes" das rotas da U2 | a tabela "depois" da U1 (seção 5 do `code-summary.md` da U1, commit `36c5bb6`) é o "antes" das 11 rotas da U2: `/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]`, `/pnl`, `/conta`, `/convite`, `/convite/[codigo]`, `/novo-aceite`, `/termos` e `/privacidade` | `next build` do estágio `build` do `apps/web/Dockerfile` | não |
| NFR9.6 | Tamanho "depois" e explicação | tabela "depois" das mesmas rotas e uma linha de explicação por rota que subir mais de 20% | `next build` do commit final da U2 | não (registro no resumo da Unit) |
| NFR9.7 | Nenhum pacote de produção novo | `dependencies` do `package.json` iguais às do fim da U1 (decisão Q1) | `real-lint.test.ts` e revisão | sim, a lista fechada falha |
| NFR7.3 | Transições e movimento reduzido nas telas da U2 | as telas da U2 não criam animação própria além dos diálogos base da U1 (até 200 ms) e das transições de cor de 150 ms dos componentes de `src/components/ui`; com `prefers-reduced-motion: reduce`, nenhuma animação, pela regra global do `theme.css`, inclusive a rolagem dos atalhos do detalhe do bot, que fica instantânea | `theme.test.ts` (regra global de movimento reduzido), spec da CSP (diálogos), teste Jest do `DetailShortcuts` (rolagem sem `smooth` com movimento reduzido) e busca no código: nenhuma classe `duration-` acima de 200 nas telas da U2 | sim, falha o teste |
| NFR6.2 | Sem rolagem lateral em 360 px nas telas W4 a W14 | `scrollWidth` do documento menor ou igual ao `clientWidth`; as tabelas rolam dentro do `TableScroll` | specs de hoje: 360 px em `/bots`, `/bots/[botId]` e `/pnl` (`zz-paper-real-unico`, `zz-bot-deletion`, `zz-discovery-paper`) e 320 px em `/termos` e `/privacidade` (`legal-documents`); spec novo `e2e/zz-u2-screen-width` em 360 px para `/bots/new`, `/bots/new/[botId]`, `/conta`, `/convite`, `/convite/[codigo]` e `/novo-aceite`, que cria um rascunho para abrir o assistente e o apaga no fim; o responsável o acrescenta ao `verify.sh` como o último spec (decisão do responsável na revisão desta Unit) | sim, falha o spec |
| NFR8.2 | Navegadores | os mesmos da U1 (NFR8.1) para W4 a W14 | specs no Chromium; conferência à mão no Firefox, no Safari, no Chrome do Android e no Safari do iPhone | não (registro no resumo) |

Não há meta de tempo de resposta nem de taxa de requisições: a Unit não muda chamada à API.
