# Infrastructure Design U2 (u2-bot-deletion) — Perguntas

Pelo NFR Design, a U2 roda na API, no worker e no app web que já existem. Ela acrescenta uma tabela (`bot_deletion`) e uma raia no escritor da auditoria limitada, e não cria pool nem conexão nova.

## Q1. [Implantação] A U2 cria ou muda algum recurso da AWS?

A. Não. A U2 roda nos processos e no banco que já existem. Ela não muda o Terraform nem cria segredo, fila ou serviço. A configuração nova (`memetrade.bots.deletion.undo-window`, padrão `PT15S`) tem valor padrão no `application.yml` e não precisa de variável na definição de tarefa.
B. Acrescentar a variável da janela do desfazer na definição de tarefa do Terraform
X. Other (please specify)

[Answer]: A

## Q2. [CI/CD] Como os testes novos entram na esteira?

A. Sem mudar nenhum workflow.
   - Os testes Java (unidade, integração, ArchUnit, raias da auditoria e as medidas sem portão) entram no `mvnw verify` do job `backend`.
   - O Jest entra no job `frontend`, e o contrato entra no `check:api`.
   - As mudanças dos cenários `pnl-by-mode` e `u5` (30% de bots excluídos) ficam em `scripts/load/`, que o workflow manual `load-test` já roda.
   - O spec de ponta a ponta da exclusão muda a conta do smoke, então vai numa pasta `zz-` que o responsável acrescenta ao `verify.sh` depois de `zz-discovery-paper`.
B. Esperar o responsável mudar os workflows antes da Code Generation
X. Other (please specify)

[Answer]: A

## Q3. [Rollback] O que acontece com os bots excluídos se as imagens voltarem para a versão anterior à U2?

A. Aceitar e documentar no runbook.
   - A versão anterior ignora a tabela `bot_deletion`, então os bots marcados reaparecem na lista dela.
   - Nenhum deles opera sozinho: só `DRAFT`, `VALIDATED` e `STOPPED` podem ser excluídos, e nenhum desses estados roda ciclo.
   - A pessoa só veria os bots de volta e poderia ativá-los.
   - A migração não é revertida. Com a U2 de volta, as marcas valem de novo.
   - O ensaio do rollback confere esse comportamento.
B. Bloquear o rollback depois da primeira exclusão em produção
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
