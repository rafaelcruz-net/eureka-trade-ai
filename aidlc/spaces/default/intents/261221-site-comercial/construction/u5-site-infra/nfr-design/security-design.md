# Desenho de segurança: U5 `u5-site-infra`

Fontes: `security-requirements.md` (NFR1.1 a NFR11.3), `tech-stack-decisions.md` (TS-1 e TS-2), `contract-summary.md` (C1 e C8), o código de `infra/terraform/`, `apps/site/scripts/` e `infra/observability/waitlist-alerts.yml`. A Unit é `packaging`. Por isso não existem `functional-spec.md`, `performance-requirements.md`, `scalability-requirements.md`, `reliability-requirements.md` nem `observability-requirements.md`; o que se aplica desses temas está em SD-2, SD-4 e SD-7.

## Visão geral

```mermaid
flowchart LR
    V[Visitante] -->|HTTPS| CF[CloudFront]
    CF -->|"só a distribuição lê"| S3[(Bucket privado)]
    V -->|"POST do formulário"| ALB[Balanceador] --> API[API]
    GH[Workflow de publicação] -->|"papel do site, OIDC"| S3
    GH -->|"invalidação, leitura da CSP"| CF
    F[Fundador com MFA] -->|"apply: CSP, DNS, papéis"| CF
```

Em texto: o visitante só fala com o CloudFront e com a API. O bucket só responde ao CloudFront. O workflow publica arquivos, mas só o fundador muda a CSP, o DNS e os papéis.

## SD-1. A CSP vem do build e é conferida no plano

O módulo lê o `csp.json` pelo caminho recebido, monta a política do C8 e só segue se tudo bater:

- cada hash casa por inteiro com `^sha256-[A-Za-z0-9+/]{43}=$`, que é o formato do C8 com o tamanho exato de um SHA-256. Um hash com espaço ou aspa não passa, e por isso não consegue levar uma origem escondida (achado R-09 da revisão dos requisitos);
- `apiOrigin` é `https://` mais o domínio da API da conta;
- `policy` é igual, caractere por caractere, à política montada.

O cabeçalho usa o valor do arquivo já conferido. A lista de diretivas passa a existir em dois lugares, `csp.ts` e o Terraform. É de propósito: se o build mudar a forma da política, o plano para até alguém rever.

**Alternativa rejeitada**: procurar só termos proibidos no texto. Deixaria passar uma diretiva ausente.

## SD-2. Uma distribuição, um comportamento

| Ponto | Desenho |
|---|---|
| Origem | bucket privado, lido por Origin Access Control com assinatura sempre ligada |
| Política do bucket | `s3:GetObject` só para o serviço do CloudFront com o ARN desta distribuição; recusa de tudo que não for HTTPS |
| Bucket | bloqueio público completo, SSE-S3, versões guardadas por 90 dias |
| Métodos | `GET` e `HEAD` |
| HTTP | redirecionado para HTTPS; TLS 1.2 ou mais novo (`TLSv1.2_2021`) |
| Cache | respeita o `Cache-Control` do arquivo; compressão ligada |
| Alcance | todos os pontos do CloudFront, porque a classe barata deixa a América do Sul de fora |
| Registros de acesso | nenhum, nem no CloudFront nem no bucket (NFR3.1) |

Uma política de cabeçalhos única leva a CSP, `nosniff`, `no-referrer`, a `Permissions-Policy` e o HSTS de 1 ano sem subdomínios nem `preload`. Todos substituem o que vier da origem. Um teste compara a lista da `Permissions-Policy` com a de `site-server.ts`, para as duas não divergirem.

**Endereços.** Uma função do CloudFront roda antes do cache. Qualquer host diferente do domínio raiz, o que inclui o `www` e o endereço `cloudfront.net`, recebe `301` para o domínio raiz com o mesmo caminho e a mesma busca. O destino é sempre o domínio fixo, nunca um valor do pedido. Essa resposta não tem conteúdo do site; a função põe nela o HSTS e o `nosniff`.

**Caminho que não existe.** O CloudFront não tem permissão de listar, então o S3 responde `403`. A distribuição troca `403` e `404` por `404` com um texto curto, "Not found". Esse arquivo é criado pelo Terraform, porque o site não tem página de erro e não muda nesta Unit.

## SD-3. Dois papéis, cada um com o seu alcance

O papel do site confia no OIDC do GitHub com `aud` da AWS e `sub` do Environment `mainnet` deste repositório.

| Permissão | Recurso |
|---|---|
| `s3:ListBucket` | o bucket do site |
| `s3:GetObject`, `s3:PutObject` | os objetos dele |
| `cloudfront:CreateInvalidation`, `cloudfront:GetInvalidation` | a distribuição do site |
| `cloudfront:GetResponseHeadersPolicy` | a política de cabeçalhos do site |

Uma recusa explícita cobre `kms`, `secretsmanager`, `iam`, `ecs`, `ecr` e `sts:AssumeRole`, para valer mesmo se alguém anexar outra política por engano.

O papel não recebe permissão de apagar, embora NFR1.7 a aceite. Nenhum passo apaga: os arquivos antigos ficam para a volta e para páginas já abertas. Cada publicação soma menos de 1 MB. Quem limpa, se um dia precisar, é o fundador.

O papel de implantação do app não muda.

## SD-4. Publicação em três jobs

| Job | Faz | Credencial |
|---|---|---|
| `build` | confere que o SHA está em `main` com `ci` e `security` verdes, instala pelo lockfile, gera o site e entrega a saída | nenhuma da AWS |
| `publish` | confere e envia a saída | `id-token: write`, Environment `mainnet` |
| `smoke` | confere o site no ar | nenhuma |

O `publish` só baixa a saída e usa o `aws` CLI. Não instala pacote, não faz checkout e não roda arquivo vindo do build. A ordem dele:

1. O `buildSha` do `csp.json` é o SHA pedido.
2. A `policy` é igual à lida na política de cabeçalhos do CloudFront. Se não for, para e manda o fundador aplicar a CSP antes.
3. Toda extensão está na lista do servidor local. Um tipo desconhecido para a publicação.
4. Envia `assets/`, com cache de 1 ano e `immutable`.
5. Envia `index.html` por último, com `no-cache` e o SHA nos metadados.
6. Invalida `/` e `/index.html` e espera terminar.

O `csp.json` nunca é enviado. Só uma publicação roda por vez, e uma nova espera a anterior.

Se algo falha antes do passo 5, a página antiga continua inteira. Depois dele, a volta é rodar o mesmo workflow com o SHA anterior.

**Risco que fica**: um job aprovado no Environment `mainnet` pode assumir o papel do site ou o do app. As barreiras são a aprovação do fundador e a separação dos jobs. O `WorkflowsTest` passa a aceitar `id-token: write` só no job `publish` do arquivo do site, além do `deploy` de hoje.

## SD-5. Smoke

Script de Node sem pacote, que recebe o domínio, a origem da API e o SHA, e falha com o motivo na primeira conferência errada:

1. `https://` do domínio responde `200` com os cabeçalhos de SD-2 e o SHA nos metadados. Repete por até 2 minutos, porque a página nova pode demorar a chegar.
2. Um arquivo de `assets/` citado na página responde com cache longo e o tipo certo.
3. `/csp.json` e um caminho inventado respondem `404`.
4. O `www` e o `http://` levam ao domínio raiz com o mesmo caminho.
5. Um pedido de convite com e-mail inválido, a origem do site e uma `Idempotency-Key` responde `400 VALIDATION_FAILED` com o CORS do site. `404` quer dizer rota desligada; `429`, limite do executor. Os dois falham com mensagem própria.

A comparação da CSP usa o valor que o job `build` entrega. Os testes usam um servidor local para cada resposta errada.

## SD-6. A API atrás do balanceador

- **`TRUSTED_PROXIES`** recebe as faixas das duas sub-redes públicas, lidas do módulo de rede. O NAT também fica numa delas, mas o grupo de segurança só deixa o balanceador e a sub-rede dos apps web chegarem à API. As leituras que o app web faz direto na API não mudam, porque a sub-rede dele não entra na lista.
- **`SITE_ORIGIN`** é definido só com o site ligado.
- **`MEMETRADE_WAITLIST_ENABLED`** vem de uma variável própria, `false` por padrão. O plano recusa `true` sem o site.

As variáveis do site valem em conjunto: domínio, zona e caminho do `csp.json` vêm todos ou nenhum. O plano também recusa o site fora de `mainnet` e fora de `us-east-1`.

## SD-7. Alarmes do pedido de convite

| Alerta de hoje | Alarme | Leitura |
|---|---|---|
| `WaitlistIpLimitHigh` | soma de `waitlist_requests_total{outcome=ip_limit}` maior que 100 | 1 período de 3.600 s |
| `WaitlistNewRequestsHigh` | máximo de `waitlist_new_requests_today` maior que 100 | 1 período de 300 s |
| `WaitlistRouteFailing` | soma de `waitlist_requests_total{outcome=failure}` de 5 ou mais | 1 período de 3.600 s |
| `WaitlistPurgeStale` | soma de `waitlist_purge_runs_total{result=success}` menor que 1 | 3 períodos seguidos de 3.600 s; falta de dado dispara |

Nos três primeiros, falta de dado não dispara: o alarme de processo parado já cobre a API fora do ar. Os quatro vão para o tópico de hoje. As métricas entram na lista permitida do agente só com os rótulos `outcome` e `result`, que nunca levam e-mail nem IP. Um teste de paridade lê o arquivo de alertas e o do Terraform, no mesmo padrão dos cinco que já existem.

## SD-8. O que é conferido e onde

| Conferência | Onde |
|---|---|
| CSP certa e cada arquivo errado: hash com espaço e aspa, origem de fora, diretiva ausente, `'unsafe-inline'`, outra API | testes do Terraform |
| Bucket, cabeçalhos, métodos, ausência de registros, papéis, DNS, certificado | testes do Terraform |
| Site desligado, configuração incompleta, `devnet`, outra região, pedido ligado sem site | testes do Terraform |
| Formato, validação e segurança | `fmt`, `validate` e Checkov, à mão |
| Função do CloudFront | `node:test` sobre o mesmo arquivo que o Terraform envia |
| Smoke | `node:test` |
| Alarmes e permissão dos workflows | testes Java |

O Checkov deve pedir WAF, registros de acesso, chave própria, réplica e restrição por país. Cada exceção leva o motivo na linha: orçamento, NFR3.1, arquivos públicos ou público aberto.

O provedor simulado não prova o comportamento real da AWS. O que ele não vê, como o `403` virar `404` e a validação do certificado, só se confirma no smoke da primeira publicação.

## Custo e volta

A estimativa por recurso fica no desenho da infraestrutura, com o teto de US$ 5. O exemplo de variáveis da `mainnet` passa a US$ 400, com avisos a 80% e 100%.

Desligar o site é uma decisão do fundador em dois passos: tirar o DNS e, depois, os recursos. O bucket não é apagado enquanto tiver arquivos. Desligar o site com o pedido de convite ligado é recusado pelo plano.
