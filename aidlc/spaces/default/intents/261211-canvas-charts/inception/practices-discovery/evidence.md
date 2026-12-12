# Evidências — descoberta de práticas, 261211-canvas-charts

Nova execução, projeto brownfield, escopo `feature`, commit
`c4b3d80c30afe32e5409a54123b1965c22787aa5`, 2026-12-11. Rascunho e integração
pelo líder (`aidlc-pipeline-deploy-agent`). Os colaboradores estão desligados
neste escopo: nenhuma revisão de apoio rodou e nenhum arquivo de contribuição
existe. A entrevista (`practices-discovery-questions.md`) resolveu o rascunho, e
o responsável confirmou o resumo consolidado ("Looks correct").

## Sources

- Base afirmada: `aidlc/spaces/default/memory/team.md` (as cinco seções) e
  `aidlc/spaces/default/memory/project.md` (Mandated, Forbidden, Corrections e
  as regras aprendidas de Testing Posture e Code Style).
- Artefatos da engenharia reversa em `aidlc/spaces/default/codekb/eureka-trader-ai/`:
  `code-structure.md`, `technology-stack.md`, `dependencies.md`,
  `code-quality-assessment.md`, `architecture.md` e `business-overview.md`
  (atualizados nesta execução; o resumo usado está no `developer-scan.md`).
- Passagem da varredura: `inception/reverse-engineering/developer-scan.md`.
- Ideação deste intent: `ideation/intent-capture/intent-statement.md`,
  `ideation/feasibility/constraint-register.md` (C-01 a C-19) e `raid-log.md`
  (R-01 a R-07), `ideation/scope-definition/scope-document.md` e
  `intent-backlog.md`, `ideation/approval-handoff/initiative-brief.md` e
  `decision-log.md` (D-01 a D-20).
- Histórico do git: `git log --oneline -40` (de `ea91f0b` a `c4b3d80`).
- CI, só leitura: `.github/workflows/ci.yml`, `security.yml`, `captures.yml`,
  `load-test.yml`; `scripts/verify.sh` (lista de specs) e `scripts/load/`
  (13 cenários com testes `node:test`).
- Estado do intent: `aidlc-state.md` (escopo `feature`, Test Strategy
  `Standard`, pontos de controle ligados, iteração por Unit, fase de operação
  no plano).

## O que foi inspecionado e inferido

| Área | Evidência | Inferência |
|---|---|---|
| Branches e commits | 40 commits seguidos direto em `main`, prefixos `feat:`, `fix:`, `test:`, `docs:`, `ci:` citando intent e Unit; correções de CI vermelha no commit seguinte (`cbb321e`, `4278429`, `36c5bb6`) | O tronco único e as regras de commit do `team.md` continuam iguais; nada a perguntar |
| CI | `ci.yml`, `security.yml`, `captures.yml` e `load-test.yml` sem mudança desde o último intent | Cobertura da CI afirmada continua valendo; o cenário de carga novo entra no `load-test.yml` pelo responsável (C-16) |
| Verificação | `verify.sh` roda 28 pastas de spec; `theme-first-paint` entrou em `bcd90cc` | A verificação continua `bash scripts/verify.sh`; o spec da fatia nova é acrescentado pelo responsável |
| Série no servidor | `developer-scan.md`: nenhuma série existe; `equity_peak` só guarda o último valor; amostras de 5 min por 24 h; a conta PAPER é por bot | Tabela de retratos e tabela de preço horário novas, com jobs e purgas: lógica nova que decide o que o convidado vê como resultado |
| Marcação | `EquityMarkingJob` na API, disparada por evento que, com a CoinGecko no worker, só chega pelo fallback de 60 s | O retrato horário usa a marcação existente (A-01); o fallback basta para um ponto por hora, a confirmar no desenho de domínio |
| Agendamento e rotas | pool contado à mão, `RuntimeSettingsGuard`, `tenancy/route-registry.yml` com `negativeTest` | Regra de código proposta em `## Code Style` ("Séries no servidor") |
| ArchUnit | `NeverSumModesArchitectureTest`, `ModeBoundaryArchitectureTest`, `PnlViewsArchitectureTest` | Listas fechadas intocadas sem decisão (C-10, R-03), já no rascunho |
| Frontend | `apps/web/package.json` sem biblioteca de gráfico; `real-lint.test.ts` com lista fechada; ESLint proíbe `style`; CSP estrita | Gráfico em SVG do próprio app, já decidido na viabilidade (C-09); não é pergunta |
| Carga | `scripts/load/pnl-by-mode.mjs` (20 pessoas, 9 leituras, p95 ≤ 1 s); `team.md` (Desempenho) | Rotas novas de leitura do servidor acionam o portão do `load-test`; a forma do cenário vai à entrevista |
| Implantação | `team.md` (Deployment): nenhum ambiente na nuvem provisionado; D-04 e D-20 | Este intent não publica na AWS; a fase de operação no plano deixa a implantação pronta, a confirmar na entrevista |

## Práticas candidatas e origem

| Prática proposta | Seção | Origem | Situação |
|---|---|---|---|
| Ordem de testes antes do código estendida à série do P&L, ao agrupamento de 4 h, ao ponto `unknown`, ao preço horário, à variação de 24 h, à tendência e às purgas | Testing Posture | R-04, C-03, C-07; `team.md` (núcleo financeiro, P&L) | Decidido [Q1, 261211-canvas-charts], opção A |
| Lista de testes obrigatórios das séries (só PAPER, lacuna `unknown`, 4 h, retenção, tenant, anonimização, "histórico desde") | Testing Posture | C-01, C-03 a C-05, C-07, C-10, C-12, C-19; R-03, R-04 | Decidido com Q1 (opção A) |
| Fatia fina do B1 com spec `zz-` depois do `zz-paper-real-unico` e intervalo curto do job só no perfil de teste | Walking Skeleton | D-13, D-15; `project.md` (Testing Posture, prefixo `zz-`) | Decidido [Q2, 261211-canvas-charts], opção A |
| Cenário de carga novo para as rotas de série e a lista do scanner, entregue em B1 e ampliado em B2 e B3 | Testing Posture | C-08, R-01, R-02, D-13 | Decidido [Q3, 261211-canvas-charts], opção A |
| Sem implantação na AWS neste intent; operação deixa carga, alarmes e runbook prontos | Deployment | D-04, D-20, C-14, C-17 | Decidido [Q4, 261211-canvas-charts], opção A |
| Ajuste listado dos testes que contam colunas do scanner | Testing Posture | D-14 (scope Q3) | Já decidido na ideação |
| Gráficos em SVG do app, sem pacote e sem `style`, cálculo dos pontos em função pura | Code Style | C-09, R-07 | Já decidido na ideação |
| Série no `pnl` via `LedgerReadModel`, preço no `marketdata`, ShedLock e lote, pool, `RuntimeSettingsGuard`, `route-registry` | Code Style | C-10 a C-13; `developer-scan.md` | Inferido do código |
| Pendências do `load-test.yml` e das linhas do `verify.sh` com o responsável | Way of Working | C-16, D-20 | Inferido do `team.md` |

## Restrições rígidas candidatas (não promovidas)

Nenhuma restrição rígida nova foi dita pelo responsável neste estágio, então
`discovered-rules.md` fica com `None.`. As candidatas abaixo já estão cobertas
por regras afirmadas do `project.md` e só viram regra nova se o responsável
pedir:

- NEVER mostrar um ponto sem preço como zero ou como linha contínua num
  gráfico (já coberta por "ALWAYS representar dado de mercado ausente como
  `unknown`").
- NEVER somar PAPER e REAL na série do P&L (já coberta por "NEVER somar os
  modos PAPER e REAL num total geral").
- NEVER acrescentar biblioteca de gráfico ao `apps/web` sem decisão registrada
  do fundador (hoje é prática de `team.md`, lista fechada de dependências).

## Decisões da entrevista

| Pergunta | Resposta | Efeito em `team-practices.md` |
|---|---|---|
| Q1. Quais partes novas ganham o teste antes do código? | A | `Ordering` estendido ao retrato do P&L, ao agrupamento de 4 h, ao ponto `unknown`, ao preço horário, à variação de 24 h, à tendência e às purgas por retenção; rotas, gráfico em SVG e o encaixe do job com teste logo depois; lista de testes obrigatórios das séries |
| Q2. Construir primeiro uma fatia fina de ponta a ponta? | A | Fatia do B1: gráfico 1D do P&L no painel → rota nova → tabela de retratos → banco, com o mercado simulado; spec `zz-pnl-chart` (nome de exemplo) acrescentado pelo responsável ao `verify.sh`, depois do `zz-paper-real-unico`; intervalo curto do job só no perfil de teste |
| Q3. Como medir a carga das rotas novas? | A | Cenário de carga novo (rotas de série e lista do scanner; 20 pessoas, p95 ≤ 1 s, contêiner abaixo de 900 MB), entregue no B1 e ampliado no B2 e no B3; run verde no mesmo SHA como portão da publicação; texto do `load-test.yml` pronto para o responsável |
| Q4. Este intent publica algo na AWS? | A | Sem publicação nem recurso AWS novo; a operação deixa prontos a carga, os alarmes dos jobs novos e o runbook de rollback com as tabelas novas |

Resumo consolidado confirmado pelo responsável: "Looks correct". Nenhuma
resposta trouxe restrição rígida nova, então `discovered-rules.md` continua com
`None.` nas duas seções.

## Assumptions & Open Questions

As premissas abaixo seguem para o desenho de domínio. A entrevista não as
resolve, porque dependem do desenho e não do jeito de trabalhar:

- [assumption] O retrato horário usa a marcação do `EquityMarkingJob` e o
  fallback de 60 s basta para um ponto por hora (A-01 do `raid-log.md`).
- [assumption] Os "tokens do scanner" são os da lista no momento da coleta
  (A-02).
- [assumption] A anonimização e a exclusão de conta alcançam a tabela de
  retratos (A-03, C-19).
- O nome final da pasta do spec da fatia (`zz-pnl-chart` é exemplo) e o
  intervalo curto do job no perfil de teste ficam para a geração de código; a
  referência de casos do `verify.sh` é medida no commit de partida `c4b3d80`.
- As perguntas Q1 a Q4 estão resolvidas (seção "Decisões da entrevista").
