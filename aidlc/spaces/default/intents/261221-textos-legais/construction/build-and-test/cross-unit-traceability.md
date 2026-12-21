# Rastreabilidade — textos legais v4

Trabalho sem Units (escopo `express`). Resultado de `aidlc engine sensor-traceability --stage build-and-test`: **pass**, nenhum requisito sem cobertura.

| ID | Alvo | Prova na CI |
|---|---|---|
| FR1.1 | `terms/v4/version.properties` | `TermsV4ActivationTest` (`backend`) |
| FR1.2 | `terms/v4/terms.txt` | `TermsV4ContentTest` (`backend`) |
| FR1.3, FR1.4 | `TermsV4ActivationTest.java` | `backend` |
| FR2.1–FR2.8 | `terms/v4/terms.txt` | `TermsV4ContentTest`, `TermsProhibitedTermsTest` (`backend`) |
| FR3.1–FR3.6 | `terms/v4/privacy.txt` | `TermsV4ContentTest` (`backend`) |
| FR3.7 | `terms/v4/retention.tsv` | `RetentionConformanceTest` (`backend`) |
| FR4.1, FR4.2 | `terms/v4/privacy.txt` | `TermsV4ContentTest` (`backend`) |
| FR4.3 | `TermsV4ContentTest.java` | `backend` |
| FR5.1 | `apps/web/src/features/legal/LegalDocument.tsx` | Jest (`frontend`, `admin`), spec `legal-documents` (`smoke`, `e2e`) |
| FR6.1 | `infra/terraform/environments/mainnet.tfvars.example` | revisão do fundador; Gitleaks (`security`) |
| NFR1, NFR3 | `TermsV4ContentTest.java` | `backend` |
| NFR2 | `TermsV4ActivationTest.java` | `backend` |
| NFR4 | `terms/v4/privacy-summary.txt` | `TermsV4ContentTest` (`backend`) |
| NFR5 | `apps/admin/src/features/legal/LegalDocument.test.tsx` | Jest (`admin`) |
