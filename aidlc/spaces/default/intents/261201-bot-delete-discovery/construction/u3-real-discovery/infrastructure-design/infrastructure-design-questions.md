# Infrastructure Design U3 (u3-real-discovery) — Perguntas

Pelo NFR Design, a U3 roda na API, no worker e no app web que já existem. Ela acrescenta:
- uma tabela, a dos aceites;
- uma coluna e um valor de estado no registro do ciclo;
- um método só de leitura no `riskcontrol`.

Ela não cria pool, conexão, fila nem serviço novo.

## Q1. [Implantação] A U3 cria ou muda algum recurso da AWS?

A. Não. A U3 roda nos processos e no banco que já existem.
   - Ela não muda o Terraform nem cria segredo, fila ou serviço.
   - As flags do REAL não mudam: a descoberta no REAL só opera com o REAL ligado, como qualquer bot REAL.
   - Não há configuração nova; o prazo de 1 s da leitura já existe (`memetrade.discovery.selection-read-timeout`).
B. Acrescentar uma flag própria da descoberta no REAL na definição de tarefa.
X. Other (please specify)

[Answer]: A

## Q2. [CI/CD] Como os testes novos entram na esteira?

A. Sem mudar nenhum workflow.
   - Os testes Java (unidade, integração, ArchUnit, migração e as medidas sem portão) entram no `mvnw verify` do job `backend`.
   - O Jest entra no job `frontend`, e o contrato entra no `check:api`.
   - As mudanças do cenário `real` (bot em descoberta, 50 mints bloqueados, grupos e razão 1,2) ficam em `scripts/load/`, que o workflow manual `load-test` já roda.
   - O spec de ponta a ponta da descoberta no REAL cria um bot REAL em descoberta com o aceite, no validador local, e muda a conta do smoke. Por isso vai numa pasta `e2e/zz-real-discovery`, que o responsável acrescenta ao `verify.sh` depois de `zz-bot-deletion`.
B. Esperar o responsável mudar os workflows antes da Code Generation.
X. Other (please specify)

[Answer]: A

## Q3. [Rollback] O que acontece com os bots REAL em descoberta se as imagens voltarem para a versão anterior à U3?

A. Aceitar e documentar no runbook.
   - O rollback do REAL já desliga primeiro o flag do REAL ou aciona o kill switch (`team.md`, Deployment). Com isso, nenhum bot REAL compra durante o rollback.
   - Na versão anterior, um bot REAL em descoberta já ativo continuaria rodando ciclos sem a lista de bloqueio na seleção. A barreira do REAL continuaria recusando a compra de token bloqueado, e a versão anterior não deixa validar um bot novo assim.
   - A migração não é revertida. Com a U3 de volta, os aceites e a lista na seleção valem de novo.
   - O runbook pede pausar os bots REAL em descoberta antes de religar o REAL numa versão anterior.
B. Bloquear o rollback depois do primeiro bot REAL em descoberta em produção.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
