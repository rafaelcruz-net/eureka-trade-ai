# Resumo do código: U7 `u7-account-block`

## O que foi construído

- **Bloquear uma conta.** Na tela Usuários, o admin bloqueia com um motivo. Na hora, a pessoa para de comprar e de criar, iniciar ou retomar bots, no PAPER e no REAL. Uma conta de administrador não pode ser bloqueada.
- **O dinheiro continua dela.** Sacar, ver a carteira do bot, vender, encerrar posições, parar bots e as saídas automáticas continuam, em qualquer combinação de bloqueio, cadastro ligado ou desligado, kill switch, REAL desligado e novo aceite pendente.
- **Uma página própria**, `/conta-bloqueada`: diz que a conta está bloqueada, o que ainda dá para fazer e o contato do suporte. O motivo não aparece.
- **Desbloquear**, também com motivo. A conta volta à situação em que estava, e todos os bots ativos ou pausados esperam a pessoa retomar cada um. O fim do kill switch e a virada do dia não os ativam.
- **A exclusão da conta** apaga também o bloqueio e os motivos.

O bloqueio vale com o cadastro ligado ou desligado.

Commit de partida: `0fc0e09`. Nada foi commitado, publicado nem aplicado.

## O que você precisa fazer

1. **Aplicar o texto do `verify.sh`**, no fim deste arquivo, no mesmo commit do código. Sem ele, o spec novo não roda na CI.
2. **Pedir o commit e o push.** O ponto de controle é o run verde do `ci` desse commit.

## Arquivos

São 152 arquivos; a lista completa está em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| Banco | migração `0043`: tabela `account_block`; só acrescenta |
| `identity` | a situação "bloqueada", o bloqueio, a leitura da conta também com o cadastro desligado, a lista e a contagem de bloqueadas |
| `administration` | as duas rotas e o motivo do desbloqueio |
| `bots` | a pausa de todos os bots no desbloqueio |
| `audit` e `privacy` | dois registros novos na auditoria, sem o motivo; a exclusão alcança o bloqueio |
| Contratos | duas rotas novas; tipos dos dois apps gerados de novo |
| `apps/web` | a página e a faixa "Conta bloqueada: só saídas" |
| `apps/admin` | os botões, os dois diálogos e o filtro "Bloqueada"; o kit e o tema não mudaram |
| Testes no navegador | spec `e2e/registration-block` e as telas novas na suíte de capturas |
| Operação | `cadastro-publicacao.md`: bloqueio, volta da imagem e alarme de situação ilegível; uma linha em `cadastro-local.md` |

## Passos

| Step | Situação |
|---|---|
| 1 | feito: 31 testes verdes; 147 casos em 37 arquivos no `verify.sh` |
| 2 | feito: 78 verdes |
| 3 a 8 | feitos, com os testes escritos antes |
| 9 a 14 | feitos, com os testes na mesma etapa |
| 15 | feito: resultados abaixo |

## Testes antes do código

As classes novas entraram primeiro sem comportamento, só para compilar. Por isso, cada falha abaixo é de um caso de teste, não de compilação.

| Step | Primeira execução | Depois |
|---|---|---|
| 3. Situação bloqueada | 37 testes, 11 falhas | 53 verdes |
| 4. Bloquear | 68 testes, 19 falhas | todos verdes, entre eles `AccountBlockIT` (18) e `AuditEventValidatorTest` (49) |
| 5. Desbloquear e pausar | 24 testes, 23 falhas | todos verdes, entre eles `AccountBotReleaseIT` (13) e `BotLifecycleReleaseTest` (6) |
| 6. Compras param | 40 testes, 4 falhas, todas com o cadastro desligado: a compra não esperava a conta | 122 verdes |
| 7. O que a pessoa alcança | rotas 5 de 5 e 5 de 5; `AccountStandingRoutesIT` 3 de 13; `RegistrationCompletionIT` 3 de 18; `RegistrationChangeIT` 1 de 18; `AccountStandingFilterTest` 2 de 61; `AccountRestrictedSigningIT` 1 de 12; `AccountBlockedConditionalIT` 1 de 1; carteira 6 de 24 em cada uma das 4 classes | todos verdes |
| 8. Exclusão | 15 testes, 4 falhas | 95 verdes |

- **Carteira (Step 7):** as falhas eram só do código do erro. O dinheiro já saía nas 96 combinações, antes e depois.
- **Já passavam antes do código:** os testes do painel e da cópia dos dados no Step 7, e a volta com convite novo no Step 8. Eles guardam o comportamento, mas não o viram falhar.

## Testes ajustados

Nenhum caso foi apagado.

| Teste | Por quê |
|---|---|
| `Migration0026IT`, `0032IT` a `0034IT`, `0036IT` a `0042IT`, `AnonymizationMigrationIT`, `MigrationsBackwardCompatIT` | contagem de changesets e a tabela nova |
| `AccountStandingsIT`, `AccountStandingRuleTest`, `AccountStandingFilterTest`, `AccountStandingRoutesIT`, `UserDirectoryOffIT`, `AccountCountsRefresherIT` | com o cadastro desligado, a conta agora é lida no banco. Os testes que diziam "sem leitura e sem trava" mudaram de nome e conferem a regra nova |
| `AccountRestrictedGateIT`, `AccountRestrictedSigningIT`, `DashboardAccountStandingIT`, `RegistrationCompletionIT`, `RegistrationChangeIT`, `AccessSummaryRegistrationIT` | casos da conta bloqueada |
| `RegistrationErasureIT`, `RegistrationErasureOffIT` | a exclusão alcança o bloqueio; um teste mudou de nome |
| `AdminUsersRoutesIT`, `AdminUsersOffIT`, `UserDirectoryIT`, contratos | rotas novas; "bloqueada" passou a ser um filtro válido |
| `RegistrationStartupTest`, `TestStandings` | a peça nova na montagem da API |
| `AuditEventValidatorTest`, `U8ArchitectureTest` | registros novos; só o desbloqueio pode pausar os bots desse jeito |
| Web: `ExitShell`, `RegistrationPage`, `standing/*`, `middleware`, `exit-money-screens`, `ReacceptanceScreen`, `prohibited-terms` | a página, a faixa e para onde cada tela leva |
| Admin: `users.test.tsx` | o filtro "Bloqueada" |
| `e2e/registration-care` | só usa os ajudantes que saíram dele; os mesmos 5 casos |

## Resultados

| Verificação | Resultado |
|---|---|
| API, suíte completa (`mvnw verify`), ordem alfabética | 3.617 testes de unidade e 2.748 de integração, 0 falhas; linhas 93,16%; formatação e regras de arquitetura verdes |
| API, suíte completa, ordem inversa | **3 falhas** nos mesmos 2.748 de integração, 0 nos 3.617 de unidade. As três classes passaram quando repetidas com os testes desta parte, também em ordem inversa (244 testes, 0 falhas). Veja o achado 4 |
| `apps/web`, suíte completa | 2.425 testes, 0 falhas; linhas 95,8% |
| `apps/admin`, suíte completa | 1.024 testes, 0 falhas; linhas 93,84% |
| Tipos, ESLint e Prettier nos dois apps | verdes; no admin, o Prettier aponta só um arquivo de sessão ignorado pelo git, que não é deste trabalho |
| `check:api` nos dois apps | verde |
| Termos proibidos e paridade | verdes, dentro das suítes |
| `apps/web` sem código do admin | `check:bundle` verde em 932 arquivos. O `next build` dos dois apps compilou e gerou as páginas, mas parou no fim: esta máquina Windows não deixa criar links simbólicos |
| Casos do `verify.sh` | 147 em 37 arquivos antes; 151 em 38 com o spec novo; nenhum perdido |
| Texto do `verify.sh` | `bash -n` sem erro, numa cópia temporária já apagada |

Tempos medidos nos testes, dentro dos limites: ler a situação até 10 ms com 10.000 contas, bloquear até 500 ms e desbloquear com 50 bots até 1 s.

## Achados

1. **Montagem da API nos testes de partida.** Na primeira execução completa, 8 testes de `RegistrationStartupTest` e `TermsV6ActivationTest` falharam: faltava neles a peça nova do bloqueio. Foi corrigido no teste, e as suítes foram repetidas do começo.
2. **Bots deixados por um teste novo.** O teste de tempo do desbloqueio deixava 4.000 bots no banco comum dos testes. Com eles, dois testes antigos do kill switch falharam (`KillSwitchPerformanceIT` e `KillSwitchRaceIT`). Agora o teste apaga os bots que cria, e os dois voltaram a passar.
3. **Duas saídas sem teste.** Sem carteira do bot, as telas de saque e de ordens levam a pessoa bloqueada à página dela, e o novo aceite também. O código já fazia isso; os testes entraram na conferência final.
4. **Três testes antigos falham na ordem inversa completa.** Os testes dividem um banco, e cada classe deixa bots nele.
   - `KillSwitchPerformanceIT` e `KillSwitchRaceIT` rodam quase por último nessa ordem e encontram 1.599 bots. O limite de 5 s foi passado por pouco (p95 de 5,8 s). Os testes de bloqueio e de situação da conta, desta parte e da U4, respondem por no máximo 102 desses bots; o resto vem dos testes que já existiam. O limite não foi mudado. Não rodei a ordem inversa no commit de partida, então não está provado que já falhavam antes.
   - `RealPnlReadOnlyIT`: uma de 40 avaliações levou 2,04 s, com limite de 1 s. Não achei a causa. Essa avaliação não espera a trava da conta, e nenhuma falha de leitura apareceu no log.
   - A CI não usa essa ordem. Se um deles falhar lá, comece por aqui.
5. **Teste antigo com falha intermitente na CI** (run 53148317408, commit `be146da`). `ReadRefusalAuditTest` esperava a contagem da falha e lia o log em seguida, mas o código conta antes de escrever o log, em outra linha de execução. Agora o teste espera também o log. Com o intervalo aumentado de propósito, o teste antigo falhou com o mesmo erro e o novo passou. O código de produção não mudou.
6. **Spec novo com a expectativa errada** (mesmo run). Com a conta bloqueada, clicar em "Bots" abre a lista de saída, com a faixa do bloqueio, e isso está certo. O spec esperava a página do bloqueio. Agora ele clica em "Scanner", que não tem tela de saída. Os outros 3 casos ainda não rodaram.
7. **Spec antigo com falha intermitente** (mesmo run). `e2e/u1-walking-skeleton` lia os títulos da tabela enquanto ela recarregava, e a lista veio vazia. Agora ele lê de novo até a tabela voltar.
8. **Spec novo com outra expectativa errada** (run 53163058088, commit `9f891c5`). O caso 1 passou. O caso 2 esperava a faixa "Conta bloqueada: só saídas" em `/conta`, mas a prancheta 22 (`ContaSoPedidos`), aprovada também para a conta bloqueada, não tem faixa, e a tela segue a prancheta. A tabela de telas do desenho desta parte cita a faixa "nas telas 11, 19 a 22"; para a 22 vale a prancheta. O spec agora confere os pedidos, os documentos e a ausência dos dados do cadastro. Os casos 3 e 4 ainda não rodaram.

## Diferenças para os documentos

1. **Kill switches no roteiro.** O desenho dizia que eles param as compras de todos. Eles param também as vendas que os bots decidem, e o roteiro diz isso.
2. **`LockTimeouts` mudou de módulo**, de `privacy` para `shared`, porque o bloqueio também o usa.
3. **Ajudantes do spec** saíram de `registration-care` para `e2e/support/guest-account.ts`, em vez de serem copiados.
4. **O bot do spec** é criado pela tela do app; só a conta é criada no banco de teste.
5. **`cadastro-local.md`** dizia que as telas para completar o cadastro não existiam. A frase estava velha desde a U5 e foi corrigida depois da revisão.

## Avaliação de risco

| Risco | O que o controla |
|---|---|
| Prender o dinheiro de alguém | saque e leitura da carteira testados em 96 combinações; as saídas não esperam a trava do bloqueio |
| Uma compra escapar | a conta é lida na decisão, na assinatura e antes do envio, com testes nas duas ordens |
| O motivo aparecer | testes leem respostas, logs, auditoria, erros e a cópia dos dados, também com o banco falhando |
| Falha ao ler a conta | fecha as compras e as telas comuns, agora também com o cadastro desligado; o saque e as saídas continuam |
| Voltar uma imagem antiga | os bloqueios ficam sem efeito até a nova subir; o roteiro lista as contas e diz o que fazer antes |

Os riscos que você aceitou no plano continuam iguais.

## Não provado

- **O spec `e2e/registration-block`** (4 casos) foi escrito e listado, mas só roda na CI, e ainda não passou inteiro (achados 6 e 8). Dependem dele o caminho inteiro no navegador, a largura de 360 px, a política de segurança do app e a busca do motivo nos logs.
- **As capturas** ficam para o run único do fim do intent.
- **Os cenários de carga `u3`, `charts` e `real`** ficam para o SHA final.
- **O `next build` completo** só na CI, em Linux.
- **O roteiro de volta** não foi ensaiado: não há ambiente na AWS.

## Texto para o `scripts/verify.sh`

As linhas com `+` entram e a linha com `-` sai.

```diff
--- a/scripts/verify.sh
+++ b/scripts/verify.sh
@@ -140,6 +140,9 @@
 SMOKE_CARE_EMAIL="cuidado@example.test"
 SMOKE_CARE_REASON="Motivo de teste da correcao"
 SMOKE_CARE_TERM="busca-de-teste@example.test"
+# 261229-cadastro-usuario U7 (NFR2.2, NFR11.4): the reason that e2e/registration-block writes, random per run; no log may
+# have it.
+SMOKE_BLOCK_REASON="Motivo de teste do bloqueio $(openssl rand -hex 4)"
 SMOKE_REGISTRATION_NAME="Pessoa de Teste do Cadastro"
 export SMOKE_INVITE_EMAIL="convite@example.test"
 
@@ -202,12 +205,13 @@
   SMOKE_CARE_EMAIL="$SMOKE_CARE_EMAIL" \
   SMOKE_CARE_REASON="$SMOKE_CARE_REASON" \
   SMOKE_CARE_TERM="$SMOKE_CARE_TERM" \
+  SMOKE_BLOCK_REASON="$SMOKE_BLOCK_REASON" \
   SMOKE_REGISTRATION_NAME="$SMOKE_REGISTRATION_NAME" \
   SMOKE_INVITE_EMAIL="$SMOKE_INVITE_EMAIL" \
   SOLANA_RPC_URL="http://127.0.0.1:8899" \
   DATABASE_URL="postgres://${POSTGRES_USER}:${POSTGRES_PASSWORD}@127.0.0.1:5432/${POSTGRES_DB:-memetrade}" \
   "${PNPM[@]}" --dir apps/web exec playwright test e2e/u1-walking-skeleton e2e/u2-audit-trail e2e/u4-discovery e2e/u7-ledger-pnl e2e/u5-bots-decision e2e/u8-admin-feedback e2e/u4-admin-width e2e/u9-dashboard e2e/u3-identity-access e2e/legal-documents e2e/csp-radix \
-    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/u3-real-csp e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/site-waitlist e2e/user-registration e2e/registration-care e2e/registration-pending e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width e2e/zz-admin-default-filter
+    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/u3-real-csp e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/site-waitlist e2e/user-registration e2e/registration-block e2e/registration-care e2e/registration-pending e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width e2e/zz-admin-default-filter
 
 log "scanning the api, worker and admin logs for full wallet addresses and the feedback text (NFR7.3)"
 SERVICE_LOGS="$("${COMPOSE[@]}" logs --no-color api worker admin txsigner jupiter-stub)"
@@ -233,7 +237,7 @@
   "${SMOKE_PENDING_CPF:0:3}.${SMOKE_PENDING_CPF:3:3}.${SMOKE_PENDING_CPF:6:3}-${SMOKE_PENDING_CPF:9:2}" \
   "$SMOKE_CARE_CPF" \
   "${SMOKE_CARE_CPF:0:3}.${SMOKE_CARE_CPF:3:3}.${SMOKE_CARE_CPF:6:3}-${SMOKE_CARE_CPF:9:2}" \
-  "$SMOKE_CARE_EMAIL" "$SMOKE_CARE_REASON" "$SMOKE_CARE_TERM" \
+  "$SMOKE_CARE_EMAIL" "$SMOKE_CARE_REASON" "$SMOKE_CARE_TERM" "$SMOKE_BLOCK_REASON" \
   "Pessoa de Teste" "$SMOKE_INVITE_EMAIL"; do
   if printf '%s\n%s' "$SERVICE_LOGS" "$DATABASE_LOGS" | grep -qF -- "$needle"; then
     log "a value of a test registration appeared in the logs"
```
