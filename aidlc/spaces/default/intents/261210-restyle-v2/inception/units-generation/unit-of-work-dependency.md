# Dependências entre as Units — Reestilização v2

Base: `unit-of-work.md`, `inception/domain-design/components.md` (grafo de componentes) e `decisions.md`, `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` e `units-generation-questions.md` (Q4).

Esta página descreve só a topologia. A ordem de entrega e o caminho crítico ficam para o planejamento de entrega.

## Grafo

```mermaid
graph LR
  U2["u2-paper-screens"] --> U1["u1-theme-base"]
  U3["u3-real-screens"] --> U1
  U4["u4-admin"] --> U1
  U5["u5-canvas-charts"] --> U1
```

Em texto: U2, U3, U4 e U5 dependem da U1 ("A → B" quer dizer "A depende de B"). Nenhuma outra dependência existe. O grafo não tem ciclo.

```yaml
units:
  - name: u1-theme-base
    kind: ui
    depends_on: []
  - name: u2-paper-screens
    kind: ui
    depends_on: [u1-theme-base]
  - name: u3-real-screens
    kind: ui
    depends_on: [u1-theme-base]
  - name: u4-admin
    kind: ui
    depends_on: [u1-theme-base]
  - name: u5-canvas-charts
    kind: ui
    depends_on: [u1-theme-base]
```

## Pontos de integração

| De | Para | Integração |
|---|---|---|
| U2, U3, U5 | U1 | usam o `theme.css`, o kit (`components/ui`), o `ThemeRuntime` e a moldura do `apps/web` que a U1 entrega |
| U4 | U1 | copia para o admin o `theme.css` (com a cor grafite), o `ThemeRuntime` e o kit da U1, iguais; os testes de paridade comparam as cópias |
| U5 | U2 (nenhuma dependência) | o gráfico do painel e a tendência do scanner ficam em telas da U1 (W2, W3); a U5 não depende da U2 |
| todas | API | as mesmas rotas e contratos de hoje; nenhuma Unit muda a API |

Nenhuma Unit troca dados com outra em tempo de execução. A integração é só de código: as Units seguintes usam os arquivos que a U1 cria.

## Desenvolvimento em paralelo

Depois da U1, as Units U2, U3, U4 e U5 não dependem umas das outras e podem andar em qualquer ordem ou ao mesmo tempo. Dois cuidados:
- U2, U3 e U5 mexem no mesmo app (`apps/web`) e podem tocar em arquivos de teste comuns (por exemplo, os testes que leem o código);
- uma mudança na U1 depois de aprovada atinge todas.

## Esqueleto

A U1 é a primeira Unit do grafo e é a fatia do esqueleto afirmada em `team.md`. Ela roda sozinha de ponta a ponta: navegador → web (tema, script com o nonce, botão, fontes, selo, kit, moldura) → API → banco, nas telas entrar, painel e scanner, com o adaptador de mercado simulado. A verificação é `bash scripts/verify.sh` com o spec novo de primeira pintura e CSP, mais o run do `captures` da parte. As demais Units só começam depois do esqueleto verificado e aprovado.

## Assumptions & Open Questions

None.
