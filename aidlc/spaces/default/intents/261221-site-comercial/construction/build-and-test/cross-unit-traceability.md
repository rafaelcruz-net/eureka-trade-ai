# Rastreabilidade final entre as partes: intent `261221-site-comercial`

Comando: `aidlc engine sensor-traceability --stage build-and-test`.

## Veredito

**Passa.** Nenhum requisito ou critério de aceite está sem cobertura.

Cobertura aqui quer dizer que existe código, teste ou documento para o item. Três critérios têm a peça pronta, mas ainda sem o run que os prova: AC1.1.4 e AC8.2.2 (capturas) e AC8.3.2 (carga). Eles estão como `Unverified` na matriz de `build-and-test-summary.md`.

Um critério não se aplica: AC6.1.2, porque o fundador escolheu a v5 dos textos.

Os testes `*.test.tsx` do site e do admin rodam em jsdom. Os de `apps/web/e2e/` rodam no Chromium real, na CI.

## Cobertura por item

| ID | Coberto por |
|---|---|
| FR1.1 | AC1.1.1, AC1.1.2, AC1.1.3, AC1.1.4 |
| FR1.2 | AC1.2.1, AC1.2.2, AC1.2.3, AC1.2.4 |
| FR1.3 | AC1.3.1, AC1.3.2, AC1.3.3 |
| FR1.4 | AC1.1.1, AC1.1.2, AC1.1.3, AC1.1.4, AC1.3.1, AC1.3.2, AC1.3.3, AC1.4.1, AC1.4.2, AC1.4.3, AC1.4.4 |
| FR1.5 | AC1.5.1, AC1.5.2, AC1.5.3 |
| FR1.6 | AC1.1.1, AC1.1.2, AC1.1.3, AC1.1.4 |
| FR1.7 | AC1.4.1, AC1.4.2, AC1.4.3, AC1.4.4 |
| FR1.8 | AC1.6.1, AC1.6.2, AC1.6.3 |
| FR2.1 | AC2.1.1, AC2.1.2, AC2.1.3, AC2.1.4 |
| FR2.2 | AC2.1.1, AC2.1.2, AC2.1.3, AC2.1.4 |
| FR2.3 | AC2.3.1, AC2.3.2, AC2.3.3 |
| FR2.4 | AC2.1.1, AC2.1.2, AC2.1.3, AC2.1.4 |
| FR2.5 | AC2.2.1, AC2.2.2, AC2.2.3, AC2.2.4 |
| FR2.6 | AC2.2.1, AC2.2.2, AC2.2.3, AC2.2.4 |
| FR2.7 | AC2.1.1, AC2.1.2, AC2.1.3, AC2.1.4 |
| FR3.1 | AC3.1.1, AC3.1.2, AC3.1.3, AC3.1.4 |
| FR3.2 | AC3.1.1, AC3.1.2, AC3.1.3, AC3.1.4, AC4.2.1, AC4.2.2, AC4.2.3, AC4.2.4, AC4.2.5 |
| FR3.3 | AC4.3.1, AC4.3.2, AC4.3.3, AC4.3.4 |
| FR3.4 | AC3.1.1, AC3.1.2, AC3.1.3, AC3.1.4 |
| FR4.1 | AC4.1.1, AC4.1.2, AC4.1.3, AC4.1.4, AC4.1.5 |
| FR4.2 | AC4.1.1, AC4.1.2, AC4.1.3, AC4.1.4, AC4.1.5 |
| FR4.3 | AC4.1.1, AC4.1.2, AC4.1.3, AC4.1.4, AC4.1.5 |
| FR4.4 | AC4.2.1, AC4.2.2, AC4.2.3, AC4.2.4, AC4.2.5 |
| FR4.5 | AC4.3.1, AC4.3.2, AC4.3.3, AC4.3.4 |
| FR4.6 | AC4.2.1, AC4.2.2, AC4.2.3, AC4.2.4, AC4.2.5, AC4.3.1, AC4.3.2, AC4.3.3, AC4.3.4 |
| FR4.7 | AC4.1.1, AC4.1.2, AC4.1.3, AC4.1.4, AC4.1.5 |
| FR4.8 | AC4.2.1, AC4.2.2, AC4.2.3, AC4.2.4, AC4.2.5, AC4.3.1, AC4.3.2, AC4.3.3, AC4.3.4 |
| FR4.9 | AC4.1.1, AC4.1.2, AC4.1.3, AC4.1.4, AC4.1.5 |
| FR5.1 | AC5.1.1, AC5.1.2, AC5.1.3, AC5.1.4, AC5.1.5 |
| FR5.2 | AC5.1.1, AC5.1.2, AC5.1.3, AC5.1.4, AC5.1.5 |
| FR5.3 | AC5.1.1, AC5.1.2, AC5.1.3, AC5.1.4, AC5.1.5 |
| FR5.4 | AC5.2.1, AC5.2.2, AC5.2.3, AC5.2.4, AC5.2.5 |
| FR5.5 | AC5.2.1, AC5.2.2, AC5.2.3, AC5.2.4, AC5.2.5 |
| FR6.1 | AC6.1.1, AC6.1.2, AC6.1.3, AC6.1.4 |
| FR6.2 | AC6.1.1, AC6.1.2, AC6.1.3, AC6.1.4 |
| FR6.3 | AC6.1.1, AC6.1.2, AC6.1.3, AC6.1.4 |
| FR6.4 | AC6.2.1, AC6.2.2, AC6.2.3, AC6.2.4 |
| FR7.1 | AC7.1.1, AC7.1.2, AC7.1.3 |
| FR7.2 | AC7.1.1, AC7.1.2, AC7.1.3 |
| FR7.3 | AC7.2.1, AC7.2.2, AC7.2.3 |
| FR8.1 | AC8.1.1, AC8.1.2, AC8.1.3, AC8.1.4, AC8.1.5 |
| FR8.2 | AC8.2.1, AC8.2.2 |
| FR8.3 | AC8.3.1, AC8.3.2 |
| NFR1 | u1-site-skeleton NFR1.1, u1-site-skeleton NFR1.6, u1-site-skeleton NFR1.2, u1-site-skeleton NFR1.3, u1-site-skeleton NFR1.4, u1-site-skeleton NFR1.5, u5-site-infra NFR1.4, u5-site-infra NFR1.7, u5-site-infra NFR1.8, u5-site-infra NFR1.9, u5-site-infra NFR1.1, u5-site-infra NFR1.3, u5-site-infra NFR1.5, u5-site-infra NFR1.2, u5-site-infra NFR1.6, u6-visits-conversion NFR1.1, u6-visits-conversion NFR1.2 |
| NFR2 | u1-site-skeleton NFR2.1, u1-site-skeleton NFR2.2, u1-site-skeleton NFR2.3, u6-visits-conversion NFR2.1 |
| NFR3 | u1-site-skeleton NFR3.3, u1-site-skeleton NFR3.1, u1-site-skeleton NFR3.2, u1-site-skeleton NFR3.4, u1-site-skeleton NFR3.7, u1-site-skeleton NFR3.5, u1-site-skeleton NFR3.6, u5-site-infra NFR3.1, u6-visits-conversion NFR3.1, u6-visits-conversion NFR3.4, u6-visits-conversion NFR3.2, u6-visits-conversion NFR3.3 |
| NFR4 | u1-site-skeleton NFR4.1, u1-site-skeleton NFR4.6, u1-site-skeleton NFR4.2, u1-site-skeleton NFR4.3, u1-site-skeleton NFR4.4, u1-site-skeleton NFR4.5, u1-site-skeleton NFR4.7, u1-site-skeleton NFR4.8, u5-site-infra NFR4.1, u6-visits-conversion NFR4.1, u6-visits-conversion NFR4.5, u6-visits-conversion NFR4.7, u6-visits-conversion NFR4.2, u6-visits-conversion NFR4.3, u6-visits-conversion NFR4.4, u6-visits-conversion NFR4.6 |
| NFR5 | u1-site-skeleton NFR5.1, u1-site-skeleton NFR5.3, u1-site-skeleton NFR5.2, u5-site-infra NFR5.2, u5-site-infra NFR5.1, u6-visits-conversion NFR5.1, u6-visits-conversion NFR5.2 |
| NFR6 | u1-site-skeleton NFR6.1, u1-site-skeleton NFR6.2, u6-visits-conversion NFR6.3, u6-visits-conversion NFR6.1, u6-visits-conversion NFR6.2 |
| NFR7 | u1-site-skeleton NFR7.1, u1-site-skeleton NFR7.2, u1-site-skeleton NFR7.3, u1-site-skeleton NFR7.4, u1-site-skeleton NFR7.5, u1-site-skeleton NFR7.6, u1-site-skeleton NFR7.7, u1-site-skeleton NFR7.8, u1-site-skeleton NFR7.9, u1-site-skeleton NFR7.10, u1-site-skeleton NFR7.11, u6-visits-conversion NFR7.1, u6-visits-conversion NFR7.2, u6-visits-conversion NFR7.7, u6-visits-conversion NFR7.3, u6-visits-conversion NFR7.4, u6-visits-conversion NFR7.5, u6-visits-conversion NFR7.6, u6-visits-conversion NFR7.8 |
| NFR8 | u1-site-skeleton NFR8.1, u1-site-skeleton NFR8.2, u1-site-skeleton NFR8.3, u1-site-skeleton NFR8.4, u1-site-skeleton NFR8.5, u1-site-skeleton NFR8.6, u1-site-skeleton NFR8.7, u5-site-infra NFR8.1, u5-site-infra NFR8.2, u6-visits-conversion NFR8.1, u6-visits-conversion NFR8.2, u6-visits-conversion NFR8.3, u6-visits-conversion NFR8.4 |
| NFR9 | u1-site-skeleton NFR9.1, u5-site-infra NFR9.1, u6-visits-conversion NFR9.1 |
| NFR10 | u1-site-skeleton NFR10.5, u1-site-skeleton NFR10.6, u1-site-skeleton NFR10.1, u1-site-skeleton NFR10.2, u1-site-skeleton NFR10.3, u1-site-skeleton NFR10.4, u5-site-infra NFR10.5, u5-site-infra NFR10.6, u5-site-infra NFR10.1, u5-site-infra NFR10.2, u5-site-infra NFR10.3, u5-site-infra NFR10.4, u5-site-infra NFR10.7, u5-site-infra NFR10.8, u6-visits-conversion NFR10.1, u6-visits-conversion NFR10.2, u6-visits-conversion NFR10.3 |
| NFR11 | u1-site-skeleton NFR11.1, u5-site-infra NFR11.1, u5-site-infra NFR11.2, u5-site-infra NFR11.3, u6-visits-conversion NFR11.1 |
| AC1.1.1 | u4-full-page: `apps/site/src/Page.tsx` |
| AC1.1.2 | u4-full-page: `apps/site/src/features/preview/AppPreview.tsx` |
| AC1.1.3 | u1-site-skeleton: `apps/site/src/lib/i18n/messages.test.ts`; u4-full-page: `apps/site/src/lib/i18n/messages.test.ts` |
| AC1.1.4 | u1-site-skeleton: `aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md` |
| AC1.2.1 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts` |
| AC1.2.2 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts` |
| AC1.2.3 | u1-site-skeleton: `apps/site/src/components/ThemeToggle.test.tsx` |
| AC1.2.4 | u1-site-skeleton: `apps/site/src/lib/theme/theme-script-guard.test.ts` |
| AC1.3.1 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts`; u4-full-page: `apps/site/src/sections/layout.tsx` |
| AC1.3.2 | u1-site-skeleton: `apps/site/src/Page.tsx`; u4-full-page: `apps/site/src/sections/Header.tsx` |
| AC1.3.3 | u4-full-page: `apps/site/src/features/preview/AppPreview.tsx` |
| AC1.4.1 | u1-site-skeleton: `apps/site/src/Page.tsx`; u4-full-page: `apps/site/src/Page.tsx` |
| AC1.4.2 | u4-full-page: `apps/site/src/features/faq/FaqAccordion.tsx` |
| AC1.4.3 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts`; u4-full-page: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts` |
| AC1.4.4 | u1-site-skeleton: `apps/site/src/app/theme.test.ts`; u4-full-page: `apps/site/src/app/theme.test.ts` |
| AC1.5.1 | u1-site-skeleton: `apps/site/src/Page.tsx`; u4-full-page: `apps/site/src/sections/Header.tsx` |
| AC1.5.2 | u1-site-skeleton: `apps/site/src/Page.tsx`; u4-full-page: `apps/site/src/sections/Footer.tsx` |
| AC1.5.3 | u1-site-skeleton: `apps/site/src/activate.tsx`; u4-full-page: `apps/site/src/activate.tsx` |
| AC1.6.1 | u1-site-skeleton: `apps/site/src/Page.tsx`; u4-full-page: `apps/site/src/features/faq/FaqAccordion.tsx` |
| AC1.6.2 | u1-site-skeleton: `apps/site/src/app/site-theme.css`; u4-full-page: `apps/site/src/sections/Hero.tsx` |
| AC1.6.3 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts`; u4-full-page: `apps/site/src/Page.tsx` |
| AC1.7.1 | u1-site-skeleton: `apps/site/scripts/csp.test.ts` |
| AC1.7.2 | u1-site-skeleton: `apps/site/scripts/csp.ts` |
| AC1.7.3 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts` |
| AC1.7.4 | u1-site-skeleton: `apps/web/e2e/site-waitlist/site-waitlist.spec.ts` |
| AC2.1.1 | u1-site-skeleton: `apps/site/src/features/invite/InviteForm.tsx` |
| AC2.1.2 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/domain/EmailAddressTest.java` |
| AC2.1.3 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistStoreIT.java` |
| AC2.1.4 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/identity/web/GuestCorsPolicyTest.java` |
| AC2.2.1 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistStoreIT.java` |
| AC2.2.2 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistStoreIT.java` |
| AC2.2.3 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRouteIT.java` |
| AC2.2.4 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistStoreIT.java` |
| AC2.3.1 | u1-site-skeleton: `apps/site/src/features/invite/InviteForm.tsx` |
| AC2.3.2 | u1-site-skeleton: `apps/site/src/features/invite/InviteForm.tsx` |
| AC2.3.3 | u1-site-skeleton: `apps/site/src/features/invite/InviteForm.tsx` |
| AC2.4.1 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRouteIT.java`; u6-visits-conversion: `apps/api/src/test/java/com/memetrade/sitevisits/SiteVisitsRouteIT.java` |
| AC2.4.2 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRouteIT.java`; u6-visits-conversion: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRouteIT.java` |
| AC2.4.3 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistPrivacyIT.java`; u6-visits-conversion: `apps/api/src/test/java/com/memetrade/sitevisits/SiteVisitsPrivacyIT.java` |
| AC2.4.4 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/tenancy/RouteRegistryTest.java`; u6-visits-conversion: `apps/api/src/test/java/com/memetrade/tenancy/RouteRegistryTest.java` |
| AC2.4.5 | u1-site-skeleton: `infra/observability/tests/waitlist-alerts.test.yml`; u6-visits-conversion: `infra/observability/site-visits-alerts.yml` |
| AC3.1.1 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistPurgeIT.java` |
| AC3.1.2 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistPurgeIT.java` |
| AC3.1.3 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRequestsIT.java` |
| AC3.1.4 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/privacy/RetentionConformanceTest.java` |
| AC4.1.1 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC4.1.2 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC4.1.3 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC4.1.4 | u3-admin-waitlist: `apps/admin/src/lib/format.ts` |
| AC4.1.5 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC4.2.1 | u3-admin-waitlist: `apps/admin/src/features/waitlist/InviteFromWaitlistDialog.tsx` |
| AC4.2.2 | u3-admin-waitlist: `apps/api/src/main/java/com/memetrade/waitlist/domain/WaitlistAdministration.java` |
| AC4.2.3 | u3-admin-waitlist: `apps/admin/src/features/waitlist/InviteFromWaitlistDialog.tsx` |
| AC4.2.4 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC4.2.5 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC4.3.1 | u3-admin-waitlist: `apps/api/src/main/java/com/memetrade/waitlist/domain/WaitlistAdministration.java` |
| AC4.3.2 | u3-admin-waitlist: `apps/admin/src/features/waitlist/DeleteWaitlistRequestDialog.tsx` |
| AC4.3.3 | u3-admin-waitlist: `apps/admin/src/features/waitlist/DeleteWaitlistRequestDialog.tsx` |
| AC4.3.4 | u3-admin-waitlist: `apps/admin/src/features/waitlist/WaitlistPage.tsx` |
| AC5.1.1 | u6-visits-conversion: `apps/api/src/test/java/com/memetrade/sitevisits/SiteVisitsStoreIT.java` |
| AC5.1.2 | u6-visits-conversion: `apps/api/src/test/java/com/memetrade/sitevisits/SiteVisitsPrivacyIT.java` |
| AC5.1.3 | u6-visits-conversion: `apps/api/src/test/java/com/memetrade/sitevisits/domain/DeclaredRobotTest.java` |
| AC5.1.4 | u6-visits-conversion: `apps/site/src/client.test.tsx` |
| AC5.1.5 | u6-visits-conversion: `apps/api/src/test/java/com/memetrade/sitevisits/SiteVisitsRouteIT.java` |
| AC5.2.1 | u6-visits-conversion: `apps/admin/src/features/waitlist/waitlist-summary.test.tsx` |
| AC5.2.2 | u6-visits-conversion: `apps/admin/src/lib/percent.test.ts` |
| AC5.2.3 | u6-visits-conversion: `apps/admin/src/lib/percent.test.ts` |
| AC5.2.4 | u6-visits-conversion: `apps/api/src/test/java/com/memetrade/administration/AdminWaitlistSummaryIT.java` |
| AC5.2.5 | u6-visits-conversion: `apps/admin/src/features/waitlist/waitlist-summary.test.tsx` |
| AC6.1.1 | u2-legal-texts: `apps/api/src/main/resources/terms/v5/privacy.txt` |
| AC6.1.2 | N/A: u2-legal-texts/code-generation: o fundador escolheu a v5 mesmo com a aprovação antes de 2027-01-01 (Q2 do desenho) |
| AC6.1.3 | u2-legal-texts: `apps/api/src/main/resources/terms/v5/version.properties` |
| AC6.1.4 | u2-legal-texts: `apps/site/src/Page.tsx` |
| AC6.2.1 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRouteOffIT.java` |
| AC6.2.2 | u1-site-skeleton: `apps/api/src/test/java/com/memetrade/waitlist/WaitlistRouteIT.java` |
| AC6.2.3 | u1-site-skeleton: `apps/api/src/main/java/com/memetrade/waitlist/web/WaitlistGateFilter.java` |
| AC6.2.4 | u1-site-skeleton: `apps/site/README.md` |
| AC7.1.1 | u5-site-infra: `infra/terraform/tests/site.tftest.hcl` |
| AC7.1.2 | u5-site-infra: `infra/terraform/modules/site/main.tf` |
| AC7.1.3 | u5-site-infra: `docs/runbooks/site-publication.md` |
| AC7.2.1 | u5-site-infra: `aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/code-generation/textos-prontos/site-publish.yml` |
| AC7.2.2 | u5-site-infra: `aidlc/spaces/default/intents/261221-site-comercial/construction/u5-site-infra/code-generation/textos-prontos/site-publish.yml` |
| AC7.2.3 | u5-site-infra: `scripts/site/smoke.mjs` |
| AC8.1.1 | u1-site-skeleton: `aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/textos-prontos/ci.yml.md` |
| AC8.1.2 | u1-site-skeleton: `aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/textos-prontos/security.yml.md` |
| AC8.1.3 | u1-site-skeleton: `apps/site/src/lib/dependencies.test.ts` |
| AC8.1.4 | u1-site-skeleton: `aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md` |
| AC8.1.5 | u1-site-skeleton: `aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md` |
| AC8.2.1 | u1-site-skeleton: `apps/site/captures/captures.spec.ts` |
| AC8.2.2 | u1-site-skeleton: `aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md` |
| AC8.3.1 | u1-site-skeleton: `scripts/load/load-test-waitlist.test.mjs`; u6-visits-conversion: `scripts/load/load-test-waitlist.test.mjs` |
| AC8.3.2 | u1-site-skeleton: `scripts/load/waitlist.mjs`; u6-visits-conversion: `scripts/load/waitlist.mjs` |
