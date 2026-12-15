# Monitoramento — U3 `u3-resto-paper`

Base: `construction/u3-resto-paper/nfr-requirements/security-requirements.md` (NFR15.3) e `performance-requirements.md` (NFR7.1, NFR7.2, NFR13.2), `nfr-design/security-design.md`, `performance-design.md` e `logical-components.md` (raio de impacto dos cinco chamadores de `BotSummaryView.of`), `team.md` (Deployment) e as regras de hoje em `infra/observability/` e `infra/terraform/modules/observability/` [desc] [scope].

A U3 não tem desenho de observabilidade próprio no NFR Design: não há métrica, log, alarme nem painel a desenhar. Este arquivo registra essa decisão e os sinais de hoje que já cobrem a Unit.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Decisão

A U3 não cria métrica, rótulo, log, alarme, painel nem trilha de auditoria. Nenhum arquivo de `infra/observability/` nem de `infra/terraform/modules/observability/` muda, e o `promtool check rules` do job `backend` continua sem diff. O `selectionKind` não entra em log, métrica nem auditoria (NFR15.3): ele só sai na resposta da API e no corpo idempotente guardado. As telas mudam só no navegador, sem chamada nova à API (NFR13.2), então nada novo aparece nos sinais do servidor.

## Métricas e indicadores

| Métrica | Origem | Limite | Por que importa |
|---|---|---|---|
| `http.server.requests{uri="/api/v1/bots"}` (histograma) | Micrometer de hoje na `api` | sem limite novo; nenhum rótulo novo | latência e códigos da lista de bots, inclusive um 5xx que viesse de uma falha em `BotSummaryView.of` |
| `http.server.requests` das rotas de comando dos bots | Micrometer de hoje | sem limite novo | os comandos devolvem o `BotSummary` com o campo; uma falha em `of` apareceria como 5xx dessas rotas |
| `http.server.requests` da rota do canal ao vivo do painel | Micrometer de hoje (o `DashboardMarkPoller` não tem métrica própria, e a U3 não cria uma) | sem limite novo | o envio leva o campo novo em até 100 itens, da mesma leitura `bots.list`; nenhuma leitura nova |

## Alertas

| Alerta | Condição | Severidade | Destino |
|---|---|---|---|
| nenhum novo | — | — | — |
| alarme de hoje de disponibilidade da API (`slo-api-availability-burn-*`, `slo.tf`) | queima do orçamento de 5xx do alvo da `api` no balanceador | a de hoje | a de hoje (fundador) |

Uma falha em `BotSummaryView.of` derrubaria os cinco chamadores (lista, canal ao vivo, comandos, exclusão e detalhe; ver `logical-components.md`). Esse risco é coberto antes do commit pelo `BotSummaryModeTest` (três tipos e o rascunho novo, sem banco) e, em produção, pelo alarme de 5xx de hoje; não justifica alarme próprio.

## SLIs e SLOs

| SLI | Meta | Janela |
|---|---|---|
| disponibilidade da API (5xx sobre pedidos, no balanceador), que já inclui `GET /api/v1/bots` e os comandos | 99,5% (a de hoje, sem mudança) | 30 dias |

A U3 não tem SLI de latência própria: sem consulta nova, a latência da lista de bots é a de hoje, e o fundador decidiu que o campo não aciona o portão de carga (Q19 do desenho funcional; NFR7.2).

## Logs e rastreamento

- Nenhuma linha de log nova no `BotSummaryView`, no `BotController`, no `BotCommandService`, no `BotDeletionService` nem no `DashboardMarkPoller`; a revisão do diff confere que nenhum `log.` nem métrica nova recebe a seleção (NFR15.3).
- No navegador, a escolha do tipo na etapa 1 fica só no estado da tela, sem `localStorage` nem `sessionStorage` (NFR15.1), e o `kind` do endereço sai dele depois do passo 1.
- Sem rastreamento distribuído novo; sem painel novo.

## Sinais da CI que cobrem a U3

| Sinal | Onde | O que mostra |
|---|---|---|
| Run do `ci` do commit | GitHub Actions | lint, tipos, Jest com o piso, JaCoCo, contrato e `verify.sh`: o sinal que fecha o ponto de controle (NFR3.2) |
| Coleta de violações de CSP | spec `csp-radix` e os specs das telas da U3 nos jobs `smoke` e `e2e` | nenhuma violação nos diálogos e nas telas mudadas (NFR12.3) |
| Contagem de casos do `verify.sh` | resumo da Unit (`playwright test --list`) | 111 casos ou mais, nenhum apagado (NFR1.1) |

## Assumptions & Open Questions

None.
