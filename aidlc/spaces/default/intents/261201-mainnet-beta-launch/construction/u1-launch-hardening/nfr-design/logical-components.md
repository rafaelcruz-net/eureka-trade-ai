# Componentes lógicos — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Design. Data: 2026-12-01.

## Sources

- `security-design.md` e `reliability-design.md` deste estágio; `nfr-requirements/tech-stack-decisions.md` desta Unit.

## Inventário

| Componente | Processo | Domínio de falha | Raio de impacto de uma configuração errada |
|---|---|---|---|
| `ClientIpResolver` + `InternalNetworks` | API | tarefa `api-worker` | API não sobe (entrada inválida) ou limites por IP errados (faixa larga demais) |
| `DatabaseTlsEnvironmentPostProcessor` (API) | API, worker e `db-migrate` | tarefa `api-worker`; execução da migração | API e worker não sobem (circuit breaker mantém a revisão anterior); a migração não roda e a implantação para antes de trocar as imagens |
| `DatabaseTlsEnvironmentPostProcessor` (TxSigner) | TxSigner e `txsigner-migrate` | serviço `txsigner`; execução da migração | TxSigner não sobe; com o REAL desligado, nenhum efeito para o usuário; o passo do fundador com MFA para |
| `db-bootstrap` (psql) | tarefa avulsa | uma execução | o bootstrap não conecta; nada é criado |
| Pacote de CAs | as duas imagens | build | build falha se o hash não conferir |

## Recursos compartilhados

- O RDS e o certificado dele são compartilhados por todos; o pacote global do RDS é o mesmo arquivo nas duas imagens.
- As variáveis `MEMETRADE_DB_TLS_REQUIRED`, `DB_URL_PARAMS`, `TXSIGNER_DB_URL_PARAMS`, `PGSSLMODE` e `PGSSLROOTCERT` entram nas definições de tarefa pelo Infrastructure Design.
