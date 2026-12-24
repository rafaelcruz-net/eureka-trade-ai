# Instruções de teste: U5 `u5-site-infra`

Fontes: `code-generation-plan.md`, `security-design.md` (SD-8), `cicd-pipeline.md` e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

Tudo já existe na máquina: Terraform 1.9.8, Checkov 3 e `actionlint` 1.7.7 em contêiner; Node do `.nvmrc`; Maven pelo wrapper. O Docker precisa estar no ar. Nenhum comando usa credencial da AWS: o provedor dos testes é simulado.

## Comandos desta Unit

Todos rodam da raiz do repositório, com o Bash.

**Preparar o Terraform, uma vez.** Baixa o provedor para `.terraform/`, que o git ignora:

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/terraform hashicorp/terraform:1.9.8 init -backend=false -input=false
```

**Conferência antes do primeiro teste (Step 1), com um teste que já existe e passa:**

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/terraform hashicorp/terraform:1.9.8 test -no-color -filter=tests/security_delivery.tftest.hcl
```

**Testes da Unit no Terraform:**

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/terraform hashicorp/terraform:1.9.8 test -no-color -filter=tests/site.tftest.hcl -filter=tests/site_guards.tftest.hcl -filter=tests/waitlist_api.tftest.hcl -filter=tests/close_requests_flag.tftest.hcl -filter=tests/observability_metrics.tftest.hcl
```

**Testes da Unit em Node:**

```bash
node --test scripts/site/smoke.test.mjs scripts/site/redirect.test.mjs
```

**Testes da Unit em Java:**

```bash
(cd apps/api && ./mvnw -q test -Dtest=WorkflowsTest,WaitlistAlarmParityTest -Djacoco.skip=true)
```

## Conferências estáticas

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/terraform hashicorp/terraform:1.9.8 fmt -check -recursive
```

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" -w /w/infra/terraform hashicorp/terraform:1.9.8 validate
```

```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/w" bridgecrew/checkov:3 -d /w/infra/terraform --framework terraform --compact --quiet
```

## Cobertura esperada

O Terraform não tem ferramenta de cobertura de linhas. A Unit não muda código de produção da API nem dos apps, e o piso de 80% deles é conferido por Build and Test na suíte completa.

## Volume

| Componente | Testes novos |
|---|---|
| Módulo do site | 12 |
| Recusas de configuração e de `csp.json` | 10 |
| Variáveis da API e alarmes | 5 |
| Smoke | 10 |
| Função de redirecionamento | 6 |
| Paridade dos alarmes | 3 |
| Regras dos workflows | 4 |

## Dublês e dados

- **AWS**: provedor simulado; nenhum teste chama a nuvem.
- **`csp.json`**: arquivos de exemplo em `infra/terraform/tests/fixtures/`, com domínios `example.com`.
- **Smoke**: servidor local em porta livre; nenhum acesso à internet.
- **Dados pessoais**: nenhum. O único e-mail enviado é inválido de propósito.

## Regras

- Um teste ajustado confere a mesma regra, não perde caso e é listado no resumo.
- Nenhum limite muda para um teste passar.
- Um teste instável é defeito e nunca é ignorado.
