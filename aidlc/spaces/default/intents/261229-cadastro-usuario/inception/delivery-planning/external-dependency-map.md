# Dependências externas

## Sources

- Etapas anteriores, em `inception/`: `requirements.md`, `stories.md`, `mockups.md`, `components.md`, `unit-of-work.md`, `unit-of-work-dependency.md`, `unit-of-work-story-map.md`, `contract-summary.md` e `team-practices.md`.
- Respostas: `delivery-planning-questions.md`, Q1 a Q5.

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. Esta lista tem o que a construção não resolve sozinha.

## O que trava um Bolt

| Dependência | Quem | Quando | Trava | Se atrasar |
|---|---|---|---|---|
| Valores de exemplo das chaves novas no `ci.yml` e, no `verify.sh`, chaves, linha do spec e busca nos logs | Fundador, com os textos prontos do B1 | No mesmo commit do B1 | B1 | A CI fica vermelha e o ponto de controle não fecha |
| Linha do spec das telas de saída no `verify.sh` | Fundador, com o texto pronto do B5 | No mesmo commit do B5 | B5 | O ponto de controle não prova o spec |

A resposta do advogado não trava nenhum Bolt. O tempo dela não é conhecido.

## O que trava o fim do intent

| Dependência | Quem |
|---|---|
| Run completo do `captures`, comparado com as pranchetas e aprovado | Fundador |

## O que trava só a publicação

Nesta ordem:

| Passo | Quem |
|---|---|
| Runs verdes de `u3`, `charts` e `real`, `ci` e `security` verdes no mesmo SHA e aprovação da implantação | Fundador |
| Segredos novos criados no Secrets Manager | Fundador |
| API e apps no ar com o cadastro desligado | Fundador |
| Aprovação da v6 e data de vigência, em commit próprio | Advogado e fundador |
| Cadastro ligado, numa implantação só dele | Fundador |

O envio dos convites continua preso às condições do lançamento do beta: a fatia verde na mainnet e as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas.

## O que mandar ao advogado agora

O rascunho está em `rascunho-politica-v6.md`, nesta pasta, com os trechos novos e as perguntas.
