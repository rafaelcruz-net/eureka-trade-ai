# Avaliação das histórias de usuário — Novo visual do frontend

## Decisão

Executar.

## Motivo

O trabalho é uma troca de camada visual, mas não é uma refatoração interna. Ele muda tudo o que três perfis de pessoa veem em 37 telas, e o motivo dele é a confiança de quem usa o produto (`requirements.md`, "Análise do pedido"). As histórias ligam cada requisito à pessoa que percebe a mudança e dão critérios de aceite de passa ou falha para os pontos de controle de cada parte (FR5.2).

## Fatores considerados

- **Tipo:** melhoria visual sem mudança de comportamento (`requirements.md`).
- **Escopo visível:** dois apps e três perfis de pessoa, contando os dois papéis do fundador (`user-stories-questions.md`, Q1).
- **Complexidade:** volume grande, com riscos concentrados na CSP, nos controles que os specs dirigem e na lista fechada de dependências (`requirements.md`, FR1.6 a FR1.8, NFR3, NFR4).

## Onde as histórias ajudam mais

- **Partes B1 a B4:** cada parte vira um conjunto de histórias com critérios aprováveis no ponto de controle (Q2).
- **Qualidade comum:** uma história própria guarda os critérios que valem para todas as telas, e as outras histórias a citam (Q3).
- **Diálogos de confirmação (FR3.3):** os critérios deixam explícito que só os diálogos que já existem ganham o visual novo. Nenhum passo de confirmação novo entra, porque isso mudaria o comportamento e os specs (FR3.1, NFR1). É o mesmo ponto apontado na revisão dos requisitos.
