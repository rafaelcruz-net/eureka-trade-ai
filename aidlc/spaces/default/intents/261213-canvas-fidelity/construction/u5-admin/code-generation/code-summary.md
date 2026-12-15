# Resumo da geração de código — U5 `u5-admin`

Base: `code-generation-plan.md` e `unit-test-instructions.md` desta pasta, o desenho funcional, de NFR e de infraestrutura da U5 e o código do commit de partida `2eb035a` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## O que foi feito

A entrada, a moldura e as telas do `apps/admin` passaram ao layout das pranchetas `Admin*`, com as decisões do fundador (Q1, Q2, Q4 a Q7, Q11 e Q12 A; Q3 B; Q8 C; Q9 B com a frase de irreversibilidade anunciada; Q10 A) e os desvios nº 41 e nº 42. A única mudança de fluxo além do botão de carteira não encontrada (Q2) é o motivo do kill switch REAL na tela (Q10). Nada no servidor, no contrato, nos workflows, no `verify.sh`, na CSP, nos pacotes nem nas fontes. Nada foi commitado.

## Arquivos

Novos (6): `apps/admin/src/test-support.test.tsx`, `apps/admin/src/features/data-requests/lgpd-controls.test.tsx`, `apps/admin/src/features/data-requests/BackLink.tsx` e `BackLink.test.tsx`, `apps/admin/src/features/legal/LegalTabs.tsx` e `LegalTabs.test.tsx`.

Mudados no `apps/admin/src` (43): `test-support.tsx`; `components/Dialog.tsx` e teste; `components/ui/page-heading.tsx` e teste; `lib/theme/contrast.ts`; `lib/i18n/messages.ts`; `features/layout/AdminLayout.tsx` e `AdminFrame.test.tsx`; `features/auth/AdminSignIn.tsx` e `auth.test.tsx`; `features/status/SystemStatusPage.tsx` e teste; `features/invites/InvitesPage.tsx` e teste; `features/feedback/FeedbackListPage.tsx` e teste; `features/beta-goals/BetaGoalsPage.tsx` e teste; `features/data-requests/AdminDataRequestList.tsx`, `RegisterEmailRequestForm.tsx`, `AdminDataRequestDetail.tsx`, `AnonymizeAccountDialog.tsx`, `AdminDataRequests.test.tsx`, `AnonymizeAccount.test.tsx`; `features/default-filter/DefaultFilterPage.tsx` e teste; `features/killswitch/KillSwitchPage.tsx`, `KillSwitchDialog.tsx` e teste; `features/real/messages.ts`, `components/RealSection.tsx`, `components/AdminActionDialog.tsx`, as seis telas de `screens/` e `real-admin.test.tsx`; `features/legal/messages.ts`, `LegalPage.tsx` e teste.

Mudados no `apps/web` (os seis autorizados): `src/components/ui/page-heading.tsx` e teste, `src/lib/theme/contrast.ts`, `src/app/theme.test.ts`, o caso 5 de `e2e/real-ui/real-ui.spec.ts` e `e2e/zz-admin-default-filter/admin-default-filter.spec.ts`. O `src/lib/shell.test.tsx` só foi rodado.

`git diff --stat -- apps`: 49 arquivos rastreados, 2 438 inserções e 923 remoções, mais os 6 arquivos novos (404 linhas). Sem diff em `package.json`, `pnpm-lock.yaml`, `src/app/fonts/`, `middleware.ts` dos dois apps, `schema.d.ts`, `openapi-admin.yaml`, `apps/web/e2e-captures/`, `scripts/`, `.github/`, `infra/`, `apps/api` e `apps/txsigner`.

## Decisões

- `PageHeading` ganhou `describedBy` (escrito em `aria-describedby` do h1), igual nos dois apps; nenhuma tela do web usa a propriedade. A moldura do admin passa `admin-no-personal-data-note`.
- `Dialog` do admin ganhou `describedBy` no `DialogContent`; sem ele, o atributo continua ausente.
- `screenCalls` com `SESSION_METHODS` e `FRAME_METHODS` em `test-support.tsx`, só para testes.
- `StatusCard`, `StatusGroup` (sobre um `PartSection`, `section` HTML comum com `aria-labelledby` e `data-state`) e `FeedbackCard` ficam locais nas telas.
- `LegalTabs` recebe `current`, `label` e `titles` por propriedade (o `titles` foi acrescentado ao desenho para o componente não ter texto próprio, como pede o `LegalTabs.test.tsx`); `BackLink` recebe `label` e `testId`.
- `reasonText` só no kill switch REAL; os outros seis usos do `AdminActionDialog` seguem o código de hoje.
- `sideText` e `orderStateText` exportadas de `RealUserDetailScreen.tsx`; `isCurrentPart` exportada de `RealSection.tsx` ("Usuários" atual também em `/real/usuarios/[id]`).
- Par `text-secondary` sobre `muted` no `TEXT_PAIRS` dos dois `contrast.ts`; passou nas duas paletas dos dois apps, nenhuma cor mudou.
- Chaves de catálogo que saíram: `feedback.columns`, `users.divergences`, `dataRequests.form.userIdHelp`, `anonymization.intro`, `.removedTitle`, `.removed` e também `defaultFilter.rule`, que ficou sem uso quando o cartão da versão vigente saiu (fora da lista de seis do plano; registrado aqui). `defaultFilter.nextCycle` fica.
- `killSwitch.reasonCounter` do catálogo do PAPER passou a "· N / 500" (o ponto do canvas no próprio texto do catálogo).
- O diálogo "Emitir convite" já tinha os botões à direita (`dialogActionsClasses`) e ficou sem mudança, na ordem do HTML de hoje (Emitir, Cancelar), para não mexer no foco.
- Os formulários existentes não ganharam `fieldset` novo: ficaram como hoje (nenhum grupo novo de campos entrou na U5).

## Decisões do fundador aplicadas

Q1 ("Administração" só no menu), Q2 (os dois botões da entrada, sem chamada para carteira ausente), Q3 B (abertura e aviso da prancheta), Q4 (datas com data e hora), Q5 (lista de pedidos), Q6, Q7 (lado e estado das ordens em português, em texto), Q8 C (sem cartão nem aviso fixo; o próximo ciclo fica no diálogo), Q9 B (controles de LGPD mantidos; abertura, "O que sai" e ajuda do identificador saem; "A anonimização não pode ser desfeita." anunciada pelo `describedBy`), Q10 A (motivo na tela, validado na tela e no diálogo, enviado aparado, mesma rota, chave e auditoria, campo limpo só depois do sucesso), Q11 A ("Aberta"), Q12 A ("Vigente · data e hora", desvio nº 42). Desvio nº 41 aplicado. Próximo número livre: nº 43.

## Ponto que volta ao fundador (candidato a desvio nº 43)

A BR9.3 põe "Resposta", "Concluir" e "Recusar" dentro da `section` "Dados do pedido", e a BR9.4 põe "Respostas modelo" e "Motivo da recusa" depois dela. O caso mantido sem mudança "the actions are reachable by keyboard in reading order" fixa a ordem do Tab "Respostas modelo" → "Resposta" → "Motivo da recusa" → "Iniciar atendimento". As duas coisas não cabem juntas sem mudar a expectativa do caso. Sem decisão do fundador, a geração aplicou o que não conflita (volta, `section` "Dados do pedido" com os selos, os dados e "Texto do pedido"; Origem e Contato depois) e deixou "Resposta", "Concluir" e "Recusar" no cartão das ações, na ordem de hoje. Opções para o fundador: (A) manter assim, registrado como desvio nº 43; (B) mover "Resposta", "Concluir" e "Recusar" para a `section` e ajustar a expectativa do caso de teclado; (C) intercalar "Respostas modelo" e "Motivo da recusa" dentro da `section`, em volta de "Resposta". No `traceability.json` a BR9.3 está `Deferred`.

## Testes ajustados (tabela "Casos afetados (BR12.1)")

Nenhum caso foi apagado. Cada ajuste confere o mesmo comportamento pelo texto ou lugar novo:

- `AdminFrame.test.tsx`: "shows the name of the app, \"Administração\"…" passou a "…and \"Administração\" in the menu…" (topo sem "Administração" e sem `admin-area`; o menu tem); "draws the single h1 in the top bar, with \"Administração\" below it…" passou a "…without \"Administração\" in the top bar…" (linha "Administração" da moldura, Q1).
- `SystemStatusPage.test.tsx`: "shows the loading state and then every count" confere rótulo e número de cada linha (no lugar de "Pendentes: 3"); "shows each source…" e "shows the state of each source in its badge…" conferem o nome, a linha da coleta e o selo; "…keeps an unknown value as text, never in a badge" e "shows an UNKNOWN part as \"desconhecido\"…" conferem as duas linhas sem "?" nem parênteses; "keeps data-state=\"known|unknown\" on a plain <div> card…" virou um `it.each` (conhecida e desconhecida) sobre as sete partes como `SECTION`, sem `data-radix-*` nem `data-slot` (linhas do Estado do sistema).
- `FeedbackListPage.test.tsx`: "shows each comment with the tenant name, the screen and the time" confere `article`, `ul`, a ordem "Tela", "Tenant:", "em" e `feedback-scroll` ausente (linha do Feedback).
- `AnonymizeAccount.test.tsx`: "opens the dialog that says what leaves and what stays" passou a "opens the dialog that says that it cannot be undone and what stays" (`anonymize-dialog-irreversible`, descrição acessível do `dialog`, `anonymize-dialog-removed` ausente; linha da anonimização).
- `DefaultFilterPage.test.tsx`: os casos que acham o campo pelo rótulo passaram ao rótulo com o operador ("Holders mínimos (pelo menos)", "Liquidez mínima (US$) (pelo menos)" e os demais); "says every state in text…" confere aviso e cartão ausentes, "Versão vigente: 2", o campo com 60000 e o selo "vigente" na linha do histórico (linhas do filtro padrão).
- `KillSwitchPage.test.tsx`: "shows OFF/ON in the highlight … badge, inside the same kill-switch-state" conferem "Estado: DESLIGADO" e "Estado: ACIONADO" inteiros dentro do selo (linha do kill switch).
- `real-admin.test.tsx`: "the route lists the people 20 per page…" ("Vigente" e o selo "REAL" sem "◆"); "the route shows the main wallet abbreviated…" ("Confirmada"); "switching it on with a reason…", "switching it off sends the DELETE…" e "Esc closes the dialog without any call…" preenchem o motivo em `admin-real-kill-switch-reason` antes do botão (linhas do motivo na tela); "the tabs are a rail of pills…" confere o nome "Áreas do REAL"; "the REAL label is the real badge of the kit, with the hidden \"◆\"" passou a "…with its text"; o `it.each` da liberação passou de "Ativa" a "Vigente"; "the recent REAL orders of the detail stay text…" confere "Confirmada" e "Compra" (linhas do REAL).
- `apps/web/e2e/real-ui/real-ui.spec.ts`, caso 5: "Ativa" → "Vigente"; o motivo vai para `admin-real-kill-switch-reason` antes do botão nas duas trocas; as conferências de `admin-real-kill-switch-state` ficam.
- `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts`: passo 2 com "Versão vigente: N" e `default-filter-next-cycle` em `toHaveCount(0)`; passo 5 confere o texto do próximo ciclo no diálogo; a conferência final passou de `default-filter-current-LIQUIDITY` à primeira linha do histórico ("vigente", "→ 50000") e ao campo com 50000.
- Leitor fora da tabela encontrado na busca do passo 1: `components/ui/badge-alert.test.tsx` usa "◆" numa marcação própria do teste do selo do kit; não lê nenhuma tela e ficou sem mudança.

Casos que o plano pedia ajustar e que passaram sem mudança: "has its own title…" (lê `copy.separate` pelo catálogo), "counts the reason in characters…" (teste direto do `AdminActionDialog` sem `reasonText`), "wraps only the word of the state…" e "…off is the success highlight badge".

## Caracterização dos controles de LGPD

`lgpd-controls.test.tsx`: 52 linhas (as 40 combinações com conta e 12 variações de `userId` nulo, conta anonimizada, identidade confirmada, prévia e resumo liberado). Na primeira escrita, a lista de cada linha estava na ordem do HTML; como a BR9.4 move controles de lugar, a forma de comparar passou à ordem alfabética dos nomes curtos (a "lista ordenada" do plano), com os mesmos conjuntos, antes de qualquer mudança em `AdminDataRequestDetail.tsx`. Para provar que a tabela descreve o código de partida, o teste foi rodado sobre um `git archive` de `2eb035a` (`apps/admin`, com o `node_modules` do repositório por junção), fora da árvore de trabalho: `PASS … Tests: 52 passed, 52 total`. Rodou de novo verde depois da marcação nova, sem mudança de expectativa. `test-support.test.tsx`: 6 casos verdes.

## Contagem dos casos do `verify.sh`

`playwright test --list` sobre as pastas das linhas 161 e 162 do `scripts/verify.sh`: 111 casos em 32 arquivos no `2eb035a` e 111 casos em 32 arquivos no fim. `git diff --quiet 2eb035a -- scripts/verify.sh` → "verify.sh sem mudança". `git diff --name-only 2eb035a -- apps/web/e2e` → só `real-ui/real-ui.spec.ts` e `zz-admin-default-filter/admin-default-filter.spec.ts`. `describedBy` em `apps/web/src` só nos dois arquivos do `page-heading`.

## Conferência dos `data-testid` (NFR1.5)

Com o comando de `unit-test-instructions.md` (no fim com `git grep --untracked`, porque os arquivos novos ainda não estão no índice): saem exatamente `admin-area`, `anonymize-dialog-removed`, `default-filter-current-`, `default-filter-next-cycle` e `feedback-scroll`; `default-filter-current` fica e muda de elemento. Entram `admin-real-kill-switch-reason`, `admin-real-kill-switch-reason-error`, `anonymize-dialog-irreversible` e `data-request-new-back`; o quinto esperado, `admin-real-kill-switch-dialog-reason-text`, vem do template `${testId}-reason-text` do `AdminActionDialog` e por isso não aparece no `grep` (os testes o leem).

## Resultados locais

| Comando | Resultado |
|---|---|
| Linha de base admin (pastas da U5), `2eb035a` | 44 suítes, 637 testes verdes |
| Linha de base web (`page-heading`, `theme.test`, `shell.test`, `lib/theme`) | 6 suítes, 259 testes verdes |
| `jest --coverage` do `apps/admin` | 52 suítes, 835 testes verdes; linhas 92,98% (piso 80%) |
| `eslint .` do `apps/admin` | sem erro nem aviso |
| `prettier --check .` do `apps/admin` | todos os arquivos rastreados formatados; avisa só `apps/admin/aidlc/.aidlc-sessions/77cedc30….binding.json`, arquivo de sessão local ignorado pelo `.gitignore` da raiz, que não vai ao repositório nem à CI (com `--ignore-path ../../.gitignore` passa) |
| `tsc --noEmit` do `apps/admin` | sem erro |
| `check:api` do `apps/admin` | "schema.d.ts matches openapi-admin.yaml" |
| `page-heading`, `theme.test`, `shell.test`, `lib/theme` do `apps/web` | 6 suítes, 265 testes verdes |
| `jest --coverage` do `apps/web` | 151 suítes, 1 960 testes; linhas 95,09%; 1 falha em `BotCreate.test.tsx` ("refuses a name of 61 characters…") que passou sozinho em seguida (10/10) e não toca código da U5 |
| `eslint .`, `prettier --check .` e `tsc --noEmit` do `apps/web` | sem erro |
| Guardas do admin (`prohibited-terms`, `prohibited-terms-scan`, `real-lint`, `styles`, `h1-guard`, `theme-script-guard`, `font-guard`, `middleware`, `theme`, `parity`) | verdes e sem mudança, dentro da suíte inteira |

O `BotCreate.test.tsx` do web falhou uma vez sob a suíte inteira e passou sozinho: pela prática do `team.md`, teste instável é defeito; fica registrado para o fundador decidir se abre o defeito (não é da U5).

## Testes deixados para a CI

Os specs de ponta a ponta (`verify.sh`, jobs `smoke` e `e2e`), inclusive o caso 5 do `real-ui`, e a suíte `e2e-captures`, que roda no fim do intent. Na máquina local só `--list`, `tsc`, ESLint e Prettier.

## `zz-admin-default-filter`: "não executado"

O spec foi mudado e compilado (`tsc`, ESLint e Prettier do `apps/web`), mas fica fora do `verify.sh` e de todo job: registrado como **não executado** (decisão do fundador, Q1 do desenho de infraestrutura). O run de verdade é pendência do fundador antes da publicação.

## Portão de carga (NFR7.2)

Sem portão de carga: a U5 é só mudança de visual num app web, sem código de servidor nem leitura pesada nova (`team.md`, "Desempenho").

## Errata do desenho de infraestrutura

- O `cicd-pipeline.md` ("`verify.sh` sem mudança") atribui o "Vigente" à Q12; o "Vigente" vem do FR22.1 (BR10.1), e a Q12 é a data de efeito da liberação (BR10.3).
- A opção B da Q1 do `infrastructure-design-questions.md` não roda o spec junto do `captures`, que não o executa (revisão 1, R-02).

## Pendências do fundador vindas da U2 (continuam abertas)

- A opção `charts` com a busca no `load-test.yml` (pré-requisito do portão da publicação).
- O passo `node --test 'scripts/load/*.test.mjs'` no job `frontend` do `ci.yml`.

## Desvios de processo

- O par novo do `contrast.ts` dos dois apps foi gravado com um `node -e` de uma linha, e não com a ferramenta de arquivo como pede o brief; o conteúdo é o do plano e as duas cópias ficaram iguais (paridade verde).
- A comparação do `lgpd-controls.test.tsx` passou da ordem do HTML à ordem alfabética antes da marcação do detalhe mudar (ver acima).

## Ponto de controle (passo 32)

Fica com o fundador: commit, push, run verde do `ci` (jobs `smoke`, `e2e`, `admin` e `frontend`) conferido por `bash scripts/verify-checkpoint.sh`, SHA, número do run e aprovação. Como esta é a última Unit, o run do `captures` nos dois temas e a comparação lado a lado das 20 pranchetas `Admin*` e das pranchetas do web das U1 a U4 acontecem uma vez, depois deste commit.

## Assumptions & Open Questions

- Candidato a desvio nº 43 (lugar de "Resposta", "Concluir" e "Recusar" no detalhe do pedido), com as opções A, B e C acima, para o fundador.

## Desvio nº 43 e caso instável

- **Desvio nº 43 (BR9.3):** no detalhe do pedido LGPD, "Resposta", "Concluir" e "Recusar" ficam no cartão das ações, na ordem de hoje, porque o caso mantido "the actions are reachable by keyboard in reading order" fixa a ordem do Tab (modelos → Resposta → Motivo → Iniciar). Opção recomendada (A), aplicada em 2026-12-15; o resto da BR9.3 segue a prancheta.
- **`BotCreate.test.tsx` (web):** falhou uma vez na suíte inteira do web e passou sozinho (10/10). Não é código da U5; fica registrado como caso instável, como os dois do `e2e` da U3, para investigar antes do fim do intent.
