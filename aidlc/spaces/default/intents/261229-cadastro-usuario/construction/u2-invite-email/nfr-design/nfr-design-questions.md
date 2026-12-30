# Desenho dos requisitos não funcionais da U2: perguntas

Fontes: os arquivos de `nfr-requirements/` e a revisão deles, `functional-spec.md`, `rules.md`, `contract-summary.md` e o código da API e do admin.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Repetição da emissão] De onde vêm a situação e o e-mail numa resposta repetida?

A. O convite é lido de novo pelo identificador da resposta guardada (Recomendado)
B. A resposta guardada passa a levar o e-mail cifrado
X. Other (please specify)

[Answer]: A

## Q2. [Tentar de novo na tela] Se a emissão direta ficar sem resposta, o que a tela reenvia?

A. Exatamente o mesmo pedido, como o diálogo da lista de espera já faz; se o convite já existia, a tela diz que o link se perdeu e manda revogar e emitir outro (Recomendado)
B. Um pedido com a validade recalculada, como hoje, que a API recusa como conflito
X. Other (please specify)

[Answer]: A

## Q3. [Regra de alerta] Onde fica a regra local?

A. No arquivo de alertas da lista de espera, que a CI já confere (Recomendado)
B. Num arquivo novo, com uma mudança no `ci.yml` para o responsável aplicar
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q2 corrige um defeito de hoje: a validade recalculada muda o corpo, e a segunda tentativa vira conflito.
