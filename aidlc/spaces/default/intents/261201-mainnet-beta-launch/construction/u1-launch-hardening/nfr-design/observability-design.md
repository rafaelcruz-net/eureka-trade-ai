# Desenho de observabilidade — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Design. Data: 2026-12-01.

## Sources

- `nfr-requirements/observability-requirements.md` (NFR5.1, NFR5.2) desta Unit.

## Desenho

- **Log da recusa (NFR5.1):** uma linha `ERROR` em inglês, no formato JSON que já existe, com a configuração em falta (`TRUSTED_PROXIES`, `MEMETRADE_DB_TLS_REQUIRED`, `sslmode` ou `sslrootcert`) e nunca a URL nem a senha; um teste de captura de log confere.
- **Aviso de saltos todos confiáveis:** uma linha `WARN` sem o valor do cabeçalho.
- **Sinais (NFR5.2):** nenhuma métrica nova; a tarefa que não sobe aparece pelos alarmes `metrics-absent-*` e pelo evento do circuit breaker do ECS, que já existem.
