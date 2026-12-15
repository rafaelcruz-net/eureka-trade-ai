# Monitoramento — U4 `u4-real-web`

Base: `construction/u4-real-web/nfr-requirements/performance-requirements.md` (NFR7.1, NFR13.2, NFR13.3) e `security-requirements.md` (NFR15.1, NFR15.10), `nfr-design/performance-design.md`, `security-design.md` e `logical-components.md` (raio de impacto do `RealBadge` e de `real-classes.ts`), `team.md` (Deployment) e as regras de hoje em `infra/observability/` e `infra/terraform/modules/observability/` [desc] [scope].

A U4 não tem desenho de observabilidade próprio no NFR Design: não há métrica, log, alarme nem painel a desenhar. Este arquivo registra essa decisão e os sinais de hoje que já cobrem a Unit.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Decisão

A U4 não cria métrica, rótulo, log, alarme, painel nem trilha de auditoria. Nenhum arquivo de `infra/observability/` nem de `infra/terraform/modules/observability/` muda, e o `promtool check rules` do job `backend` continua sem diff. As telas mudam só no navegador, sem chamada nova à API (NFR13.2, NFR13.3), então nada novo aparece nos sinais do servidor. As pastas do REAL continuam proibindo `console` pelo ESLint (NFR15.1), e nenhum dado do REAL vai ao armazenamento do navegador.

## Métricas e indicadores

| Métrica | Origem | Limite | Por que importa |
|---|---|---|---|
| `http.server.requests` das rotas `/api/v1/real/**` (liberação, carteira, P&L, ordens, condicionais, saque, ativação, teto, modo) | Micrometer de hoje na `api` | sem limite novo; nenhum rótulo novo | a contagem de pedidos por tela continua a de hoje; um aumento depois da publicação indicaria leitura a mais, que os testes Jest de contagem barram antes do commit (NFR13.2) |
| métricas de hoje do REAL (saque, ordens, TxSigner, razão) | `infra/observability/` e CloudWatch | sem mudança | a Unit não muda nenhum caminho que elas medem |

## Alertas

| Alerta | Condição | Severidade | Destino |
|---|---|---|---|
| nenhum novo | — | — | — |
| alarmes de hoje do REAL e de disponibilidade da API (`slo.tf` e regras de `infra/observability/`) | os de hoje | a de hoje | a de hoje (fundador) |

O risco da U4 é de tela (um saque escondido, uma seta trocada, um texto de risco com outro sentido), e nenhum alarme de servidor o veria. Ele é coberto antes do commit pelos testes Jest das cinco telas e pelos specs `real-*` do `verify.sh` (ver `cicd-pipeline.md`), não por monitoramento.

## SLIs e SLOs

| SLI | Meta | Janela |
|---|---|---|
| disponibilidade da API (5xx sobre pedidos, no balanceador), que já inclui as rotas do REAL | 99,5% (a de hoje, sem mudança) | 30 dias |

A U4 não tem SLI própria: sem chamada nova nem mudança de servidor, a latência e a disponibilidade das rotas do REAL são as de hoje, e a Unit não aciona o portão de carga (NFR7.2).

## Logs e rastreamento

- Nenhuma linha de log nova no servidor; o servidor não muda.
- No navegador, nenhum `console` nas pastas do REAL (ESLint do bloco `REAL_FILES`) e nenhum dado no `localStorage` ou `sessionStorage` (NFR15.1).
- Sem rastreamento distribuído novo; sem painel novo.

## Sinais da CI que cobrem a U4

| Sinal | Onde | O que mostra |
|---|---|---|
| Run do `ci` do commit | GitHub Actions | lint, tipos, Jest com o piso dos dois apps e `verify.sh` duas vezes: o sinal que fecha o ponto de controle (NFR3.2) |
| Coleta de violações de CSP | spec `u3-real-csp` e os demais specs do REAL nos jobs `smoke` e `e2e` | nenhuma violação nas telas mudadas nem nos diálogos de dinheiro (NFR12.3) |
| Contagem de casos do `verify.sh` | resumo da Unit (`playwright test --list`) | 111 casos ou mais, nenhum apagado (NFR1.1) |
| Workflow `security` no SHA | GitHub Actions | Gitleaks, CodeQL TypeScript e `pnpm audit` sem achado Crítico ou Alto novo (NFR15.10) |

## Assumptions & Open Questions

None.
