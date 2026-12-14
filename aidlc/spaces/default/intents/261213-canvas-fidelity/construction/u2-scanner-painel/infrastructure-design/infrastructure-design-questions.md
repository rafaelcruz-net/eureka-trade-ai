# Desenho de infraestrutura — U2 `u2-scanner-painel` — Perguntas

Base: `construction/u2-scanner-painel/nfr-requirements/`, `nfr-design/`, `functional-design/functional-spec.md`, `team.md` (Way of Working, Testing Posture e Deployment) e `project.md` (Walking Skeleton e Testing Posture), mais os arquivos de hoje `.github/workflows/ci.yml`, `.github/workflows/load-test.yml`, `scripts/load-test.sh` e `scripts/verify.sh` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Assumptions & Open Questions

None.

## Sem perguntas

A U2 não cria recurso AWS, tabela, migração nem índice, não muda imagem, composição, CSP nem workflow, e não implanta nada (`team.md`, Deployment: "Fidelidade ao canvas e publicação") [scope]. As escolhas que restavam já foram feitas nas etapas anteriores e no `team.md`:

| Assunto | Decisão já registrada | Onde |
|---|---|---|
| Portão de carga da busca | um run verde do cenário `charts` com a busca no SHA final, antes da publicação | `team.md` (Testing Posture e Deployment); NFR7.1 |
| `charts` no `load-test.yml` | o fundador acrescenta a opção a partir do texto pronto da U2 | `team.md` (pendências da CI do intent); NFR5.1, NFR7.2 |
| Teste `node:test` do cenário | roda antes do push; o passo no `ci.yml` é proposta ao fundador | Q4 da nfr-requirements (opção recomendada); NFR5.1 |
| Métricas e alertas | nenhum novo | Q2 da nfr-requirements; NFR5.10, NFR5.11 |
| Capturas | um run só, no fim do intent, depois da U5 | `project.md` (Walking Skeleton, 2026-12-14); NFR4.3 |
| Rastro do termo no log de acesso do balanceador | risco aceito pelo fundador; mascarar o log fica fora deste intent | Q3 da nfr-requirements (resposta do fundador) |

Dois pontos do texto pronto foram resolvidos no desenho, sem pergunta, porque só têm uma forma correta (detalhes em `cicd-pipeline.md`):

- O comando literal do NFR5.1, `node --test scripts/load/`, falha no Node 24 (o argumento de pasta vira um teste que falha). O texto pronto usa `node --test 'scripts/load/*.test.mjs'`, conferido no Node 24.22.1: 141 testes, todos verdes, em menos de 1 s.
- O passo vai no job `frontend`, que já tem o Node do `.nvmrc`: nenhum job novo, nenhuma ação nova, nenhuma permissão nova.
