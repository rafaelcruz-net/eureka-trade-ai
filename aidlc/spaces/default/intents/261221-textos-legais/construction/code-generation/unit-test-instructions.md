# Instruções dos testes de unidade — textos legais v4

Estratégia `Minimal` (escopo `express`): um teste por requisito, no nível mais estreito; os testes existentes continuam verdes. A ativação e o novo aceite são lógica de dados pessoais: os testes deles são escritos antes dos textos (`team.md`, Testing Posture).

## Ferramentas

- API: JUnit 5 e AssertJ, no `mvnw` do `apps/api`; os testes do catálogo leem as pastas de `src/main/resources/terms/` pelo `LegalCatalogReader` e usam relógio fixo (`Clock.fixed`), sem rede e sem banco.
- Apps web: Jest com Testing Library (`apps/web` e `apps/admin`).
- Ponta a ponta: Playwright, pelo `scripts/verify.sh`, só na CI.

## Comandos (só os testes deste trabalho)

API (de dentro de `apps/api`):

```bash
./mvnw -q test -Dtest='TermsV4ActivationTest,TermsV4ContentTest,TermsV3ContentTest,LegalTextContentTest,RetentionConformanceTest,TermsProhibitedTermsTest,CurrentTermsActivationTest,TermsCatalogActivationTest' -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true
```

Apps web (de dentro de cada app):

```bash
# apps/web
npx --no-install jest src/features/legal/LegalDocument.test.tsx
# apps/admin
npx --no-install jest src/features/legal/LegalDocument.test.tsx
```

Ponta a ponta: `apps/web/e2e/legal-documents/smoke.spec.ts` roda na CI (jobs `smoke` e `e2e`); o `verify.sh` não roda na máquina local, que não tem memória para ele.

## Testes novos e ajustados

| Teste | O que confere | Requisitos |
|---|---|---|
| `TermsV4ActivationTest` (novo, antes dos textos) | v3 vigente até 2027-05-31T23:59:59Z e v4 ignorada como futura; v4 vigente em 2027-06-01; só a v4 marcada; sem os campos de implantação na produção, vale a v3; depois da vigência, aceite da v3 pede novo aceite e a carteira do bot segue liberada | FR1.1, FR1.3, FR1.4, FR6.1, NFR2 |
| `TermsV4ContentTest` (novo, antes dos textos) | controladora, CNPJ, endereço completo (com "São Paulo, SP" e "04282-000"), encarregado e e-mail; 18 anos, lei e foro; seções novas dos termos; direitos da LGPD com portabilidade e ANPD; operadores e transferência; armazenamento do navegador; feedback na anonimização; sem "MemeTrade Analytics"; sem promessa de lucro; resumos de 5 a 7 tópicos; retenção igual à v3 | FR2, FR3, FR4, NFR3 |
| `TermsV3ContentTest` (um caso ajustado) | a v4 é a única marcada; a v3 deixou de ser marcada e mantém a vigência de 2026-11-20 | FR1.1 |
| `LegalDocument.test.tsx` do web (dois casos ajustados) e do admin (um caso ajustado) | a faixa `legal-paper-notice` não aparece | FR5.1 |
| `e2e/legal-documents/smoke.spec.ts` (ajustado) | a faixa não aparece nas páginas públicas | FR5.1 |

## Cobertura

O piso de 80% de linhas continua (JaCoCo na API; Jest em cada app). Este trabalho tira código de interface e acrescenta textos e testes; a cobertura não pode baixar.

## Dados de teste

Os textos da v4 usam os dados reais da controladora, que são públicos (razão social, CNPJ, endereço e e-mail de contato). Nenhuma carteira, chave ou dado pessoal real entra nos testes.
