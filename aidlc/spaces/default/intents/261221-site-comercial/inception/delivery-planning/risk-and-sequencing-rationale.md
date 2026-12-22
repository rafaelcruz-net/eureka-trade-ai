# Riscos e razão da ordem

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. O WSJF é a nota usada para ordenar: valor, urgência e redução de risco somados e divididos pelo tamanho (modelo do SAFe).

## Ordem escolhida

B1 → B2 → B3 → B4 → B5 → B6 [Q1]. O esqueleto vem primeiro, os Must vêm antes dos Should e o WSJF ordena cada grupo. As notas são as do `intent-backlog.md`.

| Ordem | Bolt | MoSCoW | Valor | Urgência | Risco | Tamanho | WSJF |
|---|---|---|---|---|---|---|---|
| 1 | B1 esqueleto | Must | 8 | 8 | 13 | 5 | 5,8 |
| 2 | B2 textos legais | Must | 5 | 8 | 8 | 2 | 10,5 |
| 3 | B3 lista de espera no admin | Must | 8 | 5 | 2 | 3 | 5,0 |
| 4 | B4 página completa | Must | 13 | 5 | 3 | 8 | 2,6 |
| 5 | B5 infraestrutura | Should | 3 | 5 | 5 | 3 | 4,3 |
| 6 | B6 contagem e conversão | Should | 3 | 2 | 1 | 3 | 2,0 |

- **B1 antes de B2, apesar da nota menor**: B1 concentra o maior risco técnico (a CSP por hash), e todas as outras Units dependem do código dele. A urgência do B2 está no advogado, não no código, e por isso o rascunho sai agora [Q3].
- **B4 antes de B5, apesar da nota menor**: a página completa é Must e a infraestrutura é Should.
- **B6 por último**: depende da tela do B3 e tem a menor nota.

A ordem respeita o grafo de `unit-of-work-dependency.md`; não há desvio.

## Alternativas rejeitadas

- A página completa antes do admin: mostraria o visual mais cedo, mas deixaria os pedidos sem tela por mais tempo.
- Só pelo WSJF: poria um Should antes de um Must.
- U2 a U5 em paralelo: os commits entram direto em `main`, e cada ponto de controle precisa da CI verde de um commit só.

## Riscos por Bolt

| Risco | Bolt | O que fazemos |
|---|---|---|
| A CSP por hash não funcionar com o gerador escolhido (R-01) | B1 | O gerador é escolhido no desenho do B1 por esse critério, e a guarda roda sobre a saída do build |
| O advogado responder depois de 2027-01-01 (R-02, R-03) | B2 | O rascunho sai agora; se passar da data, o texto vira v5, com novo aceite, e a publicação do site espera |
| B1 ser grande demais (R-03 da revisão das Units) | B1 | O plano de código divide o trabalho em passos com testes próprios; se ainda pesar, voltamos ao fundador antes de construir |
| A linha de retenção quebrar a conformidade das versões atuais | B1 | O campo da versão entra junto com a linha, marcada para a próxima versão [Q4] |
| Abuso da rota pública (R-04) | B1 | Limite por IP, pedido único, métrica e alertas |
| Diferenças do canvas só aparecerem nas capturas (R-06) | B1, B3, B4 | Comparação por Bolt, com todos os desvios listados |

## Pontos das revisões a fechar na construção

O fundador aprovou os estágios anteriores com estes pontos abertos. Eles não travam a ordem, mas o desenho funcional do Bolt indicado precisa fechá-los.

| Ponto | Bolt |
|---|---|
| Cores do tema escuro que diferem do canvas e não estão na lista de desvios | B1, B3 e B4 |
| Região de rolagem da prévia fora do elemento com `role="img"` | B4 |
| Dono do CORS, do limitador por IP e da isenção da autenticação das rotas do site | B1 |
| Escopo de idempotência público, resposta `409` em andamento e quais respostas ficam guardadas | B6; no B1 a chave não é guardada (desenho funcional da U1, Q1) |
| Nomes reais dos campos do `RetentionRule` e posição da linha | B1 |
| `Retry-After` exposto no CORS, `maxAge` e `OPTIONS` fora do limite | B1 |
| Mesmo comportamento observável para pedido novo e repetido | B1 |
| Estados do diálogo de convite: contas carregando ou com falha, cópia recusada, link perdido ao fechar | B3 |
| Respostas de erro que faltam nas rotas do admin | B3 e B6 |
