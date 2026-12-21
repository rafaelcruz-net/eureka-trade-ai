# Dependências entre Units

Entradas: `inception/domain-design/components.md`, `inception/domain-design/decisions.md`, `inception/requirements-analysis/requirements.md` e `inception/user-stories/stories.md`.

## Grafo

- U2 depende de U1 (tema, kit e moldura).
- U3 depende de U1 (tema, kit e moldura).
- U4 depende de U1 (tema, kit, moldura e o filtro do `captures`).

```mermaid
graph TD
  U2[u2-painel-scanner] --> U1[u1-base]
  U3[u3-resto-paper] --> U1
  U4[u4-real] --> U1
```

Texto: U2, U3 e U4 dependem só de U1; não há dependência entre U2, U3 e U4.

```yaml
units:
  - name: u1-base
    kind: ui
    depends_on: []
  - name: u2-painel-scanner
    kind: ui
    depends_on: [u1-base]
  - name: u3-resto-paper
    kind: ui
    depends_on: [u1-base]
  - name: u4-real
    kind: ui
    depends_on: [u1-base]
```

## Pontos de integração

| De | Para | Integração |
|---|---|---|
| U2, U3, U4 | U1 | Variáveis do tema, componentes do kit e a moldura |
| U2 | API (`bots`, `ledger`, execução REAL) | Campo da última ordem na lista de bots, no `openapi-guest.yaml` |
| U3 | API (`pnl`) | Parâmetro do período anterior na rota do P&L, no `openapi-guest.yaml` |
| U2, U3, U4 | U1 (suíte do `captures`) | O filtro de telas por parte; a partir da U2 depende do fundador aplicar o campo `screens` ao `captures.yml` |

## Fatia fina (primeira Unit)

A U1 é a primeira Unit do grafo e a fatia fina: navegador → entrada e moldura no visual do canvas → telas atuais sobre o tema e o kit novos → API → banco, com o adaptador de mercado simulado. Ela roda sozinha, sem as outras Units, porque só muda o visual das telas que já existem e a suíte do `captures`.

## Desenvolvimento em paralelo

Depois da U1, U2, U3 e U4 não dependem entre si; a ordem entre elas é decidida no planejamento da entrega.
