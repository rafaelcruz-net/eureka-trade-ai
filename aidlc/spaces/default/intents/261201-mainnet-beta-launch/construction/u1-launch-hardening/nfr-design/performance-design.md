# Desenho de desempenho — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Design. Data: 2026-12-01.

## Sources

- `nfr-requirements/performance-requirements.md` (NFR4.1, NFR4.2) e `scalability-requirements.md` desta Unit.

## Desenho

- **CIDR:** `InternalNetworks.contains` faz, por salto, a validação do literal (expressão regular) e a comparação de prefixo com `BigInteger` em no máximo duas faixas: alocações pequenas e limitadas por requisição, desprezíveis diante do tempo de uma requisição HTTP (NFR4.1); nenhuma meta nova.
- **TLS:** o aperto de mão acontece só quando o HikariCP abre uma conexão; o pool mantém as conexões abertas, então a leitura comum não paga TLS de novo (NFR4.2).
- **Prova:** o `load-test` (`pnl-by-mode`) do mesmo SHA, exigido porque a U1 toca o TxSigner, e a repetição do C4 na janela da mainnet, que é a primeira medida com TLS.
