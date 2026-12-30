# Perguntas do desenho do domínio

As respostas aplicam a opção recomendada, por instrução permanente do fundador para as perguntas comuns das etapas. Nenhuma muda uma decisão que ele já tomou.

## Q1. Onde moram os dados do cadastro?

A. (Recomendado) Num bloco próprio dentro do módulo `identity`, com tabela própria.
B. Em colunas novas da conta (`app_user`).
C. Num módulo novo, fora do `identity`.
X. Other (please specify)

[Answer]: A

## Q2. Quem diz se uma conta pode comprar?

A. (Recomendado) Um bloco só, "situação da conta", consultado por todos.
B. Cada módulo calcula por si, lendo o bloqueio e o cadastro.
X. Other (please specify)

[Answer]: A

## Q3. Como o bloqueio para as compras sem parar as saídas?

A. (Recomendado) Os bots continuam rodando, e a barreira obrigatória de ordens recusa toda compra.
B. Pausar todos os bots da conta.
X. Other (please specify)

[Answer]: A

Pausar interromperia o stop e o alvo do simulado, que só são avaliados dentro do ciclo do bot. Isso contraria FR7.3.

## Q4. Quem coordena o desbloqueio, que também pausa os bots?

A. (Recomendado) A administração, numa transação só.
B. O `identity`, chamando os bots.
C. Um evento que os bots escutam depois.
X. Other (please specify)

[Answer]: A

## Q5. Como o CPF mascarado chega à tela?

A. (Recomendado) O sistema decifra na leitura e devolve só o texto mascarado.
B. Guardar também o CPF mascarado em texto claro.
X. Other (please specify)

[Answer]: A

Seis dígitos em claro deixariam só mil combinações para adivinhar o resto.

## Q6. A trava do cadastro e a do bloqueio são uma ou duas?

A. (Recomendado) Uma trava, com uma lista de rotas por situação.
B. Duas travas em sequência.
X. Other (please specify)

[Answer]: A

## Análise de ambiguidades

As respostas não se contradizem. Os pontos R-03 a R-07 das histórias continuam para o desenho da parte que cada um afeta; nenhum muda as fronteiras escolhidas aqui.
