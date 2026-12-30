# Riscos e razão da ordem

## Sources

- Etapas anteriores, em `inception/`: `requirements.md`, `stories.md`, `mockups.md`, `components.md`, `unit-of-work.md`, `unit-of-work-dependency.md`, `unit-of-work-story-map.md`, `contract-summary.md` e `team-practices.md`.
- Respostas: `delivery-planning-questions.md`, Q1 a Q5.

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. O WSJF é a nota usada para ordenar: valor, urgência e redução de risco somados e divididos pelo tamanho (modelo do SAFe). As notas são estimativas deste plano.

## Ordem escolhida

B1 → B2 → B3 → B4 → B5 → B6 → B7 [Q1].

| Ordem | Bolt | Valor | Urgência | Risco | Tamanho | WSJF |
|---|---|---|---|---|---|---|
| 1 | B1 entrada com cadastro | 13 | 8 | 13 | 13 | 2,6 |
| 2 | B2 convite com e-mail | 5 | 5 | 3 | 2 | 6,5 |
| 3 | B3 textos v6 e preparação | 5 | 13 | 5 | 5 | 4,6 |
| 4 | B4 situação e trava | 8 | 5 | 13 | 8 | 3,3 |
| 5 | B5 telas só de saída | 8 | 5 | 5 | 8 | 2,3 |
| 6 | B6 ver e corrigir | 8 | 3 | 3 | 8 | 1,8 |
| 7 | B7 bloqueio | 8 | 3 | 8 | 5 | 3,8 |

- **B1 primeiro, apesar da nota**: é o esqueleto, e todas as outras partes dependem dele.
- **B2 e depois B3**: têm a maior nota entre as liberadas em cada momento. A urgência do B3 vem do advogado.
- **B7 por último, apesar da nota**: depende do B5 e do B6.

A ordem respeita o grafo de `unit-of-work-dependency.md`; não há desvio.

## Alternativas rejeitadas

- **Trava antes dos textos**: prova o saque mais cedo, mas atrasa a parte que depende de alguém de fora.
- **Tela Usuários antes das telas de saída**: o fundador ganha a tela antes, mas a trava ficaria mais tempo sem tela. Fora do teste ela está desligada, então a escolha não expõe ninguém.
- **B2 e B4 em paralelo**: os dois mexem no `identity`, e cada ponto de controle precisa da CI verde de um commit só.

## Riscos por Bolt

| Risco | Bolt | O que fazemos |
|---|---|---|
| CPF legível no banco, no log ou numa resposta guardada | B1 | Testes antes do código, busca em todas as colunas e nos logs do `verify.sh` |
| B1 grande demais | B1 | O plano de código divide o trabalho em passos com testes próprios; se ainda pesar, o fundador decide antes de construir |
| Cadastro obrigatório quebrar os testes atuais | B1 | Os ajudantes comuns de teste criam o cadastro; a conta sem cadastro é criada só pelo spec que a testa |
| O texto prometer um prazo que o sistema não cumpre | B3, B6, B7 | Teste que compara o texto e o catálogo; a limpeza entra junto com o dado |
| O advogado demorar ou pedir mudança | B3 | O rascunho sai agora; a v6 não vigora neste intent |
| Trava nova prender um saque | B4, B7 | Saque e carteira do bot respondem antes da trava; todas as combinações são testadas |
| Compra passar depois do bloqueio, ou impasse entre travas | B4, B7 | A trava da linha da conta e a ordem dela estão no contrato C9; teste com ações ao mesmo tempo |
| Leituras mais lentas com a conferência em cada rota | B4 | Cenários `u3`, `charts` e `real` no SHA final |
| Diferença visual só aparecer no fim | B1, B2, B5, B6, B7 | Decisão do fundador: um run só do `captures`; a correção vem antes de encerrar o intent |

## Pontos abertos a fechar no desenho

| Ponto | Bolt |
|---|---|
| R-07: aceitar nome de uma palavra só | B1 |
| R-03: guardar ou recusar o e-mail do convite com o cadastro desligado | B2 |
| R-05: prazo e exclusão dos motivos do admin | B3 |
| Leituras que faltarem no modo só saídas, conferidas pelas telas 19 a 22 | B5 |
| R-06: CPF quando o admin muda o país para Brasil | B6 |
| R-04: tela Usuários e bloqueio com o cadastro desligado | B6 e B7 |

Os números R são os da revisão das histórias.
