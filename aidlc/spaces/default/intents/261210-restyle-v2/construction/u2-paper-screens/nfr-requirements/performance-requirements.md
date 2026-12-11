# Requisitos de desempenho — U2 `u2-paper-screens`

Base: `construction/u2-paper-screens/functional-design/functional-spec.md` e `rules.md` (BR4.1, BR6.2, BR7.1), `inception/requirements-analysis/requirements.md` (NFR6, NFR7, NFR12), `inception/contract-design/contract-summary.md` (C1 a C3), `technology-stack.md` da base de conhecimento do código e `team.md` (Testing Posture, Desempenho: sem portão sem meta numérica; uma mudança só de visual não aciona o portão do `load-test`).

A U2 só troca classes e marcação de telas que já existem. Ela não faz chamada nova à API, não cria rota e não muda o servidor. Por isso não entra nenhum portão novo de desempenho nem de carga. Nenhuma pergunta ficou aberta: as metas abaixo vêm das regras já afirmadas.

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR6.1 | O Jest do `apps/web` fica com 80% ou mais de linhas, com o `BotStateBadge` e o `DataRequestStatusBadge` novos cobertos, sem exclusão nova no `collectCoverageFrom` | `coverageThreshold.global.lines = 80`; o diff do `apps/web/jest.config.ts` na revisão do código confere que o `collectCoverageFrom` não mudou |
| NFR7.1 | Em 360 px nenhuma tela de W4 a W14 rola para o lado, nos dois temas; tabelas largas continuam no `TableScroll` de hoje | tema claro: specs de largura do `verify.sh` (`zz-u2-screen-width`, `zz-paper-real-unico`, `zz-real-discovery`), que rodam só no tema padrão; tema escuro: só as capturas de 360 px do `captures`, conferidas pelo fundador, sem prova automática no `verify.sh` |
| NFR7.2 | O selo neutro de um `unknown` com motivo quebra linha (`whitespace-normal`) e não alarga a página em 360 px | teste Jest da classe do selo nos componentes de BR4.1 e as capturas de 360 px |
| NFR12.1 | A parte B2 termina com um run do `captures` nos dois temas, dentro do limite de 180 minutos do job; depende de o fundador subir o `timeout-minutes` do `captures.yml` de 90 para 180 antes do run (pendência dele em `team.md`) | duração do run; se passar, o caso vai ao fundador |

## Assumptions & Open Questions

None.
