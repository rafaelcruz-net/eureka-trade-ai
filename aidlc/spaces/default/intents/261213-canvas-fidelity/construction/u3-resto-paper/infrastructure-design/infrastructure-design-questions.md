# Desenho de infraestrutura — U3 `u3-resto-paper` — Perguntas

Base: `construction/u3-resto-paper/nfr-requirements/`, `nfr-design/`, `functional-design/` (decisões do fundador de 2026-12-14 nas Q4 a Q12 e Q17 a Q20), `team.md` (Way of Working, Testing Posture e Deployment) e `project.md` (Walking Skeleton e Testing Posture), mais os arquivos de hoje `.github/workflows/ci.yml`, `.github/workflows/load-test.yml`, `.github/workflows/captures.yml`, `scripts/verify.sh` e `apps/web/e2e-captures/captures.spec.ts` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Assumptions & Open Questions

None.

## Sem perguntas

A U3 não cria recurso AWS, tabela, migração, índice, métrica nem alarme, não muda imagem, composição, CSP nem workflow, e não implanta nada (`team.md`, Deployment: "Fidelidade ao canvas e publicação") [scope]. A única mudança no servidor é o campo opcional `selectionKind` no `BotSummary` (Q5 do desenho funcional), calculado do bot que a leitura já carrega. As escolhas que restavam já estão registradas:

| Assunto | Decisão já registrada | Onde |
|---|---|---|
| Portão de carga do `selectionKind` | não aciona o portão; nenhum cenário novo nem mudança em `scripts/load/` | Q19 do desenho funcional (fundador); NFR7.2 |
| Portão da publicação | o mesmo da U2: run verde do `charts` com a busca no SHA final, mais `ci` e `security` verdes e a aprovação do fundador | `team.md` (Deployment); NFR7.3 |
| Linha nova no `verify.sh` | nenhuma: os specs ajustados já estão no `verify.sh` | NFR3.1 |
| Métricas, logs e alertas | nenhum novo; o campo não entra em log, métrica nem auditoria | NFR15.3 |
| Capturas | um run só, no fim do intent, depois da U5 | `project.md` (Walking Skeleton, 2026-12-14); NFR4.3 |

Um ponto foi resolvido no desenho, sem pergunta, porque só tem uma resposta correta (detalhe em `cicd-pipeline.md`): os pontos de espera W05 (`bot-create-step`) e W06 (`wizard-step`) de `captures.spec.ts` continuam passando com o h2 só para leitores de tela, porque o `sr-only` do Tailwind 4.3.5 deixa uma caixa de 1 × 1 px, e o `toBeVisible` do Playwright só exige caixa não vazia e `visibility` diferente de `hidden`.
