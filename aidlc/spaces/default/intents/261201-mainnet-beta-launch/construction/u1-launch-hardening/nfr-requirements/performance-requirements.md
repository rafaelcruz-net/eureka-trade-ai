# Requisitos de desempenho — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Requirements. Decisão: Q1, opção A. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md`: NFR4 (SLOs do P&L) e FR4.2 (portão do deploy com `load-test` quando a mudança toca o TxSigner).
- CodeKB `technology-stack.md` (HikariCP, pgjdbc).

## Requisitos

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR4.1 | Nenhuma meta nova: a resolução por CIDR (duas faixas, comparação de bits) não muda as metas de login que já existem. | Testes de identidade que já existem continuam verdes. |
| NFR4.2 | O TLS com o banco só pesa no aperto de mão de cada conexão nova do pool; os SLOs do P&L (p95 de até 1 s em C4, C5 e C6) continuam valendo. | Como a U1 toca o TxSigner, a implantação exige um `load-test` (`pnl-by-mode`) verde do mesmo SHA (FR4.2); na CI ele roda sem TLS, então a prova com TLS é a repetição do C4 na janela da mainnet (FR5.2). |
