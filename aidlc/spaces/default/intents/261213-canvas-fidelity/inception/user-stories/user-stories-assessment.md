# Avaliação das histórias de usuário — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-13 [Q1] [Q3].

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/intent-backlog.md` (B1 a B5), `inception/practices-discovery/team-practices.md` e `user-stories-questions.md` (Q1 a Q3, todas com A, e o resumo confirmado) [Q1] [Q2] [Q3].

## Decisão

**Executar.**

## Justificativa

O intent muda o que duas pessoas veem e fazem nos dois apps: as 41 pranchetas do canvas cobrem as telas do `apps/web`, usadas pelo convidado do beta, e as do `apps/admin`, usadas pelo fundador [desc]. Além da troca de layout, tipografia e texto, entram duas funções novas para o convidado, a busca de token na lista do scanner e o botão "Criar bot PAPER com este token", com casos de borda (termo vazio, caracteres especiais, mint que diferencia caixa, rascunho em outra aba) que pedem critérios Given/When/Then próprios (FR7 a FR9). As histórias dão a cada grupo de telas um critério de pronto que o fundador confere na comparação lado a lado e no run do `captures` do fim de cada parte (Q2 do escopo).

## Fatores considerados

| Fator | Avaliação |
|---|---|
| Tipo de projeto | código existente (brownfield): troca de visual que segue um canvas aprovado, com uma mudança pequena no servidor (o parâmetro `search` da lista do scanner) |
| Interface para o usuário | sim: todas as telas dos dois apps, a entrada com o painel de apresentação, o campo "Buscar token" e o botão do detalhe do token |
| Personas | duas: o convidado do beta (web) e o fundador (admin e revisão de cada parte) |
| Complexidade | baixa por tela; o risco fica no volume (41 pranchetas, textos lidos pelos testes; R-04) e na busca no servidor (R-01, R-06) |
| Coordenação | um responsável só, com passos que só ele faz: a linha do spec da fatia no `verify.sh`, o limite de 180 minutos do `captures.yml` e o cenário de carga no `load-test.yml` |

## Onde as histórias ajudam mais

- **A busca e o botão:** são o único comportamento novo do intent; as histórias próprias (Q2) deixam cada caso de borda testável sozinho.
- **As telas:** cada grupo de telas ganha um critério por prancheta, amarrado à régua do FR1.1 e às provas que já existem (a comparação lado a lado, o `captures` e o `verify.sh`) [Q3].
- **A base da B1:** tipografia, moldura, "desconhecido" e a entrada ficam em histórias por capacidade, que formam a fatia do esqueleto (Q2).
- **A qualidade comum:** uma história transversal, conferida no fim de cada parte, junta cobertura, contraste, CSP, teclado, 360 px e termos proibidos, sem repetir essas regras em cada tela [Q3].

## Assumptions & Open Questions

None.
