# Runbook — pacote de CAs do RDS (`global-bundle.pem`): validade e troca

Intent `261201-mainnet-beta-launch`, Unit U1 (`u1-launch-hardening`), SP-17. Fontes: `nfr-design/security-design.md` (seção 2), `nfr-requirements/reliability-requirements.md` (NFR6.2) e `infrastructure-design/cicd-pipeline.md` da Unit.

Quem executa: o fundador. O pacote é público (certificados das CAs da AWS, sem chave privada); não é segredo.

## Onde o pacote vive

- **Repositório:** três cópias idênticas, uma por contexto de build: `apps/api/rds/global-bundle.pem`, `apps/txsigner/rds/global-bundle.pem` e `infra/postgres/bootstrap/rds/global-bundle.pem`.
- **Origem:** `https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem`, baixado em 2026-12-01, SHA-256 `90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b` (114 certificados).
- **Imagens:** `/app/rds/global-bundle.pem` na API e no TxSigner e `/bootstrap/rds/global-bundle.pem` no `db-bootstrap`. Cada `Dockerfile` confere o hash com `sha256sum -c`; um arquivo diferente falha o build.
- **Conexão:** na nuvem, `DB_URL_PARAMS` (API, worker, `db-migrate`) e `TXSIGNER_DB_URL_PARAMS` (TxSigner, `txsigner-migrate`) trazem `sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem`, com `MEMETRADE_DB_TLS_REQUIRED=true`; o `db-bootstrap` usa `PGSSLMODE=verify-full` e `PGSSLROOTCERT=/bootstrap/rds/global-bundle.pem`. Sem isso, nenhum desses processos sobe em produção.
- **Local e CI:** sem TLS. O `docker-compose.yml` e o `scripts/verify.sh` não definem essas variáveis.

## 1. Conferir a validade (a cada trimestre e a cada aviso da AWS)

Lista cada CA da região `us-east-1` com a data de expiração:

```bash
openssl crl2pkcs7 -nocrl -certfile apps/api/rds/global-bundle.pem \
  | openssl pkcs7 -print_certs -text -noout \
  | grep -E "Not After|Subject: .*CN" | paste - - | grep -i us-east-1
```

Confere qual CA o banco usa (campo `CA certificate identifier` do RDS) e se ela está no pacote:

```bash
aws rds describe-db-instances --region us-east-1 \
  --query "DBInstances[].{db:DBInstanceIdentifier,ca:CACertificateIdentifier,validTill:CertificateDetails.ValidTill}"
```

Em 2026-12-01, as CAs raiz da `us-east-1` do pacote vencem em 2061 (RSA2048 G1) e em 2121 (RSA4096 G1 e ECC384 G1). O pacote global já traz as CAs vigentes e as próximas, então uma troca de CA anunciada pela AWS só pede um pacote novo quando a CA nova ainda não estiver nele.

## 2. Trocar o pacote

1. Baixe o pacote novo e calcule o hash:
   `curl -fsSL https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem -o apps/api/rds/global-bundle.pem`
   e `sha256sum apps/api/rds/global-bundle.pem`.
2. Copie o mesmo arquivo para `apps/txsigner/rds/` e `infra/postgres/bootstrap/rds/`.
3. Troque o hash, no mesmo commit, nos três `Dockerfile` (linha `RUN echo "<sha256>  ..." | sha256sum -c -`) e em `PINNED_SHA256` de `apps/api/src/test/java/com/memetrade/infra/RdsCaBundleTest.java`. Registre no commit a data do download e o hash.
4. Espere `ci` e `security` verdes no SHA (o job da API roda o `RdsCaBundleTest`; os `docker build` conferem o hash).
5. Implante pelo fluxo normal (`deploy.yml`), com o passo do fundador com MFA para a imagem do TxSigner e do `db-bootstrap`. A troca precisa entrar **antes** da data em que a AWS troca a CA do banco.
6. Confira a conexão verificada na janela de observação (seção 3).

## 3. Conferir que a conexão é verificada (NFR2.6)

Com um login de leitura no banco da mainnet:

```sql
select a.usename, s.ssl, s.version
from pg_stat_ssl s join pg_stat_activity a using (pid)
where a.usename in ('memetrade_app', 'txsigner_app');
```

Todas as linhas precisam mostrar `ssl = true`. Uma linha `false` é incidente: a tarefa subiu sem `verify-full`, o que o pós-processador `DatabaseTlsEnvironmentPostProcessor` deveria ter impedido.

## 4. Falha de subida por TLS

- **Sintoma:** a tarefa não fica saudável; o log tem `A TLS-verified database connection is required (MEMETRADE_DB_TLS_REQUIRED): ...` ou `MEMETRADE_DB_TLS_REQUIRED must be set to true in the production profile`. A mensagem cita só o parâmetro que falta, nunca a URL nem a senha.
- **Efeito:** o circuit breaker do ECS mantém a revisão anterior; no primeiro `apply` não há revisão anterior e o smoke da janela falha, sem usuário exposto (NFR6.1). Os alarmes `metrics-absent-*` disparam.
- **Correção:** acerte as variáveis da definição de tarefa no Terraform (`DB_URL_PARAMS`, `TXSIGNER_DB_URL_PARAMS`, `MEMETRADE_DB_TLS_REQUIRED`), nunca desligando a exigência. Um erro de certificado na conexão (`PKIX`/`certificate verify failed`) indica pacote sem a CA do banco: siga a seção 2.
