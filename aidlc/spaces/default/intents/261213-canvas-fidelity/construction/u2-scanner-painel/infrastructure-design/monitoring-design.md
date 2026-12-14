# Monitoramento — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/observability-requirements.md` e `nfr-design/observability-design.md` (NFR5.10, NFR5.11, NFR6.8, NFR8.13), `performance-design.md` (relatório do `charts`, NFR5.3 a NFR5.6), `team.md` (Deployment) e as regras de hoje em `infra/observability/` e `infra/terraform/modules/observability/` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Decisão

A U2 não cria métrica, rótulo, log, alarme nem painel (Q2 da nfr-requirements, opção recomendada). Nenhum arquivo de `infra/observability/` nem de `infra/terraform/modules/observability/` muda, e o `promtool check rules` do job `backend` continua sem diff (NFR5.11). A busca aparece em produção pela métrica HTTP de hoje; a medida fina (lista com e sem busca, prefixo largo, prefixo de controle, painel) fica só no relatório do cenário `charts`.

## Métricas e indicadores

| Métrica | Origem | Limite | Por que importa |
|---|---|---|---|
| `http.server.requests{uri="/api/v1/scanner/tokens"}` (histograma) | Micrometer de hoje na `api` | sem limite novo; o `uri` é o modelo da rota, sem a query, então `search` nunca vira rótulo (NFR5.10) | latência e códigos da lista com e sem busca, juntas; 400 das recusas de `search`; 503 de pool cheio (NFR8.15) |
| `http.server.requests{status="429"}` na mesma rota | Micrometer de hoje | sem limite novo | leituras recusadas pelo limitador, inclusive as do cartão "Do scanner" (NFR6.8) |
| `scanner_excluded_by_unknown` | `ScannerController` de hoje | sem mudança | só com um dos seis filtros ativo; a busca sozinha não é filtro |
| Relatório do `charts` (`load-test-report.json` e `docs/perf/*.md`) | workflow `load-test` | p95 de 1 s em `listPlain`, `listSearch`, `listCh`, `listBroad` e `dashboard`; `api` e `worker` abaixo de 900 MB; `matchedMin.ch` de pelo menos 100 e `matchedMin.broad` de pelo menos 5 000 (senão, medida inválida); GC e heap sem portão | é o portão da publicação com a busca (NFR5.3 a NFR5.6, NFR7.1) |

## Alertas

| Alerta | Condição | Severidade | Destino |
|---|---|---|---|
| nenhum novo | — | — | — |
| alarme de hoje de disponibilidade da API (`slo-api-availability-burn-*`, `slo.tf`) | queima do orçamento de 5xx do alvo da `api` no balanceador | o de hoje | o de hoje (fundador) |

Um p95 perto de 1 s no relatório vira proposta de alerta ao fundador, noutro intent (NFR5.11).

## SLIs e SLOs

| SLI | Meta | Janela |
|---|---|---|
| disponibilidade da API (5xx sobre pedidos, no balanceador), que já inclui a rota do scanner | 99,5% (a de hoje, sem mudança) | 30 dias |
| p95 das leituras do scanner no cenário `charts` | 1 s, cada um dos cinco caminhos | a janela medida do run (600 s padrão, mínimo de 270 s), no SHA final |

## Logs e rastreamento

- Nenhuma linha de log nova no parser, no controlador nem na consulta; a mensagem de recusa de `search` é fixa, sem o valor (NFR8.13). As linhas de erro de hoje levam o `correlationId` e só o nome da exceção.
- O termo nunca entra em log da aplicação, métrica nem trilha de auditoria. Ele chega ao log de acesso do balanceador pela query do pedido (risco aceito pelo fundador, Q3 da nfr-requirements; ver `infrastructure-specification.md`).
- Sem rastreamento distribuído novo; sem painel novo.

## Sinais da CI que cobrem a U2

| Sinal | Onde | O que mostra |
|---|---|---|
| Run do `ci` do commit | GitHub Actions | lint, tipos, Jest com o piso, contrato, `verify.sh` com o spec da fatia: o sinal que fecha o ponto de controle |
| Coleta de violações de CSP no spec da fatia | `apps/web/e2e/canvas-fidelity-slice/` | nenhuma violação nos passos novos (busca, sem resultado, detalhe), nos dois temas (NFR12.3) |
| Saída do `node --test` do cenário | resumo da Unit e, depois do passo do fundador, o job `frontend` | os casos puros do `charts` com a busca verdes (NFR5.1) |

## Assumptions & Open Questions

None.
