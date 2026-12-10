# Mapa de dependências externas — Reestilização v2

Base: `delivery-planning-questions.md` (Q4), `bolt-plan.md`, `inception/practices-discovery/team-practices.md` (Way of Working: só o responsável altera `.github/workflows/` e as linhas de spec do `verify.sh`), `inception/requirements-analysis/requirements.md` (NFR4, NFR12) e `inception/contract-design/contract-summary.md` (C4: nenhuma API muda).

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda e que o fundador aprova.

## Dependências

O trabalho fica todo dentro do repositório: nenhuma API, dado, fornecedor ou outro time de fora participa. As únicas dependências são ações que só o fundador faz.

| Dependência | Dono | Tempo | Bloqueia | Se atrasar |
|---|---|---|---|---|
| Acrescentar ao `scripts/verify.sh` o spec novo de primeira pintura e CSP | fundador | minutos | ponto de controle do Bolt 1 | a U1 fica pronta no código e o spec roda à mão; o ponto de controle espera a linha no `verify.sh` |
| Subir o `timeout-minutes` do job do `captures.yml` de 90 para 180 | fundador | minutos | primeira revisão das capturas (Bolt 1) e as seguintes | o run pode passar do limite; o caso vai ao fundador antes de dividir o run por tema |
| Revisar as capturas de cada parte | fundador | uma sessão por parte | o fim de cada Bolt | o Bolt seguinte espera a aprovação |
| Cota de minutos do GitHub Actions | fundador (plano do GitHub) | — | os runs do `captures` (1,5 a 2 h cada) | a frequência é revista com os dados de consumo |

Nenhuma depende de outra empresa, de aprovação jurídica nem de janela de dados.

## Assumptions & Open Questions

None.
