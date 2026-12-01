# Requisitos de confiabilidade — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Requirements. Decisão: Q3, opção A. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md`: NFR6 (rolling, circuit breaker, rollback testado; saque sempre disponível).
- `inception/domain-design/decisions.md` (ADR-002 e ADR-003).
- CodeKB `technology-stack.md`.

## Requisitos

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR6.1 | Falha rápida: uma configuração inválida (`TRUSTED_PROXIES` ou banco sem `verify-full` na nuvem) impede a partida, e o circuit breaker do ECS mantém a revisão anterior. No primeiro `apply` não há revisão anterior: a falha aparece como serviço sem tarefa saudável e o smoke da janela não passa, sem nenhum usuário exposto. | Testes de partida da U1; ensaio de rollback na janela da mainnet (FR5.2). |
| NFR6.2 | A troca de CA do RDS anunciada pela AWS pede uma imagem nova antes da data de expiração; o pacote global cobre as CAs vigentes e as próximas. | Nota no runbook com o comando que confere a validade do pacote. |
| NFR6.3 | A U1 não muda o caminho do saque; com o banco sem TLS válido, nenhum processo sobe em produção, então não há meio-termo inseguro. | Teste de partida do TxSigner e da API. |
