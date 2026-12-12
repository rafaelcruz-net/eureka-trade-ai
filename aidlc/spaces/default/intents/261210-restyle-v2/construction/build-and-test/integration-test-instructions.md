# Instruções dos testes de integração — Reestilização v2

Base: os `code-summary.md` e `unit-test-instructions.md` das cinco Units, `inception/contract-design/contract-summary.md` (C1 a C4) e `team.md` (Testing Posture).

A estratégia do intent é `Standard`. As fronteiras deste intent são entre as Units e entre os dois apps, mais a API de hoje, que não muda (C4).

## Fronteiras e como cada uma é testada

| Fronteira | Contrato | Teste |
|---|---|---|
| Tema do web ↔ tema do admin | C1: só as linhas `admin_*` diferem | `apps/web/src/app/theme.test.ts` e `apps/admin/src/app/theme.test.ts` (paridade linha a linha, com a lista nomeada) |
| Runtime do tema web ↔ admin | C2: cópia byte a byte | `apps/admin/src/lib/theme/parity.test.ts` |
| Selo e kit web ↔ admin | C3: cópia byte a byte | `apps/admin/src/lib/theme/parity.test.ts` e os testes do kit nos dois apps |
| Telas ↔ API guest e admin | C4: sem mudança | `check:api` dos dois apps no job `contract` e no job `admin` da CI; os testes Jest das telas com os mocks do contrato gerado |
| Navegador ↔ web e admin ↔ API ↔ banco | a fatia de ponta a ponta | `bash scripts/verify.sh` (todos os specs de Playwright, sem mudança, inclusive `theme-first-paint`, `u3-real-csp`, `u4-admin-width`, `u8-admin-feedback`, `real-ui` e `legal-documents`) |

## Como rodar

Os testes de integração de código (paridade e contrato):

```
cd apps/web   && npx -y pnpm@10.18.3 exec jest src/app/theme.test.ts
cd apps/admin && npx -y pnpm@10.18.3 exec jest src/app/theme.test.ts src/lib/theme
```

A integração completa, com o ambiente em Docker:

```
bash scripts/verify.sh
```

## Cobertura esperada

O piso de 80% de linhas do Jest vale em cada app e é conferido pela suíte completa com `--coverage`. A integração de ponta a ponta não tem piso de cobertura. Ela precisa de todos os specs do `verify.sh` verdes, sem mudança.

## Dados e ambiente

- **Dados de teste:** as fixtures de hoje, sem carteira, mint ou pessoa real.
- **Ambiente de ponta a ponta:** o do `verify.sh`, com o adaptador de mercado simulado, o validador Solana local e o KMS simulado. Nenhum teste usa rede real.

## Assumptions & Open Questions

None.
