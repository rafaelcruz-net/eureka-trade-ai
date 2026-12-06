# Risco e ordem — Novo visual do frontend

Base: `bolt-plan.md`, `delivery-planning-questions.md` (Q1, Q2), `inception/units-generation/unit-of-work-dependency.md`, `ideation/feasibility/raid-log.md`, `inception/contract-design/contract-summary.md` e `inception/requirements-analysis/requirements.md`.

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda.

## Heurística

A ordem é primeiro o risco e depois o valor: começa pelo esqueleto que anda, como recomenda Cockburn, e depois segue o fluxo do convidado (Q1). Não houve pontuação formal do tipo WSJF (valor e urgência divididos pelo tamanho). O valor do trabalho só aparece quando todas as telas estão prontas, antes da publicação na AWS, então a pontuação não diferenciaria as Units.

## Ordem e justificativa

| Ordem | Bolt / Unit | Por que nesta posição |
|---|---|---|
| 1 | B1 / U1 | é o maior risco técnico: a CSP estrita com o Radix (R-1 do `raid-log.md`; o nonce do C5 e o `<style>` do Select). Todas as outras Units dependem do tema e dos componentes dela |
| 2 | B2 / U2 | completa o caminho do convidado do beta, que é o motivo do trabalho (intent-statement, Problem Statement) |
| 3 | B3 / U3 | o REAL chega aos convidados mais tarde; a remoção do CSS antigo do web exige todas as telas do web migradas (dependência U3 → U2) |
| 4 | B4 / U4 | o admin só o fundador usa; depende só da U1 e poderia vir antes, mas fica por último pelo valor (Q1) |

A ordem respeita o grafo de dependências: U1 antes de U2, U2 antes de U3, e U1 antes de U4. Não há desvio da ordem topológica.

## O que mais preocupa

- **A CSP (R-1):** se o spec da U1 mostrar que um componente do Radix não funciona com a CSP estrita, a saída prevista é manter o componente base próprio com o visual novo (ADR-003, alternativa) ou usar o controle nativo. Afrouxar a CSP só com uma decisão registrada do fundador (`project.md`, Forbidden).
- **Os specs (R-2):** cada Bolt termina com o `verify.sh` verde. A linha de base de specs e casos é registrada na U1.
- **A convivência dos estilos (U1 a U3):** o `:root` antigo lê as variáveis novas até a U3. Cada ponto de controle confere as telas ainda não migradas.

## Sem paralelismo

Os Bolts andam um de cada vez (Q2). O trabalho é de uma pessoa só, os commits vão direto em `main` e cada ponto de controle precisa da CI verde antes do próximo (`team.md`, Way of Working). O paralelismo possível (U2 e U4 depois da U1) não compensa o custo de conflitos em `main`.
