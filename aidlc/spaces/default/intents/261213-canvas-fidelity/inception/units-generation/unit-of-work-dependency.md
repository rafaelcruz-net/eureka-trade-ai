# Dependências entre Units — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-14 [Q2].

Base: `units-generation-questions.md` e `unit-of-work.md` desta pasta e `inception/domain-design/components.md` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q2]: a pergunta de dependências de `units-generation-questions.md`, nesta pasta.

## Grafo

O grafo leva só as dependências técnicas [Q2]: U2, U3, U4 e U5 precisam do que a U1 entrega (tema, kit com `PageHeading` e `NavItem`, catálogos, varredura de termos proibidos e as duas molduras). Entre U2, U3, U4 e U5 não há dependência técnica. A sequência de revisão visual do backlog (uma parte só começa quando a anterior fecha com a revisão aprovada, Q4 do escopo) é decisão do planejamento de entrega e não entra no grafo.

```mermaid
flowchart TD
  U1[U1 u1-base-comum] --> U2[U2 u2-scanner-painel]
  U1 --> U3[U3 u3-resto-paper]
  U1 --> U4[U4 u4-real-web]
  U1 --> U5[U5 u5-admin]
```

Em texto: U2 depende de U1; U3 depende de U1; U4 depende de U1; U5 depende de U1.

```yaml
units:
  - name: u1-base-comum
    kind: ui
    depends_on: []
  - name: u2-scanner-painel
    kind: service
    depends_on: [u1-base-comum]
  - name: u3-resto-paper
    kind: ui
    depends_on: [u1-base-comum]
  - name: u4-real-web
    kind: ui
    depends_on: [u1-base-comum]
  - name: u5-admin
    kind: ui
    depends_on: [u1-base-comum]
```

## A primeira Unit como fatia

A U1 é a primeira Unit do grafo e a fatia integrada (`team.md`, Walking Skeleton): navegador → entrada com o painel "Sobre o MemeTrade" e os links legais → moldura do web com o h1 no topo e o selo do modo → scanner com "desconhecido" → API → banco, com o adaptador de mercado simulado. Ela roda sozinha porque não depende de nenhuma outra Unit e usa as rotas de hoje; o spec novo só de leitura prova o caminho inteiro nos dois temas, e o run do `captures` dá a prova visual.

## Pontos de integração

| De | Para | Ponto | Natureza |
|---|---|---|---|
| U2, U3, U4 | U1 | `AppShell` com `title`, `titleTag` e `titleId`; `NavItem`; `PageHeading` | código do `apps/web` |
| U5 | U1 | `AdminShell` com `title`; `NavItem`; `PageHeading` | código do `apps/admin` |
| U2 a U5 | U1 | seções dos catálogos de texto e a lista fechada de catálogos da varredura | código e teste |
| U2 a U5 | U1 | variáveis do tema (`--row-selected`, `--segment-active`, `--option-selected`, `--trend-flat`, `--hero`) | `theme.css` |
| U2 a U5 | U1 | suíte de capturas nos dois temas | Playwright (`e2e-captures`) |
| U2 | API | `GET /api/v1/scanner/tokens?search=` | REST (`openapi-guest.yaml`) |
| U2 | U3 (sem dependência) | link `/bots/new?chain=&mint=` para o assistente que já existe | URL; o assistente de hoje já aceita o token |

## Desenvolvimento em paralelo

Depois da U1, U2, U3, U4 e U5 não dependem umas das outras, então qualquer ordem entre elas é válida pelo código. Dois pontos pedem cuidado se duas delas andarem juntas: as duas mexem nos catálogos (`lib/i18n/messages.ts`) e na suíte de capturas, então os conflitos são de texto no mesmo arquivo, não de comportamento.

## Assumptions & Open Questions

None.
