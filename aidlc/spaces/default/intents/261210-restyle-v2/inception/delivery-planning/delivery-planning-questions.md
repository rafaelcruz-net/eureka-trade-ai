# Planejamento de entrega — Perguntas

Base: `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md` (U1 a U5; U2 a U5 dependem só da U1), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, `inception/practices-discovery/team-practices.md` e o backlog (`ideation/scope-definition/intent-backlog.md`).

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda e que você aprova. Esta etapa escolhe a ordem dos Bolts.

## Q1. [Estratégia] O que construir primeiro?

A. A fatia fina de ponta a ponta primeiro (a U1, o esqueleto que prova o contraste e o script do tema sob a CSP), depois o valor para os convidados: U2 (PAPER), U3 (REAL), U4 (admin) e por último a U5 (gráficos, desejável) (Recomendada: é a ordem do backlog; os riscos ficam na U1 e o valor aparece na ordem em que os convidados veem as telas)
B. A fatia primeiro e depois o admin, que só você usa
C. Por pontuação WSJF (valor e urgência contra tamanho)
X. Other (please specify)

[Answer]: A

## Q2. [Tamanho] Qual o tamanho de um Bolt?

A. Uma Unit por Bolt (cinco Bolts), cada um fechado pela sua revisão das capturas da parte (Recomendada: casa com o critério de saída por parte e com a construção uma Unit de cada vez)
B. Juntar U2 e U3 num Bolt só
X. Other (please specify)

[Answer]: A

## Q3. [Paralelismo] Os Bolts podem correr ao mesmo tempo?

A. Não: um de cada vez, na ordem da Q1, como a construção já está configurada (uma Unit de cada vez) (Recomendada: U2, U3 e U5 mexem no mesmo app e nos mesmos testes que leem o código; em série não há conflito, e você revisa uma parte de cada vez)
B. Depois da U1, rodar U2 a U5 em paralelo
X. Other (please specify)

[Answer]: A

## Q4. [Dependências externas] O que de fora pode segurar o trabalho?

A. Só duas ações suas: acrescentar ao `verify.sh` o spec novo de primeira pintura e CSP (segura o fim da U1) e subir o `timeout-minutes` do `captures.yml` para 180 (segura a primeira revisão das capturas); se atrasarem, a U1 fica pronta no código e espera essas duas mudanças antes do ponto de controle (Recomendada: são as únicas mudanças que só você faz; o resto está dentro do repositório)
B. Há outras dependências (informe quais)
X. Other (please specify)

[Answer]: A

## Q5. [Riscos] O que mais preocupa e deve ser atacado cedo?

A. O contraste das cores do canvas nas duas paletas (R-01) e o script do tema sob a CSP sem piscar (R-02), os dois na U1, antes de qualquer outra tela mudar; depois, os selos com símbolo que algum spec lê (R-03), em cada Unit (Recomendada: são os riscos do registro com impacto em todas as telas)
B. Outro risco (informe qual)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a fatia fina primeiro (U1, o esqueleto), depois U2 (PAPER), U3 (REAL), U4 (admin) e por último U5 (gráficos).
- Q2: um Bolt por Unit, cinco Bolts, cada um fechado pela revisão das capturas da parte.
- Q3: um Bolt de cada vez, em série.
- Q4: as únicas dependências de fora são duas ações do fundador: o spec novo no `verify.sh` e o `timeout-minutes` de 180 no `captures.yml`.
- Q5: o contraste (R-01) e o script sob a CSP (R-02) são atacados na U1; os selos com símbolo (R-03) em cada Unit.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct

## Requested Changes Feedback

What should change?

[Answer]: Dependências ou riscos; depois: "Vamos seguir do jeito que está" (nenhuma resposta muda)
