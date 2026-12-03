# Justificativa da Ordem — Excluir bot e descoberta automática

Base: `bolt-plan.md`, `inception/units-generation/unit-of-work-dependency.md`, `ideation/scope-definition/scope-document.md` (ordem "valor primeiro") e `delivery-planning-questions.md`.

Um **Bolt** é uma passada de construção sobre um pedaço do trabalho que termina em algo que roda.

## Heurística

- **Fatia fina primeiro** (walking skeleton, Cockburn): B1 é a U1, a menor versão que atravessa o sistema inteiro; prática afirmada no `team.md`.
- **Valor primeiro** (Escopo Q1): depois do esqueleto, a exclusão (U2), que o convidado usa todo dia.
- **WSJF só para desempate dentro da mesma fase** (Q2; Reinertsen/SAFe): pontuação = (valor + urgência + redução de risco) ÷ tamanho, pesos iguais, respeitando o grafo (correção registrada no `project.md`).

## Desempate entre U5 e U3 (mesma fase, ambas liberadas depois de U1 e U2)

| Unit | Valor | Urgência | Redução de risco | Tamanho | WSJF |
|---|---|---|---|---|---|
| U5 (admin, metas, cobertura da fonte real) | 5 | 8 (a verificação da fonte real é pré-requisito dos convites PAPER) | 5 | 5 (M) | 3,6 |
| U3 (descoberta no REAL) | 5 | 2 (o REAL de convidados só vem depois, pelo rollout) | 5 | 5 (M) | 2,4 |

U5 vem antes de U3. U4 fica por último: depende de U2 e o REAL na mainnet só começa com a carteira do fundador.

## Respeito ao grafo

A ordem U1 → U2 → U5 → U3 → U4 é uma ordenação topológica válida do grafo (U2, U3 e U5 dependem de U1; U4 e U5 dependem de U2). Não há desvio.

## Riscos atacados cedo (Q6)

- **Seleção que compra sozinha (R1):** testes antes do código no B1; recusa de bot REAL em descoberta até o B4.
- **Integridade do histórico na exclusão:** testes antes do código e prova de ledger idêntico no B2; exclusão REAL recusada até o B5.

## Assumptions & Open Questions

- As notas do WSJF são relativas (escala 1, 2, 3, 5, 8) e servem só para este desempate. [assumption]
