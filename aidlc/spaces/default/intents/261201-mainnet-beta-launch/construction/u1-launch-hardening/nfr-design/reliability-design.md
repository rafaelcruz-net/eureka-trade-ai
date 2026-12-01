# Desenho de confiabilidade — `u1-launch-hardening`

Conversa: português (Brasil). Estágio: NFR Design. Data: 2026-12-01.

## Sources

- `nfr-requirements/reliability-requirements.md` (NFR6.1 a NFR6.3) desta Unit; `security-design.md` deste estágio.

## Desenho

- **Falha rápida (NFR6.1):** `DatabaseTls.check` e o `InternalNetworks.parse` lançam na partida, antes da primeira conexão ou requisição. A tarefa sai com código diferente de zero, o ECS não a marca saudável e o circuit breaker mantém a revisão anterior. No primeiro `apply`, o smoke da janela falha sem usuário exposto.
- **Troca de CA (NFR6.2):** o runbook ganha o comando `openssl crl2pkcs7 -nocrl -certfile global-bundle.pem | openssl pkcs7 -print_certs -noout | grep notAfter` para conferir a validade; a troca do pacote é um commit com o hash novo nos dois `Dockerfile`.
- **Saque (NFR6.3):** a U1 não muda o caminho do saque; sem TLS válido nenhum processo sobe na nuvem, então não há estado meio seguro.
