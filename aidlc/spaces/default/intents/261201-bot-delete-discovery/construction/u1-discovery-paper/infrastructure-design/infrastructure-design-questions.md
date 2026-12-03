# Infrastructure Design U1 (u1-discovery-paper) — Perguntas

Estas perguntas fecham a infraestrutura da U1, conferida no código e na IaC atuais:

- **Processos:** a U1 roda nos processos que já existem, a API e o worker, na mesma tarefa ECS `api_worker` (1 vCPU, 3 GB).
- **Banco:** o banco `app` é um RDS PostgreSQL 17 `db.t4g.micro` com 20 GB `gp3`, sem crescimento automático de disco (`infra/terraform/modules/data/main.tf`).
- **Disco no CloudWatch:** o painel mostra `FreeStorageSpace`, mas não existe alarme dessa métrica.
- **Ritmo do ciclo:** o ciclo do bot roda a cada 5 minutos (`SLOT` em `CycleRunner`), e não a cada 1 minuto, como a estimativa de NFR4.10 supôs.
- **Ambiente da fatia:** a fatia do esqueleto da U1 é só local (`team.md`, Walking Skeleton): nenhum ambiente na nuvem participa.
- **Workflows:** só o responsável altera os arquivos de `.github/workflows/`.

Respostas preenchidas com a opção recomendada, pela instrução permanente do responsável do projeto de seguir as recomendações; a confirmação do resumo continua com ele.

## Q1. [Implantação] A U1 cria ou muda algum recurso da AWS?

A. Não. A U1 roda nos processos e no banco que já existem (API e worker na tarefa `api_worker`, banco `app`). Ela não muda o Terraform nem cria segredo, fila, cache ou serviço novo. Os jobs novos do worker (refresher, gauge e expurgo) entram no agendador atual. A implantação na mainnet segue o `deploy.yml`, com os portões da `team.md`, quando o responsável decidir; a fatia do esqueleto é provada só no ambiente local.
B. Criar uma tarefa ECS separada para os jobs da descoberta
X. Other (please specify)

[Answer]: A

## Q2. [Armazenamento] O banco de 20 GB aguenta o registro de ciclo e o modelo resolvido?

A. Sim, sem mudar o disco. Com o ciclo a cada 5 minutos, o teto do beta é 20 pessoas × 10 bots × 288 ciclos por dia × 30 dias, ou cerca de 1,73 milhão de registros. Com até 1 KB por registro e os índices, isso dá menos de 3 GB, e o `market_token_resolved` com 10.000 tokens fica abaixo de 10 MB. O Build and Test mede o tamanho real de 100.000 registros e grava o número no relatório. O Observability Setup deste intent acrescenta o alarme `FreeStorageSpace < 4 GB` nos dois bancos. O crescimento automático do disco fica fora desta Unit.
B. Ligar já o crescimento automático do disco (`max_allocated_storage`) até 50 GB
X. Other (please specify)

[Answer]: A

## Q3. [CI/CD] Como os testes novos entram na esteira, se só o responsável altera os workflows?

A. Sem mudar nenhum workflow. Os testes Java novos (unidade, integração, ArchUnit e as medidas sem portão) entram no `mvnw verify` do job `backend`. Os testes do Jest entram no job `frontend`. O contrato entra no `check:api` dos jobs `frontend` e `contract`. O spec de ponta a ponta `zz-discovery-paper` fica pronto no repositório, e o responsável o acrescenta ao `verify.sh` depois de `zz-paper-real-unico` (`team.md`). As mudanças do cenário `u5` ficam em `scripts/load/`, que o workflow manual `load-test` já roda. Ficam como pendências do responsável: incluir `discovery-alerts.yml` no `promtool check rules` do `ci.yml` e rodar `promtool test rules` na CI.
B. Esperar o responsável mudar os workflows antes da Code Generation
X. Other (please specify)

[Answer]: A

## Q4. [Rollback] Como se volta atrás se a U1 der problema depois de implantada?

A. Voltando só as imagens da API e do worker, sem reverter migração, como a `team.md` manda.
   - As migrações da U1 só acrescentam: tabelas novas, a coluna `bot.active_since`, a coluna `market_observation.recorded_at` com valor padrão e o `kind` dentro do jsonb da seleção. A versão anterior roda com o esquema novo: ignora as tabelas e colunas novas e lê a seleção como hoje.
   - Os bots criados em descoberta ficam sem tokens na versão anterior. Para ela, uma seleção vazia não compra nada (`TokenSelectionResolver`), o que é falha segura.
   - A descoberta não ganha flag, porque é do PAPER e as flags da `team.md` são do REAL.
   - O ensaio do rollback entra no runbook antes da implantação.
B. Pôr a descoberta atrás de uma flag nova
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- A U1 não cria nem muda recurso da AWS: roda na API e no worker da tarefa `api_worker` e no banco `app`, sem mudar o Terraform, e a fatia do esqueleto é provada só no ambiente local (Q1)
- O disco de 20 GB aguenta: com o ciclo a cada 5 minutos, são cerca de 1,73 milhão de registros em 30 dias, menos de 3 GB com os índices; o Build and Test mede o tamanho real, e o Observability Setup acrescenta o alarme `FreeStorageSpace < 4 GB` (Q2)
- Nenhum workflow muda: os testes novos entram nos jobs atuais, o spec `zz-discovery-paper` fica pronto para o responsável pôr no `verify.sh`, e incluir as regras de alerta na CI fica como pendência dele (Q3)
- Rollback só pelas imagens: as migrações só acrescentam, a versão anterior ignora o campo `kind`, e um bot em descoberta não compra nada nela; a descoberta não ganha flag (Q4)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
