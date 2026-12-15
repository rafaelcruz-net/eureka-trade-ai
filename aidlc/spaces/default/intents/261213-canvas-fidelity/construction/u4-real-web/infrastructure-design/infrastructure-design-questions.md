# Desenho de infraestrutura — U4 `u4-real-web` — Perguntas

Base: `construction/u4-real-web/nfr-requirements/`, `nfr-design/` e `functional-design/` (Q1 confirmada e Q5 a Q14 respondidas com A pelo fundador em 2026-12-15; desvios nº 34 a nº 40), `team.md` (Way of Working, Testing Posture e Deployment) e `project.md` (Walking Skeleton e Testing Posture), mais os arquivos de hoje (commit `9869c6a`) `.github/workflows/ci.yml`, `.github/workflows/load-test.yml`, `.github/workflows/captures.yml`, `scripts/verify.sh`, `docker-compose.yml`, `infra/docker-compose.real.yml`, `apps/api/src/main/resources/application.yml`, `apps/txsigner/src/main/resources/application.yml` e `apps/web/e2e-captures/captures.spec.ts` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Assumptions & Open Questions

None.

## Sem perguntas

A U4 não cria recurso AWS, tabela, migração, índice, métrica nem alarme, não muda imagem, composição, flag, CSP nem workflow, e não implanta nada (`team.md`, Deployment: "Fidelidade ao canvas e publicação") [scope]. Ela não muda servidor, worker, TxSigner nem contrato (BR7.5; NFR7.1). As escolhas que restavam já estão registradas:

| Assunto | Decisão já registrada | Onde |
|---|---|---|
| Portão de carga | não aciona: mudança só de visual nos apps web, mesmo nas telas do REAL | `team.md` (Testing Posture, "Desempenho"; Q6 do intent `261210-restyle-v2`); NFR7.2 |
| Portão da publicação | o mesmo da U2: `ci` e `security` verdes no SHA final, aprovação do fundador e run verde do cenário `charts` com a busca no mesmo SHA | `team.md` (Deployment); NFR7.3 |
| Flags do REAL | `memetrade.real.enabled` e `txsigner.real.enabled` sem mudança; desligadas por padrão | `team.md` (Deployment, Flags); NFR15.2 |
| Linha nova no `verify.sh` | nenhuma: os specs do REAL já estão nas 30 pastas das linhas 161 e 162 | NFR3.1 |
| Métricas, logs e alertas | nenhum novo; a Unit só muda o navegador | NFR13.2, NFR13.3 |
| Capturas | caso novo da W16 e respostas simuladas de leitura só em `captures.spec.ts`; um run só, no fim do intent, depois da U5 | Q3 do desenho funcional; `project.md` (Walking Skeleton, 2026-12-14); NFR4.3 |
| Única mudança fora do `apps/web` | os dois pares `gain`/`loss` sobre `muted` na cópia `apps/admin/src/lib/theme/contrast.ts`, igual à do web pelo `parity.test.ts` | NFR7.1, NFR9.1 (revisão 1 do desenho de NFR, R-01) |

Nenhuma pergunta envolve dinheiro, segurança, termos ou comportamento do REAL: a Unit não muda esses comportamentos, e as decisões de tela que tocam neles (marcas, setas, "Cancelar", frases do depósito e do saque) já foram tomadas pelo fundador no desenho funcional.
