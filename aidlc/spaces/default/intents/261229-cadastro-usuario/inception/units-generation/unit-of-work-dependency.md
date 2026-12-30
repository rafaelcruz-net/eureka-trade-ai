# Dependências entre as partes

## Sources

- `components.md` e `decisions.md` (etapa `domain-design/`), `requirements.md`, `stories.md`, `mockups.md`, `interaction-spec.md` e `team-practices.md` (fatia do intent).
- Respostas: `units-generation-questions.md`, Q1 a Q5.

## Grafo

```yaml
units:
  - name: u1-registration-skeleton
    kind: service
    depends_on: []
  - name: u2-invite-email
    kind: service
    depends_on: [u1-registration-skeleton]
  - name: u3-publication-readiness
    kind: packaging
    depends_on: [u1-registration-skeleton, u2-invite-email]
  - name: u4-account-standing
    kind: service
    depends_on: [u1-registration-skeleton, u3-publication-readiness]
  - name: u5-exits-only-screens
    kind: ui
    depends_on: [u4-account-standing]
  - name: u6-registration-care
    kind: service
    depends_on: [u3-publication-readiness, u4-account-standing]
  - name: u7-account-block
    kind: service
    depends_on: [u5-exits-only-screens, u6-registration-care]
```

```mermaid
graph TD
  U1[u1-registration-skeleton]
  U2[u2-invite-email]
  U3[u3-publication-readiness]
  U4[u4-account-standing]
  U5[u5-exits-only-screens]
  U6[u6-registration-care]
  U7[u7-account-block]
  U2 --> U1
  U3 --> U1
  U3 --> U2
  U4 --> U1
  U4 -.->|ordem aprovada| U3
  U5 --> U4
  U6 --> U3
  U6 --> U4
  U7 --> U5
  U7 --> U6
```

Texto do grafo: a seta vai de quem depende para de quem depende. U2 e U4 dependem de U1. A linha tracejada de U4 para U3 é só a ordem aprovada no plano de entrega, sem dependência no código. U3 depende de U1 e U2. U5 depende de U4. U6 depende de U3 e U4. U7 depende de U5 e U6. Não há ciclo.

## Por que cada dependência existe

| Unit | Depende de | Motivo no código e nos testes |
|---|---|---|
| U2 | U1 | Usa a coluna do e-mail do convite, a regra de normalizar e a resposta guardada sem dado pessoal, da U1 |
| U3 | U1 | As chaves, a métrica de falha e o prazo do cadastro existem a partir da U1 |
| U3 | U2 | O prazo do e-mail do convite vencido precisa da limpeza da U2 para o texto bater com o sistema |
| U4 | U1 | Lê o cadastro e reusa o formulário de regras da U1 |
| U4 | U3 | Nenhum motivo no código: é a ordem B3 antes de B4, aprovada em `risk-and-sequencing-rationale.md` |
| U5 | U4 | As telas usam as rotas de situação, de completar o cadastro e a lista de saídas da U4 |
| U6 | U3 | Aplica o prazo do motivo da correção, decidido na U3, e faz a limpeza dele se o prazo for fixo |
| U6 | U4 | A lista mostra "pendente" e "recusado", calculados na U4 |
| U7 | U5 | A conta bloqueada usa as telas só de saída da U5 |
| U7 | U6 | Os botões e a situação ficam na tela Usuários e no bloco de administração da U6 |

## Pontos de integração

| Entre | Ponto | Tipo |
|---|---|---|
| U1 ↔ U2 | E-mail do convite e normalização | Interface Java |
| U1 ↔ U3 | Nomes das chaves, da métrica e da configuração | Configuração |
| U3 ↔ U6, U7 | Prazo dos motivos e, se for fixo, a linha em `PendingRetention` | Catálogo de prazos e teste de conformidade |
| U1 ↔ U4, U6 | Gravar, mudar e ler o cadastro | Interface pública do `identity` |
| U4 ↔ U5 | Situação da conta, completar o cadastro e rotas de saída | OpenAPI do convidado |
| U4 ↔ U7 | Resposta única sobre a situação, que ganha "bloqueada" | Interface pública do `identity` |
| U5 ↔ U7 | Modo só saídas do app | Código do `apps/web` |
| U6 ↔ U7 | Lista de usuários e ações do admin | OpenAPI do admin e tela |
| U7 ↔ `bots` | Pausar os bots de uma conta, na mesma transação | Interface pública do `bots` |

## O esqueleto

A U1 é a primeira do grafo e roda sozinha: vai do navegador ao banco e volta ao painel, com o convite criado pelo semeador de teste. O spec `e2e/user-registration`, dentro de `bash scripts/verify.sh`, prova que a conta e o cadastro nascem juntos, que o CPF não fica legível e que um e-mail diferente ou um menor de 18 anos não cria conta.

## Trabalho em paralelo

- Depois da U1: U2 e U4, sem dependência entre si.
- U3 só espera a U2, e U5 só espera a U4; as duas também podem andar juntas.
- U5 e U6 não dependem uma da outra, mas as duas mexem na tela Conta; se andarem juntas, a segunda ajusta o encontro.

Existem várias ordens válidas. A escolha é do planejamento da entrega.
