# Runbook — publicação do cadastro do usuário

> **Nenhum commit com o cadastro vai para a mainnet antes de os três segredos da seção 1 terem valor. Isso vale até para uma implantação feita só para publicar o site.** A API exige uma das chaves mesmo com o cadastro desligado, e uma tarefa que pede um segredo vazio não sobe.

Intent `261229-cadastro-usuario`, Units U3 (`u3-publication-readiness`), U4 (`u4-account-standing`), U6 (`u6-registration-care`) e U7 (`u7-account-block`). Fontes: `nfr-design/security-design.md` (SD-3 a SD-7) e `infrastructure-design/cicd-pipeline.md` da U3, `nfr-design/reliability-design.md` da U4 e `infrastructure-design/monitoring-design.md` da U6. Para a máquina local, veja `cadastro-local.md`.

Quem executa: o fundador, com MFA, que também é o único contato em caso de problema. Nenhum passo foi ensaiado na AWS, porque a conta ainda não existe. Faça o primeiro ensaio antes dos convites.

| Preciso de | Seção |
|---|---|
| Criar, gravar e guardar as chaves | 1 |
| Publicar pela primeira vez | 2 |
| Ligar ou desligar | 3 |
| Voltar atrás | 4 |
| Restaurar uma cópia do banco | 5 |
| Trocar uma chave, ou perdi uma | 6 |
| Entender o alarme `registration-cpf-unreadable` | 7 |
| Entender o alarme `account-standing-unreadable` | 8 |
| Bloquear uma conta, ou saber o que o bloqueio faz | 9 |

O saque continua disponível com o cadastro ligado ou desligado e durante uma volta. Numa restauração ele para junto com a API e volta assim que ela sobe (seção 5).

Os comandos são para o Git Bash. Comece por:

```bash
export MSYS_NO_PATHCONV=1
NAME=eureka-real
```

## 1. As três chaves

| Segredo | Para que serve | Se perder | Troca de 90 dias |
|---|---|---|---|
| `registration-cpf-key` | cifra o CPF | os CPFs guardados não podem mais ser lidos | **nunca** |
| `registration-cpf-hmac-key` | marca que acha um CPF repetido | o mesmo CPF pode abrir duas contas | **nunca** |
| `request-digest-hmac-key` | marca do corpo de um pedido, guardada 24 horas | uma repetição das últimas 24 horas é recusada | sim |

As duas do CPF têm 30 dias para desfazer uma exclusão por engano (`aws secretsmanager restore-secret`). A outra tem 7.

### 1.1 Criar os segredos vazios

```bash
terraform plan -var-file=environments/mainnet.tfvars -out=chaves.plan \
  -target='module.services.aws_secretsmanager_secret.this["request-digest-hmac-key"]' \
  -target='module.services.aws_secretsmanager_secret.cpf_keys'
terraform apply chaves.plan
```

O plano mostra só três segredos novos. Nenhuma tarefa muda. Se a mainnet ainda não existe, não use `-target`: estes segredos entram na lista do primeiro `apply` e recebem valor junto com os outros.

### 1.2 Gerar e gravar

Desligue antes o histórico da área de transferência do Windows (Configurações, Sistema, Área de transferência). Nada abaixo mostra a chave na tela nem a deixa no histórico do terminal.

```bash
# Recusa gravar por cima de um segredo que já tem valor.
vazio() { [ "$(aws secretsmanager describe-secret --secret-id "$NAME/$1" --query 'length(keys(VersionIdsToStages || `{}`))' --output text)" = 0 ]; }
gravar() { aws secretsmanager put-secret-value --secret-id "$NAME/$1" --secret-string "$2" > /dev/null && echo "$1: gravado"; }

# A marca do corpo não precisa de cópia.
if vazio request-digest-hmac-key; then gravar request-digest-hmac-key "$(openssl rand -base64 32)"; else echo "PARE: já tem valor, ou não existe"; fi
```

Repita o bloco abaixo para cada chave do CPF, `registration-cpf-key` e `registration-cpf-hmac-key`:

```bash
S=registration-cpf-key
if vazio "$S"; then
  K=$(openssl rand -base64 32)
  gravar "$S" "$K" && printf %s "$K" | clip.exe
  unset K
else echo "PARE: já tem valor, ou não existe"; fi
```

Com a mensagem `gravado`, a chave está na área de transferência. Cole-a no seu gerenciador de senhas, com o nome do segredo, a data e "versão 1".

### 1.3 Conferir a cópia

Copie a chave **a partir do gerenciador de senhas** e compare os dois resumos. Eles têm de ser iguais:

```bash
powershell.exe -NoProfile -Command Get-Clipboard | tr -d '\r\n' | sha256sum
aws secretsmanager get-secret-value --secret-id "$NAME/$S" --query SecretString --output text | tr -d '\r\n' | sha256sum
printf ' ' | clip.exe
```

Faça isso para as duas chaves antes de seguir. As chaves nunca vão para conversa, print, ticket ou `tfvars`.

## 2. Primeira publicação

A ordem é obrigatória:

1. **Segredos com valor**: a seção 1 inteira.
2. **`terraform apply` completo**, com `registration_enabled = false`. Ele só registra a tarefa nova; a que está no ar continua. O alarme `invite-email-purge-stale` nasce disparado: veja `site-publication.md`, seção 7.
3. **O seu passo com MFA** (`cd-config.md`, seção 4.6): a imagem do TxSigner e a do preparo do banco. Publique a imagem `db-bootstrap` do mesmo SHA, atualize `db_bootstrap_image_tag` e rode `terraform apply` de novo: sem ele, a tarefa continua com a imagem antiga. Uma imagem antiga ignora os passos das seções 4 e 5 e termina com sucesso, sem fazer nada.
4. **`deploy.yml`** com o SHA. Ele roda a migração e põe em serviço a API e os apps, ainda com o cadastro desligado. Só aqui as tarefas passam a receber as chaves.
5. **Política v6 em vigor**, num commit próprio e com outro `deploy.yml`. As condições e a receita estão em `docs/api/u1-legal-documents.md`, "Pôr a v6 em vigor". Entre elas: a resposta do advogado e as Units U4, U5, U6 e U7 prontas, porque são elas que cumprem parte do que o texto promete.
6. **Ligar**, sozinho: seção 3.

A tarefa nova não subiu no passo 4? O ECS mantém a antiga no ar. Veja o motivo:

| Motivo | O que fazer |
|---|---|
| `ResourceInitializationError` com o nome de um segredo | o segredo está vazio: seção 1.2 |
| `… is required`, `… is not valid Base64` ou `… has the wrong size` | o valor gravado está errado. Só regrave se ainda não existe nenhum cadastro |
| duas chaves iguais | gere uma das duas de novo, com a mesma condição |
| `MEMETRADE_REGISTRATION_ENABLED needs the privacy policy …` | a v6 não está valendo: volte a variável para `false` |

## 3. Ligar e desligar

**Só ligue com a U5 em serviço.** Sem as telas dela, quem já tem conta fica barrado sem ter onde completar o cadastro, vender ou sacar.

Os três passos são os mesmos nos dois sentidos:

1. `registration_enabled = true` (ou `false`) no `tfvars` da mainnet.
2. `terraform plan`, leitura do plano e `terraform apply`. Só a tarefa `api-worker` muda. Isso ainda **não** muda nada no ar.
3. `deploy.yml` com o SHA que já está em serviço.

Confira pelo resumo do deploy e abrindo um convite de teste: ligado, a tela pede "Seus dados"; desligado, não pede.

Com o cadastro ligado, um convite sem e-mail deixa de valer. Emita outro.

Desligar não apaga cadastro nem chave, e os prazos continuam correndo.

Com o cadastro ligado, quem tem conta e ainda não o completou não abre as telas do app nem assina compra, e quem foi recusado também não compra: os bots pulam a compra e continuam vendendo. Sacar e ler a carteira do bot continuam sempre. Com o cadastro desligado, só uma conta bloqueada é barrada, na API e no worker: desligar o cadastro não desbloqueia ninguém (seção 9).

## 4. Volta

A volta tem dois passos, nesta ordem:

1. **Desligue** (seção 3) e espere o deploy terminar. Na maioria dos casos basta.
2. **Só se não bastar, volte a imagem**, com `mode=rollback`. Nunca volte a imagem com o cadastro ainda ligado: a imagem antiga não barra ninguém e não entende a recusa "conta com restrição". Uma ordem recusada por esse motivo faz falhar, na imagem antiga, a lista de recusas, a lista de ordens do REAL, o painel ao vivo e a visão do admin daquela conta. Nada se perde, e as telas voltam com a imagem nova. Antes de decidir, conte as contas atingidas (abaixo). O banco e as chaves ficam. Não tire os segredos da tarefa. Se a v6 já valia, uma imagem sem ela volta a pedir o aceite da versão anterior.
   **Se existe conta bloqueada, leia antes "Antes de voltar a imagem com contas bloqueadas", abaixo**: a imagem de antes da U7 não conhece o bloqueio, e essas pessoas voltam a comprar.
3. **Enquanto a imagem antiga estiver no ar, não conclua pedidos de exclusão.** Ela não conhece o cadastro e deixaria os dados da pessoa para trás. Deixe o pedido em andamento, dentro do prazo dele, e conclua com a versão nova.
4. **Se a volta passar de 24 horas**, apague os e-mails dos convites encerrados (abaixo).
5. **Quando a versão nova voltar**, conclua os pedidos que esperaram e confira se alguma exclusão precisa ser repetida (abaixo).

Se um pedido foi concluído pela imagem antiga, a exclusão precisa ser repetida com a versão nova: é a mesma chamada do botão, no mesmo pedido, e ela apaga só o que sobrou (`docs/api/u5-anonymization.md`, "Repetição"). A tela não mostra o botão para uma conta já anonimizada, então hoje isso só se faz por chamada direta à API. Por isso o passo 3 importa.

### Antes de voltar a imagem com contas bloqueadas

Uma imagem de antes da U7 não lê o bloqueio. Enquanto ela estiver no ar, ninguém está bloqueado. Nada é apagado: os bloqueios voltam a valer quando a versão nova subir.

1. Liste as contas bloqueadas. A consulta só lê e devolve identificadores internos, sem o motivo:

   ```sql
   select user_id from account_block order by blocked_at;
   ```

   Rode como a consulta de "A lista de exclusões" (seção 5), com o endereço do banco em serviço. Nenhuma linha: siga com a volta.
2. Se alguma dessas contas não pode comprar durante a volta, acione **os dois** kill switches no admin, o do PAPER e o do REAL. Eles são separados: um só deixa o outro modo livre. Eles param os bots de **todas** as contas, nas compras e nas vendas que os bots decidem. O saque e o encerramento de posições continuam.
3. Volte a imagem.
4. Quando a versão nova subir, confira um dos bloqueios (seção 9) e só então desligue os kill switches. Os bots ficam pausados até cada pessoa retomar.

### Achar as exclusões que precisam ser repetidas

A imagem antiga apaga a conta, mas não conhece os motivos escritos pelo admin, o cadastro dentro das cópias de dados nem o bloqueio. Com a versão nova no ar, rode esta consulta. Ela só lê e devolve o identificador de um pedido por conta, sem nenhum dado da pessoa:

```sql
select min(r.request_id::text) as request_id
from data_subject_request r
join app_user u on u.user_id = r.user_id and u.status = 'ANONYMIZED'
where r.type = 'DELETION'
  and r.status = 'DONE'
  and (exists (select 1 from admin_action_reason a where a.tenant_id = r.tenant_id and a.user_id = r.user_id)
       or exists (select 1 from data_subject_request c
                  where c.tenant_id = r.tenant_id and c.user_id = r.user_id
                    and c.access_summary -> 'registration' is not null)
       or exists (select 1 from user_registration g where g.tenant_id = r.tenant_id and g.user_id = r.user_id)
       or exists (select 1 from registration_refusal f where f.tenant_id = r.tenant_id and f.user_id = r.user_id)
       or exists (select 1 from account_block b where b.tenant_id = r.tenant_id and b.user_id = r.user_id))
group by r.user_id;
```

Rode como a consulta de "A lista de exclusões" (seção 5), com o endereço do banco em serviço. Para cada identificador, repita a exclusão pela chamada direta descrita acima e rode a consulta de novo. O esperado é nenhuma linha. Faça isso também depois de restaurar uma cópia do banco.

### Contar as contas que a imagem antiga não consegue mostrar

Desligar o cadastro não apaga as recusas já gravadas. Esta consulta só lê, e devolve um número:

```sql
select count(distinct tenant_id)
from (select tenant_id from order_rejection where reasons like '%ACCOUNT_RESTRICTED%'
      union all
      select tenant_id from real_risk_evaluation where code = 'ACCOUNT_RESTRICTED'
      union all
      select tenant_id from real_order where failure_code = 'ACCOUNT_RESTRICTED'
      union all
      select tenant_id from real_decision_request where discard_reason = 'ACCOUNT_RESTRICTED') affected;
```

Rode como a consulta de "A lista de exclusões" (seção 5), com o endereço do banco em serviço. Zero: a volta não afeta ninguém. Se não for zero, essas contas ficam com as telas em falha até a imagem nova voltar. O saque continua.

### Apagar os e-mails de convites encerrados

O preparo do banco faz isso quando recebe a variável. Ele apaga o e-mail de convite usado, revogado ou vencido, e mantém o aberto.

```bash
TD=$(terraform output -json founder_task_definition_arns | jq -r '."db-bootstrap"')
NET="awsvpcConfiguration={subnets=[<subrede privada B>],securityGroups=[<grupo da API>],assignPublicIp=DISABLED}"

preparo() {   # $1 nome da variável, $2 valor
  local t
  t=$(aws ecs run-task --cluster "$NAME" --task-definition "$TD" --launch-type FARGATE --network-configuration "$NET" \
    --started-by founder-cadastro --query 'tasks[0].taskArn' --output text \
    --overrides "$(jq -nc --arg n "$1" --arg v "$2" '{containerOverrides:[{name:"db-bootstrap",environment:[{name:$n,value:$v}]}]}')")
  aws ecs wait tasks-stopped --cluster "$NAME" --tasks "$t"
  echo "saída: $(aws ecs describe-tasks --cluster "$NAME" --tasks "$t" --query 'tasks[0].containers[0].exitCode' --output text)"
  aws logs filter-log-events --log-group-name "/ecs/$NAME/bootstrap" --log-stream-names "bootstrap/db-bootstrap/${t##*/}" \
    --filter-pattern '?"BOOTSTRAP_" ?"db-bootstrap:"' --query 'events[].message' --output text
}

preparo BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS true
```

O esperado é saída `0` e a linha `db-bootstrap: e-mails of closed invitations erased: <número>`. O log pode atrasar: sem a linha, espere um minuto e leia de novo. **Se ela não aparecer, a imagem é antiga e nada foi apagado**: refaça o passo 3 da seção 2, com o `apply`.

## 5. Restauração de uma cópia do banco

Uma cópia restaurada traz de volta quem já tinha sido excluído depois dela. Siga o plano de incidentes (`incident-plan.md`, seção 6.3) e encaixe estes passos.

O app fica no ar o tempo todo, porque é nele que as pessoas sacam. Por isso as exclusões são concluídas logo que a API sobe, antes de qualquer outra tarefa.

**Antes de subir a API**, com o banco já restaurado:

1. Levante a lista de exclusões feitas depois do instante da cópia (abaixo).
2. Refaça os pedidos e limpe os convites, com a função `preparo` da seção 4:

   ```bash
   preparo BOOTSTRAP_REOPEN_DELETIONS "<id> <id> <id>"
   preparo BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS true
   ```

   A primeira linha esperada é `db-bootstrap: deletion requests opened: <novos> of <informados> account(s)`. Quem já estava excluído, ou já tinha pedido aberto, é pulado. Se um identificador estiver errado, nada é gravado e a mensagem diz a posição dele. Passe no máximo 150 por vez.

**Assim que a API e o admin subirem:**

3. No admin, em "Pedidos LGPD", conclua toda exclusão aberta das contas da lista pelo botão "Anonimizar conta", inclusive as que voltaram como recebidas ou aguardando conferência: o preparo pula quem já tinha pedido aberto.
4. Rode de novo o `BOOTSTRAP_REOPEN_DELETIONS` com a mesma lista. O esperado é `0 of <informados>`, e nenhuma exclusão da lista pode estar aberta no admin.

Entre a subida e o passo 3, quem tinha sido excluído volta a ter conta por alguns minutos. Se o admin recusar uma exclusão porque a conta tem saldo ou posição no REAL, siga o plano de incidentes: primeiro a conferência com a rede, depois a exclusão.

**O banco antigo também guarda dados de quem saiu.** Apague a instância renomeada e qualquer cópia final dela em até 30 dias da restauração, mesmo que a revisão do incidente continue. A política promete esse prazo, e essas cópias não vencem sozinhas.

### A lista de exclusões

**Do banco original**, que o plano manda guardar com outro nome até o fim da revisão. Ele não tem acesso direto; a consulta roda numa tarefa registrada por você, com o login da aplicação:

```sql
select r.user_id
from data_subject_request r
join app_user u on u.user_id = r.user_id
where r.type = 'DELETION'
  and u.created_at < '<instante da cópia, em UTC>'
  and (r.closed_at >= '<instante da cópia, em UTC>' and u.status = 'ANONYMIZED'
       or r.status = 'IN_PROGRESS')
group by r.user_id;
```

Partindo da tarefa do preparo do banco, troque o ponto de entrada e o endereço:

```bash
SQL=$(cat <arquivo com a consulta>)
OLD=$(aws ecs register-task-definition --query taskDefinition.taskDefinitionArn --output text --cli-input-json "$(
  aws ecs describe-task-definition --task-definition "$TD" --query taskDefinition --output json \
  | jq -c --arg sql "$SQL" --arg host '<endereço do banco original>' '
      .containerDefinitions[0] |= (.entryPoint = ["sh", "-c"]
        | .command = ["PGPASSWORD=\"$DB_PASSWORD\" psql -X -A -t -h \"$POSTGRES_HOST\" -U \"$DB_USER\" -d \"$POSTGRES_DB\" -c \"$CONSULTA\""]
        | .environment |= (map(select(.name != "POSTGRES_HOST")) + [{name: "POSTGRES_HOST", value: $host}, {name: "CONSULTA", value: $sql}]))
      | {family, executionRoleArn, networkMode, containerDefinitions, requiresCompatibilities, cpu, memory, runtimePlatform}')")
```

Rode `$OLD` com `run-task`, na mesma rede, leia o resultado no grupo `/ecs/$NAME/bootstrap` e cancele a revisão com `aws ecs deregister-task-definition --task-definition "$OLD"`. O alarme de tarefa do fundador vai disparar; é esperado.

**Do log da API**, se o banco original não abrir. O log fica 90 dias, e cada exclusão deixa uma linha com o identificador interno da conta:

```bash
aws logs filter-log-events --log-group-name "/ecs/$NAME/api-worker" --filter-pattern '"Account anonymized"' \
  --start-time "$(date -u -d '<instante da cópia, em UTC>' +%s)000" --query 'events[].message' --output text \
  | grep -oE 'userId=[0-9a-f-]{36}' | cut -d= -f2 | sort -u
```

Esta lista pode trazer uma conta criada depois da cópia, que não existe no banco restaurado. O preparo recusa a lista inteira e diz a posição: tire esse identificador e rode de novo.

Uma exclusão feita por uma imagem anterior ao cadastro não traz o `userId`; a linha só tem o `requestId`.

**Se faltar algum pedido.** O log só mostra exclusões concluídas. Um pedido que ainda estava aberto, ou de outro tipo, some com a restauração e só está no banco original. Veja também a caixa de e-mail de privacidade, para os pedidos que chegaram por lá. Se nenhum dos dois ajudar, registre a lacuna na revisão do incidente, com o período.

## 6. Troca ou perda de uma chave

**Trocar uma chave do CPF não tem atalho.** Todo CPF guardado depende dela: é preciso cifrar tudo de novo e recalcular as marcas. Isso pede um plano escrito e ensaiado, que ainda não existe. Até lá, não troque, nem por suspeita de vazamento: desligue o cadastro (seção 3) e trate como incidente.

A `request-digest-hmac-key` pode ser trocada: grave o valor novo e rode o `deploy.yml` com o SHA em serviço.

| Aconteceu | O que fazer |
|---|---|
| Segredo do CPF excluído há menos de 30 dias | `aws secretsmanager restore-secret --secret-id "$NAME/<segredo>"` |
| Segredo excluído de vez | crie-o de novo (1.1) e grave a **sua cópia**, conferida como em 1.3 |
| Valor trocado por engano | seção 7, passo 3 |
| Chave da cifra perdida, sem cópia | os CPFs se perderam, as contas não: as pessoas continuam entrando e sacando. Pedir o CPF de novo exige um plano próprio. Desligue o cadastro |

## 7. Alarme `registration-cpf-unreadable`

Severidade alta. Um CPF guardado não pôde ser lido nos últimos 15 minutos: a chave está errada ou o valor foi alterado no banco. O aviso chega em até 20 minutos e não diz de quem é. Ele pode disparar quando você abre a tela "Usuários", quando a pessoa abre a Conta e quando uma cópia dos dados é feita. Nesses lugares o CPF aparece todo coberto (`***.***.***-**`), e o resto da tela continua.

**Primeiro, descubra se é uma conta ou são muitas.** Cada falha deixa uma linha no log, só com o identificador interno da conta e a versão da chave. Este comando conta as falhas por conta:

```bash
aws logs filter-log-events --log-group-name "/ecs/$NAME/api-worker" --filter-pattern '"A stored CPF cannot be read"' \
  --start-time "$(date -u -d '60 minutes ago' +%s)000" --query 'events[].message' --output text \
  | grep -oE 'accountId=[0-9a-f-]{36}' | sort | uniq -c
```

| O que apareceu | O que é | O que fazer |
|---|---|---|
| Muitas contas | a chave está errada | **não corrija nenhum CPF pela tela.** Siga os passos 1 a 3 abaixo e, com a chave certa, reinicie a API pelo `deploy.yml` |
| Uma conta só, e a chave foi conferida (passo 3) | o valor daquela pessoa foi danificado | passo 4 |

1. **Não troque a chave.** Isso tornaria ilegíveis todos os outros.
2. Se a falha se repetir, desligue o cadastro (seção 3).
3. Veja se alguém gravou outra versão da chave:

   ```bash
   aws secretsmanager list-secret-version-ids --secret-id "$NAME/registration-cpf-key" \
     --query 'Versions[].[VersionId,CreatedDate,join(`,`,VersionStages)]' --output text
   ```

   O esperado é uma versão só, com a data em que você gravou a chave. Se há uma mais nova, compare os resumos com a sua cópia (1.3). Para voltar à certa, e só com o resumo conferido:

   ```bash
   aws secretsmanager update-secret-version-stage --secret-id "$NAME/registration-cpf-key" --version-stage AWSCURRENT \
     --move-to-version-id <versão certa> --remove-from-version-id <versão errada>
   ```

   Depois, `deploy.yml` com o SHA em serviço. Os cadastros feitos com a chave errada continuam ilegíveis e pedem um plano próprio: não apague a versão errada.
4. Chave certa e uma conta só: o valor daquela pessoa foi alterado no banco. Trate como incidente. Depois peça o CPF à pessoa e regrave-o em "Usuários", "Corrigir", com o motivo. Pode ser o mesmo número: como o guardado não pode ser lido, ele é cifrado de novo e a correção fica registrada.

**Desligar o cadastro não para este alarme.** A cópia dos dados continua lendo o CPF para mostrá-lo mascarado. Desligar só evita que novos cadastros sejam gravados com a chave errada.

Sem dado, o alarme não dispara: a API parada é avisada por `metrics-absent-api`. O ambiente local confere a mesma regra, mas não envia avisos.

## 8. Alarme `account-standing-unreadable`

Severidade alta. Em 15 minutos, a API e o worker juntos não conseguiram ler 3 vezes ou mais a situação de uma conta, por erro do banco ou espera longa. Enquanto isso, as telas de uso do app respondem erro 503 e nenhuma compra sai. Sacar, ler a carteira do bot, ver os bots e as posições, parar, vender e recusar uma assinatura não dependem dessa leitura. Há uma exceção: uma compra REAL já assinada e ainda não enviada espera a leitura voltar e, até lá, segura as outras ordens do mesmo bot, inclusive uma venda, e a liquidação.

1. **Veja o banco**: se está no ar, quantas conexões estão em uso e se há outro alarme ao mesmo tempo. Com o banco fora, resolva o banco; o resto volta sozinho.
2. **Veja o erro no log**. Cada falha deixa uma linha, sem dizer a conta:

   ```bash
   aws logs filter-log-events --log-group-name "/ecs/$NAME/api-worker" --filter-pattern '"Account standing could not be read"' \
     --start-time "$(date -u -d '30 minutes ago' +%s)000" --query 'events[].message' --output text
   ```

   | `sqlState` | O que quer dizer |
   |---|---|
   | `55P03` | a conta ficou travada tempo demais: há uma transação parada |
   | começa com `08` ou `57` | o banco está fora do ar ou reiniciando |
   | `none` | faltou conexão livre na API ou no worker |

3. **Conta travada por muito tempo**: procure no banco a transação parada. Uma exclusão de conta trava a conta por instantes; minutos não são normais.
4. **Não passou?** Continue no banco. **Desligar o cadastro não resolve**: a situação da conta é lida também com ele desligado, por causa do bloqueio (seção 9), e as telas e as compras dependem dessa leitura. Este alarme vale com o cadastro ligado e desligado.

Uma conta excluída ou que não existe é recusada e não conta como falha. Sem dado, o alarme não dispara: um processo parado é avisado por `metrics-absent-api` ou `metrics-absent-worker`.

## 9. Bloqueio de uma conta

O bloqueio é feito no admin, em "Usuários", "Bloquear", com um motivo. Ele vale com o cadastro ligado ou desligado. Uma conta de administrador não pode ser bloqueada.

| A pessoa bloqueada | |
|---|---|
| Não pode | criar bot, iniciar ou retomar bot, comprar, assinar compra; os bots dela também não compram |
| Continua podendo | entrar, sacar, ver a carteira do bot, os bots e as posições, parar bot, vender, encerrar posições e abrir pedidos sobre os dados |
| Continua sozinho | as saídas automáticas e as vendas dos bots |
| Vê | "Sua conta está bloqueada" e o contato do suporte, nunca o motivo |

**O motivo é de uso interno.** Ele fica só no banco e não aparece em nenhuma tela, nem para você. Não escreva CPF nem outro dado pessoal.

**Não bloqueie nem desbloqueie durante uma implantação.** API e worker trocam de versão em momentos diferentes, e o lado antigo ainda compra para a conta. Espere o deploy terminar; se o bloqueio foi feito no meio, confira-o depois.

### Conferir se vale

O bloqueio vale para o próximo pedido da pessoa e para a próxima decisão dos bots. Não é preciso reiniciar nada.

1. Em "Usuários", a conta aparece como "Bloqueada".
2. Se a resposta foi "Não foi possível salvar. Nada mudou.", tente de novo: a conta estava em uso naquele instante.
3. Uma ordem de compra que já tinha sido enviada à rede não volta. O bloqueio espera o envio em andamento e barra o próximo.

### Desbloquear

Em "Usuários", "Desbloquear", com um motivo. A conta volta à situação em que estava: se o cadastro está pendente, continua pendente. Todos os bots que estavam ativos ficam **pausados**, no PAPER e no REAL, até a pessoa retomar cada um. Desligar um kill switch ou virar o dia não os retoma. Avise a pessoa.

Antes de voltar uma imagem, veja a seção 4.
