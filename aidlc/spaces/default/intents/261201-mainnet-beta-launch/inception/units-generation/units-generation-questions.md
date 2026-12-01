# Perguntas do Units Generation — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Fontes: `domain-design/components.md` (4 componentes que já existem, sem chamadas novas), `domain-design/decisions.md` (ADR-001 a ADR-004), `requirements-analysis/requirements.md` (FR3.1 SP-07 e FR3.2 SP-17 são o único código novo; o resto é infraestrutura).

## Q1. [Arquiteto] Quantas unidades

A. Uma unidade só, `u1-launch-hardening` (`service`): SP-07 na identidade da API e SP-17 na API, no worker, no TxSigner e nos dois `Dockerfile`, com os dois pontos importantes da revisão do desenho (URL e perfil chegando às conferências de partida; CIDR também nos saltos do `X-Forwarded-For`). Implantação junto com o monólito e o TxSigner, como hoje (recomendado)
B. Duas unidades, uma para SP-07 e outra para SP-17, independentes
X. Other (please specify)

[Answer]: A

## Q2. [Arquiteto] Requisitos de infraestrutura

A. Os requisitos de conta, domínio, implantação, janela, publicação legal e convites (FR1, FR2, FR4 a FR7) não viram unidade de código: seguem para o NFR, o Infrastructure Design, o CI Pipeline e as etapas de operação, que são donos deles (recomendado)
B. Criar uma unidade `packaging` para a IaC
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Unidades:** uma só, `u1-launch-hardening` (`service`), com SP-07 (IP real por CIDR, inclusive nos saltos do `X-Forwarded-For`) e SP-17 (`verify-full` em produção na API, no worker, no TxSigner e nas migrações, com o pacote de CAs do RDS nos dois `Dockerfile`), implantada como hoje [Q1].
- **Infraestrutura:** conta, domínio, implantação, janela, publicação legal e convites não viram unidade de código e seguem para os estágios de infraestrutura e operação [Q2].

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
