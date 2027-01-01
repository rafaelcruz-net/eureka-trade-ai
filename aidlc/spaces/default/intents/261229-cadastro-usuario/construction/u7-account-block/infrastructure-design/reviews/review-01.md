## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2027-01-01
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh` | O texto diz que a pasta nova "roda logo antes de `registration-care`" pela ordem dos caminhos. Não é assim que o Playwright ordena aqui: ele junta os arquivos pelas opções de worker (comentário em `apps/web/e2e/registration-pending/registration-pending.spec.ts:33-40`, commit `1f6aaa2`). `registration-care` usa `trace: 'off'` (linha 35) e roda no primeiro grupo, com `anonymization`, antes dos specs do REAL. Com o trace padrão, a pasta nova roda depois de `real-v2-exits`, longe de `registration-care`. Com `trace: 'off'`, roda antes dos specs do REAL. O desenho também não diz se o spec cria carteira do bot. Se criar (para testar o saque da conta bloqueada) e cair no primeiro grupo, repete a CI vermelha 52985781796: `real-swap` e `real-ops` falham. | Escrever em que grupo o spec roda (opções de trace e, se preciso, opção de worker própria) e corrigir a frase da ordem. Dizer que ele não ativa carteira do bot. Se precisar de uma, fazê-lo rodar por último, como `registration-pending`, e dizer a ordem entre os dois. | New |
| R-02 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh` | O limite de logins é por IP e vale para o app e o admin juntos. A "ajuda que já existe" só protege o próprio spec. Em `apps/web/e2e/site-waitlist/site-waitlist.spec.ts:153-168`, a entrada do admin não espera o limite, e já falhou assim (`code-summary` da U5, run 52985781796). Com o trace padrão, a pasta nova roda logo antes de `site-waitlist` e gasta logins do app e do admin (bloquear e desbloquear). `registration-care` evita isso esperando no fim que os seus logins saiam da janela, e o desenho não pede o mesmo. | Exigir que o spec use `signInWithinLoginLimit` e `adminSignInWithinLoginLimit`, com poucos logins, e que no fim espere a janela ficar livre, como `registration-care`. O tempo de teste precisa cobrir essa espera. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/infrastructure-design/monitoring-design.md > Alerts | A lista de mudanças do runbook não cobre tudo o que passa a ser falso. `docs/runbooks/cadastro-publicacao.md`, seção 3, diz "Com o cadastro desligado, ninguém é barrado, na API e no worker". O item 4 da seção 8 é coberto pelo item 1 da lista. A seção 4 trata "desligue" como suficiente na maioria dos casos, e isso não solta bloqueios. `docs/runbooks/cadastro-local.md` também não é citado. | Acrescentar à lista a correção da frase da seção 3 (o bloqueio vale com o cadastro desligado), a ressalva na seção 4 e uma linha sobre o bloqueio em `cadastro-local.md`. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/infrastructure-design/cicd-pipeline.md > Publicação e volta, item 2 | "Listar as contas bloqueadas" não tem consulta nem modo de rodar. "Acionar o kill switch" para segurar as compras dessas contas não diz o alcance: o kill switch é do REAL. A imagem antiga continua comprando em PAPER para a conta bloqueada, e o desenho não diz se um acionamento global também para as compras REAL de todos os outros. | Pôr no desenho a consulta (só leitura, `account_block`, devolvendo ids internos), rodada como as demais do runbook. Dizer qual kill switch usar, quem ele afeta e que o PAPER continua comprando. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u7-account-block/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh`, marcador dos motivos | `scripts/verify.sh` tem duas buscas. A primeira lê só os logs dos serviços. A segunda lê também os logs do PostgreSQL, onde uma falha de gravação mostraria o motivo (NFR2.2, "falha do banco"). O desenho não diz em qual o marcador entra nem o nome da variável passada ao Playwright. | Dizer que o marcador entra na segunda busca (serviços e banco), com a variável exportada para o Playwright (por exemplo, `SMOKE_BLOCK_REASON`). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Testes, build, Terraform, Docker | não executados (a revisão pediu para não rodar) | Nada foi provado por execução. |
| Conferência por leitura: Terraform e alertas | confirma "sem mudança" | A métrica `memetrade_accounts` já é declarada com a dimensão `state` (`infra/terraform/modules/observability/app-metrics.tf:100-101`), e o estado `blocked` não pede mudança. O alarme `account-standing-unreadable` (`waitlist.tf:106-118`) e a regra `AccountStandingUnreadable` (`infra/observability/waitlist-alerts.yml`) leem o contador sem rótulo e não dependem da chave do cadastro. |
| Conferência por leitura: `ci.yml` e composições | confirma "sem mudança" | A parte não cria variável nem segredo; o passo "Compose config" já tem as chaves atuais. |

### Summary

A infraestrutura, os alarmes e a configuração de fato não mudam. Antes de aprovar, vale olhar o spec novo no `verify.sh`: a ordem em que ele roda está descrita errada, e ele pode quebrar specs de hoje pela carteira do bot ou pelo limite de logins.
