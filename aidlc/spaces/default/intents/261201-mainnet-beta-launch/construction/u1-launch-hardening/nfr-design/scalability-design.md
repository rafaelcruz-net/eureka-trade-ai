# Desenho de escala — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Design. Data: 2026-12-01.

## Sources

- `nfr-requirements/scalability-requirements.md` (NFR4.3, NFR4.4) desta Unit.

## Desenho

- Nenhum processo, réplica, fila, cache ou tabela novo (NFR4.3); o código roda nos processos que já existem.
- O tamanho dos pools não muda (NFR4.4): `DB_POOL_MAX_SIZE` e o pool do TxSigner ficam como estão.
