# Avaliação de Viabilidade: fidelidade do app web ao canvas

Entrada: `ideation/intent-capture/intent-statement.md` (problema, causas do intent anterior e a regra de comparar cada parte com as pranchetas) e as respostas de `feasibility-questions.md`.

## Resumo

O intent é viável tecnicamente: é uma mudança só de visual no `apps/web`, com as ferramentas que o app já usa (Tailwind CSS v4, os componentes copiados de `src/components/ui`, as fontes servidas pelo próprio app e o arquivo de tema com as duas paletas). Não há integração nova, rota, contrato, tabela, migração nem recurso AWS. O risco está no volume (21 pranchetas nos dois temas), na paridade do kit com o admin, nos testes que leem a tela e no tempo da comparação visual.

## Viabilidade técnica

| Item | Avaliação | Base |
|---|---|---|
| Telas | 21 pranchetas do app, cada tela nos dois temas; o escuro segue a prancheta escura (painel e scanner) ou a paleta escura do canvas | Q1 |
| Regras de base do `globals.css` | Saem as regras que mudam o visual (link, margens, listas, negrito, `fieldset`, h2 e h3), como no admin; o foco visível fica. Toda tela que dependia delas passa a receber as classes da prancheta, o que alcança todas as telas de uma vez | Q2; causa 3 da declaração do intent |
| Kit de componentes | Muda nos dois apps onde o admin não muda de visual; onde o app pede outro visual, uma variante própria do app, listada no teste de paridade | Q3 |
| Fontes | As mesmas famílias e arquivos do admin já são carregados no app; a diferença vista vem de pesos, tamanhos e regras de base, não da família. Um peso 500 da Plus Jakarta Sans não existe nos arquivos (400, 600, 700): onde a prancheta pede 500 em texto, decide-se nos requisitos entre usar 600 ou acrescentar o arquivo 500 | Apuração da Q9 da captura |
| CSP | Continua como está: tudo com classes do Tailwind e variáveis do tema, sem estilo inline; sombras e raios do canvas entram como variáveis do tema | Q6; `project.md` (Forbidden, CSP) |
| Testes | Ficam `data-testid`, `id`, papéis e estrutura; textos seguem o canvas com os testes; nenhum caso se perde contra o commit de partida; piso de 80% | Q5; `team.md` (Troca de visual que segue um canvas aprovado) |
| Telas do REAL | Comparadas pelo `captures`, que já as fotografa (W15 a W20) com respostas simuladas | Q7 |

## Riscos principais

1. **Volume e regressão escondida**: tirar as regras de base muda todas as telas ao mesmo tempo; uma tela não revista pode ficar sem margem ou sem destaque. Mitigação: a parte que tira as regras inclui a revisão visual de todas as telas, e cada parte fecha com a comparação lado a lado (Q2, Q4).
2. **Paridade com o admin**: uma mudança no kit compartilhado pode mudar o admin, que já está certo e não pode mudar. Mitigação: só mudar o kit onde o visual do admin fica igual, variante própria no app nos demais casos, e o `captures` do admin no run final (Q3).
3. **Tempo da comparação**: um run completo do `captures` nos dois temas leva de 1,5 a 2 h. Mitigação: run só das telas da parte em cada parte e um run completo no fim (Q4). Rodar só as telas de uma parte depende de o `captures` aceitar um filtro; o `captures.yml` é do fundador (ver o RAID log).
4. **Testes que leem texto**: textos do canvas mudam specs e testes Jest. Mitigação: a regra da Q5, com a contagem de casos contra o commit de partida.

## Conclusão

Viável, sem bloqueio técnico. As decisões de detalhe (lista de telas por parte, valores de sombra, raio, espaçamento e pesos tirados de cada prancheta, filtro do `captures`) ficam para os requisitos e o design.
