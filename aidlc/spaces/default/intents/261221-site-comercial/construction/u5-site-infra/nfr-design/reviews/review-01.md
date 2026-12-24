## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-24T03:07:58Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/nfr-design/security-design.md > SD-4 e SD-5 | O desenho não diz de onde o workflow de publicação tira os valores que usa. O `build` roda sem Environment (NFR1.9), mas o gerador para sem `SITE_API_ORIGIN` e `SITE_APP_ORIGIN` (`apps/site/scripts/settings.ts`). O `smoke` também não tem Environment e precisa do domínio e da origem da API. O `publish` precisa do papel, do bucket, da distribuição e do id da política de cabeçalhos, e o desenho não lista nenhuma saída do Terraform para isso (o mapa `github_environment_variables` de `infra/terraform/main.tf` não os tem). Faltam ainda o nome do metadado com o SHA, que o `publish` grava e o `smoke` lê, e a permissão de leitura que o `build` precisa para conferir `ci` e `security` (o topo dos workflows só dá `contents: read`). Um `SITE_APP_ORIGIN` errado passa em todas as conferências, porque só a origem da API entra na CSP, e a página publicada leva "Entrar" e a política para outro endereço. | Acrescentar a SD-4 uma tabela com cada valor, o job que o lê e a sua fonte (variável do repositório, variável do Environment ou entrada do disparo); listar as saídas novas do Terraform; fixar o nome do metadado do SHA e as permissões de cada job; e dizer como a origem do app é conferida (por exemplo, o `smoke` confere o link "Entrar"). | New |
| R-02 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/nfr-design/security-design.md > SD-2 | SD-2 não diz como `/` entrega a página: não há objeto padrão (`index.html`) na distribuição. Sem ele, `/` pede a listagem do bucket, o S3 responde `403` e a troca de erro devolve `404`. `tech-stack-decisions.md` também atribui à função "`www` e barra final", e a função de SD-2 só trata o host. | Declarar `default_root_object = index.html`, com teste, e dizer o que a função faz com a barra final, ou registrar que não há o que fazer porque o site tem uma página só. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/nfr-design/security-design.md > Custo e volta | A volta em dois passos ("tirar o DNS e, depois, os recursos") não cabe no desenho das variáveis: SD-6 diz que domínio, zona e caminho do `csp.json` vêm todos ou nenhum, e não há chave que tire só o DNS. Tirar as variáveis destrói tudo de uma vez e falha no bucket com arquivos, deixando o estado pela metade. | Criar uma variável que desligue só os registros de DNS, ou descrever o procedimento real (ordem, esvaziar o bucket com as versões, aplicar) no runbook. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/nfr-design/security-design.md > SD-8 | SD-8 promete testes de DNS e certificado com o provedor simulado, mas não diz como. Com o Terraform 1.9.8, `domain_validation_options` é calculado e o simulado não o conhece no plano; um `for_each` sobre ele tende a falhar no teste, e `override_during` só existe em versões mais novas. Não executei esse caso. | Fixar no desenho que os registros de validação têm chaves estáticas (domínio raiz e `www`), e dizer quais testes usam `command = apply`, como os testes de entrega e de KMS já fazem. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/nfr-design/security-design.md > SD-4, Risco que fica | O `WorkflowsTest` vai aceitar `id-token: write` pelo nome exato do arquivo e do job, mas o desenho só diz "arquivo do site" e não dá o nome do arquivo nem onde fica o texto pronto. | Informar o nome do workflow (por exemplo, `site-publish.yml`), o caminho do texto pronto e o caminho do runbook. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `aidlc engine sensor-traceability --stage nfr-design` | `pass: true`, `findings_count: 0` (sem lacunas, órfãos nem alvos inválidos) | Os 27 requisitos têm alvo no desenho. A conferência não diz se o alvo basta. |

Conferido à mão, sem achado: a política de `buildPolicy` (`apps/site/scripts/csp.ts`) bate com o C8 e o formato do hash de SD-1; a lista da `Permissions-Policy` existe em `site-server.ts`; o `ClientIpResolver` aceita faixas e lê da direita para a esquerda; a política da organização libera CloudFront e Route 53; o provedor OIDC já tem saída em `modules/delivery`; os quatro alertas e os rótulos `outcome` e `result` existem no código, e a limpeza roda de hora em hora só na API; há cinco testes de paridade de alarmes, como o desenho diz.

### Summary

As escolhas de segurança se sustentam contra o código e não achei falha que impeça a implementação. O ponto que pede decisão é a origem dos valores do workflow de publicação (R-01): sem ela, o texto pronto terá de ser adivinhado.
