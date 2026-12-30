# Perguntas do planejamento da entrega

As respostas aplicam a opção recomendada, por instrução permanente do fundador para as perguntas comuns das etapas. O plano inteiro vai à aprovação dele no fim da etapa. Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda.

## Q1. Em que ordem construir?

A. (Recomendado) O esqueleto primeiro e, entre as partes já liberadas pelas dependências, a de maior nota WSJF (valor, urgência e redução de risco divididos pelo tamanho): U1, U2, U3, U4, U5, U6, U7.
B. A trava da conta antes dos textos: U1, U2, U4, U5, U3, U6, U7.
C. A tela Usuários o mais cedo possível: U1, U2, U3, U4, U6, U5, U7.
X. Other (please specify)

[Answer]: A

## Q2. Qual o tamanho de cada Bolt?

A. (Recomendado) Uma Unit por Bolt.
B. A U4 e a U5 num Bolt só.
X. Other (please specify)

[Answer]: A

## Q3. Os Bolts andam juntos ou em fila?

A. (Recomendado) Em fila: os commits entram direto em `main`, e cada ponto de controle pede a CI verde de um commit.
B. U2 e U4 em paralelo depois da U1.
X. Other (please specify)

[Answer]: A

## Q4. Quando o texto da política vai para o advogado?

A. (Recomendado) O rascunho sai junto com este plano; a U3 aplica a versão aprovada.
B. Só na U3.
X. Other (please specify)

[Answer]: A

## Q5. O que mais preocupa e deve ser provado cedo?

A. (Recomendado) O CPF legível em algum lugar, a conta sem cadastro e os specs atuais quebrados pelo cadastro obrigatório: os três ficam no primeiro Bolt.
B. O saque preso por uma trava nova, no primeiro Bolt.
X. Other (please specify)

[Answer]: A

O saque é provado no B4, quando a primeira trava entra.

## Análise de ambiguidades

As respostas não se contradizem, e a ordem respeita o grafo aprovado.
