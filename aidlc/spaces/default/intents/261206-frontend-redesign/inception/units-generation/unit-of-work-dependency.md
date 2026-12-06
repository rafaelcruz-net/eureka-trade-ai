# Dependências entre as Units — Novo visual do frontend

Base: `unit-of-work.md`, `inception/domain-design/components.md` e `units-generation-questions.md` (Q2).

Este documento descreve só a topologia. A ordem de entrega e o caminho crítico são decididos no planejamento de entrega.

## Grafo

```mermaid
graph LR
  U2[u2-web-paper-screens] -->|usa tema, componentes e moldura do web| U1[u1-web-foundation]
  U3[u3-web-real-screens] -->|remove o CSS antigo só com todas as telas do web migradas| U2
  U4[u4-admin] -->|copia o tema e os componentes| U1
```

Em texto: U2 depende de U1, U3 depende de U2, e U4 depende de U1.

```yaml
units:
  - name: u1-web-foundation
    kind: ui
    depends_on: []
  - name: u2-web-paper-screens
    kind: ui
    depends_on: [u1-web-foundation]
  - name: u3-web-real-screens
    kind: ui
    depends_on: [u2-web-paper-screens]
  - name: u4-admin
    kind: ui
    depends_on: [u1-web-foundation]
```

## Pontos de integração

| De | Para | O quê |
|---|---|---|
| U2, U3 | U1 | importam `src/components/ui`, os diálogos base, a moldura e o tema do `apps/web` |
| U4 | U1 | copia o arquivo de tema (o teste de paridade compara os dois) e os componentes do shadcn/ui que o admin usa |
| U3 | U2 | a remoção do CSS antigo do `apps/web` só acontece com todas as telas do web migradas |

Nenhuma Unit muda contrato da API nem dado compartilhado.

## Desenvolvimento em paralelo

- **Depois de U1:** U2 e U4 não dependem uma da outra e podem andar em paralelo.
- **U3 e U4** também não dependem uma da outra.

## Fatia fina

A primeira Unit do grafo, U1 `u1-web-foundation`, é a fatia fina de ponta a ponta. Ela roda sozinha:

- o caminho é navegador → telas entrar, painel e scanner com o visual novo → API → banco, com o Docker Compose local;
- as outras telas continuam funcionando com o CSS antigo, que passa a ler as variáveis novas;
- o spec novo da CSP e o `bash scripts/verify.sh` provam a fatia.
