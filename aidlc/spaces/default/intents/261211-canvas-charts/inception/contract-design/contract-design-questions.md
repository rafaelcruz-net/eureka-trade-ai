# Desenho de contratos — Gráficos do canvas — Perguntas

Base:
- `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (U1 → U2 → U3);
- `inception/domain-design/components.md`;
- `inception/requirements-analysis/requirements.md`;
- o contrato de hoje `apps/api/openapi/openapi-guest.yaml`.

Convenções do contrato de hoje, que valem sem pergunta:
- rotas sob `/api/v1/`;
- valores decimais exatos em texto (`pattern: ^-?\d+(\.\d+)?$`);
- dado ausente como união discriminada por `status` (`KNOWN` ou `UNKNOWN`, como `MarketValue` e `PnlAmount`);
- erros em `application/problem+json` com código legível (`VALIDATION_FAILED`, `NOT_FOUND`, `SERVICE_UNAVAILABLE`, `RATE_LIMITED`);
- `additionalProperties: false`;
- tipos do frontend gerados do contrato;
- mudanças só aditivas na versão `v1`;
- entre módulos Java, as interfaces públicas são contratos de esquema compartilhado (`project.md`, Corrections).

## Q1. Como o app pede a tendência dos tokens da página?

A página tem até 100 tokens, cada um identificado por `chain` e `mint`, com cerca de 50 caracteres. A lista com 100 tokens dá cerca de 5 KB de endereço.

A. `GET /api/v1/scanner/trends?tokens=solana:<mint>,solana:<mint>,...`, com no máximo 100. É uma leitura sem corpo, sem chave de idempotência e sem os filtros de escrita, e devolve `400 VALIDATION_FAILED` acima de 100 ou com token mal formado (recomendada: segue o padrão das leituras de hoje, e 5 KB cabem no limite de endereço do balanceador e do Next.js)
B. `POST /api/v1/scanner/trends` com a lista no corpo
C. A leitura recebe os mesmos filtros, a ordem e o cursor da lista e o servidor refaz a página
X. Other (please specify)

[Answer]: A

## Q2. Onde fica a rota da série de preço do detalhe?

A. `GET /api/v1/tokens/{chain}/{mint}/price-history?window=1h|4h|1D`, ao lado da rota de avaliação de hoje (`/api/v1/tokens/{chain}/{mint}/assessment`), que o painel de detalhe já lê (recomendada)
B. `GET /api/v1/scanner/tokens/{chain}/{mint}/price-history?window=...`
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a tendência é pedida por `GET /api/v1/scanner/trends?tokens=solana:<mint>,...`, com no máximo 100 tokens e sem corpo. Acima de 100, ou com token mal formado, a resposta é `400 VALIDATION_FAILED`.
- Q2: a série de preço fica em `GET /api/v1/tokens/{chain}/{mint}/price-history?window=1h|4h|1D`, ao lado da rota de avaliação.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
