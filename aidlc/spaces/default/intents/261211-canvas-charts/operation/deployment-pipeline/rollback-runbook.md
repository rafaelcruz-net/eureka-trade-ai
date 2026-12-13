# Runbook de rollback — intent `261211-canvas-charts`

Base: `construction/ci-pipeline/ci-config.md` e `quality-gates.md`, `verification/phase-check-construction.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` das Units U1 a U3, os changesets `apps/api/src/main/resources/db/changelog/changes/0035-pnl-snapshot.sql` e `0036-hourly-token-price.sql`, `infra/postgres/bootstrap/10-roles.sql` e `bootstrap.sh`, `infra/terraform/modules/services/one-off.tf`, o código das limpezas (`PaperPnlHistoryPass`, `JdbcPnlSnapshotStore`, `HourlyPricePass`, `JdbcHourlyPriceStore`, `HourlyPriceRules`), o `rollback-runbook.md` do intent `261113-trading-real-bot`, `cd-config.md` e `deployment-strategy.md` deste estágio e `deployment-pipeline-questions.md` (Q1 A, Q3 A e o resumo confirmado de novo em 2026-12-13).

Este runbook acrescenta ao runbook geral do intent `261113-trading-real-bot` só o que é deste intent. Em produção, nenhuma migração é revertida: só as imagens voltam, e `pnl_snapshot` e `hourly_token_price` ficam no banco.

## Ordem do rollback

1. **REAL primeiro, se ele estiver envolvido.** Este intent não toca o REAL. O `deploy.yml` exige `real_off_confirmed=true` em todo rollback: com o REAL ainda desligado na mainnet, basta confirmar que as flags do REAL estão desligadas. Com o REAL ligado para alguém, vale o passo 1 do runbook geral: kill switch REAL, e o saque continua disponível o tempo todo.
2. **Anotar a data e a hora UTC do rollback.** Elas abrem o prazo de 30 dias da imagem antiga (seção "Prazo de 30 dias").
3. **Imagens.** Voltar a imagem da API e do `worker`, do web e do admin para o alvo escolhido, sem migração:

   ```bash
   gh workflow run deploy.yml --ref main -f sha=<SHA_ANTERIOR> -f mode=rollback -f real_off_confirmed=true
   ```

   O TxSigner não mudou neste intent, então o passo 4, A2, do runbook geral só é preciso se o alvo for anterior a uma mudança do TxSigner.
4. **Smoke e observação.** O rollback só termina com o smoke verde e a janela de 10 minutos sem alarme.

## Alvo do rollback: sem piso (Q1 A)

Qualquer imagem anterior continua sendo alvo, em qualquer momento, inclusive depois que a mainnet gravou retratos e preços horários. O motivo:

- a imagem antiga não lê `pnl_snapshot` nem `hourly_token_price`, e as tabelas não têm chave estrangeira que a trave;
- a imagem antiga aceita os pools do `worker` de hoje (32 e 40, dentro de 31 a 33 e 39 a 48);
- a anonimização e a exclusão de conta continuam iguais: os retratos levam só os identificadores internos (`tenant_id`, `user_id`), nunca carteira nem nome, e a linha `PAPER_HISTORY` do catálogo de retenção é `KEEP_UNLINKED`.

O alvo usual é o SHA da revisão listada em "Revisions before this run" no resumo do run da implantação que falhou. Na primeira publicação deste intent, o alvo é qualquer SHA verde anterior já em serviço; o último SHA verde (`ci` e `security`) antes do código do intent é o `c4b3d80`.

## Efeitos de voltar para uma imagem anterior a este intent

| # | Efeito | O que fazer |
|---|---|---|
| 1 | As horas em que a imagem antiga fica em serviço viram, **para sempre**, lacuna `NOT_RECORDED` no gráfico do P&L PAPER. A passada só grava a hora que acabou de fechar e nunca recupera uma hora passada | nada a corrigir; uma lacuna de mais de 6 horas seguidas recomeça a contagem dos 7 dias dos convites (`deployment-strategy.md`, Q3 A) |
| 1 | No preço horário, a primeira passada depois de reimplantar o SHA do intent recupera até 23 horas a partir das amostras de 5 min ainda guardadas. Uma hora mais antiga que isso fica como lacuna `unknown` no gráfico de preço | nada a corrigir |
| 2 | A limpeza de 31 dias dos retratos e a de 7 dias da tabela horária **param**, porque só a imagem do intent as roda | ao reimplantar o SHA do intent, as duas passadas voltam a limpar sozinhas, em lotes de 10 000 |
| 3 | Por causa do efeito 2, a imagem antiga fica em serviço **no máximo 30 dias**. Passado esse prazo, o fundador apaga por SQL, com MFA, os retratos com mais de 31 dias e os pontos horários com mais de 7 | seção "Prazo de 30 dias e limpeza por SQL" |

As colunas "24h" e "Tendência" do scanner (U2) não guardam nada novo. Elas somem com a imagem antiga e voltam com a reimplantação, sem efeito no banco.

## Prazo de 30 dias e limpeza por SQL

O prazo existe para cumprir o que o catálogo declara sob `PAPER_HISTORY`: cada retrato sai 31 dias depois da sua hora. Os pontos horários são dado de mercado, sem dado pessoal e fora do catálogo; eles entram no mesmo SQL para a tabela não crescer além do previsto.

**Regra:** a imagem antiga fica em serviço no máximo 30 dias depois da data anotada no passo 2. O caminho normal é corrigir o defeito e reimplantar um SHA com este intent antes do prazo. Se isso não for possível, o fundador roda o SQL abaixo no 30.º dia e repete uma vez por dia enquanto a imagem antiga continuar.

### Quem roda e com que login

- **Quem:** só o fundador, da máquina dele, com o perfil de administração da conta `mainnet` e MFA. O papel de implantação do GitHub não consegue: ele não passa o papel de execução das famílias do bootstrap (SP-01).
- **Login do banco:** `memetrade_app`, o login da aplicação. Ele **tem** `DELETE` nas duas tabelas: o privilégio padrão do `db-bootstrap` dá `SELECT`, `INSERT`, `UPDATE` e `DELETE` em toda tabela nova (`10-roles.sql`, seção 5), e os changesets `0035-pnl-snapshot-privileges` e `0036-hourly-token-price-privileges` tiram só `UPDATE`, `TRUNCATE`, `REFERENCES` e `TRIGGER`. É o mesmo login e o mesmo privilégio que as limpezas das passadas usam. Não se usa o login mestre do RDS nem o dono do esquema (`memetrade_owner`, só do `db-migrate`). O login de retenção (`memetrade_retention`) não tem nenhum privilégio nessas tabelas.
- **Como:** uma tarefa avulsa no ECS, feita a partir da revisão do Terraform da família `<NAME_PREFIX>-db-bootstrap`, que já tem o `psql`, o pacote de CAs do RDS e o segredo da senha de `memetrade_app`. A revisão temporária troca o ponto de entrada pelo `psql`, fica só com esse segredo (sem o login mestre) e é desregistrada no fim.

### SQL

Apaga em lotes de 10 000, uma transação por lote, com o mesmo corte das passadas (`hour_start` menor que agora menos 31 dias ou menos 7 dias). Mostra antes e depois quantas linhas passaram do prazo; depois, as duas contagens devem dar 0.

```sql
SET lock_timeout = '1s';
SELECT 'pnl_snapshot' AS table_name, count(*) AS expired, min(hour_start) AS oldest
  FROM pnl_snapshot WHERE hour_start < now() - interval '31 days';
SELECT 'hourly_token_price' AS table_name, count(*) AS expired, min(hour_start) AS oldest
  FROM hourly_token_price WHERE hour_start < now() - interval '7 days';
DO $$
DECLARE
    n integer;
BEGIN
    LOOP
        DELETE FROM pnl_snapshot WHERE ctid IN (
            SELECT ctid FROM pnl_snapshot WHERE hour_start < now() - interval '31 days' LIMIT 10000);
        GET DIAGNOSTICS n = ROW_COUNT;
        RAISE NOTICE 'pnl_snapshot: % rows deleted', n;
        COMMIT;
        EXIT WHEN n < 10000;
    END LOOP;
    LOOP
        DELETE FROM hourly_token_price WHERE ctid IN (
            SELECT ctid FROM hourly_token_price WHERE hour_start < now() - interval '7 days' LIMIT 10000);
        GET DIAGNOSTICS n = ROW_COUNT;
        RAISE NOTICE 'hourly_token_price: % rows deleted', n;
        COMMIT;
        EXIT WHEN n < 10000;
    END LOOP;
END
$$;
SELECT 'pnl_snapshot' AS table_name, count(*) AS expired
  FROM pnl_snapshot WHERE hour_start < now() - interval '31 days';
SELECT 'hourly_token_price' AS table_name, count(*) AS expired
  FROM hourly_token_price WHERE hour_start < now() - interval '7 days';
```

O `COMMIT` dentro do `DO` funciona porque o `psql -f` roda cada instrução fora de bloco de transação. Com a imagem antiga em serviço, ninguém grava nessas tabelas, então o `lock_timeout` só protege contra uma surpresa. Se ele estourar, o `psql` sai com erro (`ON_ERROR_STOP`) e basta rodar de novo: o que já foi apagado ficou apagado.

### Comandos

```bash
export AWS_PROFILE=<perfil de administração com MFA>   # a definir
TF=infra/terraform
NAME=$(terraform -chdir="$TF" output -json github_environment_variables | jq -r .NAME_PREFIX)
SUBNET_B=$(terraform -chdir="$TF" output -json github_environment_variables | jq -r .SUBNET_PRIVATE_B)
APP_SG=$(terraform -chdir="$TF" output -json github_environment_variables | jq -r .APP_SECURITY_GROUP)
BASE=$(terraform -chdir="$TF" output -json founder_task_definition_arns | jq -r '."db-bootstrap"')
SQL=$(cat retention.sql)   # o SQL acima, salvo num arquivo local

# 1. Revisão temporária: psql como memetrade_app, com TLS verificado, só com o segredo da senha da aplicação.
aws ecs describe-task-definition --task-definition "$BASE" --query taskDefinition --output json \
  | jq --arg fam "${NAME}-retention-sql" --arg sql "$SQL" '
      .containerDefinitions[0] |= (
          .entryPoint = ["sh", "-c"]
        | .command = ["export PGPASSWORD=\"$DB_PASSWORD\" PGSSLMODE=verify-full PGSSLROOTCERT=/bootstrap/rds/global-bundle.pem; printf \"%s\\n\" \"$RETENTION_SQL\" | psql -X -v ON_ERROR_STOP=1 -h \"$POSTGRES_HOST\" -p \"$POSTGRES_PORT\" -U \"$DB_USER\" -d \"$POSTGRES_DB\" -f -"]
        | .secrets = [.secrets[] | select(.name == "DB_PASSWORD")]
        | .environment += [{name: "RETENTION_SQL", value: $sql}])
      | .family = $fam
      | {family, executionRoleArn, networkMode, containerDefinitions, requiresCompatibilities, cpu, memory, runtimePlatform}
      | with_entries(select(.value != null))' > /tmp/td-retention-sql.json
TD=$(aws ecs register-task-definition --cli-input-json file:///tmp/td-retention-sql.json \
  --query taskDefinition.taskDefinitionArn --output text)

# 2. Rodar na subrede B com o grupo da API e do worker, como as famílias da aplicação.
TASK=$(aws ecs run-task --cluster "$NAME" --task-definition "$TD" --launch-type FARGATE --count 1 \
  --network-configuration "awsvpcConfiguration={subnets=[$SUBNET_B],securityGroups=[$APP_SG],assignPublicIp=DISABLED}" \
  --started-by retention-sql-founder --query 'tasks[0].taskArn' --output text)
aws ecs wait tasks-stopped --cluster "$NAME" --tasks "$TASK"
aws ecs describe-tasks --cluster "$NAME" --tasks "$TASK" --query 'tasks[0].containers[0].exitCode'   # esperado: 0

# 3. Ler o resultado no grupo de log do bootstrap (/ecs/<NAME_PREFIX>/bootstrap) e desregistrar a revisão.
aws ecs deregister-task-definition --task-definition "$TD" > /dev/null
```

O registro de uma família nova e o `run-task` ficam no CloudTrail com a sessão MFA do fundador. A execução entra no registro do incidente, com a data, as contagens de antes e de depois e o motivo de a imagem antiga ainda estar em serviço.

## Ensaio

Sem devnet, o ensaio deste runbook acontece na janela da mainnet antes dos convites, com o REAL desligado e sem dado de convidado (team.md, Rollback). Ele deixa uma lacuna de uma ou duas horas no P&L da conta do fundador, e essa lacuna não recomeça a contagem dos 7 dias.

1. Com um SHA anterior ao intent em serviço (por exemplo, o `c4b3d80`) e um bot PAPER na conta do fundador, implantar o SHA do intent (`cd-config.md`).
2. Esperar o primeiro ponto do P&L no painel e as horas recuperadas no gráfico de preço.
3. Anotar a hora UTC e voltar para o SHA anterior (`mode=rollback`).
4. Confirmar o smoke e a janela, e conferir que o painel e o scanner da imagem antiga funcionam, sem gráfico e sem as colunas novas.
5. Depois de pelo menos uma hora inteira, implantar de novo o SHA do intent.
6. Conferir: no 1D do P&L, a hora ou as horas da imagem antiga aparecem como lacuna `NOT_RECORDED`, nunca como zero; o gráfico de preço não tem lacuna nova nessas horas, porque a passada as recuperou; `charts_pass_runs_total{result="failed"}` não cresceu.
7. Registrar o ensaio (horários, SHAs e as conferências) no registro de implantação.

Se nenhum SHA anterior estiver em serviço antes do passo 1 (primeira publicação), o ensaio começa implantando o `c4b3d80`, que exige a etiqueta `c4b3d80` no digest do TxSigner (`cd-config.md`).

## Escalonamento e contato

O fundador é o único on-call e decide o rollback (team.md, "Quando implantar"; runbook geral, seção 9). Contato: o responsável do projeto, revisor obrigatório do Environment `mainnet` (`rafaelcruz-net` no GitHub). Os contatos externos (suporte AWS, provedores de RPC, CoinGecko) são os da seção 9 do runbook geral.

| Severidade | Exemplos deste intent | Primeira ação | Tempo para agir |
|---|---|---|---|
| P2 | implantação vermelha depois da troca; rotas de série com 5xx ou 503 acima do normal; passada falhando em toda rodada; API fora do ar | este runbook: rollback das imagens | assim que visto |
| P3 | uma passada que falha uma vez e volta na rodada seguinte; lacuna `unknown` de preço numa hora sem amostra; implantação vermelha antes de qualquer troca | investigar no horário normal, sem rollback | no mesmo dia |
| — | imagem antiga perto dos 30 dias em serviço | reimplantar um SHA com o intent ou rodar o SQL deste runbook | até o 30.º dia |

Se o rollback não estabilizar em 30 minutos, a ordem do runbook geral vale: kill switch REAL acionado, se o REAL estiver ligado para alguém, PAPER pausado pelo kill switch geral do admin, e investigação. Todo P1 e P2 tem revisão pós-incidente com linha do tempo, causa e prevenção (regra da fase Operation).

## Assumptions & Open Questions

- [assumption] O `infra/terraform/` de `main` ainda não põe `PGSSLMODE` e `PGSSLROOTCERT` na família `db-bootstrap`, embora o `261201-mainnet-beta-launch` os previsse na definição de tarefa. Por isso a revisão temporária os define no próprio comando. O caminho do pacote de CAs (`/bootstrap/rds/global-bundle.pem`) vem do `infra/postgres/bootstrap/Dockerfile`.
- [assumption] Os comandos da limpeza por SQL não foram executados: nenhum ambiente na nuvem existe ainda (team.md, Deployment). O primeiro uso real, se houver, é numa emergência, depois de 30 dias de imagem antiga. O ensaio da janela não inclui o SQL, porque o ensaio não chega a 30 dias. Se o fundador quiser prová-lo antes, ele pode rodar o SQL na janela, quando as contagens de "expired" dão 0 e nada é apagado.
- Os contatos da seção 9 do runbook geral continuam "a definir" e são do fundador.
