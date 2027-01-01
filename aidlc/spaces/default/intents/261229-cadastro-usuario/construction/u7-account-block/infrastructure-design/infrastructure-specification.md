# Especificação da infraestrutura: U7 `u7-account-block`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md` ED-1, `reliability-design.md` RD-4 e RD-5, `observability-design.md` OD-3, `logical-components.md`, `components.md`, `functional-spec.md` F6, `contract-summary.md` C11 e C12 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | os contêineres de hoje | nenhum serviço novo |
| Rede | nada novo | as rotas ficam na API, atrás do mesmo balanceador |
| Armazenamento | migração `0043` | tabela do bloqueio (RD-4) |
| Ambientes | local e CI | nada é publicado |
| IaC | sem mudança | nenhum recurso, variável, segredo ou alarme novo [Q2] |

### Configuração

Nenhuma variável nova. A chave da marca do corpo já chega à API nos dois estados do cadastro. O worker não precisa de chave nenhuma para ler a situação.

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| PostgreSQL de hoje | bloqueio | migração `0043` | no máximo uma linha por conta |
| CloudWatch | contagem de contas e alarme de situação ilegível | sem mudança | o estado `blocked` entra numa métrica que já é lida |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Tabela do bloqueio | U7 | nenhuma | só por `identity` |
| Tabela dos motivos | U6 | U7 | só por `administration` |
| Linha da conta, como trava | U4 | U7 | só por `identity` |

## Segurança da mudança

Nenhuma permissão, porta, rede, segredo ou cifra muda. A tabela nova guarda texto livre do administrador; a aplicação pode gravar, ler e apagar, nunca mudar uma linha.
