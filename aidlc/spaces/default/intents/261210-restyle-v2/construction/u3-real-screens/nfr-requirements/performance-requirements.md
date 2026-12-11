# Requisitos de desempenho — U3 `u3-real-screens`

Base:
- `construction/u3-real-screens/functional-design/functional-spec.md` e `rules.md` (BR3.2, BR5.2, BR6.1);
- `inception/requirements-analysis/requirements.md` (NFR6, NFR7, NFR12);
- `inception/contract-design/contract-summary.md`;
- `technology-stack.md` da base de conhecimento do código;
- `team.md`: Testing Posture e Desempenho. Sem meta numérica não há portão, e uma mudança só de visual, mesmo nas telas do REAL, não aciona o portão do `load-test` [Q6, 261210-restyle-v2].

A U3 só troca classes e marcação de telas que já existem. Ela não faz chamada nova à API e não muda o servidor, o TxSigner nem uma leitura pesada. Por isso não entra nenhum portão novo de desempenho nem de carga. Nenhuma pergunta ficou aberta, porque as metas abaixo vêm das regras já afirmadas.

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR6.1 | O Jest do `apps/web` fica com 80% ou mais de linhas, com o mapa de variantes do `OrderStateBadge` e a função de sinal nova do `money.ts` cobertos, sem exclusão nova no `collectCoverageFrom` | `coverageThreshold.global.lines = 80`; na revisão do código, o diff do `apps/web/jest.config.ts` confere que o `collectCoverageFrom` não mudou |
| NFR7.1 | Em 360 px nenhuma tela de W15 a W20 rola para o lado, nos dois temas; a tabela de ordens continua virando cartões abaixo do ponto de quebra de hoje, e endereços e valores longos quebram dentro do cartão | tema claro: specs de largura do `verify.sh` (`real-ui` e `u3-real-csp` para W15, W18, W19 e W20), que rodam só no tema padrão; W16 não tem medida de largura no `verify.sh`, e a conferência dela em 360 px, nos dois temas, é item obrigatório da lista do fundador; tema escuro: só as capturas de 360 px do `captures`, conferidas pelo fundador; essa conferência (360 px e nenhuma violação de CSP no escuro, de W15 a W20) é item obrigatório da lista do fundador no resumo da U3 |
| NFR7.2 | O selo do estado da ordem com o valor reservado quebra linha (`whitespace-normal`) e não alarga a célula nem o cartão em 360 px | teste Jest da classe no `OrderStateBadge.test.tsx` e as capturas de 360 px |
| NFR12.1 | A parte B3 termina com um run do `captures` nos dois temas, dentro do limite de 180 minutos do job. O run depende de o fundador subir antes o `timeout-minutes` do `captures.yml` de 90 para 180 (pendência dele em `team.md`) | duração do run; se passar do limite, o caso vai ao fundador |

## Assumptions & Open Questions

None.
