# Especificação da infraestrutura: U3 `u3-publication-readiness`

Fontes: `security-design.md`, `functional-spec.md` da U1 e da U2, `components.md`, `contract-summary.md` C11 e C12 e `infrastructure-design-questions.md`.

Esta parte não tem `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md` nem `logical-components.md`: ela não cria serviço, e o desenho todo está em `security-design.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | os contêineres de hoje | só mudam os segredos e uma variável |
| Rede | nada novo | nenhuma rota |
| Armazenamento | nenhuma migração | as tabelas vêm da U1, U6 e U7 |
| Ambientes | nada é publicado | o Terraform é escrito e testado sem conta |
| IaC | três segredos, uma variável, um alarme e quatro métricas | SD-3, SD-5, SD-7 |

### Terraform

| Arquivo | Mudança |
|---|---|
| `modules/services/secrets.tf` | `request-digest-hmac-key` na lista de hoje; `registration-cpf-key` e `registration-cpf-hmac-key` num recurso à parte, com 30 dias para desfazer. O cabeçalho e a descrição das duas dizem que elas ficam fora da troca de 90 dias |
| `modules/services/outputs.tf` | as duas chaves do CPF entram na lista de segredos que o fundador preenche |
| `modules/services/api-worker.tf` | os três na lista do contêiner `api`: `MEMETRADE_REGISTRATION_CPF_KEY`, `MEMETRADE_REGISTRATION_CPF_HMAC_KEY`, `MEMETRADE_REQUEST_DIGEST_HMAC_KEY` |
| `modules/services/iam.tf` | leitura dos três no papel `api-worker` |
| `main.tf` | variável `registration_enabled`, falsa por padrão, e `MEMETRADE_REGISTRATION_ENABLED` no bloco comum da API e do worker |
| `environments/mainnet.tfvars.example` | a variável, desligada, com o aviso da ordem |
| `modules/observability/waitlist.tf` | alarme `registration-cpf-unreadable` |
| `modules/observability/app-metrics.tf` | três métricas do cadastro, a das contas da U4 e da U7 e o alarme nas listas |
| `tests/services_secrets.tftest.hcl` | um endereço por segredo; os três na lista de saída; os três só na API e só no papel dela; os três nomes proibidos como variável comum; prazos de 30 e 7 dias |
| `tests/` | casos da variável nos dois contêineres e do alarme |

O `apply` só registra a tarefa; quem a põe em serviço é o `deploy.yml`. Os nomes das variáveis são os que o `application.yml` lê hoje, e um teste compara os dois.

### Preparo do banco

`infra/postgres/bootstrap/bootstrap.sh` ganha os dois passos opcionais de SD-6, com o login da aplicação. O Dockerfile não muda. O fundador publica a imagem nova, atualiza `db_bootstrap_image_tag` e passa a variável só naquela execução (`run-task`, com MFA).

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| Secrets Manager | guardar as três chaves | sem valor no Terraform, chave de cifra da AWS | US$ 0,40 por segredo ao mês |
| CloudWatch | alarme e contagens | um alarme; uma série de falha, uma de concluídos por caminho e uma de recusados por motivo | cerca de US$ 3 por mês |
| ECS | injetar as chaves | só no contêiner `api` | segredo sem valor impede a tarefa nova, e a antiga fica |

O total fica perto de US$ 5 por mês, dentro do teto de US$ 400.

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Chaves do CPF | U3 cria, U1 usa | U4, U5, U6 | só pela peça da cifra, na API |
| Chave da marca | U3 cria, U1 usa | U2, U4, U6, U7 | só por `RequestDigest` |
| Catálogo de prazos | módulo `privacy` | U6 e U7, que criam os dados das linhas 27 e 28 | cada uma apaga na exclusão |
| Runbook do cadastro | U3 | todas | acréscimos por Unit |

## Segurança da mudança

O papel de execução da API e do worker passa a ler três segredos. A avaliação de risco está em `security-design.md`. Nenhuma porta, rede ou outra permissão muda. Volta: tirar os segredos da lista do contêiner só depois de voltar à versão da API anterior ao cadastro; os segredos não são apagados.
