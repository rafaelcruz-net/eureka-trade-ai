# Desenho funcional da U5: perguntas

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C2, C4) e as telas aprovadas em `mockups.md` e `interaction-spec.md`.

Código lido no `apps/web`: sessão, novo aceite, moldura, menu, canal ao vivo, aviso de assinatura, formulário do cadastro e as telas Bots, Bot, Depósito e saque, Ordens e Conta. Na API: a lista de rotas liberadas e os códigos de recusa da U4.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. Ele pode mudar qualquer uma ao revisar o plano de código desta parte.

## Q1. [Endereço] Qual é o endereço da página que mostra as telas 8 e 9?

A. `/cadastro`, uma página só; a U7 acrescenta nela a tela 10 (Recomendado)
B. Um endereço para cada tela
X. Other (please specify)

[Answer]: A

## Q2. [Motivo da compra recusada] Onde a pessoa lê por que um bot dela não comprou?

Hoje nenhuma tela mostra o motivo de uma ordem REAL que falhou nem de uma recusa do simulado.

A. Na página do cadastro: "Seus bots não compram mais." Nada muda na lista de ordens (Recomendado)
B. Também em cada ordem, com uma coluna nova que não está na prancheta 21
X. Other (please specify)

[Answer]: A

## Q3. [Situação sem resposta] O que o app mostra quando não consegue ler a situação da conta?

A. As telas de hoje, com um aviso que tem "Sacar" e "Tentar de novo". A API continua recusando o que não pode (Recomendado)
B. Só uma tela de erro
X. Other (please specify)

[Answer]: A

## Q4. [Venda para assinar] Como a pessoa fica sabendo de uma venda para assinar, se o canal ao vivo está fechado para ela?

O prazo para assinar é de 8 segundos.

A. O app pergunta à API a cada 2 segundos, só para quem assina cada ordem e com a aba à vista (Recomendado)
B. Só ao abrir ou trocar de tela; quase toda venda venceria antes de ser vista
C. Abrir o canal ao vivo só para as vendas, o que muda a API
X. Other (please specify)

[Answer]: A

## Q5. [Depois de completar] Para onde a pessoa vai quando o cadastro é aceito?

A. Para o painel (Recomendado)
B. Para o endereço que ela tentou abrir
X. Other (please specify)

[Answer]: A

## Q6. [Carteira no topo] O que o topo mostra no lugar da carteira, já que os dados da conta estão fechados?

A. O começo e o fim da carteira principal, lidos da carteira do bot. Quem não tem carteira do bot vê só "Carteira", como hoje numa falha (Recomendado)
B. Liberar a leitura dos dados da conta na API
X. Other (please specify)

[Answer]: A

## Q7. [Preencher de novo] O formulário volta preenchido depois de uma recusa?

A. Volta vazio. Os dados recusados saem da memória da tela (Recomendado)
B. Volta com o que foi digitado
X. Other (please specify)

[Answer]: A
