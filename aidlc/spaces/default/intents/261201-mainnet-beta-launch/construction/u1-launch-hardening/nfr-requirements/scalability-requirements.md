# Requisitos de escala — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Requirements. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md`: NFR4 (capacidade medida de 20 pessoas) e FR7.2 (primeira leva de até 20 convidados).
- CodeKB `technology-stack.md`.

## Requisitos

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR4.3 | A U1 não acrescenta processo, réplica, fila, cache nem tabela; roda no processo da API, do worker e do TxSigner que já existem. | Nenhum recurso novo no Terraform além das variáveis; nenhuma migração. |
| NFR4.4 | O número de conexões do pool não muda com o TLS. | `DB_POOL_MAX_SIZE` e o pool do TxSigner iguais aos de hoje. |
