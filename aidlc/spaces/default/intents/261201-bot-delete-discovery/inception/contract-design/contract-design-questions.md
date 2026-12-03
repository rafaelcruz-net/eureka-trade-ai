# Contract Design — Perguntas

As Units rodam nos mesmos executáveis (Q2 da geração de Units). Os contratos que importam são: a API REST que os apps web e admin consomem (`openapi-guest.yaml` e `openapi-admin.yaml`) e as interfaces Java públicas entre módulos, que este projeto já trata como contrato de esquema compartilhado (regra aprendida no intent `261026-memetrade-saas-mvp`).

## Q1. [Arquitetura] Que mecanismo cada fronteira usa?

A. REST em `/api/v1` para os apps web e admin, nos dois arquivos OpenAPI atuais; interfaces Java públicas (`bots.api`, `discovery.api`, `decision.api`, `realexecution.api`, `ledger.api`, `identity.api`) como contratos de esquema compartilhado entre os módulos; nenhum evento novo
B. O mesmo, mas com um evento assíncrono do `bots` para o `realexecution` no encerramento de posições
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Qual a política de versão e de mudança que quebra?

A. Só mudanças aditivas em `/api/v1`: campos novos opcionais, clientes ignoram campos desconhecidos, valores novos de enum documentados; uma quebra exige rota nova; os tipos do frontend são gerados do contrato e a CI falha numa quebra
B. Abrir `/api/v2` para as rotas de bots
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Como ficam erros, idempotência e repetição?

A. Erros em RFC 7807 com códigos novos estáveis (exclusão recusada, conflito 409, janela do desfazer encerrada, aceite do REAL exigido, filtro abaixo do mínimo, conflito de versão do filtro, contagem de afetados mudou, pedido de encerramento já aberto); todo comando novo aceita `Idempotency-Key`; o cliente só repete operação idempotente
B. Erros sem códigos novos, só com o status HTTP
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- REST em `/api/v1` nos dois OpenAPI atuais para os apps web e admin; interfaces Java públicas como contratos de esquema compartilhado entre os módulos; nenhum evento novo (Q1)
- Só mudanças aditivas em `/api/v1`; quebra exige rota nova; tipos do frontend gerados do contrato e CI falha numa quebra (Q2)
- Erros em RFC 7807 com códigos novos estáveis; `Idempotency-Key` em todo comando novo; o cliente só repete operação idempotente (Q3)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
