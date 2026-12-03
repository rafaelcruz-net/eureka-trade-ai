# Dependências entre Units

Base: `unit-of-work.md`, `inception/domain-design/components.md` e `units-generation-questions.md` (Q3).

Este documento descreve só a topologia. A ordem de entrega e o caminho crítico ficam para o Planejamento de Entrega.

```yaml
units:
  - name: u1-discovery-paper
    kind: service
    depends_on: []
  - name: u2-bot-deletion
    kind: service
    depends_on: [u1-discovery-paper]
  - name: u3-real-discovery
    kind: service
    depends_on: [u1-discovery-paper]
  - name: u4-real-close-delete
    kind: service
    depends_on: [u2-bot-deletion]
  - name: u5-admin-filter
    kind: service
    depends_on: [u1-discovery-paper, u2-bot-deletion]
```

## Grafo

```mermaid
graph LR
  U1[u1-discovery-paper] --> U2[u2-bot-deletion]
  U1 --> U3[u3-real-discovery]
  U1 --> U5[u5-admin-filter]
  U2 --> U4[u4-real-close-delete]
  U2 --> U5
```

Texto alternativo: U2, U3 e U5 dependem de U1; U4 e U5 dependem de U2. Não há ciclo.

## Pontos de integração

| De | Para | Integração |
|---|---|---|
| U2 | U1 | a U1 é dona do trecho do ciclo e das migrações do `bots`; a U2 entra depois e acrescenta a atualização condicional e o "ciclo que perde é pulado" |
| U3 | U1 | usa a seleção do `decision`, o filtro do `discovery` e o editar seleção do `bots`; remove a recusa de bot REAL com seleção vazia deixada pela U1 |
| U4 | U2 | usa a marca de exclusão, a atualização condicional e o `PositionCloseRequest` da U2; remove a recusa de exclusão de bot REAL deixada pela U2 |
| U5 | U1 | cria versões no `discovery` da U1 |
| U5 | U2 | conta bots afetados pela leitura do `bots` que não conta bots excluídos |

## Paralelismo

- Depois da U1: U2 e U3 podem andar em paralelo (Q3).
- Depois da U2: U4 e U5 podem andar em paralelo; U3 também, se ainda não terminou.

## Esqueleto

U1 é a fatia integrada que roda antes das demais: o assistente cria o bot PAPER sem mint nem regra, o ciclo do worker aplica o filtro padrão com o adaptador de mercado simulado, faz a ordem PAPER e a tela do bot mostra filtros e tokens. Nenhuma outra Unit é necessária para ela rodar; a prova é `bash scripts/verify.sh` com o spec `zz-` novo.

## Assumptions & Open Questions

None.
