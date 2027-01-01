## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Iteration:** 1
**Date:** 2026-12-31T21:37:43Z
**Verdict Dictated:** no

A base confere com os arquivos reais: as chaves do CPF já chegam à API (Terraform e composições), nenhuma variável nova é precisa, o `ci.yml` não muda e a migração `0042` é a próxima. Há dois pontos que vale resolver antes do plano de código: o remédio descrito para o CPF ilegível não funciona como está, e a busca nos logs do `verify.sh` cobre só o CPF.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/infrastructure-design/monitoring-design.md > Alerts | O remédio "achar a conta pelo log e corrigir o CPF pela tela" não se sustenta. (1) A leitura que falha só soma na métrica (`CpfVault.masked`), e o desenho não põe em nenhum log o id da conta lida na lista, na Conta ou na cópia. (2) A troca de CPF compara só a marca (SD-4): digitar o mesmo CPF certo de uma pessoa cujo valor cifrado foi alterado dá "nada mudou" e não cifra de novo. (3) Se a causa for chave errada (primeiro caso da seção 7 do runbook), corrigir pela tela grava mais CPFs com a chave errada. (4) Com o cadastro desligado, a máscara continua lendo e contando falhas (SD-4), então o passo 2 da seção 7 ("desligue o cadastro") não para o alarme, e a correção responde 404. | Reescrever o caso do runbook: conferir a chave primeiro e nunca corrigir pela tela com a chave em dúvida; dizer que desligar não para o alarme. Decidir como achar a conta (linha de log com o id interno na falha de leitura, ou a máscara inteira na lista) e como regravar o mesmo CPF (a correção cifra de novo quando o guardado não pode ser lido, ou um procedimento à parte). | New |
| R-02 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh` | O texto pronto acrescenta só a busca do CPF. O spec novo muda nome e e-mail, corrige com motivo e busca por termo, mas o `verify.sh` de hoje procura só `SMOKE_INVITE_EMAIL` e "Pessoa de Teste". Um e-mail novo, o motivo ou o termo escritos num log passariam. NFR2.2 aparece como OK na rastreabilidade apoiado só na busca do CPF. | Incluir no texto pronto valores marcadores para o e-mail alterado, o motivo da correção e o termo da busca, passados ao spec e procurados nos logs dos serviços e do banco; o nome alterado mantém o começo "Pessoa de Teste". | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh` | A posição na lista do `verify.sh` não define a ordem: o Playwright roda por caminho, um grupo de fixtures por vez. `registration-care` roda antes de `registration-pending`, mas também antes de `site-waitlist`, dos specs `u1` a `u9`, de `user-registration` e dos `zz-`, com contas e ações de admin novas já no banco. | Escrever a ordem real e exigir que o spec não crie carteira do bot nem deixe estado que os specs seguintes leem (ou usar um grupo próprio que rode no fim). | New |
| R-04 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh` | Não diz como o spec "cria as próprias contas". Por convite, seriam precisos códigos novos no `verify.sh` e em `infra/docker-compose.test.yml`, e as consultas de convite têm limite de 10 por minuto por endereço no ambiente de teste, que os specs seguintes dividem. | Fixar a criação por SQL com carteira gerada no teste (como `registration-pending`), ou listar as mudanças na composição. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/infrastructure-design/cicd-pipeline.md > Publicação e volta | A volta manda "rodar a consulta do runbook" (NFR8.11), mas essa consulta ainda não existe em `docs/runbooks/cadastro-publicacao.md`, e o desenho só lista como mudança do runbook o caso do CPF ilegível. | Listar a consulta e o passo de repetir as exclusões como entrega desta parte no runbook. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u6-registration-care/infrastructure-design/traceability.json > NFR7.6 | O alvo "cicd-pipeline: charts e real no SHA final" não existe: `cicd-pipeline.md` não fala de `charts` nem de `real`. Os runs de carga que o SHA final precisa ficam fora do documento de entrega. | Acrescentar em `cicd-pipeline.md` os runs de carga exigidos no SHA final (`u3`, `charts`, `real`), ou corrigir o alvo. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `aidlc engine sensor-traceability --stage infrastructure-design` | `{"pass":true,"gaps":[],"orphans":[],"missing_from_table":[],"missing_from_upstream_ids":[],"invalid_entries":[],"invalid_targets":[],"findings_count":0}` | Todos os NFR estão listados. A ferramenta não confere se o texto do alvo existe (ver o achado de NFR7.6). |

### Summary

A infraestrutura não muda, e isso confere com o Terraform e as composições. Os riscos estão na operação (CPF ilegível) e na prova de que os dados novos não vão para os logs. Nenhuma suíte, build ou Terraform foi rodado nesta revisão.
