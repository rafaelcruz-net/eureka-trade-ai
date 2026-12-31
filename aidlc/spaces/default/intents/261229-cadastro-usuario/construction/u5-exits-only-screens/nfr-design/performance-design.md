# Desenho de desempenho: U5 `u5-exits-only-screens`

Fontes: `performance-requirements.md`, `security-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md`, `frontend-components.md`, `contract-summary.md` C2 e C4 e `nfr-design-questions.md`.

## PD-1. Situação

Uma leitura por sessão aberta, com tempo limite de 3 segundos e sem repetição. As telas de hoje já esperam a sessão; a espera nova entra nesse mesmo estado, sem tela nova de carregamento.

O cliente da API já aceita, por chamada, desligar a repetição. Ele passa a aceitar também um tempo limite por chamada, com os 10 segundos de hoje como padrão. A situação e a procura de vendas usam os dois.

## PD-2. Carteira do bot partilhada

Uma leitura guardada na memória, como a dos dados da conta de hoje, serve ao menu, ao topo, ao aviso e à lista. Cada leitura leva um número de geração, e uma resposta que chega depois de sair ou trocar de conta é jogada fora; o mesmo vale para a venda encontrada. A carteira é esquecida ao sair, quando a situação muda e com "Tentar de novo". A tela Saque faz a própria leitura, como hoje, porque precisa do saldo do momento.

## PD-3. Procura de vendas

- A próxima leitura é marcada só quando a anterior termina, 2 segundos depois; cada uma tem tempo limite de 2 segundos e não se repete sozinha. Sem falha, passam no máximo 4 segundos entre duas respostas, dentro dos 8 do prazo. Depois de uma falha, a próxima começa em 1 segundo. Com a rede ruim, uma venda ainda pode vencer sem ser vista; "Vender tudo e sacar" continua disponível.
- Esconder a aba para a procura; voltar faz uma leitura na hora.
- O detalhe da venda só é pedido quando ela muda, com o mesmo tempo limite de 2 segundos e sem repetição; se falha, a próxima volta tenta de novo.

## PD-4. Acompanhar o fim de uma ação

Encerrar um bot e cancelar uma saída usam o acompanhamento de hoje do REAL: a cada 3 segundos, por até 2 minutos, uma leitura por vez.

## PD-5. Modo completo

Nada muda nas telas de hoje além da leitura da situação. As peças extraídas (cartão Sacar, lista de ordens, confirmação de encerrar) mantêm as mesmas chamadas, e os testes de hoje delas continuam.
