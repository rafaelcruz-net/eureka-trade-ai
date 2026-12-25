# Testes de segurança: intent `261221-site-comercial`

## Varreduras

O workflow `security` roda em todo push: Gitleaks, CodeQL, OWASP Dependency-Check e `pnpm audit` dos três apps. Achado Crítico ou Alto bloqueia. O Checkov roda à mão sobre o Terraform.

## Testes por risco

| Risco | Teste |
|---|---|
| Script de fora ou sem hash na página | `csp.test.ts` e a guarda do build; `site-waitlist` no Chromium |
| Script do tema alterado | `theme-script-guard.test.ts` |
| E-mail ou IP em log, resposta ou tabela | `WaitlistPrivacyIT`, `SiteVisitsPrivacyIT` |
| Descobrir quem pediu convite | `WaitlistRouteIT` |
| Abuso das rotas públicas | `WaitlistIpLimiterTest`, `WaitlistGateFilterTest`, `VisitGateFilterTest` |
| Uso a partir de outro site | `GuestCorsPolicyTest` |
| Resumo ou lista sem ser administrador | `AdminWaitlistSummaryIT`, `AdminWaitlistRouteIT` |
| Corpo cortado ou em partes | `WaitlistGateFilterTest`, `WaitlistRouteIT` |
| Bucket aberto ou papel com permissão a mais | `site.tftest.hcl`, `WorkflowsTest` |
| Política de segurança diferente da do build | `site_guards.tftest.hcl` |

Os comandos estão no `unit-test-instructions.md` de cada parte.

## Fora desta etapa

A resposta real do CloudFront, do certificado e do DNS só pode ser conferida na primeira publicação, pelo `scripts/site/smoke.mjs`.
