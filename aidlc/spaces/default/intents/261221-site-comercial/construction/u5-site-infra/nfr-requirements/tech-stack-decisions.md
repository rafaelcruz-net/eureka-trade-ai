# Decisões de tecnologia: U5 `u5-site-infra`

Fontes: `technology-stack.md`, `requirements.md` FR7.1 a FR7.3, NFR1 e NFR11, `contract-summary.md` C8, `team.md` ("Site comercial e publicação") e o código de `infra/terraform/`. O S3, o CloudFront e o Terraform já estavam decididos (C-01, C-02).

## TS-1. O site é um módulo do Terraform que já existe, desligado por padrão

- **Contexto**: o site precisa do tópico de alarmes, do provedor OIDC e da rede da conta, e a API precisa do domínio do site. Os testes ficam em `infra/terraform/tests/` (AC7.1.1).
- **Decisão**: módulo novo `modules/site`, chamado pela raiz de hoje e criado só quando as variáveis do site são preenchidas.
- **Consequências**: um só estado e um só conjunto de testes. Enquanto o site está desligado, nenhum recurso dele é criado; o endereço real do visitante e os alarmes do pedido valem mesmo assim, porque são da API. Depois de ligado, aplicar a raiz exige o `csp.json` do build, e o fundador lê no mesmo plano as mudanças do app e do site.
- **Alternativas rejeitadas**: raiz separada, como a da organização, que isola melhor uma falha, mas pede outro estado e copia à mão valores entre os dois; bucket e distribuição criados no console, sem teste nem histórico.

## TS-2. A CSP entra pelo arquivo do build

- **Contexto**: C8 manda ler o `csp.json`, e a CSP não pode ser copiada à mão.
- **Decisão**: o caminho do arquivo é uma variável. O Terraform lê o campo `policy` e o confere (NFR1.2). O workflow de publicação não altera a CSP.
- **Consequências**: a CSP só muda com `apply` do fundador. Isso é raro, porque o script do tema tem texto fixo e a origem da API é estável. O papel de publicação só lê a política de cabeçalhos, para comparar (NFR1.3).
- **Alternativas rejeitadas**: o workflow atualizar a política de cabeçalhos a cada publicação, o que daria à credencial da CI o poder de afrouxar a CSP; pôr a CSP numa `<meta>` da página, que não aceita `frame-ancestors`.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Leitura do bucket | Origin Access Control do CloudFront | forma atual; dispensa bucket público |
| Criptografia do bucket | SSE-S3 | arquivos públicos; uma chave própria só somaria custo |
| `www` e barra final | função do CloudFront na própria distribuição | dispensa segundo bucket e segunda distribuição |
| Certificado | ACM em `us-east-1`, validado por DNS, para o domínio raiz e o `www` | exigência do CloudFront; mesma região da conta |
| DNS | registros no Route 53, em zona recebida por variável | o domínio raiz só aponta para o CloudFront com registro de alias |
| Firewall de aplicação | nenhum | página estática; o balanceador também não tem no piloto |
| Terraform | 1.9.8 em contêiner, provedor `hashicorp/aws ~> 5.81` | versões que o repositório já usa |
| Checkov | imagem `bridgecrew/checkov:3`, com a pasta só para leitura | mesma execução dos intents anteriores |
| Testes | `terraform test` com o provedor simulado | sem credencial nem conta |
| Smoke | script de Node sem pacote, com teste `node:test` | mesmo padrão de `scripts/` |
| Publicação | `aws` CLI do executor do GitHub e ação de credencial da AWS fixada por SHA | sem ferramenta nova |

## O que muda fora desta Unit

O `WorkflowsTest` só aceita `id-token: write` no job `deploy` do `deploy.yml`. O workflow de publicação do site precisa da mesma permissão para usar OIDC, então o teste terá de aceitar também esse arquivo e o job de publicação dele, pelos nomes exatos, e recusar a permissão no job do build (NFR1.9). Como é uma regra de integridade da CI, a mudança vai ao fundador no plano de código.
