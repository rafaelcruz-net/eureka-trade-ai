# Configuração da CI: intent `261221-site-comercial`

A CI de hoje já cobre o site. Faltam duas trocas no `ci.yml`, que o fundador aplica (seção "Texto pronto"). Esta etapa não mudou nenhum workflow.

## Sources

- `construction/build-and-test/build-and-test-summary.md` e `test-results.md`.
- `code-summary.md` das seis partes: `u1-site-skeleton`, `u2-legal-texts`, `u3-admin-waitlist`, `u4-full-page`, `u5-site-infra` e `u6-visits-conversion`.
- `.github/workflows/` e `.github/dependabot.yml` no commit `c21d49e`.
- Runs do `c21d49e`: `ci` 51779671688, `security` 51779671605 e `captures` 51814580048, todos verdes.

## Workflows

| Workflow | Quando roda | Situação |
|---|---|---|
| `ci` | todo PR, todo push para `main` e à mão | em uso; faltam as duas trocas abaixo |
| `security` | todo PR e todo push para `main` | em uso; já audita os pacotes do site |
| `load-test` | à mão | em uso; cenário `waitlist` já é uma opção |
| `site-captures` | à mão | em uso; run verde no `95a1da2` |
| `captures` | à mão | em uso; run verde no `c21d49e` |
| `site-publish` | à mão, com aprovação | texto pronto; entra perto da primeira publicação |

O Dependabot já acompanha os pacotes e a imagem do `apps/site`, com espera de 5 dias para versões novas de pacotes.

Todos os workflows em uso têm permissão só de leitura e ações fixadas pelo SHA.

## O que cada job do `ci` prova deste intent

| Job | Tempo no `c21d49e` | O que prova |
|---|---|---|
| `backend` | 38,8 min | pedido de convite, contagem de visitas, guarda de 90 dias, textos v5, CORS, listas de rotas, migrações; piso de 80%; regras de alerta do pedido |
| `site` | 0,4 min | lint, formatação, tipos, 371 testes com piso de 80%, build estático, guarda da CSP e peso da página |
| `admin` | 0,9 min | "Lista de espera" e resumo; tipos iguais ao contrato |
| `frontend` | 2,6 min | app sem mudança de comportamento; testes dos cenários de carga; build do convidado |
| `contract` | 1,3 min | contrato das rotas novas |
| `txsigner` | 1,5 min | sem mudança neste intent |
| `smoke` | 33,3 min | 131 casos de ponta a ponta no Chromium, com o site e a verificação de acessibilidade |
| `e2e` | 29,5 min | os mesmos 131 casos, só no push para `main` |

## Texto pronto

Conferi os dois trechos contra o `ci.yml` do `c21d49e`: cada "Procure" aparece uma vez só. As duas trocas podem entrar no mesmo commit, em qualquer ordem. Nenhuma pede ação, permissão ou segredo novo.

### 1. Testes da publicação do site (parte U5)

No job `frontend`, procure:

```yaml
      - name: Load scenario tests (node:test)
        run: node --test 'scripts/load/*.test.mjs'
```

Troque por:

```yaml
      - name: Load scenario and site publication tests (node:test)
        run: node --test 'scripts/load/*.test.mjs' 'scripts/site/*.test.mjs'
```

Rodei esse comando nesta etapa: 195 testes, nenhuma falha, menos de 1 segundo.

### 2. Alertas da contagem de visitas (parte U6)

No job `backend`, procure:

```yaml
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts waitlist-alerts; do
```

Troque por:

```yaml
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts waitlist-alerts site-visits-alerts; do
```

Conferi o arquivo nesta etapa com a mesma imagem do `promtool`: 2 regras válidas.

## Publicação do site

O arquivo está em `construction/u5-site-infra/code-generation/textos-prontos/site-publish.yml`, com as instruções ao lado. Antes de rodar:

1. Criar o Environment `mainnet` no GitHub, com o fundador como revisor obrigatório e só o `main`. Hoje o repositório não tem nenhum Environment.
2. Aplicar o Terraform do site.
3. Preencher as variáveis com as saídas do Terraform. Nenhuma é segredo.

A ordem completa e a volta estão em `docs/runbooks/site-publication.md`.

## Artefatos

| Artefato | Marca | Guarda |
|---|---|---|
| Imagens da API, dos apps e do TxSigner | SHA do commit | registro de imagens da AWS, quando houver publicação |
| Saída do build do site | SHA do commit | artefato do run e bucket do site |
| Cobertura da API e relatório do ponta a ponta | run | 7 dias |
| Capturas | run | 14 dias |
| Análise de código e de dependências; relatório de carga | run | 30 dias |

## O que a CI não roda

- **Terraform do site** (`fmt`, `validate`, `test` e Checkov): rodou à mão, verde. Levar para a CI é uma pendência antiga do fundador.
- **Testes das regras de alerta** (`promtool test rules`): rodaram à mão, verdes. A CI só confere se as regras são válidas.
- **Ações em Node 24 e CodeQL v4:** pendência antiga do fundador; não vem deste intent.

## Limitação conhecida das capturas do app

A suíte `apps/web/e2e-captures/` fotografa o scanner sem esperar a lista, então algumas fotos saem ainda carregando. Isso não afeta as capturas do site nem as do admin. Detalhes em `test-results.md`.
