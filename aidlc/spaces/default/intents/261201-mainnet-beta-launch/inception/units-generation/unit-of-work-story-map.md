# Mapa de requisitos por unidade — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Estágio: Units Generation. Data: 2026-12-01. Sem `stories.md`: as linhas são os `FRn.m` de `requirements.md`.

## Sources

- `inception/requirements-analysis/requirements.md` (FR1.1 a FR7.3); `unit-of-work.md` deste estágio.

## Mapa

| Requisito | Unit ID | Directory | Observação |
|---|---|---|---|
| FR3.1 | U1 | u1-launch-hardening | SP-07: IP real por CIDR |
| FR3.2 | U1 | u1-launch-hardening | SP-17: `verify-full` em produção |

Os demais requisitos não são código e não têm unidade: FR1 e FR2 (conta, região e domínio) ficam com o Infrastructure Design e o Environment Provisioning; FR3.3 está fora do escopo (condição para ligar o REAL); FR4 (implantação) com o CI Pipeline e o Deployment Pipeline; FR5 (fatia de ponta a ponta e janela) com o Deployment Execution e o Observability Setup; FR6 (campos legais) com o Infrastructure Design (variáveis da tarefa); FR7 (convites) já existe no admin e é processo do fundador.

## Ordem dentro da U1

1. SP-07 no `ClientIpResolver` e no `InternalNetworks` (com os testes de regressão).
2. SP-17 na configuração do datasource, no `RuntimeSettingsGuard`, no `ProductionChecks` e nos dois `Dockerfile`.

## Conferência

Todo requisito de código tem unidade (FR3.1 e FR3.2), e a única unidade tem linhas.
