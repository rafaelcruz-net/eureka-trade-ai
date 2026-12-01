# Requisitos de observabilidade — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Requirements. Decisão: Q3, opção A. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md`: NFR5 (alarmes do 261113 e do 261121 publicando no tópico do fundador).
- CodeKB `technology-stack.md` (logs JSON, Micrometer).

## Requisitos

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR5.1 | Sem métrica nova: a recusa de partida escreve um erro em inglês que nomeia a configuração (`TRUSTED_PROXIES` ou a URL do banco), sem a URL completa nem a senha. | Teste de captura de log. |
| NFR5.2 | A tarefa que não sobe aparece pelos alarmes que já existem (`metrics-absent-api`, `-worker`, `-txsigner` e o circuit breaker do ECS). | Conferência na janela da mainnet. |
