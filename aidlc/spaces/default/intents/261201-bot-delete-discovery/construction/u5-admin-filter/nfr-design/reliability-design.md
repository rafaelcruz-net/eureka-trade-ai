# Desenho de confiabilidade — U5 `u5-admin-filter`

Base: `nfr-requirements/reliability-requirements.md` (NFR1.1, NFR7.1, NFR7.2, NFR10.1 a NFR10.6), `performance-requirements.md`, `security-requirements.md`, `scalability-requirements.md`, `observability-requirements.md` e `tech-stack-decisions.md` desta Unit, `functional-design/functional-spec.md` (F2 a F7), `inception/contract-design/contract-summary.md` (C5).

## RD-1 — Sem migração (NFR10.1)

A U5 não tem changeset do Liquibase. O índice que a NFR10.1 previa como possível já existe (SC-2).

## RD-2 — Falhas que impedem a versão (NFR10.2, NFR10.5)

| Falha | Onde | Resposta | Estado |
|---|---|---|---|
| Pesos ativos ilegíveis ou sem versão ativa | `RiskBandLimits.active()` | 503 `RISK_WEIGHTS_UNAVAILABLE` | nada gravado |
| Contagem ilegível (só ao afrouxar) | `DiscoveryUsage.countUsingDefaultFilter()` | 503 `AFFECTED_COUNT_UNAVAILABLE` | nada gravado |
| Auditoria da versão falha | `AuditEventPublisher` na transação do INSERT | 503 | rollback da versão e da chave |

- A versão e a sua auditoria fazem commit juntas. Pelo isolamento padrão do PostgreSQL, o ciclo que lê durante a gravação vê a versão anterior inteira ou a nova inteira.
- Nenhuma dessas falhas é repetida pelo servidor. A pessoa reenvia com uma chave nova.

## RD-3 — Ciclo e tela (NFR10.3, NFR10.4)

- O caminho `FILTER_UNAVAILABLE` do ciclo (U1) não muda.
- A tela trata cada código da tabela de recusas da F4: conflito de versão recarrega a vigente e mantém o que foi digitado; `AFFECTED_COUNT_CHANGED` reabre a confirmação; 503 mostra erro com "Tentar de novo", que reenvia com uma chave nova.

## RD-4 — Ledger só lido (NFR1.1)

`ledger.api.PaperFirstOrder` é implementada por uma classe de leitura no `ledger.infra`, só com SELECT. A regra ArchUnit do ledger que já protege as escritas cobre a classe nova.

## RD-5 — Rollback (NFR10.6)

Voltar a imagem da API remove as rotas novas. As versões criadas continuam no banco e valendo no ciclo. O caminho de volta do filtro é uma versão nova com os valores antigos; o `rollback-runbook.md` ganha uma linha com isso na Geração de Código.

## RD-6 — Determinismo (NFR7.1, NFR7.2)

- `BetaGoalsCalculator` recebe "agora" do `Clock` injetável. Os testes usam relógio fixo.
- O teste da amostra lê o arquivo gravado com o leitor da CoinGecko, sem rede, e compara números como `BigDecimal`, com o mesmo resultado no Linux e no Windows. O arquivo é gravado com fim de linha LF, como manda o `.gitattributes`.
