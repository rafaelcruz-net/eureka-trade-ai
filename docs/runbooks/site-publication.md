# Runbook — publicação do site comercial

Intent `261221-site-comercial`, Units U5 (`u5-site-infra`) e U6 (`u6-visits-conversion`, a contagem de visitas). Fontes da U6: `nfr-design/reliability-design.md` (RD-3 e RD-4) e `nfr-design/observability-design.md` (OD-3 e OD-4) dela. Fontes da U5: `nfr-design/security-design.md` (SD-1 a SD-8), `infrastructure-design/infrastructure-specification.md`, `infrastructure-design/cicd-pipeline.md` e `infrastructure-design/monitoring-design.md`.

Quem executa: o fundador, que também é o único contato em caso de problema. Os passos com `terraform` são da máquina dele, com MFA. O workflow `site-publish` só envia arquivos; ele não muda a CSP, o DNS nem os papéis.

| Preciso de | Seção |
|---|---|
| Pôr o site no ar pela primeira vez | 1 e 2 |
| Publicar uma versão nova | 3 |
| Mudar o script do tema ou o endereço da API | 4 |
| Voltar à versão anterior | 5 |
| Tirar o site do ar | 6 |
| Entender um e-mail de alarme | 7 |
| Publicar ou entender a contagem de visitas | 9 |

## 1. Zona de DNS

O Terraform espera uma zona do Route 53 já criada na conta `mainnet`. Ele só cria os registros do domínio raiz, do `www` e da validação do certificado.

Se o domínio está em outro provedor:

1. Crie a zona pública no Route 53, com o nome do domínio raiz.
2. Copie para ela **todos** os registros do provedor atual: `app`, `api`, `admin`, os de e-mail (`MX`, `SPF`, `DKIM`, `DMARC`) e as validações dos certificados do app. O que faltar para de funcionar no passo 4.
3. Pergunte um registro de cada tipo aos servidores da zona nova e compare com o de hoje, por exemplo `nslookup -type=MX <domínio> <servidor da zona>`.
4. Só então troque os servidores de nome no registrador. A troca pode levar até 48 horas. Não apague a zona antiga antes disso.

Se já existe um registro `A`, `AAAA` ou `CNAME` no domínio raiz ou no `www`, o `apply` do site falha. Remova esse registro na hora do `apply`.

## 2. Primeira publicação

> **Antes de qualquer `apply` ou `deploy.yml` com um commit que já tem o cadastro do usuário** (intent `261229-cadastro-usuario`), crie e grave os três segredos dele, mesmo que a implantação seja só para o site. A API não sobe sem uma dessas chaves, com o cadastro ligado ou desligado. Siga `cadastro-publicacao.md`, seções 1 e 2.

### 2.1 Condições

- [ ] Os três segredos do cadastro com valor (`cadastro-publicacao.md`, seção 1).
- [ ] API na mainnet com as rotas do pedido e da contagem de visitas (seção 9), e um run verde do cenário `waitlist` do `load-test` no mesmo SHA. O primeiro `deploy.yml` dela pode terminar vermelho só pelos alarmes das duas limpezas (seção 7, "Alarme e implantação do app").
- [ ] Política de privacidade v5 em vigor na mainnet.
- [ ] Capturas do site aprovadas.
- [ ] `ci` e `security` verdes no SHA do site.
- [ ] `site-publish.yml` em `main` (texto pronto da U5).
- [ ] Environment `mainnet` com você como revisor obrigatório.

### 2.2 Ordem

**Passo 1. Variáveis do repositório.** Em Settings, Secrets and variables, Actions, Variables, crie `SITE_API_ORIGIN` (`https://` e o domínio da API), `SITE_APP_ORIGIN` (`https://` e o domínio do app) e `SITE_URL` (`https://` e o domínio raiz). Sem barra no fim.

**Passo 2. Gerar o site e guardar o `csp.json`.** Rode o workflow com o SHA e **não aprove** ainda. Quando o job `build` ficar verde, baixe a saída:

```bash
gh workflow run site-publish.yml --ref main -f sha=<sha>
gh run list --workflow site-publish.yml --limit 5
gh run download <id do run> --name site-<sha> --dir <pasta fora do repositório>
```

O id é o número longo da coluna `ID`, e não o `#N` que aparece na página do GitHub. Se desistir deste run, cancele-o (seção 5, passo 1).

Se preferir gerar na sua máquina, com o repositório no mesmo SHA:

```bash
pnpm --dir apps/site install --frozen-lockfile
SITE_API_ORIGIN=https://<api> SITE_APP_ORIGIN=https://<app> BUILD_SHA=<sha> pnpm --dir apps/site build
```

O arquivo fica em `apps/site/out/csp.json`. Copie-o para fora do repositório, porque o próximo build o apaga.

**Passo 3. Variáveis do Terraform.** No `tfvars` da mainnet, que fica fora do repositório:

```hcl
monthly_budget_usd  = 400
site_domain         = "<domínio raiz, sem https e sem www>"
site_hosted_zone_id = "<id da zona>"
site_csp_path       = "<caminho completo do csp.json>"
# waitlist_enabled continua false neste passo
```

As três do site vêm juntas ou nenhuma. O plano para se o `csp.json` não tiver exatamente a política esperada ou for de outra API.

**Passo 4. Aplicar.** `terraform plan`, leitura do plano e `terraform apply`. O certificado e a distribuição podem levar alguns minutos. Confira no plano que nada do app é destruído. O `api-worker` ganha uma definição de tarefa nova.

**Passo 5. Pôr a configuração nova da API em serviço.** O `apply` só registra a definição de tarefa; o serviço continua na antiga. Rode o `deploy.yml` com o **SHA que já está em serviço**. Isso põe no ar `SITE_ORIGIN`, `TRUSTED_PROXIES`, `MEMETRADE_WAITLIST_ENABLED=false` e as métricas novas do agente.

> A janela de observação deste deploy pode terminar vermelha só pelos alarmes `waitlist-purge-stale` e `invite-email-purge-stale`. Nesse caso não volte a versão: siga a seção 7, "Alarme e implantação do app".

A partir daqui, todos os limites por IP da API, inclusive o do login, contam cada visitante em separado. Antes, contavam o balanceador como um visitante só.

**Passo 6. Ligar o pedido de convite, numa implantação própria.** Ponha `waitlist_enabled = true`, aplique e rode o `deploy.yml` com o mesmo SHA. Confira:

```bash
curl -s -o /dev/null -w '%{http_code}\n' -X POST https://<api>/api/v1/waitlist/requests \
  -H 'Content-Type: application/json' -H 'Origin: https://<domínio>' \
  -H "Idempotency-Key: $(node -p 'crypto.randomUUID()')" -d '{"email":"sem-arroba"}'
```

`400` quer dizer ligada. `404` quer dizer que a tarefa em serviço ainda é a antiga.

**Passo 7. Variáveis do Environment.** Copie as quatro variáveis `SITE_` de `terraform output github_environment_variables` para o Environment `mainnet`. Compare as três do passo 1 com `terraform output github_site_repository_variables`.

**Passo 8. Publicar.** Aprove o job `publish` do run do passo 2. Se o run já expirou, rode o workflow de novo com o mesmo SHA. O fim é o job `smoke` verde.

**Passo 9. Olhar.** Abra o domínio, o `www`, os dois temas e os links do rodapé. Envie um pedido com um e-mail seu e apague-o depois na "Lista de espera".

## 3. Publicar uma versão nova

1. Rode o `site-publish` com o SHA.
2. Aprove o `publish` quando puder acompanhar.
3. Espere o `smoke` verde. **Smoke vermelho: volte na hora** (seção 5), a menos que seja um dos dois casos abaixo.

| Mensagem | O que fazer |
|---|---|
| `invite: 429` | é o limite por IP do executor; espere 1 minuto e repita só o job `smoke` |
| `invite: 404` | a rota do pedido está desligada na API; ligue (2.2, passo 6) ou tire o site do ar |
| `the CSP of this build is not in force`, no `publish` | nada foi enviado; siga a seção 4 |
| variável ausente ou endereço errado, no `publish` | nada foi enviado; corrija a variável no GitHub e rode de novo |

Se o `publish` falhar antes do passo "The page last", a página antiga continua inteira.

## 4. Troca de CSP

A CSP só muda se mudar o script do tema ou o endereço da API. Nesse caso o `publish` para e avisa. A ordem é sempre esta:

1. Rode o `site-publish` com o SHA e não aprove. Baixe o `csp.json` do run (2.2, passo 2). Guarde também o do SHA que está no ar, para a volta.
2. Aponte `site_csp_path` para ele, `plan` e `apply`. O plano só deve mudar a política de cabeçalhos.
3. Aprove o `publish` logo em seguida. Se o plano mostrar algo inesperado e você desistir, cancele o run (seção 5, passo 1) e devolva `site_csp_path` ao arquivo anterior.

Entre os passos 2 e 3, a página antiga fica com a CSP nova:

| O que mudou | Efeito nesse intervalo |
|---|---|
| script do tema | quem escolheu o tema escuro vê o claro |
| endereço da API | o formulário falha com a mensagem de erro |

Deixe tudo pronto antes, para o intervalo ser de minutos.

## 5. Volta

Voltar é publicar de novo o SHA anterior.

1. Cancele qualquer run do `site-publish` que esteja à espera de aprovação. Só um roda por vez: enquanto ele esperar, a volta nem começa.

   ```bash
   gh run list --workflow site-publish.yml --status waiting
   gh run cancel <id do run>
   ```

2. Ache o SHA anterior no resumo do último run verde do `site-publish`.
3. Rode o `site-publish` com esse SHA e aprove.
4. Se o `publish` disser que a CSP não está em vigor, aplique antes o `csp.json` do SHA anterior (seção 4) e repita o job.
5. Espere o `smoke` verde.

| Situação | O que fazer |
|---|---|
| Falha antes do envio da página | nada; a página antiga continua |
| Página nova com defeito | voltar ao SHA anterior |
| Endereço do app ou da API trocado | corrigir as variáveis do repositório e publicar de novo; o da API muda a CSP |
| Página ou arquivo trocado por alguém de fora | "Conteúdo adulterado", logo abaixo |

Os arquivos das versões anteriores continuam no bucket. Um arquivo substituído fica guardado por 90 dias.

### Conteúdo adulterado

Só voltar a versão **não basta**. Os arquivos de `assets/` ficam até 1 ano no cache do CloudFront, e o workflow só limpa a página. Um arquivo trocado continuaria sendo entregue com o mesmo nome. Siga esta ordem:

1. Tire o site do ar pelo DNS (seção 6, passo 3) e abra o incidente.
2. Corte o acesso de quem trocou o arquivo. Rode `terraform plan` e confira que nada além do DNS mudou por fora: papel de publicação, cabeçalhos, função de redirecionamento e bucket.
3. Publique de novo um SHA confiável, pelos passos acima. Ele regrava a página e os arquivos dela. O `smoke` fica vermelho porque o DNS está desligado; isso é esperado aqui.
4. Apague de `assets/` o que não veio do nosso build.
5. Só depois disso, limpe **todo** o cache e espere terminar. Se limpar antes, o CloudFront pode guardar de novo o arquivo adulterado.

   ```bash
   aws cloudfront create-invalidation --distribution-id <id> --paths '/*'
   aws cloudfront wait invalidation-completed --distribution-id <id> --id <id da invalidação>
   ```

   No Git Bash, ponha `MSYS_NO_PATHCONV=1` antes do primeiro comando. Sem isso, ele troca `/*` por um caminho do Windows.
6. Religue o DNS, aplique e repita o job `smoke` até ficar verde.

O navegador de quem abriu a página nesse período pode guardar o arquivo adulterado por até 1 ano, e a limpeza do CloudFront não alcança esse cache. Publique em seguida uma versão em que esse arquivo tenha outro conteúdo, para ele ganhar outro nome.

## 6. Tirar o site do ar

1. `waitlist_enabled = false`, `apply` e `deploy.yml` com o SHA em serviço.
2. Confirme que a rota responde `404` com o comando do passo 6 da seção 2.2. **Só siga depois disso**: enquanto a tarefa antiga estiver em serviço, a rota continua aceitando pedidos.
3. `site_dns_enabled = false` e `apply`. O domínio raiz e o `www` deixam de responder; os arquivos continuam. Numa emergência com a página, comece por este passo. O navegador pode guardar o endereço por alguns minutos.

Para voltar, desfaça na ordem inversa: DNS, `apply`, e depois o pedido de convite.

Só se for definitivo:

1. Esvazie o bucket, com todas as versões. O Terraform se recusa a apagar um bucket com arquivos.
2. Retire `site_domain`, `site_hosted_zone_id` e `site_csp_path` do `tfvars` e aplique.
3. Apague as variáveis `SITE_` do GitHub.

A limpeza de 90 dias dos pedidos continua rodando com a rota desligada e com o site fora do ar.

## 7. Alarmes

Todos vão para o tópico de alarmes de hoje, com severidade média. O nome começa com o prefixo do ambiente. O `invite-email-purge-stale` é do convite do app, e não do site; ele está aqui porque funciona como o da limpeza da lista de espera.

| Alarme | Dispara com | O que fazer |
|---|---|---|
| `waitlist-ip-limit-high` | mais de 100 recusas por limite em 1 hora | abuso provável; o limite está fazendo o trabalho. Se durar, pense em desligar o pedido (seção 6, passos 1 e 2) |
| `waitlist-new-requests-high` | mais de 100 pedidos novos no dia, em UTC | veja a "Lista de espera" no admin. Divulgação ou lista enchida por abuso? No abuso, desligue o pedido |
| `waitlist-route-failing` | 5 falhas ou mais em 1 hora | veja o banco e o log da API; quem pede convite recebe erro |
| `waitlist-purge-stale` | 3 horas sem limpeza que deu certo | a guarda de 90 dias está em risco; veja o log da limpeza. Também dispara com a API parada e logo depois do primeiro `apply` (abaixo) |
| `invite-email-purge-stale` | 3 horas sem limpeza dos e-mails de convite que deu certo | o e-mail de um convite vencido tem de sair em até 24 horas; veja o log da limpeza e, se faltar pouco para isso, reinicie a API. Também dispara com a API parada, antes da primeira implantação da parte e durante uma volta (abaixo) |
| `site-visits-ip-limit-high` | mais de 100 visitas recusadas por limite em 1 hora | veja se é abuso. Os números de visitas e a conversão do período ficam suspeitos; não decida nada por eles |
| `site-visits-route-failing` | 5 falhas ou mais em 1 hora | veja o banco e o log da rota `/api/v1/site/visits`. Quem visita não percebe nada, mas as visitas desse tempo se perderam. Uma chamada malformada não entra nessa conta |
| `site-5xx` | mais de 5% de erro por 10 minutos | veja o painel de saúde da AWS e a origem no console do CloudFront |

### Alarme e implantação do app

A janela de observação do `deploy.yml` termina vermelha com **qualquer** alarme do ambiente disparado, inclusive os oito acima. Ela não volta a versão sozinha. Veja no resumo do run quais alarmes estão citados:

| Alarme citado | A implantação tem defeito? | O que fazer |
|---|---|---|
| `waitlist-purge-stale`, no primeiro deploy da API com a lista de espera ou logo depois do `apply` que criou o alarme | não; ele nasce disparado e só volta a OK depois da primeira limpeza que o agente vê, cerca de 1 hora depois | espere o OK e rode o `deploy.yml` de novo com o mesmo SHA |
| `invite-email-purge-stale`, no primeiro deploy da API com o e-mail no convite | não; ele nasce disparado no `apply` e só volta a OK cerca de 1 hora depois de a imagem nova subir | espere o OK e rode o `deploy.yml` de novo com o mesmo SHA |
| `invite-email-purge-stale`, depois de voltar para uma imagem anterior a essa | não; a imagem anterior não faz essa limpeza | siga com a volta; ele fica disparado até a imagem nova subir de novo. O e-mail de um convite vencido fica guardado enquanto isso, então não demore |
| `waitlist-purge-stale` ou `invite-email-purge-stale`, em qualquer outro momento | pode ter | veja o log da limpeza |
| `waitlist-ip-limit-high` ou `waitlist-new-requests-high` | em geral não; qualquer visitante consegue provocar os dois | trate como abuso (tabela acima). O primeiro volta a OK cerca de 1 hora depois do fim do abuso; o segundo, só na virada do dia em UTC |
| `site-visits-ip-limit-high` | em geral não; qualquer visitante consegue provocar | trate como abuso (tabela acima); volta a OK cerca de 1 hora depois do fim do abuso |
| `site-5xx` | não; o site não passa pela API | veja o site |
| `waitlist-route-failing`, `site-visits-route-failing` ou um alarme do app | sim, até prova em contrário | siga o runbook dele e o da volta |

Só siga sem voltar a versão se todos os alarmes citados forem dos casos "não" e, no mesmo resumo, o smoke estiver verde e os erros 5xx ficarem abaixo de 1% dos pedidos. Confira os 5xx você mesmo: com um alarme disparado, o workflow para antes dessa conta. Quando os alarmes voltarem a OK, rode o `deploy.yml` de novo com o mesmo SHA para ter o run verde.

**Primeira implantação da API com o e-mail no convite.** A ordem é obrigatória:

1. `terraform apply`. Ele cria o alarme e registra o agendador da API com 27 linhas de execução (`SCHEDULER_POOL_SIZE`). A imagem que está no ar aceita 27.
2. `deploy.yml` com a imagem nova.

Na ordem inversa, a API nova não sobe, porque recusa menos de 27.

A meta da página é 99,9% das respostas sem erro 5xx em 30 dias corridos.

Não existe registro de acesso no CloudFront nem no bucket, porque ele guardaria o IP de cada visitante. Não ligue esse registro para investigar um problema. As métricas do CloudFront continuam disponíveis.

## 8. Custo

A estimativa é de US$ 3,75 por mês, com teto de US$ 5. A conta inteira fica em cerca de US$ 352, abaixo dos US$ 400 do orçamento, que avisa a 80% e a 100%. Confira na calculadora da AWS antes do primeiro `apply`. Não há WAF: um ataque longo pode custar mais, e o aviso do orçamento é o sinal.

## 9. Contagem de visitas

Cada abertura da página soma 1 no total do dia, sem cookie e sem guardar IP. O resumo de hoje, de 7 e de 28 dias aparece no alto da "Lista de espera" do admin.

### Ordem de publicação

1. Migração `0039`, que só acrescenta uma tabela.
2. API, com a rota da contagem e a do resumo.
3. Admin e site, em qualquer ordem.

O `deploy.yml` roda a tarefa `db-migrate` antes de trocar a API, então os passos 1 e 2 são a mesma implantação. Fora de ordem, nada quebra para quem visita:

| Saiu antes da API | Efeito |
|---|---|
| site | as visitas não contam, e o console do navegador mostra um erro de CORS; a página e o formulário funcionam |
| admin | só o bloco do resumo mostra erro; a lista funciona |

### Volta

Volte as imagens da API e do admin pelo runbook delas, e o site pela seção 5. A tabela fica, com os totais já somados. Não há chave para desligar a contagem: no abuso, o limite por IP já segura as visitas, e voltar a versão do site para de mandá-las.

### Depois de restaurar uma cópia do banco

Os totais voltam ao que eram na hora da cópia. Os dias perdidos ficam com menos visitas do que tiveram, e a conversão dos períodos que passam por eles **não é confiável**. Não há como refazer esses números. Espere 28 dias completos antes de confiar de novo no período maior.

### Meta

A rota da contagem tem meta de 99,5% em 30 dias corridos: 1 menos `failure` dividido por todos os resultados de `site_visits_total`. É uma consulta à mão no CloudWatch, espaço `Eureka/App`. Ela não vê o tempo em que a API inteira esteve fora do ar.
