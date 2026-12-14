# Requisitos de escalabilidade — U2 `u2-scanner-painel`

Base: `nfr-requirements-questions.md` desta pasta (Q1, Q2 e Q4 com A) [Q1] [Q2] [Q4], `inception/requirements-analysis/requirements.md` (NFR5, NFR6; "Universo da busca"), `construction/u2-scanner-painel/functional-design/rules.md` (BR1.10, BR2.2, BR5.8, BR7.1), `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md` (pool do HikariCP, sem cache) e `team.md` (Deployment: "Lançamento do beta"; Testing Posture: "Portão de carga da busca de token") [desc] [scope].

A busca não muda a forma de escalar a API: nenhum processo, fila, cache, job, tabela ou índice novo. O que muda é a carga por pessoa no grupo `scanner` e o custo de cada leitura da lista com busca. A capacidade continua medida para o beta de até 20 pessoas, o número que o lançamento usa.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1], [Q2] e [Q4]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Projeção de carga

| Item | Valor | Origem |
|---|---|---|
| Pessoas ao mesmo tempo | 20 (primeira leva do beta) | `team.md`, "Lançamento do beta" |
| Universo de tokens | cerca de 400 tokens simulados no beta (200 por fonte); no run de carga, mais de 5 100 (os 5 000 `PRCE` da semente de preço, os 100 `CHRT` e os tokens das fontes simuladas), conferido por uma sonda antes da medida (correção da revisão 1 do desenho NFR, R-01) | `requirements.md`, "Universo da busca"; BR7.1 |
| Leituras do grupo `scanner` por pessoa | de 11 para 12 por minuto no cenário (4 da lista, 1 do painel, 1 da tendência, 6 da série de preço), abaixo do limite de 60 | BR5.8, BR7.1 |
| Leituras da lista por abertura do painel | 1 no caso normal (antes eram 0 ou 1); no máximo 2 quando a do cartão falha por motivo que não é 429 nem 503 | BR5.8 |

## Requisitos

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR6.2 | A busca sai só ao clicar em "Aplicar" ou apertar Enter, uma leitura da lista por envio; digitar não lê nada; não há busca enquanto se digita nem repetição automática (BR2.2). | teste Jest que conta as chamadas de `listTokens` durante a digitação e no envio |
| NFR6.3 | O painel faz, por abertura autenticada, uma única leitura `GET /api/v1/scanner/tokens?limit=4`, em voo único, sem relógio nem atualização pelo canal ao vivo; o fallback das fontes reaproveita essa resposta. "Tentar de novo" do cartão repete só essa leitura (BR5.8). | testes Jest do painel e do loader (uma chamada na abertura, nenhuma segunda chamada no fallback com 200 ou 503) |
| NFR5.8 | As metas do NFR5.3 e do NFR5.4 valem para 20 pessoas e para o universo do beta. Mais de 20 pessoas, ou uma fonte real que aumente muito o universo de tokens, exige uma nova medida do cenário `charts` antes, como manda o `team.md` para mais de 20 convidados (F2 do intent `261121-paper-real-unico`). | relatório do run e a regra de lançamento do `team.md` |
| NFR5.9 | A busca não cria cache, pool de conexões, thread, job, fila nem processo novo; a API continua com o pool fixo de 20 conexões do HikariCP e a mesma instância; a consulta continua sem índice novo (NFR5.2). Se a meta não passar, a decisão de escalar (índice com migração, cache ou outra coisa) volta ao fundador com os números. | revisão do código e da configuração (`application.yml` sem mudança no pool); contagem de changesets dos `Migration00xxIT` |

## Gatilhos de revisão

- Um p95 do NFR5.3 acima de 1 s ou um contêiner a partir de 900 MB no run do `charts` (NFR5.2, NFR5.3, NFR5.4).
- Mais de 20 pessoas no beta ou uma fonte de mercado que mude o universo de tokens (NFR5.8).
- Um 429 frequente no grupo `scanner` em produção, visto pela métrica `http.server.requests` com `status="429"` (NFR6.8 em `observability-requirements.md`).

Em todos os casos a decisão volta ao fundador com os números; nada muda sozinho.

## Assumptions & Open Questions

None.
