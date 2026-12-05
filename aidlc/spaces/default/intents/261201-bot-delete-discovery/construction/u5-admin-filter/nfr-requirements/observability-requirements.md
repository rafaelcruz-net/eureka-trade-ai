# Requisitos de observabilidade — U5 `u5-admin-filter`

Base: `construction/u5-admin-filter/functional-design/functional-spec.md` (seção 8) e `rules.md` (BR3.1, BR3.2), `inception/requirements-analysis/requirements.md` (NFR5), `inception/contract-design/contract-summary.md` (C5), `codekb/eureka-trader-ai/technology-stack.md` (Actuator e Micrometer) e `nfr-requirements-questions.md` (Q2).

## O que já existe e não muda

- **NFR5.1** O alerta de 24 horas sem token (`DiscoveryBotStarved`, `infra/observability/discovery-alerts.yml`) é da U1. As contagens de exclusão, desfazer e recusa são da U2. A U5 não os altera nem duplica (AC5.3.2, AC5.3.3).

## O que a U5 acrescenta

- **NFR5.2** Nenhuma métrica nem regra de alerta nova (Q2). As rotas novas aparecem nas métricas HTTP que o Spring já publica para toda rota (`http_server_requests_seconds` com rota, método e status), o que basta para ver 5xx e tempo das rotas do admin.
- **NFR5.3** Cada versão criada gera um log INFO `Default filter version created: version={}, baseVersion={}, loosened={}, actor={}`, com o id do administrador e sem endereço de carteira. A recusa gera um log INFO com o código, sem o corpo.
- **NFR5.4** A trilha da mudança é a auditoria (BR3.1, BR3.2), não o log: `DEFAULT_FILTER_VERSION_CREATED` com a versão anterior, a nova, o autor e a contagem confirmada, e `DEFAULT_FILTER_VERSION_REFUSED` com o código. O histórico da tela M9 mostra a mesma informação ao administrador.
- **NFR5.5** As respostas de erro trazem `correlationId` (RFC 7807), e o log da recusa usa o mesmo `correlationId`.

## SLI

- **NFR5.6** Nenhum SLO novo. As rotas do admin entram no SLI de disponibilidade da API que já existe; uma falha delas não afeta usuário nem ciclo.
