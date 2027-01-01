# Resumo do código: U6 `u6-registration-care`

## O que foi construído

- **A pessoa vê e muda o próprio cadastro** na tela Conta. Nome, e-mail e país mudam ali. CPF e data de nascimento levam ao pedido de correção que já existe. Quem passa a morar no Brasil sem CPF aqui informa o CPF na mesma mudança.
- **Usuários no admin.** Lista com nome, e-mail, país, idade, CPF mascarado, carteira, entrada e situação; filtro por situação e busca por nome, e-mail ou carteira inteira.
- **Correção pelo admin**, com motivo obrigatório. O motivo fica fora da auditoria e é apagado com a conta.
- **A cópia dos dados** traz o cadastro com o CPF mascarado, ou diz que não há.
- **A exclusão** apaga também os motivos e tira o cadastro das cópias já guardadas.

Com o cadastro desligado, a única novidade é a tela Usuários, com carteiras e datas de entrada. O filtro "Bloqueada" é da U7.

Commit de partida: `bdace8b`. Nada foi commitado, publicado nem aplicado.

## O que você precisa fazer

1. **Aplicar o texto do `verify.sh`**, no fim deste arquivo, no mesmo commit do código. Sem ele, o spec novo não roda na CI.
2. **Pedir o commit e o push.** O ponto de controle é o run verde do `ci` desse commit.

## Arquivos

São 155 arquivos; a lista completa está em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| Banco | migração `0042`: tabela dos motivos do admin; só acrescenta |
| `identity` | máscara do CPF, mudança, correção, lista de usuários e as rotas do convidado |
| `administration` | motivo da correção e as rotas de Usuários |
| `privacy` | cadastro na cópia; exclusão das cópias e dos motivos |
| Contratos | cinco rotas novas; tipos dos dois apps gerados de novo |
| `apps/web` | seção "Seu cadastro" e a cópia |
| `apps/admin` | tela Usuários, diálogo de correção e a cópia; o kit e o tema não mudaram |
| Testes no navegador | spec `e2e/registration-care` e as telas novas na suíte de capturas |
| Operação | `docs/runbooks/cadastro-publicacao.md`: CPF ilegível e exclusões a repetir |

## Passos

| Step | Situação |
|---|---|
| 1 | feito: 170 testes verdes; 142 casos em 36 arquivos no `verify.sh` |
| 2 | feito |
| 3 a 8 | feitos, com os testes escritos antes |
| 9 a 16 | feitos, com os testes na mesma etapa |
| 17 | feito: resultados abaixo |

## Testes antes do código

| Step | Primeira execução | Depois |
|---|---|---|
| 3 | não compilou: faltavam `CpfMasker`, `RegistrationReading`, `RegistrationView`, `VaultCpfMasker` e `KeyOnlyCpfMasker` | 57 verdes |
| 4 | não compilou: faltavam `checkChange`, `checkCorrection` e `differencesTo` | 81 verdes |
| 5 | não compilou: faltavam `RegistrationChange`, `RegistrationStore.update` e os eventos; mais 6 falhas em `AuditEventValidatorTest` | 98 verdes |
| 6 | não compilou: faltavam `CorrectRegistration`, `ActionReasonStore` e `ActionReasonText`; depois, o teste de falha do banco achou o motivo dentro do erro | todos verdes |
| 7 | não compilou: faltavam `CopiedRegistration`, `RegistrationCopy` e `DataRequestStorageException` | 134 testes, 1 falha de contrato, resolvida no Step 11 |
| 8 | 13 testes: 3 falhas e 1 erro | 163 verdes |

Quando a primeira falha é de compilação, ela prova que o código não existia, não que cada caso falhava pelo próprio motivo.

## Testes ajustados

Nenhum caso foi apagado.

| Teste | Por quê |
|---|---|
| `Migration0026IT`, `0032IT` a `0034IT`, `0036IT` a `0041IT` | contagem de changesets, com os dois novos; em `0041IT`, um teste mudou de nome |
| `MigrationsBackwardCompatIT`, `AnonymizationMigrationIT` | a tabela nova |
| `RouteRegistryTest`, `AccountStandingRoutesIT`, testes e recortes dos dois contratos | cinco rotas novas |
| `AuditEventValidatorTest`, `RegistrationStartupTest`, `PersonDataPortTest`, `AccessSummaryAssemblerTest`, `RequestFakes` | casos novos e construtores novos |
| `RegistrationErasureIT`, `RegistrationErasureOffIT`, `AnonymizationServiceTest`, `AnonymizationRollbackIT` | a exclusão alcança mais coisas; dois testes mudaram de nome |
| `RegistrationCompletionIT` | teste de regressão do defeito da U4 |
| Admin: `route-titles`, `layout`, `AdminDataRequests` | item e rota novos; a cópia |
| Web: `DataRequests`, `screens`, apoio de testes | a cópia; as telas novas |

## Resultados

| Verificação | Resultado |
|---|---|
| API, suíte completa (`mvnw verify`) | 3.600 testes de unidade e 2.537 de integração, 0 falhas; linhas 93,11%; formatação e regras de arquitetura verdes |
| `apps/web`, suíte completa | 2.406 testes, 0 falhas; linhas 95,78%. Na primeira execução, junto com a da API, um teste antigo de `RegistrationForm` passou de 5 s; sozinho e na repetição completa, passou |
| `apps/admin`, suíte completa | 1.005 testes, 0 falhas; linhas 93,71%. O teste de nome com marcação foi ajustado durante a execução e repetido à parte: 32 verdes |
| Tipos, ESLint e Prettier nos dois apps | verdes; no admin, o Prettier também aponta um arquivo de sessão ignorado pelo git, de 11/12, que não é deste trabalho |
| `check:api` nos dois apps | verde |
| Termos proibidos e paridade | verdes, dentro das suítes |
| `apps/web` sem código do admin | `check:bundle` verde em 926 arquivos. O `next build` compilou, mas parou no fim: esta máquina Windows não deixa criar links simbólicos |
| Casos do `verify.sh` | 142 em 36 arquivos antes; 147 em 37 com o spec novo; nenhum perdido |
| Capturas, só a lista | 24 testes |
| Texto do `verify.sh` | `bash -n` sem erro, numa cópia temporária já apagada |

Tempos medidos nos testes, dentro dos limites: lista com 1.000 contas até 1 s, leitura do cadastro até 300 ms, mudança e correção até 500 ms.

## Achados

1. **Defeito da U4, corrigido.** Se o banco falhasse ao gravar o cadastro de quem já tem conta, o erro podia levar dados da pessoa como causa. O mesmo aparecia no motivo novo. As duas gravações agora escondem a mensagem do banco, com teste de regressão.
2. **Foco do teclado na busca do admin** estava sem marca visível na primeira versão da tela; corrigido.

### Corrigidos depois da revisão do código

1. **Mudança desfeita sem querer na tela Conta.** Se o admin corrigisse o nome enquanto a pessoa mudava só o e-mail, salvar de novo devolvia o nome antigo. Agora o campo em que a pessoa não mexeu recebe o valor atual, e o que ela digitou fica. Teste novo em `RegistrationSection.test.tsx`.
2. **Falha passageira do banco ao gravar um pedido** respondia 500 em vez de 503, e a exclusão deixava de reconhecer a espera esgotada por uma trava. O tipo da falha agora é mantido, sem a mensagem do banco. Teste novo em `AccessSummaryRegistrationIT`.

Depois das correções: suíte completa do `apps/web` com 2.407 testes e 220 testes da API ligados à segunda correção, 0 falhas. A suíte completa da API não foi repetida; ela roda na CI.

## Diferenças para os documentos

1. **Ordem do spec.** O desenho diz que `registration-care` roda logo antes de `registration-pending`. O Playwright o põe em segundo, depois de `anonymization`. O spec espera a janela de login ficar livre antes de terminar.
2. **`StrictText` mudou de módulo**, de `identity` para `shared`, porque o admin também o usa.
3. **`RegistrationUnavailable` é uma classe nova** na parte pública de `identity`: `administration` não pode ler a exceção interna.
4. **Regra nova de lint no admin**, só para a tela Usuários: proíbe armazenamento, cookie e console.
5. **O estado "Carregando" da lista** não é fotografado; o Jest o cobre.

## Avaliação de risco

| Risco | O que o controla |
|---|---|
| CPF ou dado pessoal aparecer onde não deve | testes leem respostas, logs, auditoria, erros e tabelas |
| Admin ler dados demais | papel conferido em três camadas; cada consulta deixa no log quem consultou, nunca o termo |
| Exclusão deixar sobra | testes nas duas ordens contra mudança, correção e cópia |
| Voltar a imagem anterior | a migração só acrescenta; o roteiro acha as exclusões feitas nesse meio-tempo |

## Não provado

- **O spec `e2e/registration-care`** (5 casos) foi escrito e listado, mas não rodou: só roda na CI. Dependem dele o uso só pelo teclado no navegador, a largura de 360 px, a política de segurança do app e a busca nos logs.
- **As capturas** ficam para o run único do fim do intent.
- **Os cenários de carga `charts` e `real`** ficam para o SHA final.
- **O `next build` completo** só na CI, em Linux.

## Texto para o `scripts/verify.sh`

As linhas com `+` entram e a linha com `-` sai.

```diff
--- scripts/verify.sh
+++ scripts/verify.sh
@@ -130,6 +130,16 @@
   -Dexec.mainClass=com.memetrade.tools.SmokeWalletTool \
   -Dexec.args="--cpf 2" | tr -d '\r\n')"
 [ "${#SMOKE_PENDING_CPF}" -eq 11 ] || { log "second synthetic CPF generation failed"; exit 1; }
+# 261229-cadastro-usuario U6 (NFR11.4): the CPF of e2e/registration-care, from another seed of the same tool, and what
+# that spec writes in the other fields; no log may have any of them.
+SMOKE_CARE_CPF="$(sh apps/api/mvnw -q -B -ntp -f apps/api/pom.xml exec:java \
+  -Dexec.classpathScope=test \
+  -Dexec.mainClass=com.memetrade.tools.SmokeWalletTool \
+  -Dexec.args="--cpf 3" | tr -d '\r\n')"
+[ "${#SMOKE_CARE_CPF}" -eq 11 ] || { log "third synthetic CPF generation failed"; exit 1; }
+SMOKE_CARE_EMAIL="cuidado@example.test"
+SMOKE_CARE_REASON="Motivo de teste da correcao"
+SMOKE_CARE_TERM="busca-de-teste@example.test"
 SMOKE_REGISTRATION_NAME="Pessoa de Teste do Cadastro"
 export SMOKE_INVITE_EMAIL="convite@example.test"
 
@@ -188,12 +198,16 @@
   SMOKE_REGISTRATION_INVITE_CODE="$SMOKE_REGISTRATION_INVITE_CODE" \
   SMOKE_REGISTRATION_CPF="$SMOKE_REGISTRATION_CPF" \
   SMOKE_PENDING_CPF="$SMOKE_PENDING_CPF" \
+  SMOKE_CARE_CPF="$SMOKE_CARE_CPF" \
+  SMOKE_CARE_EMAIL="$SMOKE_CARE_EMAIL" \
+  SMOKE_CARE_REASON="$SMOKE_CARE_REASON" \
+  SMOKE_CARE_TERM="$SMOKE_CARE_TERM" \
   SMOKE_REGISTRATION_NAME="$SMOKE_REGISTRATION_NAME" \
   SMOKE_INVITE_EMAIL="$SMOKE_INVITE_EMAIL" \
   SOLANA_RPC_URL="http://127.0.0.1:8899" \
   DATABASE_URL="postgres://${POSTGRES_USER}:${POSTGRES_PASSWORD}@127.0.0.1:5432/${POSTGRES_DB:-memetrade}" \
   "${PNPM[@]}" --dir apps/web exec playwright test e2e/u1-walking-skeleton e2e/u2-audit-trail e2e/u4-discovery e2e/u7-ledger-pnl e2e/u5-bots-decision e2e/u8-admin-feedback e2e/u4-admin-width e2e/u9-dashboard e2e/u3-identity-access e2e/legal-documents e2e/csp-radix \
-    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/u3-real-csp e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/site-waitlist e2e/user-registration e2e/registration-pending e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width e2e/zz-admin-default-filter
+    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/u3-real-csp e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/site-waitlist e2e/user-registration e2e/registration-care e2e/registration-pending e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width e2e/zz-admin-default-filter
 
 log "scanning the api, worker and admin logs for full wallet addresses and the feedback text (NFR7.3)"
 SERVICE_LOGS="$("${COMPOSE[@]}" logs --no-color api worker admin txsigner jupiter-stub)"
@@ -217,6 +231,9 @@
   "${SMOKE_REGISTRATION_CPF:0:3}.${SMOKE_REGISTRATION_CPF:3:3}.${SMOKE_REGISTRATION_CPF:6:3}-${SMOKE_REGISTRATION_CPF:9:2}" \
   "$SMOKE_PENDING_CPF" \
   "${SMOKE_PENDING_CPF:0:3}.${SMOKE_PENDING_CPF:3:3}.${SMOKE_PENDING_CPF:6:3}-${SMOKE_PENDING_CPF:9:2}" \
+  "$SMOKE_CARE_CPF" \
+  "${SMOKE_CARE_CPF:0:3}.${SMOKE_CARE_CPF:3:3}.${SMOKE_CARE_CPF:6:3}-${SMOKE_CARE_CPF:9:2}" \
+  "$SMOKE_CARE_EMAIL" "$SMOKE_CARE_REASON" "$SMOKE_CARE_TERM" \
   "Pessoa de Teste" "$SMOKE_INVITE_EMAIL"; do
   if printf '%s\n%s' "$SERVICE_LOGS" "$DATABASE_LOGS" | grep -qF -- "$needle"; then
     log "a value of a test registration appeared in the logs"
```
