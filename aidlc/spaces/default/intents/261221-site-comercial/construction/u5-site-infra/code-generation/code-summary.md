# Resumo da geração de código: U5 `u5-site-infra`

A infraestrutura do site está escrita e testada, sem tocar na AWS. O site e o pedido de convite continuam desligados até você preencher as variáveis.

- **Commit de partida:** `567a7b0`.
- **Pronto na máquina local:** todos os testes desta Unit, verdes.
- **Falta provar:** o comportamento real da AWS. Ele só aparece no `apply` e no smoke da primeira publicação.
- **Com você:** aplicar os dois textos prontos e seguir `docs/runbooks/site-publication.md`.

## O que mudou

| Onde | O quê |
|---|---|
| `infra/terraform/modules/site/` | módulo novo: bucket, CloudFront, CSP, cabeçalhos, redirecionamento, certificado, DNS, papel de publicação e alarme de erro |
| `infra/terraform/main.tf` | variáveis do site, `TRUSTED_PROXIES`, `SITE_ORIGIN`, `MEMETRADE_WAITLIST_ENABLED`, orçamento de US$ 400 e as saídas para o GitHub |
| `infra/terraform/modules/network/main.tf` | saída com as faixas das duas sub-redes públicas |
| `infra/terraform/modules/observability/` | quatro alarmes do pedido de convite e três métricas na lista permitida |
| `infra/terraform/environments/mainnet.tfvars.example` | orçamento de US$ 400 e as variáveis do site |
| `infra/terraform/tests/` | três arquivos novos, seis `csp.json` de teste e um teste antigo corrigido |
| `scripts/site/` | smoke, com os testes dele e os do redirecionamento |
| `WorkflowsTest.java`, `WaitlistAlarmParityTest.java` | exceção do job `publish`; paridade dos alarmes |
| `docs/runbooks/site-publication.md`, `apps/site/README.md` | runbook novo; condições de publicação atualizadas |
| `textos-prontos/`, nesta pasta | `site-publish.yml` e a linha do `ci.yml` |

Nada mudou em `apps/web`, `apps/admin`, no código de `apps/site`, no código de produção da API, em `.github/workflows/`, no `verify.sh` nem nos Dockerfiles.

## Decisões

- **O plano recusa uma CSP errada.** Ele monta a política esperada e compara com a do `csp.json`, caractere por caractere.
- **Política de cache própria no CloudFront.** Não estava no desenho como recurso separado. É ela que faz valer o `Cache-Control` de cada arquivo.
- **Mapas de variáveis dos serviços em `locals`.** O teste `close_requests_flag` já lia esses nomes, que a raiz não declarava. Os valores antigos não mudaram.
- **O `csp.json` pode sair do próprio run.** Você roda o workflow, baixa a saída do `build`, aplica o Terraform e só então aprova o `publish`.
- **O smoke usa o script de `main`,** não o do commit publicado. Assim uma volta é conferida pela versão atual.
- **Sem cache de pacotes no `build` da publicação.** O que vai ao ar vem só do lockfile.

## Resultados

| Conferência | Comando | Resultado |
|---|---|---|
| Testes do Terraform | `terraform test`, versão 1.9.8, em contêiner | 49 verdes, 0 falhas, nos 11 arquivos |
| Os mesmos, na partida | idem | 16 verdes, 2 falhas, 1 pulado, em 8 arquivos |
| Formato e validação | `terraform fmt -check -recursive` e `terraform validate` | verdes |
| Checkov | `checkov -d infra/terraform --framework terraform` | 577 aprovadas, 0 falhas, 90 exceções; eram 541, 0 e 80 |
| Smoke e redirecionamento | `node --test scripts/site/*.test.mjs` | 17 verdes (11 e 6) |
| Com os cenários de carga, como no texto do `ci` | `node --test` nas duas pastas | 191 verdes |
| `WorkflowsTest` | `./mvnw test -Dtest=WorkflowsTest` | 20 verdes, 4 deles novos |
| Paridade dos alarmes | `./mvnw test -Dtest=*AlarmParityTest` | 30 verdes, 3 deles novos |
| Formatação do backend | `./mvnw spotless:check` | verde |
| Formatação do site | Prettier em `apps/site` | verde |
| Workflow pronto | `actionlint` 1.7.7 e as regras do `WorkflowsTest` | sem apontamento |

Os passos do job `publish` também rodaram localmente, com a saída real do build e um `aws` de imitação: a publicação certa passou e oito entradas erradas pararam antes do envio.

Os testes novos do Terraform são 14 do módulo, 11 de recusa e 5 da API e dos alarmes.

## Testes ajustados

| Teste | Mudança | Motivo |
|---|---|---|
| `observability_metrics.tftest.hcl` | três comparações passaram a usar `tolist([...])` | comparava tipos diferentes e falhava desde antes; os valores conferidos são os mesmos |
| `WorkflowsTest` | aceita `id-token: write` no job `publish` do `site-publish.yml` | exceção aprovada no plano; quatro casos novos recusam o resto |

Nenhum caso foi apagado nem afrouxado. O `close_requests_flag.tftest.hcl` voltou a passar sem mudar.

## Exceções do Checkov

São dez, todas em `modules/site/main.tf`, com o motivo na linha.

| Regra | Recurso | Motivo |
|---|---|---|
| CKV_AWS_18 | bucket | registro de acesso teria o IP do visitante |
| CKV_AWS_86 | CloudFront | registro de acesso teria o IP do visitante |
| CKV_AWS_144 | bucket | réplica em outra região; orçamento, e o site é refeito pelo build |
| CKV_AWS_145 | bucket | arquivos públicos; a cifra do S3 basta |
| CKV2_AWS_62 | bucket | ninguém consumiria os avisos de mudança |
| CKV_AWS_259 | cabeçalhos | HSTS sem subdomínios nem `preload`, por decisão |
| CKV_AWS_68 | CloudFront | sem WAF, risco aceito |
| CKV2_AWS_47 | CloudFront | sem WAF, e o site não tem servidor |
| CKV_AWS_310 | CloudFront | uma região só |
| CKV_AWS_374 | CloudFront | público aberto, sem restrição por país |

## Não executado

| O quê | Motivo |
|---|---|
| `plan` e `apply` contra a conta | proibido nesta Unit |
| `403` virar `404`, certificado, DNS e a função no CloudFront de verdade | o provedor é simulado; o smoke da primeira publicação confere |
| `site-publish.yml` no GitHub | só existe como texto pronto |
| Suíte completa da API e `verify.sh` | a prova é o `ci` do commit |

## Diferenças em relação ao plano

- Há mais testes do que o estimado em quase todos os grupos; nenhum caso previsto ficou de fora.
- As recusas da CSP são testadas direto no módulo do site, e não pela raiz.
- A conta de custo não mudou: US$ 3,75 por mês, com teto de US$ 5. Confira na calculadora da AWS antes do primeiro `apply`.

## Atenção na primeira publicação

O `apply` só registra a configuração nova da API. Ela entra em serviço quando você roda o `deploy.yml` com o SHA que já está no ar.

O alarme da limpeza dispara entre esse `apply` e a primeira limpeza vista, até 1 hora depois do deploy. A janela de observação desse deploy pode terminar vermelha só por isso. O runbook diz como tratar.

## Correções pedidas depois da revisão

A revisão aprovou o código com cinco apontamentos (`reviews/review-01.md`). Você pediu para corrigir os cinco antes do commit.

| Apontamento | Correção |
|---|---|
| R-01, cache depois de uma adulteração | runbook, seção 5, "Conteúdo adulterado": publicar de novo, limpar todo o cache e só então religar o DNS |
| R-02, redirecionamento do `www` sem teste | teste novo em `site.tftest.hcl`; ele falha se a função mudar de evento ou perder o domínio |
| R-03, alarmes novos e a implantação do app | runbook, seção 7, "Alarme e implantação do app", e aviso no `README.md` do site |
| R-04, run à espera trava a volta | runbook, seção 5, passo 1: cancelar o run parado |
| R-05, comandos do runbook | `uuidgen` trocado por um comando do Node, e o id do run explicado |

Nenhum recurso do Terraform mudou.

## Correção depois do primeiro run da CI

No commit `2caa1c0`, o job `backend` falhou em `ComposeFilesTest.onlyTheTestOverlayTurnsOnTheRequestForAnInvite`. O teste, da U1, proibia qualquer menção a `WAITLIST_ENABLED` em `infra/terraform/main.tf`, e a U5 criou essa chave de propósito (NFR5.2). Ele agora confere que o valor vem só da variável `waitlist_enabled` e que ela é `false` por padrão e no arquivo de exemplo. Nenhum caso foi apagado.
