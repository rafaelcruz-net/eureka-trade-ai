# Especificação da infraestrutura: U6 `u6-registration-care`

Fontes: `security-design.md` SD-4 e SD-5, `performance-design.md`, `scalability-design.md` ED-3, `reliability-design.md` RD-4 e RD-5, `observability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` F6, `contract-summary.md` C11 e C12 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | os contêineres de hoje | nenhum serviço novo |
| Rede | nada novo | as rotas ficam na API, atrás do mesmo balanceador |
| Armazenamento | migração `0042` | tabela dos motivos (RD-4) |
| Ambientes | local e CI | nada é publicado |
| IaC | sem mudança | nenhum recurso, variável, segredo ou alarme novo [Q2] |

### Configuração

Nenhuma variável nova. A chave da cifra do CPF já chega à API; com o cadastro desligado, ela passa a ser lida para mascarar, se existir (SD-4). A ausência dela não impede a API de subir.

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL de hoje | motivos e cópias | migração `0042` | poucas linhas por conta |
| CloudWatch | alarme de CPF ilegível, da U3 | sem mudança | passa a ter mais leituras que podem dispará-lo |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Tabela dos motivos | U6 | U7 | só por `administration` |
| Lista de usuários | U6 | U7 | a U7 acrescenta "bloqueada" |

## Segurança da mudança

Nenhuma permissão, porta, rede, segredo ou cifra muda. A tabela nova guarda texto livre do administrador; a aplicação pode gravar, ler e apagar, nunca mudar uma linha.
