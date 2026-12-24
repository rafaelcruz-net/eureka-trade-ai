# Requisitos de segurança: U5 `u5-site-infra`

Fontes: `requirements.md` FR7.1 a FR7.3 e NFR1 a NFR11, `stories.md` US7.1 e US7.2, `contract-summary.md` C1 e C8, `unit-of-work.md` U5, `technology-stack.md`, as práticas "Site comercial e publicação" e "Testes da IaC do site" de `team.md`, as proibições de `project.md`, e as condições que a U1 deixou para esta Unit (`apps/site/README.md`, "Condições para ligar o pedido de convite"). A Unit é do tipo `packaging`, sem código de aplicação. Por isso ela não tem `functional-spec.md` nem `rules.md` próprios, e os requisitos saem das fontes acima.

## Dado e ameaças

O site só entrega arquivos públicos. O que se protege é a integridade da página, porque quem a troca pode colher e-mails ou levar o visitante a um app falso. Nada aqui guarda dado pessoal nem segredo.

| Ameaça | Resposta |
|---|---|
| Trocar um arquivo da página no bucket | NFR1.4, NFR1.7, NFR1.8 |
| Uma dependência do build alcançar a credencial da AWS | NFR1.9 |
| Rodar script de fora, por CSP ausente ou diferente da do build | NFR1.1 a NFR1.3 |
| Abrir o site por um endereço sem os cabeçalhos | NFR1.4, NFR1.5 |
| Usar a credencial de publicação para mexer no app, no KMS ou no banco | NFR1.7, NFR1.8 |
| Guardar o IP de quem visita | NFR3.1 |
| Um visitante gastar o limite de todos | NFR4.1 |
| Ligar o pedido de convite antes da hora | NFR5.2 |
| Publicação quebrada sem volta | NFR10.5, NFR10.6 |

## Página servida

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | O cabeçalho `Content-Security-Policy` é o campo `policy` do `csp.json`, sem cópia à mão | teste do Terraform compara o cabeçalho com um `csp.json` de teste |
| NFR1.2 | O plano só aceita a política que for igual, caractere por caractere, à do contrato C8 montada com os `scriptHashes` do arquivo e a origem `https` da API do ambiente. Cada hash precisa ter a forma `sha256-`. Assim, diretiva ausente, origem de terceiro, curinga, `'unsafe-inline'` e `'unsafe-eval'` falham | testes com um arquivo errado de cada tipo |
| NFR1.3 | A publicação para, antes de enviar qualquer arquivo, se a `policy` do build for diferente da que está em vigor na política de cabeçalhos do CloudFront. A leitura é direta na configuração, então vale também na primeira publicação, com o bucket vazio | passo do texto pronto, lido na revisão |
| NFR1.4 | O bucket bloqueia todo acesso público e só a distribuição do site o lê, por HTTPS | teste da política do bucket e do bloqueio; Checkov |
| NFR1.5 | Toda resposta com conteúdo do site leva a CSP, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` e a mesma `Permissions-Policy` do servidor local, mais `Strict-Transport-Security` de 1 ano, sem estender aos subdomínios. HTTP vai para HTTPS, com TLS 1.2 ou mais novo | testes do Terraform; smoke |
| NFR1.6 | O `csp.json` não fica público. Um caminho que não existe responde `404`, sem mostrar erro do S3. Só `GET` e `HEAD` são aceitos | testes do Terraform; texto do envio; smoke |

### Quando a CSP muda

A CSP só muda se mudar o script do tema ou a origem da API. A ordem é sempre a mesma, na primeira publicação, na troca e na volta:

1. Gerar o site no SHA que vai ao ar e guardar o `csp.json` dele.
2. O fundador aplica o Terraform com esse arquivo.
3. Publicar esse mesmo SHA logo em seguida.

Entre os passos 2 e 3, a página antiga fica com a CSP nova. Se mudou o script do tema, quem escolheu o tema escuro vê o claro ao abrir. Se mudou a origem da API, o formulário falha. O intervalo é de minutos e o runbook avisa. Para voltar além de uma troca de CSP, o passo 2 usa o `csp.json` do SHA anterior.

O `Strict-Transport-Security` fica sem `includeSubDomains` e sem `preload` porque valeria para o domínio inteiro, que tem outros hosts.

## Credencial de publicação

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.7 | A publicação usa um papel próprio, por OIDC e sem chave longa, que só um job deste repositório no Environment `mainnet` assume. Ele lista, lê, grava e apaga no bucket do site e cria e consulta a invalidação da distribuição do site. Também lê, sem poder mudar, a política de cabeçalhos do site. Nada mais | teste lê cada ação e cada recurso da política |
| NFR1.8 | O papel de implantação do app não ganha permissão sobre o site, e o do site não alcança ECS, ECR, KMS, segredos, IAM nem outro bucket | teste das duas políticas |
| NFR1.9 | O build e a publicação são jobs separados. O do build instala pacotes e gera a saída, sem `id-token` e sem Environment. O da publicação recebe a saída pronta, não instala pacote nem roda código do build, e é o único com `id-token: write` | texto pronto, lido na revisão; `WorkflowsTest` |

O Environment `mainnet` já exige a aprovação do fundador. Os dois papéis confiam no mesmo Environment, então um job aprovado poderia assumir qualquer um. As barreiras são essa aprovação, a revisão do workflow, que só o fundador altera, e a separação do NFR1.9, que deixa uma dependência comprometida do site sem acesso à credencial. Ela ainda poderia alterar a própria página: contra isso valem o lockfile, a espera de 5 dias, o `pnpm audit` e a guarda da CSP.

## Dado pessoal

| ID | Requisito | Como se confere |
|---|---|---|
| NFR3.1 | Nem o CloudFront nem o bucket do site gravam registro de acesso, porque ele teria o IP e o navegador de cada visitante | teste confere a ausência; exceção do Checkov com esse motivo na linha |

A perda aceita é não investigar um abuso da página pelo IP. As métricas do CloudFront continuam sem identificar ninguém. O registro do balanceador, que vê as chamadas do formulário à API, segue como hoje, por até 90 dias, e a política v5 o descreve.

## API na mainnet

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | `TRUSTED_PROXIES` recebe só as faixas das sub-redes públicas do balanceador, tiradas da rede do Terraform. Com isso, cada visitante tem o próprio limite | teste compara o valor com as sub-redes |
| NFR5.1 | `SITE_ORIGIN` é `https://` mais o domínio raiz do site, sem `www` | teste do valor |
| NFR5.2 | `MEMETRADE_WAITLIST_ENABLED` é `false` por padrão, e o plano recusa `true` sem o site configurado. Ligar é uma implantação separada | testes com a variável ausente e ligada sem o site |
| NFR8.1 | Os quatro alertas de `infra/observability/waitlist-alerts.yml` viram alarmes do CloudWatch com os mesmos limiares, no tópico de alarmes de hoje, seguindo a regra de janelas do módulo: períodos múltiplos de 240 s onde a falta de dado ou um job parado dispara, e de pelo menos 180 s nos demais | teste de paridade entre o alerta e o alarme |
| NFR8.2 | O agente publica as métricas que esses alarmes leem, e nenhuma leva e-mail ou IP | teste da lista de métricas |

O alerta `WaitlistPurgeStale` compara um instante com a hora atual, conta que um alarme simples do CloudWatch não faz. O alarme equivalente dispara com 3 horas sem nenhuma limpeza bem-sucedida, pela contagem de execuções. Diferença aceita: com a API parada, ele também dispara, junto com o alarme dela.

| O que muda na conta | Depende das variáveis do site? |
|---|---|
| Bucket, distribuição, certificado, DNS e papel de publicação | sim |
| `SITE_ORIGIN` na API e a permissão para ligar o pedido | sim |
| `TRUSTED_PROXIES`, métricas e alarmes do pedido de convite | não: valem a partir do próximo `apply` |

`TRUSTED_PROXIES` vale para todos os limites por IP da API, inclusive o do login. Hoje eles contam o balanceador como um só visitante, então a mudança corrige os outros também. A API já aceita faixas de rede e lê o cabeçalho da direita para a esquerda, o que impede forjar o endereço.

## Entrega e volta

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | Nenhum arquivo do `apps/web`, do `apps/admin` ou do `apps/site` muda, fora o `README.md` do site | diferença do commit |
| NFR10.1 | Os testes de `infra/terraform/tests/`, os de hoje e os novos, passam sem credencial da AWS, sem rede da conta e sem `apply` | `terraform test` em contêiner, resultado no resumo da Unit |
| NFR10.2 | `terraform fmt -check` e `terraform validate` passam, e o Checkov termina com zero falhas. Cada exceção leva o motivo na linha | execução à mão, resultado no resumo da Unit |
| NFR10.3 | Sem as variáveis do site, o plano não cria recurso do site, não define `SITE_ORIGIN` e não pede o `csp.json` | teste com a configuração padrão |
| NFR10.4 | Nenhum estado, plano, `*.tfvars` ou segredo entra no repositório | Gitleaks; diferença do commit |
| NFR10.5 | A publicação só aceita um SHA de `main` com `ci` e `security` verdes, fica marcada com esse SHA e troca a página por último, depois dos arquivos que ela usa | texto pronto, lido na revisão |
| NFR10.6 | Voltar é publicar de novo a saída do SHA anterior e invalidar o cache, pelo mesmo workflow. Os arquivos da publicação anterior ficam no bucket, para uma página já aberta não quebrar | texto pronto e passos no runbook |
| NFR10.7 | A publicação só termina com o smoke verde: a página abre no domínio raiz com a CSP esperada, o `www` redireciona com o mesmo caminho e o formulário chega à API. Para isso, o smoke envia, com a origem do site e uma `Idempotency-Key`, um pedido com e-mail inválido. Só passa com `400 VALIDATION_FAILED` e o cabeçalho de CORS do site | script de smoke com teste próprio, inclusive com a rota desligada (`404`) e com o CORS de outra origem |
| NFR10.8 | Os arquivos de `assets/` vão com cache de 1 ano e `immutable`, e a página com `no-cache`. Cada arquivo leva o mesmo `Content-Type` do servidor local, e um tipo desconhecido para a publicação | texto pronto, lido na revisão; smoke confere a página e um arquivo de `assets/` |

O pedido inválido não grava nada e gasta uma das 5 tentativas por minuto do executor. A verificação prévia (`OPTIONS`) não serve, porque responde igual com a rota ligada ou desligada. Com a rota desligada, a resposta é `404` e o smoke falha: o site só é publicado com o pedido de convite já ligado na API.

## Custo

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | O site custa no máximo US$ 5 por mês no volume do beta, e a soma com o custo previsto da conta fica abaixo de US$ 400 | estimativa por recurso no desenho da infraestrutura |
| NFR11.2 | O orçamento da conta `mainnet` no exemplo de variáveis é de US$ 400, com avisos a 80% e 100% | teste ou leitura do exemplo |
| NFR11.3 | Tudo fica na conta `mainnet`, em `us-east-1` ou nos serviços globais que a política da organização já permite. Nada é criado para `devnet` | teste recusa o site com `environment = "devnet"` |

O último levantamento da conta, de 2026-12-01, previa de US$ 339 a 348 por mês. O padrão do Terraform ainda traz US$ 350, de antes da decisão do teto único.

## O que não se aplica

- **NFR2 (acessibilidade)**: a Unit não tem tela.
- **NFR6 (contrato e listas fechadas)**: não há rota nem tabela nova.
- **NFR7 (desempenho das rotas)**: o cenário de carga é da U1 e da U6. O run verde no mesmo SHA continua sendo condição para publicar a API.

## Conformidade

- **Advogado**: a v5 da política foi aprovada em 2026-12-22, com a finalidade "pedido de convite" e a guarda de 90 dias. O runbook lista as demais condições da publicação.
- **Risco aceito**: sem WAF. O CloudFront absorve volume, a página é estática e o orçamento avisa. Um ataque longo pode custar mais que NFR11.1.

## Suposições

- O domínio raiz fica numa zona do Route 53 da conta `mainnet`, cujo identificador entra como variável (A-01 do `raid-log.md`). Hoje o Terraform não gerencia DNS e não diz qual é o provedor. Se for outro, o fundador cria a zona e copia para ela todos os registros, inclusive os do app, da API, do admin e do e-mail, antes de mudar os servidores de nome. O runbook traz esse passo.
- O Terraform do site só cria os registros do domínio raiz, do `www` e da validação do certificado. Os demais hosts continuam com o certificado e os registros de hoje.
