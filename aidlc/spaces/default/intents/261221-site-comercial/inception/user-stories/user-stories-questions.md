# Histórias de usuário: plano e perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`) e a revisão dele (`requirements-analysis/reviews/review-01.md`, pontos R-01 a R-05 aceitos como risco na aprovação).
- `team-practices.md` (estágio `practices-discovery/`).

## Plano

- **Personas**: quem é o usuário de cada parte (pergunta Q1).
- **Formato**: "Como [persona], quero [objetivo], para [benefício]", seguindo INVEST, com 3 a 6 critérios de aceite em Dado/Quando/Então, cada um com ID `ACx.y.z`.
- **Prioridade**: MoSCoW por história, herdada das partes do escopo (P1, P2, P3 e P5 Must; P4 e P6 Should); o plano de entrega decide o corte final.
- **Divisão**: pergunta Q2.
- **Pontos da revisão dos requisitos**: perguntas Q3 e Q4.

## Q1. [Produto] Quais personas as histórias usam?

A. Duas personas: o Visitante (chega por um link ou por busca, quer entender o produto e pedir convite; inclui quem usa só o teclado ou um leitor de tela) e o Fundador (trata a lista de espera no admin e cuida da publicação). Quem abusa da rota pública aparece só nos critérios de aceite, como anti-persona (Recomendado)
B. Três personas: separar o Visitante em "trader de memecoin ativo" e "curioso", com histórias próprias para cada um
C. Só as duas personas, sem anti-persona nos critérios
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Como as histórias são divididas?

A. Por área, seguindo os grupos de requisitos (página, pedido de convite, guarda do pedido, lista de espera, contagem de visitas, política, infraestrutura, textos prontos). A infraestrutura e os textos prontos viram histórias do Fundador, e os requisitos não funcionais entram como critérios de aceite das histórias que eles afetam (Recomendado)
B. Pela jornada: do Visitante (descobrir, entender, pedir) e do Fundador (ver, emitir, apagar, publicar)
C. Por área, mas a infraestrutura e os textos prontos ficam fora das histórias e passam para o desenho da infraestrutura e a geração de código
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] A rota do pedido de convite fica travada até a política ser aprovada?

A revisão apontou (R-01) que a API com a rota nova pode ir à mainnet antes da política vigente ter a finalidade "pedido de convite", e que qualquer cliente HTTP chama a rota direto, sem passar pelo site.

A. Sim: uma configuração da API, desligada por padrão, liga a rota do pedido de convite. Desligada, a rota responde como rota inexistente e não guarda nada; o Fundador liga a configuração numa implantação própria, só depois da aprovação do advogado. A contagem de visitas não guarda dado pessoal e fica fora da trava (Recomendado)
B. Sim, e a mesma configuração trava também a contagem de visitas
C. Não: o risco fica aceito, e a API com as rotas novas só é publicada perto da publicação do site
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Como fechar os outros pontos da revisão (R-02 a R-05)?

A. Resolver nos critérios de aceite, com estes valores:
- e-mail válido: um `@` só, texto antes e depois dele, domínio com ponto, sem espaço nem caractere de controle, até 254 caracteres; a mesma regra no site e na API;
- só o pedido novo conta no total diário; uma conversão acima de 100% aparece com o valor real e a nota de que o número é indicativo;
- as datas da tabela usam o fuso do navegador, como o resto do admin;
- a limpeza roda pelo menos uma vez por dia, e "Apagado em" diz "até" aquela data;
- o contador por e-mail fica só na memória da API, com o e-mail em hash e validade de 1 hora;
- a lista e o resumo têm estados de carregamento e de erro em texto, com "Tentar de novo";
- o diálogo de convite mostra o e-mail do pedido com "Copiar e-mail" e avisa que o pedido sai da lista quando o convite é emitido.
(Recomendado)
B. Deixar esses pontos para o desenho funcional
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Personas: o Visitante (inclusive quem usa só o teclado ou um leitor de tela) e o Fundador; quem abusa da rota pública aparece só nos critérios de aceite, como anti-persona [Q1].
- Divisão por área, seguindo os grupos de requisitos; a infraestrutura e os textos prontos são histórias do Fundador, e os requisitos não funcionais entram como critérios de aceite das histórias que afetam [Q2].
- Prioridade MoSCoW herdada das partes do escopo: página, pedido, lista de espera e política Must; contagem de visitas e infraestrutura Should.
- A rota do pedido de convite fica atrás de uma configuração da API desligada por padrão; desligada, responde como rota inexistente e não guarda nada; o Fundador a liga numa implantação própria depois da aprovação do advogado; a contagem de visitas fica fora da trava [Q3].
- E-mail válido: um `@` só, texto antes e depois, domínio com ponto, sem espaço nem caractere de controle, até 254 caracteres, a mesma regra no site e na API [Q4].
- Só o pedido novo conta no total diário; conversão acima de 100% aparece com o valor real e a nota de número indicativo; as datas da tabela usam o fuso do navegador [Q4].
- A limpeza roda pelo menos uma vez por dia e "Apagado em" diz "até"; o contador por e-mail fica só na memória da API, com o e-mail em hash e validade de 1 hora [Q4].
- A lista e o resumo têm estados de carregamento e de erro com "Tentar de novo"; o diálogo de convite mostra o e-mail do pedido com "Copiar e-mail" e avisa que o pedido sai da lista ao emitir [Q4].

- Looks correct
- Request changes

[Answer]: Looks correct
