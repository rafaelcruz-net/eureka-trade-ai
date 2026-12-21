# Perguntas da análise de requisitos — textos legais (`261221-textos-legais`)

Contexto: a leitura do código mostrou que já existe um texto real e completo, a v3 (`apps/api/src/main/resources/terms/v3/`, vigente desde 2026-11-20), com os termos de uso, o aviso de risco, a política de privacidade, dois resumos e a tabela de retenção. Para o lançamento, faltam itens importantes (controlador, lei e foro, idade mínima, limitação de responsabilidade, encerramento de conta, propriedade intelectual, direitos completos do titular, operadores pelo nome), e há trechos que divergem do produto (armazenamento no navegador, apagamento do feedback na anonimização, a faixa fixa "PAPER" nas páginas legais). O texto novo entra como uma versão nova (v4), e publicá-la pede novo aceite a todos os convidados.

## Pergunta 1
Como os textos novos devem nascer?

A) Revisar e completar a v3: manter o que está certo, corrigir as divergências e acrescentar o que falta para o lançamento (v4)
B) Reescrever do zero, usando a v3 só como referência dos fatos do produto
C) Só acrescentar as seções que faltam, sem mexer no texto atual
X. Other (please specify)

[Answer]: A

## Pergunta 2
Quem aparece como controlador dos dados (quem responde pelos dados pessoais)?

A) Uma empresa (pessoa jurídica): os textos trazem razão social, CNPJ e endereço, que você me passa
B) Você como pessoa física, por enquanto: os textos trazem nome e um endereço de contato
C) Deixar campos marcados para preencher antes do lançamento (por exemplo `[RAZÃO SOCIAL]`, `[CNPJ]`), sem publicar até estarem preenchidos
X. Other (please specify)

[Answer]: C

## Pergunta 3
Lei aplicável, foro e idade mínima.

A) Lei brasileira; foro do domicílio do usuário (como o Código de Defesa do Consumidor prevê); idade mínima de 18 anos
B) Lei brasileira; foro da comarca do controlador; idade mínima de 18 anos
C) Lei brasileira; foro do domicílio do usuário; idade mínima de 18 anos e acesso só para residentes no Brasil
X. Other (please specify)

[Answer]: A

## Pergunta 4
Como citar os operadores (empresas que tratam dados por nós)?

A) Pelo nome: AWS (hospedagem, região `us-east-1`, com transferência internacional), CoinGecko (preços), Jupiter (roteamento das trocas no REAL) e os provedores de RPC da Solana, que você confirma quais são
B) Por categoria (hospedagem em nuvem, dados de mercado, roteamento de trocas, acesso à rede Solana), com a lista pelo nome disponível a pedido
X. Other (please specify)

[Answer]: A

## Pergunta 5
A faixa fixa nas páginas `/termos` e `/privacidade` diz "Ambiente de testes PAPER: todas as operações do beta são simuladas e nenhuma usa dinheiro real", o que contradiz as seções do REAL. O que fazer?

A) Tirar a faixa das páginas legais (mudança de código pequena nos dois apps); o texto já explica os dois modos
B) Trocar o texto da faixa por um que vale para os dois modos (por exemplo, "Beta fechado: o PAPER é simulado; o REAL usa dinheiro de verdade")
C) Manter a faixa enquanto o beta for só PAPER e tirar quando o REAL abrir aos convidados
X. Other (please specify)

[Answer]: A

## Pergunta 6
Marca usada nos textos legais: hoje eles dizem "MemeTrade Analytics", e o resto do app diz "MemeTrade".

A) "MemeTrade" em tudo, igual ao app
B) Manter "MemeTrade Analytics" nos textos legais (nome mais formal)
X. Other (please specify)

[Answer]: A

## Pergunta 7
Portabilidade dos dados (um direito do titular na LGPD): hoje os pedidos de titular só têm os tipos acesso, correção, exclusão e outro.

A) Só no texto: a portabilidade é pedida pelo tipo "outro" e atendida com os dados num arquivo legível por máquina; sem mudança no código
B) Criar o tipo "portabilidade" nos pedidos de titular (mudança na API, no banco e nas telas, com testes antes do código)
X. Other (please specify)

[Answer]: A

## Pergunta 8
Revisão jurídica e publicação. Os textos escritos aqui não substituem a revisão de um advogado, e o arquivo da versão registra quem revisou e quando.

A) Escrever a v4 como rascunho (`current=false`, sem data de vigência) para você aprovar e levar ao advogado; a publicação (vigência e novo aceite) fica para um passo seu depois da revisão
B) Escrever a v4 já publicável, com vigência numa data que você escolhe, registrando você como revisor; a revisão por advogado fica por sua conta
C) Escrever a v4 já publicável, com vigência numa data que você escolhe, registrando a revisão da forma genérica da v3 ("Assessoria jurídica do projeto")
X. Other (please specify)

[Answer]: B

## Pergunta 9 (acompanhamento das perguntas 2 e 8)
As respostas 2 (campos a preencher) e 8 (v4 já publicável) se cruzam: um texto com o controlador em aberto não pode entrar em vigor. Como resolver?

A) A v4 sai publicável com os campos marcados e um teste que falha se a versão vigente tiver campo em aberto
B) O fundador passa agora a razão social, o CNPJ e o endereço, e a v4 sai completa
C) A v4 fica como rascunho até os dados existirem
X. Other (please specify)

[Answer]: B

## Pergunta 10 (acompanhamento da pergunta 4)
Quais provedores de RPC da Solana o REAL usa na mainnet?

A) Campo a preencher
B) Helius e QuickNode
C) Por categoria, só para os provedores de RPC
X. Other (please specify)

[Answer]: B

## Pergunta 11 (acompanhamento da pergunta 9: dados do controlador e vigência)
Resposta do fundador, em texto livre (copiada como ele escreveu):

[Answer]: X. Other (please specify) — "1- Cubo Tecnologia, 55.534.251/0001-48, Rua dos Macaxas, 130 / 2- Admin - administrativo@cubotecnologia.com.br / 3- administrativo@cubotecnologia.com.br / 4- coloque uma data futura"
