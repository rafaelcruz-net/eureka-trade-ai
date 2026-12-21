# Instruções dos testes de integração — textos legais v4

## Fronteiras tocadas

- **Catálogo legal → API:** o `LegalCatalogReader` lê as pastas `terms/v1` a `terms/v4` na partida, e a `LegalActivation` escolhe a versão vigente pelo relógio. Testes: `TermsV4ActivationTest`, `TermsCatalogActivationTest`, `CurrentTermsActivationTest`, `LegalDocumentsControllerViewTest`.
- **Novo aceite:** o `TermsReacceptanceFilter` pede o aceite da versão vigente. Até 2027-06-01 a vigente é a v3, então nada muda para os convidados de hoje. Testes: `TermsV3ReacceptanceTest` e o caso de novo aceite do `TermsV4ActivationTest`.
- **Retenção:** o `retention.tsv` da v4 é igual ao `RetentionCatalog`. Teste: `RetentionConformanceTest`.
- **API → páginas públicas:** `/termos` e `/privacidade` nos dois apps, sem a faixa PAPER. Teste: spec `e2e/legal-documents/smoke.spec.ts`, no `verify.sh`.

## Como rodar

- Os ITs da API rodam no job `backend` da CI (`mvnw verify`, com Testcontainers).
- O spec de ponta a ponta roda nos jobs `smoke` e `e2e` (`bash scripts/verify.sh`).
- Localmente, só as classes escopadas de `unit-test-instructions.md`.
