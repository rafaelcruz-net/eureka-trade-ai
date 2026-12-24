# Infraestrutura: U5 `u5-site-infra`

Fontes: `security-design.md` (SD-1 a SD-8) e os apontamentos da revisão dele, `components.md` (SiteSecurityPolicy), `contract-summary.md` (C8) e o Terraform de hoje. A Unit é `packaging`: não existem `functional-spec.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md` nem `logical-components.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | nenhuma; arquivos estáticos | o site não tem servidor |
| Entrega | CloudFront na frente de um bucket privado | C-01 e C-02 |
| Rede | fora da VPC; o formulário chama a API pelo balanceador de hoje | nenhuma porta nova |
| Armazenamento | um bucket S3, com versões por 90 dias | volta e engano |
| Ambiente | só `mainnet`, em `us-east-1` | conta única; o certificado do CloudFront só vale nessa região |
| IaC | módulo novo `infra/terraform/modules/site`, chamado pela raiz | TS-1 |
| Aplicação | só o fundador, com MFA; nada é aplicado nesta Unit | `team.md` |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| S3 `<nome>-site-<conta>` | arquivos | bloqueio público, SSE-S3, versões, HTTPS obrigatório | recebe `404.txt` do Terraform |
| CloudFront | cdn | página inicial `index.html`; `GET` e `HEAD`; HTTP/2 e 3; IPv6; todos os pontos; `403` e `404` viram `404` | sem registro de acesso |
| Origin Access Control | acesso ao bucket | assinatura sempre | |
| Política de cabeçalhos | segurança | SD-1 e SD-2 | nome fixo, lida pela publicação |
| Função `redirect.js` | hosts | todo host fora do domínio raiz recebe `301` | arquivo próprio, testado com `node:test` |
| ACM | certificado | domínio raiz e `www`, por DNS | |
| Route 53 | dns | `A` e `AAAA` do domínio raiz e do `www`; registros de validação | zona recebida por variável |
| Papel IAM de publicação | credencial | SD-3 | |
| Alarme de erro do CloudFront | saúde | `monitoring-design.md` | |

**Barra final.** Não há o que tratar: o site tem uma página só, e qualquer outro caminho é `404`, como no servidor local.

**Certificado e DNS.** Os registros de validação têm chaves fixas, o domínio raiz e o `www`, e só o conteúdo vem do certificado. Assim o plano conhece as chaves antes de existir certificado. Os testes que leem valores calculados pela AWS usam `command = apply` com o provedor simulado, como os testes de entrega e de KMS já fazem.

## Variáveis da raiz

| Variável | Padrão | Regra |
|---|---|---|
| `site_domain` | vazio | domínio raiz, sem `https://` e sem `www` |
| `site_hosted_zone_id` | vazio | vem junto com o domínio |
| `site_csp_path` | vazio | caminho do `csp.json` do build; vem junto com o domínio |
| `site_dns_enabled` | `true` | `false` tira só os registros do domínio raiz e do `www` |
| `waitlist_enabled` | `false` | `true` só com o site configurado |

Com `site_domain` vazio, o módulo do site não existe. Domínio, zona e caminho vêm todos ou nenhum. O site é recusado fora de `mainnet` e de `us-east-1`.

## Mudanças no que já existe

| Onde | Mudança | Quando vale |
|---|---|---|
| `modules/network` | saída com as faixas das duas sub-redes públicas | sempre |
| `main.tf`, API | `TRUSTED_PROXIES` com essas faixas | sempre |
| `main.tf`, API | `SITE_ORIGIN` | com o site |
| `main.tf`, API | `MEMETRADE_WAITLIST_ENABLED` | sempre; `false` por padrão |
| `modules/observability` | quatro alarmes e três métricas na lista permitida | sempre |
| `main.tf` e `mainnet.tfvars.example` | orçamento de US$ 400 e as variáveis do site | sempre |
| `tests/` | dois testes de hoje corrigidos | sempre |

Os dois testes já falham sem esta mudança, na versão 1.9.8. O `close_requests_flag` lê nomes que a raiz não declara. O `observability_metrics` compara uma lista com outra de tipo diferente. A infraestrutura que eles conferem está certa; a correção não muda o que cada caso confere, e o NFR10.1 pede os dois verdes.

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| `csp.json` | U1 | U5 | só leitura, pelo caminho |
| API e balanceador | intents anteriores | formulário do site | CORS só da origem do site |
| Provedor OIDC do GitHub | `modules/delivery` | papel do site | saída que já existe |
| Tópico de alarmes | raiz | alarmes novos | o mesmo tópico |

## Custo mensal

Estimativa com preço de tabela de `us-east-1` e o volume do beta. O fundador confere na calculadora da AWS antes do `apply`.

| Item | US$ |
|---|---|
| Zona do Route 53 | 0,50 |
| S3, menos de 1 GB | 0,05 |
| CloudFront, função e invalidações, dentro da faixa gratuita | 0,00 |
| Certificado | 0,00 |
| 9 séries de métrica | 2,70 |
| 5 alarmes | 0,50 |
| **Total** | **3,75** |

Fica abaixo do teto de US$ 5. Somado à previsão de US$ 339 a 348 da conta, dá até cerca de US$ 352, abaixo de US$ 400.

## Segurança e risco

| Mudança | Risco | Controle |
|---|---|---|
| Papel IAM novo | alcançar o app | SD-3: permissões por recurso e recusa explícita |
| `TRUSTED_PROXIES` | aceitar endereço forjado | só a rede do balanceador; grupo de segurança de hoje |
| Conteúdo público | página trocada | bucket privado, publicação aprovada, CSP só pelo fundador |

## Desligar o site

1. `waitlist_enabled = false` e `apply`.
2. `site_dns_enabled = false` e `apply`. O domínio deixa de responder; os arquivos continuam.
3. Só se for definitivo: esvaziar o bucket, com as versões, retirar as variáveis do site e aplicar.

O bucket nunca é apagado com arquivos dentro.
