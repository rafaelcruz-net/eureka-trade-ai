# Instruções dos testes de segurança — Gráficos do canvas

Base: os `security-requirements.md` e `security-design.md` das três Units; `team.md` (Way of Working: "Segurança na CI" e "Integridade da CI"; Testing Posture: testes obrigatórios por risco das séries; Code Style: "Séries no servidor" e "Gráficos sem pacote"); `project.md` (Forbidden e Mandated).

## Verificações automáticas

| Verificação | Targets | Onde roda | Testes ou comando |
|---|---|---|---|
| Rotas exigem o token de convidado e o novo aceite dos termos (`401`, `403 TERMS_REACCEPTANCE_REQUIRED`, `200`) | U1-NFR4.1, U2-NFR4.1, U3-NFR4.1 | `backend` | `PnlHistoryControllerIT`, `ScannerTrendsControllerIT`, `TokenPriceHistoryControllerIT` |
| Registro de rotas: série do P&L como `CLIENT` com `negativeTest`; tendência e série de preço como `GLOBAL` | U1-NFR4.1, U2-NFR4.2, U3-NFR4.2 | `backend` | `RouteRegistryTest`, `U7ContractsTest` |
| Isolamento entre contas: tenant só do `Principal`; `userId` na query ignorado; duas contas recebem só a própria série; rotas `GLOBAL` sem campo de conta | U1-NFR4.2, U2-NFR4.2, U3-NFR4.2 | `backend` | `PnlHistoryControllerIT`, `ScannerTrendsControllerIT`, `TokenPriceHistoryControllerIT` |
| Consulta fora do tenant e entrada `PaperTotalAt` só chamadas pela passada; tenant fixado por conta | U1-NFR4.3 | `backend` | `PnlViewsArchitectureTest`, `PaperPnlHistoryPassIT` |
| Limites de taxa: 30 por minuto por pessoa na série do P&L; grupo `scanner` de 60 por minuto para lista, tendência e série de preço; `401` não conta | U1-NFR4.4, U2-NFR4.3, U3-NFR4.3 | `backend` | `PnlHistoryRateLimiterTest`, `PnlHistoryControllerIT`, `ScannerRateLimitFilterTest`, `ScannerRateLimitIT` |
| Validação sem eco: `period`, `tokens` (1 a 100, `chain:mint`, até 8 000 caracteres), `window`, `chain` e `mint`; `400 VALIDATION_FAILED` sem o valor recebido; `404 TOKEN_NOT_FOUND` | U2-NFR4.4, U3-NFR4.4 | `backend` | os três ITs das rotas, `ProblemResponseTest` |
| Separação de modos: a série do P&L é só PAPER, a tabela recusa outro modo, tipos novos nas listas fechadas | U1-NFR3.1, U1-NFR3.2 | `backend` | `NeverSumModesArchitectureTest`, `ModeBoundaryArchitectureTest`, `PnlViewsArchitectureTest`, `JdbcPnlSnapshotStoreIT` |
| Fronteira de módulos: o `scanner` só pela `PriceHistoryQuery`; a passada do preço sem adaptador de fonte nem cliente HTTP | U2-NFR4.5, U3-NFR4.5, U3-NFR6.1 | `backend` | `U4ArchitectureTest` |
| Dados pessoais: colunas da tabela de retratos e da tabela horária em lista fechada; anonimização alcança os retratos; limpeza de 31 dias sob `PAPER_HISTORY`; tabela horária fora do catálogo | U1-NFR13.1 a U1-NFR13.3, U3-NFR13.1 | `backend` | `JdbcPnlSnapshotStoreIT`, `AnonymizationIT`, `AnonymizationKeepsHistoryIT`, `PrivacyRetentionConformanceTest`, `RetentionConformanceTest`, `HourlyPriceTableIT`, `RetentionEnforcerDeclarationTest` |
| Logs e métricas sem dado pessoal; rótulos só de enum | U1-NFR13.4, U2-NFR13.1, U3-NFR13.2 | `backend` | `ChartSeriesSchedulerTest`, `ScannerMetricsTest`, `MetricsLabelsIT` |
| Seeder só no perfil `test` | U1-NFR12.6 | `backend` | `DefaultProfileHasNoSeedIT`, `PnlSnapshotTestSeederIT` |
| Nenhum `style` nem `<style>` sem nonce; nenhuma violação de CSP no painel, no scanner e no detalhe | U1-NFR11.1, U2-NFR11.1, U3-NFR11.1 | `frontend`, `smoke`, `e2e` | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`); testes Jest da ausência de `style`; `e2e/zz-pnl-chart`, `e2e/u4-discovery`, `e2e/csp-radix` |
| Nenhum pacote novo de produção | U1-NFR11.2, U2-NFR11.2, U3-NFR11.2 | `frontend`, `admin` | `real-lint.test.ts` dos dois apps; `pom.xml` sem mudança |
| Textos novos no catálogo, sem promessa de lucro | U1-NFR11.3, U2-NFR11.3, U3-NFR11.3 | `frontend` | `prohibited-terms.test.ts` |
| Segredos, SAST e dependências | `TGT-SEC` | `security` | Gitleaks, CodeQL (Java e TypeScript), OWASP Dependency-Check e `pnpm audit` |

Como rodar os testes de segurança do backend sem a suíte inteira:

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true \
  -Dtest='NeverSumModesArchitectureTest,ModeBoundaryArchitectureTest,PnlViewsArchitectureTest,U4ArchitectureTest,RouteRegistryTest,U7ContractsTest,PnlHistoryRateLimiterTest,ScannerRateLimitFilterTest,PrivacyRetentionConformanceTest,RetentionEnforcerDeclarationTest,ProblemResponseTest' \
  -Dit.test='PnlHistoryControllerIT,ScannerTrendsControllerIT,TokenPriceHistoryControllerIT,ScannerRateLimitIT,AnonymizationIT,HourlyPriceTableIT,DefaultProfileHasNoSeedIT,MetricsLabelsIT' \
  -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false verify
pnpm --dir apps/web exec jest src/features/real/real-lint.test.ts src/content/prohibited-terms.test.ts src/features/dashboard/lint-rules.test.ts --coverage=false
```

## Portão

Um achado Crítico ou Alto do `security` bloqueia, e um Médio gera aviso. As exceções ficam em `security/exceptions.yml`, com validade de no máximo 90 dias. Este intent não acrescentou pacote nem exceção.

## Fora deste estágio

DAST, varredura de imagens e SBOM por release continuam candidatos e não bloqueiam (`team.md`, Deployment, G1). A conferência da URL de 100 tokens no balanceador da AWS fica para a janela da mainnet antes dos convites (U2, premissa de NFR1.5).

## Assumptions & Open Questions

None.
