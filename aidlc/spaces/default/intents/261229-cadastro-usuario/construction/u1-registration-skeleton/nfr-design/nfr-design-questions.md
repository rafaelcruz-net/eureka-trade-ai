# Desenho dos requisitos não funcionais da U1: perguntas

Fontes: os seis arquivos de `nfr-requirements/` e a revisão deles, `functional-spec.md`, `rules.md`, `contract-summary.md`, `components.md` e o código da API.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Entrada da conferência] Quem aplica limite, tamanho e trava?

A. Um filtro próprio da rota, antes da autenticação, como o do pedido de convite (Recomendado)
B. O controlador, depois de o corpo já ter sido lido
X. Other (please specify)

[Answer]: A

## Q2. [Guarda das chaves em memória] Como as chaves ficam no processo?

A. Uma peça só recebe cada chave na subida, e o texto dela nunca aparece em erro, log ou tela de gestão (Recomendado)
B. Cada peça lê a chave da configuração quando precisa
X. Other (please specify)

[Answer]: A

## Q3. [Cifra dentro da transação] Quando cifrar?

A. Antes de gravar, dentro da mesma transação: custa menos de 5 ms e o identificador da conta já existe (Recomendado)
B. Antes de abrir a transação, com um identificador reservado
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. Nenhuma resposta ficou vaga.
