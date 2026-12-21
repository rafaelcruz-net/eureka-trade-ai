# Perguntas do Design Funcional da U2 (u2-painel-scanner)

Contexto: as pranchetas Main e PainelEscuro (painel) e Scanner e ScannerEscuro (scanner) foram comparadas com as telas de hoje. As pranchetas escuras só trocam a paleta. Pela prática "A prancheta vale", cada tela é refeita a partir da prancheta; as perguntas abaixo tratam do que a prancheta pede e o app não tem dado para mostrar, ou do que existe hoje e a prancheta não desenha.

## Q1. [Produto] O que mostra o número grande (40 px) dos dois cartões do painel?

A prancheta mostra o saldo ("US$ 10.482,16" e "2,450000 SOL"), com "P&L do período" e a contagem de bots ativos abaixo. Hoje o painel mostra o P&L total desde o início de cada modo, e o app não lê saldo.

A. O P&L total desde o início de cada modo no número grande, com o visual da prancheta e a contagem de bots ativos, sem mudar a API (Recomendado)
B. O saldo de cada modo (exige conferir ou criar uma leitura de saldo PAPER na API)
X. Other (please specify)

[Answer]: B

## Q2. [Produto] A tabela "Seus bots" da prancheta substitui a lista de hoje?

A prancheta mostra uma tabela com os bots dos dois modos (Nome, Modo, Estado, P&L, Última ordem), sem o botão "Pausar", sem a contagem "Ativos: N de 3" e sem a linha "Última operação". A coluna P&L viria da resposta do P&L por modo que o painel já carrega.

A. Segue a prancheta: tabela dos dois modos, P&L por bot da resposta que o painel já carrega, sem "Pausar" no painel (a pausa continua no detalhe do bot) (Recomendado)
B. Segue a prancheta, mas mantém "Pausar" numa coluna de ações (desvio registrado)
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O scanner tem funções que a prancheta não desenha. O que fica?

A prancheta não desenha "Mais filtros", a paginação, "Exibindo x–y de z", os avisos de fonte com falha e de tokens excluídos, nem o bloco de avaliação do detalhe (validação, score, fatores e o campo Risco). E desenha duas coisas que a API não tem: o intervalo "5m" no gráfico do detalhe e a ordenação por "Variação 24h".

A. Visual da prancheta em tudo que ela desenha; as funções de hoje que ela não desenha ficam, no visual do canvas; "5m" e "Variação 24h" ficam de fora; cada caso entra na lista de desvios (Recomendado)
B. Tira as funções que a prancheta não desenha
X. Other (please specify)

[Answer]: B

## Q4. [Design] Como a coluna "Última ordem" mostra a hora?

A prancheta mostra tempo relativo ("há 4 min", "ontem"); a história US2.2 pede data e hora no fuso do usuário.

A. Tempo relativo como na prancheta, com a data e a hora completas no elemento `<time>` (leitor de tela e dica ao passar o mouse) (Recomendado)
B. Data e hora no fuso do usuário, como na história
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Qual saldo PAPER aparece no cartão "Simulado · PAPER"? (seguimento de Q1)

A API já tem o saldo da carteira do bot REAL; para o PAPER não há saldo da conta, só o capital virtual de cada bot.

A. Patrimônio PAPER: caixa virtual dos bots PAPER mais as posições marcadas a mercado, numa leitura nova da API (módulo `pnl`), só PAPER, "desconhecido" quando falta preço; testes antes do código (núcleo financeiro) (Recomendado)
B. Soma do capital virtual dos bots PAPER que a API já devolve, sem marcação a mercado
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Confirma tirar do scanner o que a prancheta não desenha, apagando os casos de teste dessas funções? (seguimento de Q3)

Tirar "Mais filtros", a paginação, os avisos de fonte com falha e de tokens excluídos e o bloco de avaliação obriga a apagar casos do spec `u4-discovery` e dos testes Jest dessas partes; a prática da equipe diz que um ajuste nunca apaga caso. Sem a paginação, só a primeira página de tokens fica visível (a busca alcança o resto).

A. Confirma: remove as funções e apaga os casos que as testam, como exceção registrada por decisão do fundador; a queda na contagem de casos do `verify.sh` fica no resumo da Unit
B. Mantém as funções, no visual do canvas, como desvios registrados
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1 e Q5: os dois cartões do painel mostram o saldo no número grande. "Real · carteira do bot" mostra o saldo total da carteira do bot que a API já lê. "Simulado · PAPER" mostra o patrimônio PAPER (caixa virtual dos bots PAPER mais posições marcadas a mercado), numa leitura nova só PAPER no módulo `pnl`, com "desconhecido" quando falta preço e testes antes do código. Os dois saldos nunca são somados. Abaixo do número ficam "P&L do período" e a contagem de bots ativos, como na prancheta.
- Q2: "Seus bots" vira a tabela da prancheta com os bots dos dois modos (Nome, Modo, Estado, P&L, Última ordem) e o botão "Novo bot". O P&L de cada bot vem da resposta do P&L por modo que o painel já carrega. Saem do painel o "Pausar", a contagem "Ativos: N de 3" e a linha "Última operação"; a pausa continua no detalhe do bot. Os testes que leem esses textos mudam junto.
- Q3 e Q6: o scanner segue a prancheta e perde o que ela não desenha: "Mais filtros", paginação, "Exibindo x–y de z", avisos de fonte com falha e de tokens excluídos e o bloco de avaliação do detalhe (validação, score, fatores e Risco). Os casos de teste dessas funções são apagados, como exceção registrada por decisão do fundador, e a queda na contagem do `verify.sh` fica no resumo. "5m" e a ordenação por "Variação 24h" ficam de fora porque a API não os tem.
- Q4: a coluna "Última ordem" mostra tempo relativo ("há 4 min", "ontem"), com a data e a hora completas no elemento `<time>`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
