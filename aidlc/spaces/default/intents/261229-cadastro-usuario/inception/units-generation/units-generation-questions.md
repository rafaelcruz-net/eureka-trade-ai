# Perguntas da divisão em partes

As respostas aplicam a opção recomendada, por instrução permanente do fundador para as perguntas comuns das etapas. A divisão inteira vai à aprovação dele no fim da etapa.

## Q1. Como dividir o trabalho?

A. (Recomendado) Sete partes por capacidade: esqueleto; e-mail no convite; textos e preparação para ligar; situação da conta; telas só de saída; ver e corrigir o cadastro; bloqueio.
B. Por aplicação: API, app do convidado, admin e infraestrutura.
C. Nove partes menores, com "meus dados", "usuários" e infraestrutura separados.
X. Other (please specify)

[Answer]: A

Dividir por aplicação deixaria tudo pronto só no fim. Nove partes passariam por cinco etapas de desenho e código cada, sem ganho claro.

## Q2. O que pode andar ao mesmo tempo?

A. (Recomendado) Só dependências reais de código ou de teste viram dependência.
B. Uma fila única.
X. Other (please specify)

[Answer]: A

## Q3. Qual o tipo de cada parte?

A. (Recomendado) U1, U2, U4, U6 e U7 `service`; U3 `packaging`; U5 `ui`.
B. Todas `service`.
X. Other (please specify)

[Answer]: A

## Q4. Como as partes se integram e são publicadas?

A. (Recomendado) Interfaces Java públicas, OpenAPI e a mesma transação onde o desenho pede; publicação única do repositório, sem implantação por parte.
B. Implantação separada por parte.
X. Other (please specify)

[Answer]: A

## Q5. Quem apaga na exclusão o que cada parte passa a guardar?

A. (Recomendado) A própria parte que cria o dado.
B. Uma parte de privacidade no fim.
X. Other (please specify)

[Answer]: A

Assim nenhum commit de `main` guarda dado pessoal fora do alcance da exclusão, como a prática pede.

## Análise de ambiguidades

Sem contradição entre as respostas. O R-05 das histórias (prazo e exclusão dos motivos) precisa ser decidido no desenho da U3, porque o texto da v6 depende dele; a U6 e a U7 o aplicam e fazem a limpeza, se o prazo for fixo.
