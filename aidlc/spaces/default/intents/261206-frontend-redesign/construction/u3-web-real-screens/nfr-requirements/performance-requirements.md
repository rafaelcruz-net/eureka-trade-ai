# Requisitos de desempenho — U3 `u3-web-real-screens`

Base: `inception/requirements-analysis/requirements.md` (NFR6 a NFR9), `construction/u3-web-real-screens/functional-design/functional-spec.md` e `rules.md` (BR3.7, BR3.11, BR3.14, BR3.15), e `aidlc/spaces/default/memory/team.md` (nenhum portão de desempenho até haver metas numéricas).

A U3 não muda nenhuma chamada à API. O desempenho aqui é o do navegador nas telas W15 a W20 e nas telas tocadas pela saída do `legacy.css`.

| ID | Requisito | Meta | Como medir | Portão? |
|---|---|---|---|---|
| NFR9.12 | Tamanho "antes" das rotas da U3 | tabela "antes" das rotas `/real`, `/real/ativacao`, `/real/deposito-saque`, `/real/modo` e `/real/ordens`, e de `/`, `/scanner`, `/bots` e `/conta`, do `next build` do estágio `build` do `apps/web/Dockerfile` no último commit verde antes da U3, tirada antes da primeira mudança | coluna "First Load JS" | não |
| NFR9.13 | Tamanho "depois" e explicação | tabela "depois" das mesmas rotas, com uma linha de explicação por rota que subir mais de 20% | `next build` do commit final da U3 | não (registro no resumo da Unit) |
| NFR9.14 | Nenhum pacote de produção novo | ver NFR4.11 (mesmo requisito, de dependências) | ver NFR4.11 | ver NFR4.11 |
| NFR9.15 | CSS do app | sem `legacy.css`; o CSS gerado vem só do Tailwind, do tema e da camada base | teste de guarda do CSS antigo; revisão do CSS gerado no build | sim, o teste falha |
| NFR7.5 | Transições e movimento reduzido nas telas do REAL | no máximo 200 ms; nenhuma animação com `prefers-reduced-motion: reduce` | `theme.test.ts` (regra global), teste das durações da U2 e spec da CSP | sim, falha o teste |
| NFR6.4 | Sem rolagem lateral em 360 px em W15 a W20 e em `/`, `/scanner`, `/bots` e `/conta`; a tela de ordens mostra só a tabela ou só os cartões | `scrollWidth <= clientWidth`; uma só das duas listas de ordens visível | spec novo `e2e/u3-real-csp`; `real-ui` (320 px) de hoje | sim, falha o spec |
| NFR8.4 | Navegadores | as duas versões mais recentes de Chrome, Edge, Firefox e Safari no computador, e Chrome e Safari no celular (NFR8), para as telas da U3 | Chrome e Edge pelos specs no Chromium; Firefox, Safari, Chrome do Android e Safari do iPhone pela conferência à mão no ponto de controle da Unit | não (registro no resumo) |
| NFR1.1 | Os specs de ponta a ponta da linha de base passam sem mudança | `verify.sh` verde com os specs de hoje inalterados, mais o spec novo | `bash scripts/verify.sh` (jobs `smoke` e `e2e`) no commit da Unit | sim, a CI fica vermelha |

Não há meta de tempo de resposta nem de taxa de requisições: a Unit não muda chamada à API.
