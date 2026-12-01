# Decisões de arquitetura — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Estágio: Domain Design. Decisões: `domain-design-questions.md`, Q1 a Q3. Data: 2026-12-01.

## Sources

- `inception/requirements-analysis/requirements.md` (FR3.1, FR3.2, FR6).
- `components.md` deste estágio.
- CodeKB `architecture.md` e `component-inventory.md`; `team-practices.md`.

## ADR-001: O IP real do cliente fica na identidade, com faixas CIDR

- **Context:** atrás do Application Load Balancer, o par direto de toda requisição é um IP das subredes públicas do balanceador, que muda. O `ClientIpResolver` só confia em IPs exatos de `TRUSTED_PROXIES`; sem faixa, o limite de login contaria todos os usuários como um só e viraria negação de serviço, inclusive para o saque (SP-07).
- **Decision:** `TRUSTED_PROXIES` aceita IP ou faixa CIDR, analisados pelo `InternalNetworks` que o módulo de identidade já tem (só literais de IP, sem DNS; entrada inválida impede a partida). Todo limite por IP continua usando o `ClientIpResolver`. O Terraform passa as duas subredes públicas (`10.40.0.0/24`, `10.40.4.0/24`) [Q1].
- **Consequences:** positivo: um só lugar decide o IP do cliente, com a mesma regra de CIDR já testada nos documentos legais. Negativo: uma faixa larga demais em `TRUSTED_PROXIES` deixaria um cliente forjar `X-Forwarded-For`; por isso só as subredes do balanceador entram, e um teste confere que um IP fora delas nunca é seguido.
- **Alternatives Rejected:** classe nova de CIDR no pacote compartilhado (duplicaria `InternalNetworks`); confiar sempre no `X-Forwarded-For` (qualquer cliente forjaria o IP).

## ADR-002: TLS verificado com o banco pelo pacote de CAs do RDS na imagem

- **Context:** a API, o worker e o TxSigner conectam ao RDS sem `sslmode`; sem verificar o certificado e o nome do servidor, um intermediário na rede poderia se passar pelo banco (SP-17, pendência "antes dos convites").
- **Decision:** os `Dockerfile` da API e do TxSigner copiam o pacote de CAs do RDS, arquivo público versionado no repositório e conferido por hash; em produção, a URL do JDBC usa `sslmode=verify-full&sslrootcert=<arquivo>`. O fundador autorizou a mudança nos dois `Dockerfile` [Q2].
- **Consequences:** positivo: a solução padrão do driver, com o pacote global que cobre a troca de CA da AWS. Negativo: a troca do pacote pede um commit novo e uma imagem nova; o hash do arquivo é conferido no build para não aceitar um pacote alterado.
- **Alternatives Rejected:** pacote dentro do JAR lido pelo `SingleCertValidatingFactory` (aceita só um certificado; quebra na rotação de CA); desligar a verificação (`sslmode=require`), que cifra mas não prova quem é o servidor.

## ADR-003: `verify-full` só em produção, conferido na partida

- **Context:** o Postgres do Compose local e da CI não tem TLS; exigir TLS ali mudaria todo o ambiente de teste sem ganho para o lançamento. Em produção, esquecer o parâmetro numa variável da tarefa desligaria a proteção em silêncio.
- **Decision:** no perfil `production`, o `RuntimeSettingsGuard` da API e o `ProductionChecks` do TxSigner recusam subir sem `sslmode=verify-full` e `sslrootcert` na URL do banco; nos demais perfis nada muda [Q3].
- **Consequences:** positivo: produção nunca sobe sem TLS verificado, e local e CI ficam como estão. Negativo: o teste de partida cobre o caso de produção sem um RDS real; a prova contra o RDS acontece na janela da mainnet (FR5.2).
- **Alternatives Rejected:** TLS também no Postgres local (custo de mudança alto agora); confiar só na variável do Terraform, sem conferência na partida (falha silenciosa).

## ADR-004: Nenhum componente novo para o lançamento

- **Context:** o lançamento é quase todo infraestrutura (conta, domínio, rede, implantação, observabilidade), e a publicação legal e os convites já existem.
- **Decision:** nenhum componente nem entidade novo; o catálogo lista só os quatro componentes que este intent toca, e a infraestrutura fica com o Infrastructure Design.
- **Consequences:** a geração de código fica pequena (SP-07 e SP-17); os requisitos de infraestrutura são rastreados como `N/A` neste estágio, com o estágio dono indicado.
- **Alternatives Rejected:** modelar a infraestrutura como componentes (contraria a regra deste estágio: infraestrutura é dependência, não componente).
