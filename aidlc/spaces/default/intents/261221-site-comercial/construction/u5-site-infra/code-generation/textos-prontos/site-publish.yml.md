# Texto pronto: `.github/workflows/site-publish.yml`

É um arquivo novo. Copie `site-publish.yml`, desta mesma pasta, para `.github/workflows/site-publish.yml`, sem mudar nada. Faça isso num commit próprio, na época da primeira publicação.

O commit desta Unit precisa entrar antes: é ele que faz o `WorkflowsTest` aceitar `id-token: write` no job `publish`. Sem isso, a CI fica vermelha.

## Antes de rodar

As variáveis vêm de duas saídas do Terraform. Nenhuma é segredo.

| Onde criar no GitHub | Saída do Terraform | Variáveis |
|---|---|---|
| Settings, Secrets and variables, Actions, Variables (repositório) | `github_site_repository_variables` | `SITE_API_ORIGIN`, `SITE_APP_ORIGIN`, `SITE_URL` |
| Settings, Environments, `mainnet`, Variables | `github_environment_variables` | `SITE_PUBLISH_ROLE_ARN`, `SITE_BUCKET`, `SITE_DISTRIBUTION_ID`, `SITE_HEADERS_POLICY_ID`; as demais já são do `deploy.yml` |

O Environment `mainnet` precisa ter você como revisor obrigatório e aceitar só `main`.

## Como rodar

Aba Actions, "site-publish", "Run workflow" em `main`, com o SHA completo do commit. Ou:

```bash
gh workflow run site-publish.yml --ref main -f sha=<sha de 40 caracteres>
```

O job `build` roda sozinho. O `publish` espera a sua aprovação. O `smoke` roda em seguida.

A ordem completa, a troca de CSP e a volta estão em `docs/runbooks/site-publication.md`.

## Ações usadas

Todas fixadas pelo SHA, conferidas no GitHub em 2026-12-24.

| Ação | Versão | Job |
|---|---|---|
| `actions/checkout` | v4.2.2 | `build`, `smoke` |
| `pnpm/action-setup` | v4.1.0 | `build` |
| `actions/setup-node` | v4.4.0 | `build`, `smoke` |
| `actions/upload-artifact` | v4.6.2 | `build` |
| `actions/download-artifact` | v4.3.0 | `publish` |
| `aws-actions/configure-aws-credentials` | v6.3.0 | `publish` |
