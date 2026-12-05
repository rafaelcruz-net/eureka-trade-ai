# Pipeline de entrega — U5 `u5-admin-filter`

Base: `nfr-design/logical-components.md` (testes por padrão), `security-design.md` (SD-6), `reliability-design.md` (RD-1, RD-5), `performance-design.md` (PD-3), `scalability-design.md` e `observability-design.md` desta Unit, `functional-design/functional-spec.md` (F7), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C5) e `infrastructure-design-questions.md` (Q1, Q2).

## Build e testes (workflow `ci`, sem mudança de arquivo)

| Job | O que a U5 acrescenta | Portão |
|---|---|---|
| `backend` | testes de unidade (`DefaultFilterPolicy`, `BetaGoalsCalculator`), integração (rotas, idempotência por recusa, concorrência, auditoria, desempenho com `EXPLAIN`), ArchUnit (exceção estreita para `ledger.api.PaperFirstOrder`, chamadores restritos, sem UPDATE ou DELETE em `default_filter_version`, aresta `discovery → audit.api`) | `mvnw verify` verde, JaCoCo 80% |
| `admin` | Jest das telas M9 e de metas; `check:api` com o `openapi-admin.yaml` novo | lint, tipos, Jest 80%, `check:api` |
| `contract` | testes de contrato do `openapi-admin.yaml` com as quatro rotas e os códigos | verde |
| `smoke` e `e2e` | spec `e2e/zz-admin-default-filter`, quando o responsável o acrescenta ao `verify.sh` depois de `zz-real-close-delete` (Q2) | `verify.sh` verde |
| `security` | Gitleaks cobre a amostra da CoinGecko quando ela entrar (SD-6) | sem achado |

A U5 não altera arquivos de `.github/workflows/` (só o responsável os altera). A linha nova do `verify.sh` é do responsável, como nas Units anteriores.

## Amostra da CoinGecko (antes dos convites)

1. O fundador roda `bash scripts/record-coingecko-sample.sh` com a chave da CoinGecko no `.env` dele.
2. O comando grava `apps/api/src/test/resources/discovery/coingecko-sample.json` e roda o teste da amostra na hora; o fundador vê se pelo menos 1 token passa e a cobertura de cada campo.
3. O commit da amostra traz junto o teste `CoinGeckoSampleFilterTest`, que passa a rodar no job `backend`.
4. Até isso acontecer, a pendência fica no relatório de validação do intent e bloqueia os convites (BR5.1).

## Implantação

1. Commit em `main` com `ci` e `security` verdes.
2. Implantação normal pelo `deploy.yml` no Environment `mainnet`, com a aprovação do fundador. A U5 não exige `load-test` por si (NFR4.8); o intent inteiro exige, por causa das Units do REAL.
3. Atualização rolling da API e do admin, smoke da implantação e janela de observação de 10 minutos (team.md, Deployment).
4. Sem flag e sem passo do TxSigner por causa da U5.

## Rollback

- Volta a imagem anterior da API e do admin, pelo caminho de rollback existente. Não há migração para desfazer (RD-1).
- As versões do filtro criadas continuam valendo. Para voltar o filtro, o fundador cria uma versão com os valores antigos na tela M9, ou, sem a tela, pela rota com a imagem nova reimplantada. Nenhuma versão é apagada (RD-5).
- O `rollback-runbook.md` ganha essa linha na Geração de Código.

## Segredos

- Nenhum segredo novo na CI nem na mainnet. A chave da CoinGecko já existe na mainnet para o coletor; a gravação da amostra usa só a cópia local do fundador e nunca entra no repositório.
