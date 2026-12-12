# Por que esta ordem — Gráficos do canvas

Base:
- `bolt-plan.md`;
- `inception/units-generation/unit-of-work-dependency.md`;
- `ideation/scope-definition/scope-document.md` (Q2, a ordem);
- `ideation/feasibility/raid-log.md` (R-01 a R-07);
- `team-practices.md`;
- `delivery-planning-questions.md`.

Neste arquivo, um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda. A fatia de ponta a ponta, chamada walking skeleton por Cockburn, é a menor versão que atravessa o caminho inteiro para provar que as peças se ligam.

## Heurística usada

- **Fatia primeiro e, depois, valor.** O B1 é a fatia (practices Q2). B2 e B3 seguem a ordem de valor da ideação: o scanner vem antes do detalhe (escopo Q2).
- **Sem pontuação WSJF.** O WSJF ("o trabalho mais curto, ponderado, primeiro") divide valor, urgência e redução de risco pelo tamanho. Ele não muda nada aqui, porque a cadeia U1 → U2 → U3 só permite uma ordem [Q1].

## Por que o B1 é a fatia

- Ele concentra os riscos de integração do intent:
  - uma tarefa de fundo nova no `worker`, com o pool no limite da `RuntimeSettingsGuard`;
  - o cálculo do total reaproveitado fora de uma requisição web;
  - a segunda consulta fora do tenant;
  - um tipo novo do contrato usado no `apps/web`;
  - o SVG próprio sob a CSP estrita.
- Ele ataca o maior risco da viabilidade cedo: o R-01, o portão do `load-test` nas rotas novas. O cenário de carga nasce no B1.
- Ele entrega sozinho o gráfico de mais valor para o convidado: a evolução do próprio resultado.

## Por que o B2 vem antes do B3

- É a ordem de valor da ideação: a tendência na tabela é vista em toda visita ao scanner, e o detalhe só quando se abre um token.
- É também a ordem técnica que você escolheu: a U3 estende o `MarketPriceHistory` que a U2 cria (Units, Q2).

## Riscos e onde cada um é tratado

| Risco | Bolt | Tratamento |
|---|---|---|
| R-01, portão de carga nas rotas novas | B1, B2, B3 | O cenário nasce no B1 e cresce a cada Bolt; a carga verde é a ação do fundador antes da publicação |
| Pool do `worker` no teto (ADR-003) | B1 | Uma só thread nova, e o teste de contagem é ajustado |
| Passada acima de 5 min com 1 000 contas | B1 | Medida no cenário de carga (AC4.1.5); se passar, a hora fica `UNKNOWN` e a métrica mostra |
| Endereço da tendência com 100 tokens | B2 | Conferido na carga; o plano B é pedir em dois lotes de 50, sem mudar o contrato |
| R-02, crescimento da tabela de preço | B3 | Limpeza de 7 dias e volume conferido (AC4.5.3) |
| R-05, pouco histórico no primeiro contato | todos | Estados de histórico parcial e de vazio (M1 e M3); sem data fixa para os convites |

## Desvios da ordem do grafo

Nenhum. A ordem dos Bolts é a única ordem possível do grafo.

## Assumptions & Open Questions

None.
