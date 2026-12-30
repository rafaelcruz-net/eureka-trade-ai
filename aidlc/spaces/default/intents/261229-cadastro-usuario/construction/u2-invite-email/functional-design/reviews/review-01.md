## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-30T04:57:54Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/functional-design/rules.md > BR6.1 | A regra pede um alerta quando a limpeza passa 3 horas sem rodada certa, mas não diz onde ele existe. O alerta equivalente da lista de espera (`WaitlistPurgeStale`) existe em dois lugares: a regra local em `infra/observability/` e o alarme do CloudWatch em `infra/terraform/modules/observability/`. O "Onde muda" da U2 não inclui nenhum dos dois, e a U3 só tem o alarme de falha ao decifrar o CPF. Sem dono, o alarme na AWS pode não ser feito, e o e-mail passaria das 24 horas sem ninguém ser avisado. | Dizer em BR6.1 se o alerta é local, do CloudWatch ou os dois, e qual parte faz cada um. Se a U2 fizer, registrar que ela toca `infra/observability/` (e o Terraform, se for o caso); se o CloudWatch ficar para a U3, escrever isso na lista de entregas da U3. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/functional-design/rules.md > BR4.1, BR3.3 e BR5.3 | Na repetição de uma emissão, a resposta guardada diz `PENDING`, e o e-mail é lido do convite no momento. Se o convite já foi usado, revogado ou venceu, a tela recebe "aberto e sem e-mail". Pela BR5.3, ela mostraria "NÃO VALE MAIS, sem e-mail: emita outro", o que levaria o fundador a emitir um convite a mais. | Dizer que a repetição devolve também a situação atual do convite junto com o e-mail, ou que a tela lê a lista de novo depois de uma resposta repetida. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/functional-design/functional-spec.md > Estados do e-mail no convite (tabela "Na lista") e rules.md > BR5.3 | Um convite emitido com o cadastro desligado, ou antes desta entrega, nunca teve e-mail. Depois de ligar, a lista diria "apagado após o uso" ou "apagado" para ele, o que afirma uma coisa que não aconteceu. A API não distingue "apagado" de "nunca teve". | Escolher um texto que valha para os dois casos (por exemplo, "sem e-mail") ou registrar que o texto "apagado" é aceito também para convite que nunca teve e-mail. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/functional-design/functional-spec.md > F1 passo 1 | O fluxo supõe que a lista já informou se o cadastro está ligado. Hoje o botão "Emitir convite" aparece mesmo com a lista carregando ou com erro (`InvitesPage.tsx`). O desenho não diz se o diálogo abre com ou sem o campo de e-mail nesse caso. | Dizer qual é o diálogo quando a informação ainda não chegou (por exemplo, sem o campo, que a recusa 422 faz aparecer, conforme a BR5.2, ou com o botão desativado até a lista responder). | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/functional-design/rules.md > BR6 Entrega | A U2 muda a tela 17 e o diálogo da tela 16 e, pelo `unit-of-work.md`, toca `apps/web/e2e-captures`. Nenhuma regra nem fluxo fala das capturas. | Acrescentar à BR6 que a lista com a coluna do e-mail e o diálogo de emissão entram na suíte de capturas, com e-mail inventado em `example.test`. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/functional-design/entities.md > Invite, constraints | "Só um convite aberto pode ter e-mail" contradiz a linha seguinte (o vencido guarda o e-mail por até 24 horas). A frase também pode ser lida como "apenas um convite aberto", o que contradiz a BR1.3. | Reescrever, por exemplo: "O e-mail só é mostrado em convite aberto; usado e revogado não o guardam; vencido o guarda até a limpeza." | New |

### Summary

O desenho bate com os requisitos, os contratos e o código de hoje: o limite do vencimento, a recusa de campo a mais, o e-mail fora da resposta guardada, o apagamento no uso e a transação da lista de espera conferem. As corridas principais (dois pedidos sobre o mesmo item da lista, limpeza contra uso ou revogação) estão cobertas. O ponto que o responsável deve pesar antes de aprovar é quem faz o alerta da limpeza, em especial na AWS.
