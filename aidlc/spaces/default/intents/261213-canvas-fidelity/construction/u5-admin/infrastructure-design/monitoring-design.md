# Monitoramento — U5 `u5-admin`

Base: `construction/u5-admin/nfr-requirements/performance-requirements.md` (NFR7.1, NFR13.2, NFR13.3) e `security-requirements.md` (NFR15.1, NFR15.3, NFR15.4, NFR15.6, NFR15.11), `nfr-design/performance-design.md`, `security-design.md` e `logical-components.md` (raio de impacto do `PageHeading`, do `AdminLayout`, do `RealLabel` e do `AdminActionDialog`), `team.md` (Deployment) e as regras de hoje em `infra/observability/` e `infra/terraform/modules/observability/` [desc] [scope].

A U5 não tem desenho de observabilidade próprio no NFR Design: não há métrica, log, alarme nem painel a desenhar. Este arquivo registra essa decisão e os sinais de hoje que já cobrem a Unit.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Decisão

A U5 não cria métrica, rótulo, log, alarme, painel nem evento de auditoria novo. Nenhum arquivo de `infra/observability/` nem de `infra/terraform/modules/observability/` muda, e o `promtool check rules` do job `backend` continua sem diff. As telas mudam só no navegador, sem chamada nova à API (NFR13.2, NFR13.3), então nada novo aparece nos sinais do servidor. As ações do admin continuam gravando os eventos de auditoria de hoje no servidor, com o mesmo corpo: o motivo do kill switch REAL chega à mesma rota (`activateRealKillSwitch` ou `deactivateRealKillSwitch`) e à mesma auditoria; a criação de versão do filtro padrão continua com `DEFAULT_FILTER_VERSION_CREATED` (NFR15.4, NFR15.6).

## Métricas e indicadores

| Métrica | Origem | Limite | Por que importa |
|---|---|---|---|
| `http.server.requests` das rotas `/api/v1/admin/**` (estado, convites, feedback, filtro padrão, metas, pedidos, REAL) | Micrometer de hoje na `api` | sem limite novo; nenhum rótulo novo | a contagem de pedidos por tela continua a de hoje; um aumento depois da publicação indicaria leitura a mais, que os casos de contagem com `screenCalls` no Jest barram antes do commit (NFR13.2) |
| métricas de hoje do REAL e do kill switch (`infra/observability/` e CloudWatch) | servidor | sem mudança | a Unit não muda nenhum caminho que elas medem |

## Alertas

| Alerta | Condição | Severidade | Destino |
|---|---|---|---|
| nenhum novo | — | — | — |
| alarmes de hoje de disponibilidade da API e do REAL (`slo.tf` e regras de `infra/observability/`) | os de hoje | a de hoje | a de hoje (fundador) |

O risco da U5 é de tela: um controle de LGPD escondido pelo layout, um motivo do kill switch REAL diferente do que a pessoa leu, "—" onde há uma divergência aberta, um aviso de risco com outro sentido. Nenhum alarme de servidor veria isso. Ele é coberto antes do commit pelo `lgpd-controls.test.tsx` (caracterização dos controles de LGPD), pelo `real-admin.test.tsx` (fluxo do motivo, coluna Divergência), pelos demais testes Jest das telas e pelos specs do admin no `verify.sh` (ver `cicd-pipeline.md`), não por monitoramento.

## SLIs e SLOs

| SLI | Meta | Janela |
|---|---|---|
| disponibilidade da API (5xx sobre pedidos, no balanceador), que já inclui as rotas do admin | 99,5% (a de hoje, sem mudança) | 30 dias |

A U5 não tem SLI própria: sem chamada nova nem mudança de servidor, a latência e a disponibilidade das rotas do admin são as de hoje, e a Unit não aciona o portão de carga (NFR7.2).

## Logs e rastreamento

- Nenhuma linha de log nova no servidor; o servidor não muda. O `verify.sh` continua varrendo os logs de `api`, `worker`, `admin`, `txsigner` e `jupiter-stub` atrás de endereço de carteira, do texto do feedback e dos códigos de convite do smoke (linhas 164 a 172), sem mudança.
- No navegador, nenhum `console` nas pastas do REAL do admin (bloco `REAL_FILES` do ESLint) e nenhum dado no `localStorage`, no `sessionStorage` nem em cookie, inclusive o motivo digitado do kill switch REAL (NFR15.1).
- Sem rastreamento distribuído novo; sem painel novo.

## Sinais da CI que cobrem a U5

| Sinal | Onde | O que mostra |
|---|---|---|
| Run do `ci` do commit | GitHub Actions | lint, formatação, tipos e Jest com o piso de 80% dos dois apps, `check:api` do admin e o `verify.sh` duas vezes (`smoke` e `e2e`): o sinal que fecha o ponto de controle (NFR3.2) |
| Specs do admin no `verify.sh` | jobs `smoke` e `e2e` | `u8-admin-feedback` (entrada por `admin-sign-in-connect-phantom`, feedback), `u4-admin-width` (A1 a A17 em 360 px, `feedback-list`), `data-requests` e `anonymization` (LGPD), `real-ui` (caso 5: "Vigente" e motivo do kill switch REAL na tela) |
| Contagem de casos do `verify.sh` | resumo da Unit (`playwright test --list`) | 111 casos ou mais, nenhum apagado (NFR1.1) |
| Workflow `security` no SHA | GitHub Actions | Gitleaks, CodeQL TypeScript e `pnpm --dir apps/admin audit --audit-level high` sem achado Crítico ou Alto novo (NFR15.11) |

## Assumptions & Open Questions

None.
