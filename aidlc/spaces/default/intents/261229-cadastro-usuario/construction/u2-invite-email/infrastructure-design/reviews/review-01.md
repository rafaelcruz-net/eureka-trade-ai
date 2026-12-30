## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-30T05:08:40Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/infrastructure-design/cicd-pipeline.md > Publicação e volta | Falta a ordem da primeira implantação na AWS. A imagem nova exige `SCHEDULER_POOL_SIZE` de pelo menos 26, e a definição de tarefa em serviço tem 25: o `terraform apply` precisa vir antes do `deploy.yml`, ou a API não sobe. O risco está citado em `infrastructure-specification.md`, mas a proteção indicada (o teste que lê os três arquivos) só confere o repositório, não o que está em serviço. Esse mesmo `apply` cria o alarme já disparado. O `docs/runbooks/site-publication.md` ("Alarme e implantação do app") diz que a janela do `deploy.yml` fica vermelha com qualquer alarme e manda tratar um alarme do app como defeito até prova em contrário. O desenho só acrescenta a esse runbook "a linha com a ação". | Escrever a ordem: `apply` com 26 e o alarme, depois `deploy.yml` com a imagem nova. Prever no runbook que `invite-email-purge-stale` nasce disparado, incluí-lo na tabela de "Alarme e implantação do app" (o primeiro deploy vermelho não é defeito; rodar de novo quando voltar a OK) e ajustar a contagem "os sete acima". | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/infrastructure-design/cicd-pipeline.md > Publicação e volta | "A volta é da imagem" não diz o que acontece com os alertas. A imagem anterior não publica `invite_email_purge_runs_total`, mas o alarme da AWS (dado ausente conta como falha) e a regra local (métrica ausente com a API no ar) continuam. Os dois ficam disparados durante toda a volta, e o run de volta do `deploy.yml` termina vermelho. | Registrar na volta que esse alarme disparado é esperado enquanto a imagem anterior estiver em serviço, e pôr isso no runbook. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/infrastructure-design/infrastructure-specification.md > Configuração | "O runbook local avisa" não diz qual arquivo, e nenhuma lista de mudanças inclui um runbook local. O `.env.example` também fica fora, e o comentário dele diz "25 to 32 [25]": quem segue o comentário grava 25 no `.env`, e a API não sobe. | Nomear o runbook (por exemplo, `docs/runbooks/cadastro-local.md`) e incluir o comentário do `.env.example` nos arquivos que passam para 26. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/infrastructure-design/monitoring-design.md > Alerts | A frase "o alarme da AWS nasce disparado e volta ao normal depois da primeira rodada" é otimista. O runbook do alarme da lista de espera diz que ele só volta a OK depois da primeira limpeza que o agente vê, cerca de 1 hora depois; a rodada de 30 s após a subida em geral não é vista, porque o contador vira diferença entre duas leituras. | Escrever que a volta a OK leva cerca de 1 hora depois de a imagem nova subir. | New |

### Summary

As afirmações conferidas no repositório batem: o mínimo atual do agendador é 25 (faixa até 32, então a imagem anterior aceita 26), o `ci` só roda `promtool check rules`, há quatro regras e quatro alarmes da lista de espera, o `u8-admin-feedback` emite convite sem e-mail e precisa mudar, e o alarme novo não quebra o conjunto exato de `waitlist_api.tftest.hcl`. O ponto que o responsável deve pesar antes de publicar é a ordem entre o `apply` e o `deploy.yml`, com o alarme que nasce disparado. Nenhum teste nem ferramenta foi executado nesta revisão, que é só de leitura.
