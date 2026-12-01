# Image of the one-off db-bootstrap tasks in the cloud (261113-trading-real-bot Environment Provisioning,
# infra/terraform/modules/services/one-off.tf). The same postgres image as docker-compose.yml, with the versioned role
# scripts baked in (locally they are mounted). Built and pushed by the founder to <account>.dkr.ecr.<region>.amazonaws.com
# /<name>/db-bootstrap:<commit SHA>; no secret is ever in the image: every login and password comes from the task.
FROM postgres:17-alpine@sha256:266d3c257594e195b309ae9d1805e54c788f1d7b375f56bf6c367aac6c917e7b
COPY bootstrap.sh 10-roles.sql 20-txsigner.sql /bootstrap/
# 261201-mainnet-beta-launch U1 (SP-17, NFR2.1, NFR2.3; change authorized by the founder): the RDS CA bundle for psql
# with PGSSLMODE=verify-full and PGSSLROOTCERT=/bootstrap/rds/global-bundle.pem (set by the task definition, never
# here: locally the bootstrap keeps connecting without TLS). Downloaded on 2026-12-01 from
# https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem; a changed file fails the build here. The same hash
# is pinned in apps/api, apps/txsigner and RdsCaBundleTest.
COPY rds/global-bundle.pem /bootstrap/rds/global-bundle.pem
RUN echo "90a6f1a7978a1b1b096dca6c57511ca48d3b8cf052f8e704baf358f34ea2f21b  /bootstrap/rds/global-bundle.pem" | sha256sum -c -
USER postgres
ENTRYPOINT ["sh", "/bootstrap/bootstrap.sh"]
