# NFR Design U1 (u1-discovery-paper) — Perguntas

Estas perguntas fecham o desenho dos requisitos não funcionais da U1 e os quatro pontos menores que a revisão 2 do NFR Requirements deixou para esta etapa. Conferido no código atual:

- `JdbcMarketListingQuery.build` calcula, para **todo** token observado nas últimas 24 horas, o valor mais recente de cada campo por uma busca indexada por token e campo (`pick`), e só depois filtra e ordena. Com 10.000 tokens são cerca de 40.000 buscas por consulta, qualquer que seja o filtro; o frescor de cada campo é resolvido em Java (`FieldResolver`) só para a página. Tirar os contadores não basta para cumprir o teto de 3.000 linhas examinadas de NFR4.7.
- `CycleRunner.run` já faz uma leitura prévia fora da transação do ciclo (a posição própria do REAL, U4 do intent `261121-paper-real-unico`) e depois trava o bot dentro da transação, conferindo estado e motivos de pausa.
- A tabela `bot` tem `activated_at`, gravado só no `start`; o `resume` não o atualiza.
- A API não tem limite de corpo JSON configurado.

Respostas preenchidas com a opção recomendada, pela instrução permanente do responsável do projeto de seguir as recomendações; a confirmação do resumo continua com ele.

## Q1. [Desempenho] Como a seleção do ciclo cumpre o teto de linhas examinadas de NFR4.7 sobre todo o universo?

A. Um modelo de leitura novo no `marketdata`, `market_token_latest`: uma linha por token com o valor conhecido mais recente de cada um dos quatro campos de mercado, o instante e a fonte de cada um, atualizado na mesma transação que grava a observação (upsert só quando a observação é mais nova). A consulta `select` lê esse modelo com índice por liquidez decrescente, junta a avaliação de risco, aplica as regras, a exclusão de `unknown`, de campo velho (pelas mesmas janelas de frescor do `FieldResolver`, passadas como parâmetro) e de fonte que não está ativa, e para em 11 linhas. A conferência no `decision` (D-02) continua com o `FieldResolver` completo nos até 10 candidatos. Uma migração preenche o modelo a partir das observações existentes. A tela do Scanner (`list`) não muda
B. Manter a consulta atual sem os contadores e voltar ao NFR Requirements para trocar o critério de NFR4.7 por um teto de tempo
X. Other (please specify)

[Answer]: A

## Q2. [Confiabilidade] O que o ciclo faz se a seleção mudar entre a leitura prévia e a transação de escrita (ponto menor 1 da revisão)?

A. A leitura prévia guarda a versão do bot e a seleção que usou; dentro da transação, depois de travar o bot, o ciclo compara a versão. Se mudou, o ciclo não compra nada novo, avalia só as posições abertas (`EXIT_ONLY`), grava o registro com o motivo `SELECTION_CHANGED` e conta em `discovery_cycle_unavailable_total{reason="SELECTION_CHANGED"}`; o ciclo seguinte lê de novo. Pausa e parada seguem a conferência de estado que já existe
B. Usar a seleção lida antes mesmo que o bot tenha mudado
X. Other (please specify)

[Answer]: A

## Q3. [Observabilidade] De onde vem o instante da última ativação para o gauge de 24 horas, e como a consulta fica barata (ponto menor 3)?

A. Coluna nova `active_since` no `bot` (expand-only), gravada em toda passagem para `ACTIVE` (`start` e `resume`), preenchida na migração com `activated_at` para os bots já ativos; o registro de ciclo ganha `selected_count`, com índice parcial `(bot_id, cycle_at DESC) WHERE selected_count > 0`. A consulta do gauge parte dos bots `ACTIVE` em descoberta (índice `bot_active_idx`) com `active_since` há 24 horas ou mais e usa `NOT EXISTS` no índice parcial; roda com `statement_timeout` de 5 s e, se falhar, o gauge mantém o último valor e conta a falha
B. Usar `activated_at` como está, aceitando que um bot retomado conte desde a primeira ativação
X. Other (please specify)

[Answer]: A

## Q4. [Segurança] Como o limite de 16 KB conta os bytes de verdade (ponto menor 2)?

A. Um filtro de servlet só nas rotas `PUT /bots/{botId}/selection` e `PUT /bots/{botId}/draft` que envolve o corpo e conta os bytes lidos (vale também para corpo `chunked`, sem `Content-Length`), recusando com `413` ao passar de 16 KB, antes da desserialização; `Content-Length` acima do limite é recusado sem ler. Um teste confere que o maior rascunho válido (todos os campos no máximo) fica abaixo de 4 KB
B. Conferir só o cabeçalho `Content-Length`
X. Other (please specify)

[Answer]: A

## Q5. [Desempenho] Contra o quê se compara o portão (b) do NFR4.1 para não falhar por ruído (ponto menor 4)?

A. No Build and Test, o workflow manual `load-test` roda o cenário `u5` duas vezes na mesma classe de runner: no commit de `main` imediatamente anterior à U1 (base) e no SHA da U1; o relatório grava SHA, runner, semente e os p95 dos dois. Se só (b) falhar, os dois runs são repetidos uma vez; se falhar de novo, o resultado vai ao fundador, que decide, e o limite nunca é afrouxado pela geração de código
B. Comparar com o relatório antigo de 2026-11-07
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- A seleção do ciclo lê um modelo novo `market_token_latest` (uma linha por token, atualizada junto com cada observação), com índice por liquidez, exclusão de `unknown`, velho e fonte inativa na consulta e parada em 11 linhas; a conferência no `decision` usa o `FieldResolver` completo nos até 10 candidatos; a tela do Scanner não muda (Q1)
- Se a versão do bot mudar entre a leitura prévia e a transação, o ciclo não compra nada novo, só avalia as posições abertas, e registra `SELECTION_CHANGED` (Q2)
- Coluna nova `active_since` gravada em toda passagem para `ACTIVE`; `selected_count` com índice parcial no registro de ciclo; gauge com tempo esgotado de 5 s que mantém o último valor em falha (Q3)
- Filtro de servlet que conta os bytes lidos nas duas rotas e recusa com 413 acima de 16 KB, inclusive corpo `chunked`; o maior rascunho válido fica abaixo de 4 KB (Q4)
- Portão (b): `u5` rodado no commit anterior à U1 e no SHA da U1, na mesma classe de runner, com SHA, runner e semente no relatório; se só (b) falhar duas vezes, o fundador decide (Q5)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
