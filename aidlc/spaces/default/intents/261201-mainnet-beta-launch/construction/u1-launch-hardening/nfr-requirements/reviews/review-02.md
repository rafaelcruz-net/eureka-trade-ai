## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-01T19:45:15Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/construction/u1-launch-hardening/nfr-requirements/security-requirements.md > NFR2.1 e NFR2.2 | O NFR2.1 exige `verify-full` no `db-migrate` e no `txsigner-migrate`, mas a conferência de partida do NFR2.2 só existe no `RuntimeSettingsGuard` e no `ProductionChecks`, e o ADR-003 a prende ao perfil `production`. As tarefas de migração rodam com `SPRING_PROFILES_ACTIVE=migrate` (`infra/terraform/modules/services/one-off.tf`, `application-migrate.yml`) e nunca têm o perfil `production`. O critério de aceite cobre só a API e o TxSigner. Os dois processos de migração usam a credencial dona do schema, a mais valiosa, e podem subir sem TLS verificado sem que nenhum teste note. As tarefas `db-bootstrap` e `txsigner-db-bootstrap`, que usam o login mestre, também conectam ao RDS e não aparecem em nenhum requisito. | Definir como o `verify-full` é imposto nas migrações (conferência própria do perfil `migrate`, ou o perfil `production` somado ao `migrate`) e acrescentar ao critério de aceite um teste de partida das migrações. Decidir se os bootstraps entram no requisito ou ficam registrados como exceção com justificativa. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/construction/u1-launch-hardening/nfr-requirements/security-requirements.md > NFR3.5 | O critério diz que "só o `ClientIpResolver` lê `getRemoteAddr` e `X-Forwarded-For` nos filtros de limite". No código isso é falso hoje: `LegalDocumentsRateLimitFilter.java:63` chama `request.getRemoteAddr()` de propósito, passando o par direto ao limiter dos documentos legais para a isenção das redes internas (`LegalDocumentsRateLimiter` e `InternalNetworks`, que compara só o par direto). O teste de arquitetura como escrito falharia, ou obrigaria a mudar essa isenção sem que o requisito diga isso. | Reescrever o NFR3.5 com a exceção explícita (o par direto na isenção das redes internas dos documentos legais) e o teste que a restringe, ou decidir e registrar que a isenção passa a usar o resolvedor. Dizer qual comportamento atrás do balanceador o requisito quer, já que o par direto ali é sempre o IP do balanceador. | Resolved (reviewer) |
| R-03 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/construction/u1-launch-hardening/nfr-requirements/security-requirements.md > NFR2.1, NFR2.2, NFR2.5 | O requisito não diz como `sslmode` e `sslrootcert` chegam à URL do banco. A URL é montada em `application.yml` (API) e em `apps/txsigner/.../application.yml` a partir de `DB_HOST`, `DB_PORT` e `DB_NAME`, sem parâmetros. A URL do TxSigner já traz `?currentSchema=txsigner`. Cinco fontes de dados da API (`AdministrationConfig`, `MismatchAuditDataSourceConfig`, `AuditRetentionDataSourceConfig`, `RiskRetentionDataSourceConfig`, `FeedbackRetentionDataSourceConfig`) herdam a URL por `main.determineUrl()`, e todas precisam do mesmo TLS. O NFR2.5 exige o Compose local sem mudança, então o padrão tem de continuar sem TLS e só a produção liga o `verify-full`. Sem o mecanismo (variável nova, perfil ou parâmetro por tarefa) o desenvolvedor tem de adivinhar, e o NFR2.2 fica sem insumo definido: o guard precisa ler `spring.datasource.url` do ambiente. | Acrescentar um requisito que fixe o mecanismo de entrada do `sslmode` e do `sslrootcert` (nome da variável ou propriedade, padrão local, caminho do arquivo na imagem). Dizer que as cinco fontes de dados derivadas e o `?currentSchema` do TxSigner mantêm o TLS, com um teste que prove isso. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/construction/u1-launch-hardening/nfr-requirements/security-requirements.md > NFR2.1 (critério de aceite) e tech-stack-decisions.md > Pacote de CAs | Nenhum critério prova que a conexão `verify-full` com o pacote global funciona: o teste só confere que a partida recusa a URL sem o parâmetro (a CI não fala com RDS). Se o pacote estiver mal formado ou o nome do servidor não casar, a falha só aparece na janela da mainnet, onde o circuit breaker não tem revisão anterior no primeiro `apply` (NFR6.1). Além disso, o pacote é um arquivo único para duas imagens com contextos de build diferentes (`apps/api` e `apps/txsigner`), e o requisito não diz onde ele mora. | Acrescentar, se possível, um teste de integração com um Postgres de teste com TLS e o `verify-full`, ou registrar que a prova é só a janela da mainnet. Dizer onde o pacote fica versionado e como as duas imagens o recebem. | Resolved (reviewer) |
| R-05 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/construction/u1-launch-hardening/nfr-requirements/security-requirements.md > NFR3.2 | O resolvedor devolve o par direto quando todos os saltos do `X-Forwarded-For` estão dentro das faixas, e o requisito não trata esse caso. Então todos os clientes cairiam num só balde de limite, o modo de falha que o SP-07 quer evitar, e sem teste. | Acrescentar o caso ao critério de aceite, com o comportamento esperado e o teste. | Resolved (reviewer) |
| R-06 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/construction/u1-launch-hardening/nfr-requirements/security-requirements.md > NFR2.2 | A afirmação de que todas as fontes de dados da API herdam a URL única não tem teste citado que a comprove; hoje só há uma entrada `url` no `application.yml` da API. | No Functional Design ou na geração de código, incluir um teste de ligação que confira que cada fonte de dados derivada recebe `sslmode` e `sslrootcert`. | New |

> R-01 Reviewer note: NFR2.1 agora inclui `db-migrate`, `txsigner-migrate` (perfil `migrate`) e o `db-bootstrap` (`PGSSLMODE`/`PGSSLROOTCERT`), e NFR2.2 estende as conferências de partida às migrações, com teste.

> R-02 Reviewer note: NFR3.5 agora diz que o `LegalDocumentsRateLimitFilter` lê o par direto só para a isenção das redes internas, e o critério de arquitetura permite `getRemoteAddr` no filtro e no `ClientIpResolver`.

> R-03 Reviewer note: NFR2.2 define o mecanismo: `${DB_URL_PARAMS:}` na API (fontes derivadas herdam a URL) e `${TXSIGNER_DB_URL_PARAMS:}` iniciando por `&` depois de `?currentSchema=txsigner`; padrão vazio mantém a URL local. O `application.yml` atual bate com o ponto de inserção descrito.

> R-04 Reviewer note: NFR2.3 põe o pacote em `apps/api/rds/` e `apps/txsigner/rds/` com o mesmo SHA-256 e teste de igualdade; NFR2.6 exige `pg_stat_ssl` na janela da mainnet.

> R-05 Reviewer note: NFR3.2 trata o caso de todos os saltos nas faixas (devolve o mais à esquerda, com aviso) e tem teste.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência manual do `application.yml` (API e TxSigner) | URLs conferem com NFR2.2 | O ponto de inserção de `DB_URL_PARAMS` e `TXSIGNER_DB_URL_PARAMS` existe. |

### Summary

Os cinco achados anteriores foram corrigidos e restou só uma observação Minor, que não bloqueia. Um desenvolvedor consegue implementar a unidade a partir dos requisitos de segurança.
