# RAID Log: fidelidade do app web ao canvas

Origem: `ideation/intent-capture/intent-statement.md` e `feasibility-questions.md`.

## Riscos

| ID | Risco | Impacto | Probabilidade | Mitigação |
|---|---|---|---|---|
| R-01 | Tirar as regras de base do `globals.css` muda todas as telas ao mesmo tempo e deixa alguma sem margem ou destaque | Alto | Alta | A parte que tira as regras revê todas as telas; cada parte fecha com a comparação lado a lado (C-03, C-12) |
| R-02 | Uma mudança no kit compartilhado muda o admin, que já está certo | Alto | Média | Só mudar o kit onde o admin fica igual; variante do app nos demais casos; `captures` do admin no run final (C-04) |
| R-03 | O app volta a ficar diferente do canvas porque a comparação não acontece | Alto | Média | A comparação faz parte do fechamento de cada parte, não do fim (C-12) |
| R-04 | Um texto do canvas muda um spec e um caso se perde | Médio | Média | Contagem de casos contra o commit de partida em cada parte (C-11) |
| R-05 | Um run do `captures` passa do limite de 180 min | Médio | Baixa | Run só das telas da parte (C-12) |
| R-06 | A prancheta pede algo que a CSP não permite (estilo inline) | Baixo | Baixa | Classes e variáveis do tema; lista de desvios do fundador (C-05) |

## Premissas

| ID | Premissa |
|---|---|
| A-01 | Cada prancheta `.dc.html` traz os valores do visual (fontes, tamanhos, pesos, cores, raios, sombras, espaçamentos) que podem ser lidos e levados ao arquivo de tema e às classes |
| A-02 | A paleta escura do canvas vale para as telas que não têm prancheta escura separada |

## Problemas

| ID | Problema |
|---|---|
| I-01 | As regras de base do `globals.css` do app sublinham os links que parecem botões e dão margem e peso que as pranchetas não têm (causa 3 da declaração do intent) |
| I-02 | Não existe peso 500 da Plus Jakarta Sans nos arquivos do app (400, 600, 700); onde a prancheta pede 500 em texto, o navegador usa outro peso |

## Dependências

| ID | Dependência | Dono |
|---|---|---|
| D-01 | Rodar o `captures` só com as telas de uma parte exige um filtro no run; se o `captures.yml` precisar mudar, a mudança é do fundador (C-17) | Fundador |
| D-02 | Os runs do `captures` usam minutos do Actions do fundador (C-16) | Fundador |
| D-03 | A referência de casos do `verify.sh` é medida no commit de partida deste intent | Construção |
