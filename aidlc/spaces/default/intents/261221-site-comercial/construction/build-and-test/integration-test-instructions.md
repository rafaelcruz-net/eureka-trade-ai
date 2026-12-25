# Testes de integração: intent `261221-site-comercial`

## Fronteiras cobertas

| Fronteira | Onde está o teste | Ambiente |
|---|---|---|
| Rotas públicas, limites, CORS e banco | `WaitlistRouteIT`, `SiteVisitsRouteIT`, `GuestCorsPolicyTest` | PostgreSQL em contêiner |
| Pedido único, guarda de 90 dias e limpeza | `WaitlistStoreIT`, `WaitlistPurgeIT` | idem |
| Privacidade nos logs e nas tabelas | `WaitlistPrivacyIT`, `SiteVisitsPrivacyIT` | idem |
| Convite a partir do pedido | `WaitlistAdministrationIT`, `AdminWaitlistRouteIT` | idem |
| Resumo de visitas e pedidos | `AdminWaitlistSummaryIT` | idem |
| Migrações | `Migration0038IT`, `Migration0039IT` | idem |
| Contratos | `GuestOpenApiContractTest`, `AdminOpenApiContractTest`, `check:api` | sem banco |
| Site, API e admin juntos | `apps/web/e2e/site-waitlist` | Chromium real, na CI |
| Admin em 360 px | `apps/web/e2e/u4-admin-width` | Chromium real, na CI |

## Como rodar

**API:** os comandos estão no `unit-test-instructions.md` de cada parte. A suíte inteira roda com `(cd apps/api && ./mvnw verify)`.

**Ponta a ponta:** `bash scripts/verify.sh`, só na CI, nos jobs `smoke` e `e2e`.

## Cobertura e dados

- O piso é de 80% de linhas na API, no site, no admin, no app e no TxSigner.
- O relógio é injetável, e o banco usa as migrações da aplicação.
- Os e-mails são de `example.com`, e os IPs, das faixas de documentação.
- Nenhum teste usa a AWS, a internet ou dado de pessoa real.
