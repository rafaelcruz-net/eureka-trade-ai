# Decisões de tecnologia — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Requirements. Data: 2026-12-01.

## Sources

- CodeKB `technology-stack.md`; `inception/domain-design/decisions.md` (ADR-001 a ADR-003); `inception/requirements-analysis/requirements.md`.

## Decisões

| Item | Escolha | Por quê |
|---|---|---|
| CIDR | `InternalNetworks` do módulo de identidade, que já existe | mesma regra testada nos documentos legais; sem biblioteca nova |
| TLS com o banco | parâmetros nativos do pgjdbc: `sslmode=verify-full` e `sslrootcert=<arquivo>` | verifica certificado e nome do servidor sem código próprio de TLS |
| Pacote de CAs | `global-bundle.pem` público do RDS, versionado no repositório e conferido por SHA-256 no `Dockerfile` (autorizado pelo fundador) | cobre a rotação de CA da AWS; o hash impede um pacote trocado |
| Conferência de partida | `RuntimeSettingsGuard` (API e worker) e `ProductionChecks` (TxSigner), que já existem | o lugar onde produção já recusa configuração errada |
| Nada novo | nenhuma dependência Maven, imagem base ou serviço AWS novo | o lançamento não deve abrir frente técnica nova |
