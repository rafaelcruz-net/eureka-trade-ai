# Publicação do site: U5 `u5-site-infra`

Fonte: `security-design.md` SD-4 e SD-5. O workflow é entregue como texto pronto; só o fundador o põe em `.github/workflows/`, na primeira publicação.

## Arquivos

| Arquivo | Conteúdo |
|---|---|
| `.github/workflows/site-publish.yml` | destino do workflow, aplicado pelo fundador |
| `construction/u5-site-infra/code-generation/textos-prontos/site-publish.yml` | texto pronto, com um `.md` ao lado que explica como aplicar |
| `scripts/site/smoke.mjs` | smoke |
| `docs/runbooks/site-publication.md` | primeira publicação, troca de CSP, volta, desligamento |

## Disparo

Manual, a partir de `main`, com uma entrada: `sha`, o commit de 40 caracteres. Uma publicação por vez; a seguinte espera.

## Jobs

| Job | Environment | Permissões | Portão |
|---|---|---|---|
| `build` | nenhum | `contents: read`, `actions: read` | SHA em `main`; `ci` e `security` verdes nele; build com a guarda da CSP |
| `publish` | `mainnet` | só `id-token: write` | aprovação do fundador; conferências abaixo |
| `smoke` | nenhum | `contents: read` | todas as conferências de SD-5 |

O topo do workflow fica com `contents: read`, como os demais. O `WorkflowsTest` passa a aceitar `id-token: write` no job `publish` do `site-publish.yml`, pelos nomes exatos.

## De onde vem cada valor

Nenhum é segredo.

| Valor | Quem lê | Fonte |
|---|---|---|
| `SITE_API_ORIGIN`, `SITE_APP_ORIGIN` | `build`, `smoke` | variável do repositório |
| `SITE_URL` | `smoke` | variável do repositório |
| `API_BASE_URL`, `WEB_BASE_URL` | `publish` | variável do Environment, já prevista |
| `SITE_PUBLISH_ROLE_ARN`, `SITE_BUCKET`, `SITE_DISTRIBUTION_ID`, `SITE_HEADERS_POLICY_ID` | `publish` | variável do Environment |
| `AWS_REGION`, `AWS_ACCOUNT_ID` | `publish` | variável do Environment, já prevista |

Jobs sem Environment não leem as variáveis dele, por isso os três valores públicos ficam no repositório. O Terraform mostra as duas listas em saídas próprias: `github_environment_variables`, que ganha as quatro do site, e `github_site_repository_variables`.

## Passos do `publish`

1. Baixar a saída do `build`.
2. Conferir que `buildSha` é o SHA pedido.
3. Conferir as origens com os valores do Environment: `apiOrigin` igual a `API_BASE_URL`, e os links do app na página começando por `WEB_BASE_URL`. Um endereço errado no repositório para aqui.
4. Conferir que todo arquivo tem tipo conhecido.
5. Assumir o papel do site.
6. Comparar a `policy` com a que está em vigor no CloudFront. Se for diferente, parar.
7. Enviar `assets/` e, por último, `index.html`, com o SHA no metadado `build-sha`. O navegador o vê como `x-amz-meta-build-sha`.
8. Invalidar e esperar.

O `csp.json` serve só para as conferências e não é enviado. As ações de terceiros são fixadas pelo SHA do commit.

## Volta

| Situação | O que fazer |
|---|---|
| Falha antes do envio da página | nada; a página antiga continua |
| Página nova com defeito | rodar o workflow com o SHA anterior |
| O SHA anterior tem outra CSP | o fundador aplica o `csp.json` dele e roda o workflow em seguida |
| Endereço da API ou do app trocado | corrigir as variáveis e publicar de novo |

Não há troca gradual de tráfego. A página é um arquivo só, e a volta leva o tempo de um workflow. Se o smoke falha, o run fica vermelho e a página nova continua no ar até a volta: o runbook manda voltar na hora.

## Testes sem a nuvem

| Teste | Onde roda hoje |
|---|---|
| Terraform, Checkov e formato | à mão, em contêiner |
| `node:test` do smoke e da função | à mão; um texto pronto de uma linha os põe no job `frontend` do `ci` |
| `WorkflowsTest` e paridade dos alarmes | job `backend` do `ci` |
| Texto do workflow | `actionlint` e o próprio `WorkflowsTest`, à mão, sobre o texto pronto |

## Condições da primeira publicação

1. API com a rota do pedido na mainnet, com o run verde do cenário de carga no mesmo SHA.
2. Política v5 em vigor.
3. Zona de DNS pronta e Terraform aplicado com o `csp.json` do SHA.
4. Pedido de convite ligado, numa implantação própria.
5. Capturas do site aprovadas.
6. `ci` e `security` verdes no SHA e aprovação do fundador.
