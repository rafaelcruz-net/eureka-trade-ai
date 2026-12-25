# Desenho funcional da U6: perguntas

O contrato deixou duas perguntas para esta etapa. Pela orientação do fundador de seguir as opções recomendadas, as duas foram fechadas com a recomendação, sem perguntar. Ele pode revê-las no plano de código.

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C2, C4, C5, C7, C10), `mockups.md` (T6), `interaction-spec.md` (WaitlistSummary).
- Texto da política em vigor: `apps/api/src/main/resources/terms/v5/privacy.txt`.

## Q1. [Dado pessoal] A chave que o navegador manda em cada visita fica guardada?

Guardar a chave por 24 horas evitaria contar duas vezes uma chamada repetida, mas criaria uma linha por visita. A política aprovada diz: "guardamos só o total de cada dia". O navegador do site nunca repete a chamada (FR5.3).

A. Não guardar: a chave é exigida e conferida, como no pedido de convite, e só o total do dia fica no banco (Recomendado)
B. Guardar a chave por 24 horas, com uma linha por visita, e corrigir a política
X. Other (please specify)

[Answer]: A

## Q2. [Robôs] Quais marcas no cabeçalho do navegador deixam a visita fora da contagem?

A. Uma lista curta e fixa: "bot", "crawler", "spider", "slurp", "headless", "lighthouse", "facebookexternalhit", "inspectiontool" e "mediapartners-google", sem diferença entre maiúsculas e minúsculas; o celular da marca Cubot conta como pessoa (Recomendado)
B. Uma lista externa de robôs, mantida por terceiros, como pacote novo
X. Other (please specify)

[Answer]: A
