# Unidades de trabalho — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Estágio: Units Generation. Decisões: `units-generation-questions.md`, Q1 e Q2, e o plano aprovado (uma unidade). Data: 2026-12-01.

## Sources

- `inception/domain-design/components.md` e `decisions.md` (ADR-001 a ADR-004).
- `inception/requirements-analysis/requirements.md` (FR3.1 e FR3.2).
- Revisão do Domain Design: os dois pontos importantes (origem da URL e do perfil nas conferências de partida; CIDR também nos saltos do `X-Forwarded-For`).

## Unidades

| Unit ID | Directory | Kind | Complexidade | Implantação |
|---|---|---|---|---|
| U1 | `u1-launch-hardening` | service | S | embutida: muda o monólito (API e worker) e o TxSigner, implantados como hoje |

### U1 — `u1-launch-hardening`

- **Descrição:** as duas correções de código que a mainnet exige antes dos convites.
- **Limites:** só o módulo de identidade da API (`identity`), a conferência de partida da API e do worker (`shared.config.RuntimeSettingsGuard`), a conferência de partida do TxSigner (`infra.aws.ProductionChecks`), a configuração do datasource da API e do TxSigner e os dois `Dockerfile`. Nada de esquema, tabela ou rota nova.
- **Responsabilidades:**
  - **SP-07 (FR3.1):** `TRUSTED_PROXIES` aceita IP ou faixa CIDR, analisados pelo `InternalNetworks`, valendo no par direto e em cada salto do `X-Forwarded-For`. Um IP fora das faixas nunca é seguido, e uma entrada inválida impede a partida com uma mensagem que cita `TRUSTED_PROXIES`.
  - **SP-17 (FR3.2):** em produção, a API, o worker, o TxSigner e as migrações (`db-migrate` e `txsigner-migrate`) conectam com `sslmode=verify-full` e `sslrootcert` apontando para o pacote de CAs do RDS da imagem. O `RuntimeSettingsGuard` e o `ProductionChecks` recebem a URL do banco e o perfil ativo e recusam subir em produção sem isso. Os dois `Dockerfile` copiam o pacote, versionado e conferido por hash, com a autorização do fundador.
- **Notas e restrições:** testes antes do código só onde o `team.md` pede (não é núcleo financeiro nem dado pessoal: aqui vale test-after por camada, com teste de regressão de cada SP); local e CI continuam sem TLS; o Terraform passa as subredes do balanceador em `TRUSTED_PROXIES` e a URL com `verify-full` (isso fica com o Infrastructure Design).
