## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-30T05:01:48Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/nfr-requirements/scalability-requirements.md > NFR7.7 | O requisito sobe o agendador da API de 25 para 26, mas só pede conferência nos "testes de configuração da API e das composições". A AWS fixa `SCHEDULER_POOL_SIZE = "25"` em `infra/terraform/main.tf` (ambiente da API, linha 317). Se o mínimo aceito na subida passar a 26 (hoje `MIN_SCHEDULER_POOL = 25`), a API não sobe na AWS. Os testes do Terraform conferem esse valor só no worker e rodam à mão, então a CI fica verde. | Dizer em NFR7.7 que o valor 26 vale em todos os lugares que o fixam (`application.yml`, `docker-compose.yml` e `infra/terraform/main.tf`, além do mínimo da API), com um teste ou conferência que compare o valor do Terraform com o mínimo. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/nfr-requirements/performance-requirements.md > NFR7.1 e NFR7.2 | NFR7.1 pede para lista, emissão e revogação "os mesmos limites" do `AdminReadLatencyIT`, mas esse teste só mede a leitura da lista (20 ao mesmo tempo, p95 até 2 s). Não há limite para emissão nem revogação, o número não está escrito e a massa do teste não tem e-mail. NFR7.2 diz "até 1 s" e "limite folgado" ao mesmo tempo, e não diz quantos dos 10.000 convites têm e-mail a apagar. | Escrever o número (p95 até 2 s na lista). Dar um alvo próprio à emissão e à revogação ou tirá-las do requisito. Em NFR7.2, fixar um único limite e a quantidade de convites a limpar. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/nfr-requirements/observability-requirements.md > Indicadores | A meta "100% dos e-mails vencidos apagados em até 24 horas em 30 dias" não pode ser medida com NFR10.1 a NFR10.4: eles contam rodadas e apagados, não e-mails atrasados. Uma rodada também pode dar certo e pular um convite travado. | Dizer como o indicador se mede (por exemplo, uma consulta ou um valor de e-mails vencidos há mais de 24 horas) ou declarar que a meta é acompanhada só pelo alerta de 3 horas. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/nfr-requirements/observability-requirements.md > Alertas, NFR10.5 | O `ci.yml` roda `promtool check rules` só numa lista fixa de arquivos e não roda `promtool test rules`. Uma regra num arquivo novo não seria conferida na CI, e o teste da regra só roda à mão. O alarme da AWS também pede a métrica publicada no CloudWatch, o que contradiz "Nenhum recurso novo na AWS" em scalability-requirements.md. | Dizer se a regra entra num arquivo já conferido ou se o responsável muda o `ci.yml`, e que o teste da regra roda à mão. Citar o alarme e a métrica publicada como recursos escritos no Terraform, sem `apply`. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/nfr-requirements/traceability.json > NFR6 | NFR6 em requirements.md é "Tentativas limitadas" (limite por IP com `429`). NFR6.1 e NFR6.2 de security-requirements.md tratam do formato do e-mail e do corpo da emissão pela lista, mas a rastreabilidade marca NFR6 como coberto. | Marcar NFR6 como N/A (esta parte não cria rota pública nem limite) e renumerar os dois itens, por exemplo como NFR4.x. | New |

### Summary

Os requisitos são coerentes com o desenho funcional e com o código conferido (coluna já existente, chave da marca exigida mesmo com o cadastro desligado, respostas do admin com `no-store`). O ponto a corrigir antes do código é o tamanho do agendador no Terraform, que impediria a API de subir na AWS; os demais são de precisão e rastreabilidade. Nenhum teste foi executado nesta revisão, que é só de requisitos.
