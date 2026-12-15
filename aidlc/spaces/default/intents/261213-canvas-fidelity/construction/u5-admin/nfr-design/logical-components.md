# Componentes lógicos — U5 `u5-admin`

Base: `performance-design.md` e `security-design.md` desta pasta, `functional-design/frontend-components.md`, `functional-design/rules.md` (BR1.1 a BR1.7, BR10.6, BR12.1, BR12.8 a BR12.10), `inception/domain-design/components.md` e `inception/contract-design/contract-summary.md` (C4: `AdminShell` e `PageHeading`, dono U1; C5: catálogos do admin), conferidos no código do commit `82a6349` (o código dos apps é o mesmo do `c5ec61a`) [desc] [scope].

A U5 não cria serviço, fila, tabela, rota nem recurso de infraestrutura, e não muda o servidor. Os "componentes" são módulos de `apps/admin/src` e uma peça do kit compartilhada com o `apps/web`. O raio de impacto de uma falha é a tela que usa o módulo; os de maior raio são o `PageHeading` (todas as telas com sessão dos dois apps), o `AdminLayout` (todas as telas do admin), o `RealLabel` (o h1 das seis telas do REAL) e o `AdminActionDialog` (as sete ações do REAL).

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Inventário

| Componente | Arquivos | Muda | Teste que guarda |
|---|---|---|---|
| PageHeading (kit, dois apps) | `apps/admin/src/components/ui/page-heading.tsx` e `apps/web/src/components/ui/page-heading.tsx` | propriedade opcional `describedBy` escrita em `aria-describedby` do h1; cópia byte a byte | `page-heading.test.tsx` dos dois apps; `parity.test.ts` do admin |
| AdminFrame | `features/layout/AdminLayout.tsx` | sai o `span` `admin-area`; nota com `id="admin-no-personal-data-note"` e 13 px; `describedBy` no `PageHeading`; main de 1180 px | `AdminFrame.test.tsx`, `layout.test.tsx`, `h1-guard.test.ts` |
| AdminEntry | `features/auth/AdminSignIn.tsx` (com `wallets.ts` sem mudança) | `ENTRY_WALLETS` fixo cruzado com `watchWallets`; nomes de exibição em `signIn.walletNames`; estado `missing`; aviso `role="status"`; escudo `ShieldCheck`; textos da Q3 (B) | `auth.test.tsx`, `AdminEntryHeader.test.tsx`; spec `u8-admin-feedback` |
| SystemStatus | `features/status/SystemStatusPage.tsx` | `Item` e `countList` dão lugar a `StatusCard` e `StatusGroup` locais (`section` com `data-state`) | `SystemStatusPage.test.tsx` |
| Feedback | `features/feedback/FeedbackListPage.tsx` | `Table` e `feedback-scroll` saem; `FeedbackCard` local num `ul` `feedback-list` | `FeedbackListPage.test.tsx`; spec `u4-admin-width` |
| DefaultFilter | `features/default-filter/DefaultFilterPage.tsx` | `CurrentVersion` e o aviso fixo saem; "Versão vigente: N"; operador no rótulo; selo "vigente" no histórico | `DefaultFilterPage.test.tsx`; spec `zz-admin-default-filter` |
| Invites, BetaGoals, KillSwitch (PAPER) | `features/invites/InvitesPage.tsx`, `features/beta-goals/BetaGoalsPage.tsx`, `features/killswitch/KillSwitchPage.tsx` e `KillSwitchDialog.tsx` | só marcação, nome das regiões, h2 e "Estado:" no selo | `InvitesPage.test.tsx` (sem mudança), `BetaGoalsPage.test.tsx`, `KillSwitchPage.test.tsx` |
| Dialog do admin | `components/Dialog.tsx` (fora do kit, sem cópia no web) | propriedade opcional `describedBy` no `aria-describedby` do conteúdo; só a anonimização a passa | `Dialog.test.tsx`, `AnonymizeAccount.test.tsx` |
| DataRequests | `features/data-requests/AdminDataRequestList.tsx`, `AdminDataRequestDetail.tsx`, `RegisterEmailRequestForm.tsx`, `AnonymizeAccountDialog.tsx`, `BackLink.tsx` (novo) | filtro antes do link; "Ações"; `BackLink`; "Dados do pedido"; sem a ajuda do identificador; diálogo com `anonymize-dialog-irreversible` no lugar da abertura e de "O que sai" | `lgpd-controls.test.tsx` (novo), `AdminDataRequests.test.tsx`, `AnonymizeAccount.test.tsx`; specs `data-requests` e `anonymization` |
| RealFrame | `features/real/components/RealSection.tsx` (`RealLabel`, abas) | selo sem "◆"; `aria-label` "Áreas do REAL"; propriedade opcional `actions` | `real-admin.test.tsx` |
| AdminActionDialog | `features/real/components/AdminActionDialog.tsx` | propriedade opcional `reasonText`: sem campo, motivo aparado em texto, erro sem depender de `touched`, validação de novo, envio de `reasonText.trim()` | `real-admin.test.tsx` (casos (1) a (10) de NFR15.4 de `security-design.md`) |
| useAdminAction (sem mudança) | `features/real/hooks/useAdminAction.ts` | nada; a chave por corpo e o `reset` garantem a mesma chave na nova tentativa | `real-admin.test.tsx` ("a retry of the same action reuses the key…") |
| RealKillSwitch | `features/real/screens/RealKillSwitchScreen.tsx` | dois cartões; campo do motivo no estado da tela; validação antes de abrir; limpeza só no sucesso | `real-admin.test.tsx`; spec `real-ui` caso 5 |
| RealUsers e detalhe | `features/real/screens/RealUsersScreen.tsx`, `RealUserDetailScreen.tsx` | "Aberta"/"—"; "Vigente"; `sideText` e `orderStateText`; ordem dos botões; `section` "Dados do usuário" | `real-admin.test.tsx`; spec `real-ui` caso 5 |
| RealTokens, RealDivergences, RealRestore | `features/real/screens/RealTokensScreen.tsx`, `RealDivergencesScreen.tsx`, `RealRestoreScreen.tsx` | botão em `actions`; colunas na ordem da prancheta; frases do efeito na tela | `real-admin.test.tsx` |
| RealMoney (sem mudança) | `features/real/money.ts` | nada; `toBaseUnitsOrUnknown`, `formatSol`, `parseSol` só são chamados | `money.test.ts`; bloco `REAL_FILES` do ESLint |
| Legal | `features/legal/LegalPage.tsx` (`LegalPageView`), `LegalTabs.tsx` (novo), `messages.ts` | abas "Documentos"; main de 960 px; documento sem mudança | `LegalPage.test.tsx`, `LegalDocument.test.tsx` (sem mudança) |
| ContrastPairs | `apps/admin/src/lib/theme/contrast.ts` e a cópia `apps/web/src/lib/theme/contrast.ts` (só testes importam) | `['text-secondary', 'muted']` no `TEXT_PAIRS` (abas sobre o trilho) | `theme.test.ts` dos dois apps, `parity.test.ts` do admin |
| Catálogos | `lib/i18n/messages.ts`, `features/real/messages.ts`, `features/legal/messages.ts` | chaves novas e as seis que saem | `prohibited-terms.test.ts` |
| Auxiliar de teste | `src/test-support.tsx` | `screenCalls(api, { inShell })` com `SESSION_METHODS` e `FRAME_METHODS`, só para testes; `lgpd-controls.test.tsx` novo (caracterização dos controles de LGPD) | os casos de contagem de `performance-design.md` |
| Specs fora do admin | `apps/web/e2e/real-ui/real-ui.spec.ts` (caso 5), `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts` | "Vigente"; motivo na tela; aviso fixo e cartão ausentes | eles mesmos (o `real-ui` na CI; o `zz-` com o fundador) |
| CSP e guardas (sem mudança) | `src/middleware.ts`, `real-lint.test.ts`, `styles.test.ts`, `h1-guard.test.ts`, `theme-script-guard.test.ts`, `font-guard.test.ts`, `prohibited-terms*.test.ts` | nada | eles mesmos na CI |

## Isolamento e raio de impacto

- **Servidor:** fora da Unit. Nenhuma chamada nova, retirada ou alterada; `openapi-admin.yaml` e `schema.d.ts` não mudam, então nenhum teste de contrato é alcançado.
- **Kit compartilhado:** o `PageHeading` muda nos dois apps no mesmo commit; sem `describedBy` o HTML do h1 é o de hoje, então nenhuma tela do `apps/web` muda. O `parity.test.ts` reprova uma cópia diferente. É o único arquivo de produção fora do `apps/admin` que a Unit toca (contrato C4, acréscimo opcional permitido).
- **Moldura:** uma falha no `AdminLayout` aparece em todas as telas; o `AdminFrame.test.tsx`, o `h1-guard.test.ts` e o spec `u4-admin-width` cobrem as 17 telas.
- **Ações do REAL:** o `AdminActionDialog` serve sete ações; o `reasonText` é opcional e só o kill switch REAL o passa, então as outras seis seguem o ramo de hoje e os casos delas em `real-admin.test.tsx` não mudam de expectativa. O kill switch REAL é o ponto de maior risco da Unit (única mudança de fluxo); o motivo vive só no estado da tela, o envio só sai do diálogo e a chave é a do `useAdminAction` de hoje.
- **LGPD:** o `AdminDataRequestDetail` muda só a marcação em volta dos controles, e o `lgpd-controls.test.tsx`, escrito verde no commit de partida, reprova um controle que some ou aparece em qualquer combinação; o diálogo da anonimização muda só os textos e passa a frase de irreversibilidade como descrição acessível, não a confirmação.
- **Valores e modos:** nenhuma função nova no `money.ts`; nenhum componente recebe PAPER e REAL juntos.
- **Fica de fora:** `apps/api`, worker, TxSigner, banco, migrações, o resto do `apps/web` (salvo o `page-heading`, o `contrast.ts` e o `theme.test.ts`, que vão ao fundador como acréscimo à BR12.8, e os dois specs), `scripts/`, `infra/`, `.github/workflows/` e `e2e-captures`.

## Assumptions & Open Questions

None.
