# Configuração da CI: intent `261221-site-comercial`

A CI cobre o site. As duas trocas que faltavam no `ci.yml` entraram no commit `af86ab7`, a pedido do fundador, depois da aprovação desta etapa (seção "Trocas aplicadas").

## Sources

- `construction/build-and-test/build-and-test-summary.md` e `test-results.md`.
- `code-summary.md` das seis partes: `u1-site-skeleton`, `u2-legal-texts`, `u3-admin-waitlist`, `u4-full-page`, `u5-site-infra` e `u6-visits-conversion`.
- `.github/workflows/` e `.github/dependabot.yml` no commit `af86ab7`.
- Runs do `af86ab7`: `ci` 52198545125 (8 de 8 jobs) e `security` 52198545217 (4 de 4), verdes.
- Run do `c21d49e`: `captures` 51814580048, verde. Do `c21d49e` ao `af86ab7`, fora dos registros, só mudaram o `ci.yml` e um arquivo de teste da API.

## Workflows

| Workflow | Quando roda | Situação |
|---|---|---|
| `ci` | todo PR, todo push para `main` e à mão | em uso; run verde no `af86ab7` |
| `security` | todo PR e todo push para `main` | em uso; já audita os pacotes do site |
| `load-test` | à mão | em uso; cenário `waitlist` já é uma opção |
| `site-captures` | à mão | em uso; run verde no `95a1da2` |
| `captures` | à mão | em uso; run verde no `c21d49e` |
| `site-publish` | à mão, com aprovação | texto pronto; entra perto da primeira publicação |

O Dependabot já acompanha os pacotes e a imagem do `apps/site`, com espera de 5 dias para versões novas de pacotes.

Todos os workflows em uso têm permissão só de leitura e ações fixadas pelo SHA.

## O que cada job do `ci` prova deste intent

| Job | Tempo no `af86ab7` | O que prova |
|---|---|---|
| `backend` | 27,7 min | pedido de convite, contagem de visitas, guarda de 90 dias, textos v5, CORS, listas de rotas, migrações; piso de 80%; regras de alerta do pedido e da contagem de visitas |
| `site` | 0,5 min | lint, formatação, tipos, 371 testes com piso de 80%, build estático, guarda da CSP e peso da página |
| `admin` | 0,9 min | "Lista de espera" e resumo; tipos iguais ao contrato |
| `frontend` | 1,9 min | app sem mudança de comportamento; testes dos cenários de carga e da publicação do site; build do convidado |
| `contract` | 1,0 min | contrato das rotas novas |
| `txsigner` | 1,5 min | sem mudança neste intent |
| `smoke` | 30,0 min | 131 casos de ponta a ponta no Chromium, com o site e a verificação de acessibilidade |
| `e2e` | 29,9 min | os mesmos 131 casos, só no push para `main` |

## Trocas aplicadas

As duas entraram no commit `af86ab7` e rodaram no `ci` 52198545125. Nenhuma pediu ação, permissão ou segredo novo.

| Job | Antes | Agora | No run |
|---|---|---|---|
| `frontend` | só os testes de `scripts/load/` | também os de `scripts/site/` (parte U5) | 195 testes, nenhuma falha |
| `backend` | 8 arquivos de alerta conferidos | também o `site-visits-alerts` (parte U6) | 2 regras válidas |

## Correção do banco de teste da API

O `ci` 51822812253, do commit `fd9a3ee`, ficou vermelho. Um dos 2.230 testes de integração (`RealOpsMigrationIT`) não conseguiu conexão com o banco de teste, cujo teto era de 300. O commit só tinha documentos; a falha era intermitente.

O commit `7572123` subiu o teto para 500, só no banco de teste. O pior caso estimado é de cerca de 430 conexões. No `af86ab7`, os 2.230 testes passaram, sem falta de conexões.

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
