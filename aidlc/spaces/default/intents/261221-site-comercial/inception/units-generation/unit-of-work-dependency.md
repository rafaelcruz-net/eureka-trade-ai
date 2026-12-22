# Dependências entre as Units

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md` deste estágio; `components.md` (estágio `domain-design/`); respostas Q2 e Q3 de `units-generation-questions.md`.

## Grafo

```yaml
units:
  - name: u1-site-skeleton
    kind: service
    repos: [eureka-trader-ai/apps/site, eureka-trader-ai/apps/api]
    depends_on: []
  - name: u2-legal-texts
    kind: spec
    repos: [eureka-trader-ai/apps/api, eureka-trader-ai/docs/privacy]
    depends_on: [u1-site-skeleton]
  - name: u3-admin-waitlist
    kind: service
    repos: [eureka-trader-ai/apps/api, eureka-trader-ai/apps/admin]
    depends_on: [u1-site-skeleton]
  - name: u4-full-page
    kind: ui
    repos: [eureka-trader-ai/apps/site]
    depends_on: [u1-site-skeleton]
  - name: u5-site-infra
    kind: packaging
    repos: [eureka-trader-ai/infra/terraform]
    depends_on: [u1-site-skeleton]
  - name: u6-visits-conversion
    kind: service
    repos: [eureka-trader-ai/apps/api, eureka-trader-ai/apps/site, eureka-trader-ai/apps/admin]
    depends_on: [u1-site-skeleton, u3-admin-waitlist]
```

```mermaid
graph TD
  U2[u2-legal-texts] --> U1[u1-site-skeleton]
  U3[u3-admin-waitlist] --> U1
  U4[u4-full-page] --> U1
  U5[u5-site-infra] --> U1
  U6[u6-visits-conversion] --> U1
  U6 --> U3
```

Texto do grafo: a seta vai de quem depende para de quem depende. U2, U3, U4 e U5 dependem só de U1. U6 depende de U1 e de U3. Não há ciclo.

## Por que cada dependência existe

| Unit | Depende de | Motivo no código e nos testes |
|---|---|---|
| U2 | U1 | A U2 fixa a versão definitiva na linha de retenção e no campo da versão criados na U1 junto com o expurgo; a conformidade confere a linha com o texto |
| U3 | U1 | As rotas do admin e a emissão usam a tabela, o repositório e o módulo `waitlist` da U1 |
| U4 | U1 | A página completa cresce sobre o `apps/site`, o tema, o catálogo, a CSP por hash e a guarda da U1 |
| U5 | U1 | O CloudFront lê o arquivo de CSP gerado pelo build da U1; os testes da IaC usam esse arquivo |
| U6 | U1 | A chamada da contagem fica no site da U1, e o CORS e o limitador por IP das rotas públicas vêm da U1 |
| U6 | U3 | O resumo de conversão fica no topo da tela "Lista de espera" da U3 e lê o total diário de pedidos |

## Pontos de integração

| Entre | Ponto | Tipo |
|---|---|---|
| U1 ↔ U3 | Interface pública do módulo `waitlist` (repositório e serviço dos pedidos) | Interface Java |
| U1 ↔ U2 | Declaração do expurgo do pedido e a linha do catálogo de retenção | Configuração e teste de conformidade |
| U1 ↔ U4 | Tema, catálogo de textos, arquivo de CSP e guarda do build do `apps/site` | Arquivos do app |
| U1 ↔ U5 | Arquivo único de CSP gerado no build | Arquivo de build |
| U1 ↔ U6 | Política de CORS e limitador por IP das rotas do site; chamada da contagem no site | Interface Java e código do site |
| U3 ↔ U6 | Total diário de pedidos lido pela administração; topo da tela "Lista de espera" | Interface Java e tela do admin |
| U3 ↔ Identity | Emissão de convite pela interface pública, na transação da lista de espera | Interface Java existente |

## O esqueleto

U1 é a primeira Unit do grafo e a fatia integrada do esqueleto: ela roda sozinha, sem nenhuma outra Unit. A página mínima é servida localmente pela saída do build com a CSP gerada, e o formulário chega à rota pública e ao banco. O spec de ponta a ponta da U1 prova o risco principal do intent (R-01): a CSP por hash na página gerada, sem piscar o tema e sem violação de CSP.

## Trabalho em paralelo

Depois de U1, U2, U3, U4 e U5 não têm dependência entre si e podem ser feitas ao mesmo tempo. U6 só pode começar depois de U3. Existem várias ordens válidas; a escolha é do planejamento da entrega.
