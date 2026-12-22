# Desenho funcional da U1: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` e a revisão dele (R-01 a R-06).
- Código: `IdempotencyService`, `IdempotentOperation`, `RetentionRule`, `RetentionCatalog`, `GuestCorsPolicy`, `AuthenticationFilter`, `LegalDocumentsRateLimiter`.

## Contexto

O mecanismo comum de idempotência guarda por 24 horas um código (hash) do corpo do pedido. Aqui o corpo é só o e-mail, e quem já conhece um e-mail consegue conferir se ele bate com o código. O pedido de convite já não se repete: há um pedido por e-mail e a resposta é sempre a mesma. O mecanismo comum tem um modo que exige a chave e não guarda nada, usado hoje na verificação do login.

## Q1. [Dado pessoal] O que a API guarda da chave de repetição do pedido de convite?

A. Nada: a chave continua obrigatória, mas não é guardada; quem evita a repetição é a regra de um pedido por e-mail. A resposta `409` sai do contrato desta rota, e a pergunta 3 do rascunho para o advogado deixa de existir (Recomendado)
B. Como nas outras rotas: guarda o código do corpo por 24 horas, com o `409` para a mesma chave com outro e-mail; a pergunta ao advogado fica
C. Guarda a chave por 24 horas sem o código do e-mail; a mesma chave com outro e-mail recebe "recebido" e o segundo e-mail se perde
X. Other (please specify)

[Answer]: A

## Q2. [Tema] O AC1.2.4 pede que o app use o tema escolhido no site, mas o navegador não deixa um ler a escolha do outro: o tema fica no armazenamento local, separado por endereço, e o site e o app ficam em endereços diferentes. O que fazer?

A. Cada um guarda a própria escolha: o AC1.2.4 passa a dizer que o site e o app usam o mesmo mecanismo, cada um com a sua escolha, e o app não muda (Recomendado)
B. O link "Entrar" leva o tema no endereço e o app o aplica ao abrir; muda o script do tema do `apps/web`, que tem texto fixo e aprovado
X. Other (please specify)

[Answer]: A

## Q3. [Dado pessoal] A revisão mostrou que o limite de 3 tentativas por hora por e-mail revela quem já pediu: se a pessoa pediu há menos de uma hora, quem testa o e-mail dela é recusado no 3.º envio, e não no 4.º. O que fazer com esse limite?

A. Tirar o limite por e-mail: um pedido por e-mail já evita a repetição, o limite de 5 por minuto por IP continua, e nem o código do e-mail fica na memória (Recomendado)
B. Manter o limite, mas responder "recebido" sem gravar nada quando ele estoura; ninguém percebe a diferença
C. Manter como está e aceitar que dá para descobrir quem pediu na última hora
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Chave de repetição: obrigatória e com formato conferido, mas nunca guardada; um pedido por e-mail evita a repetição; o `409` sai do contrato desta rota [Q1].
- Com a trava desligada, a rota responde `404` antes de olhar o corpo ou os limites, e nada é guardado. Hoje uma rota que não existe responde `401` a quem não tem sessão; o `404` fica porque é o do contrato.
- O limite por e-mail sai; fica um pedido por e-mail e o limite de 5 por minuto por IP. A resposta nunca diz se o e-mail já estava na lista. O NFR4, o AC2.4.1 e o contrato são corrigidos [Q3].
- Endereços IPv6 do mesmo bloco /64 contam como um só, e um alerta avisa quando chegam pedidos novos demais num dia.
- Um e-mail cujo pedido já saiu (90 dias, convite ou apagamento) pode pedir de novo, como pedido novo.
- A linha do pedido entra no catálogo de retenção marcada para a próxima versão dos textos. Até a U2 fixar a versão, ela não aparece na tabela da política que o app mostra.
- A limpeza apaga o pedido que completou 90 dias, em lotes, de hora em hora, para nenhum passar do prazo declarado por mais de uma hora; uma falha é registrada e a próxima execução retoma.
- Página mínima: topo com a marca, o botão de tema, "Entrar" e "Pedir convite"; chamada principal com o formulário, a frase da política e a frase de maiores de 18 anos e risco. Os links das seções, a prévia e o rodapé entram na U4.
- Tema: o site e o app usam o mesmo mecanismo, cada um com a própria escolha; o AC1.2.4 é corrigido e o app não muda [Q2].

- Looks correct
- Request changes

[Answer]: Looks correct
