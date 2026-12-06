# Contract Design — Perguntas

Base: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md`, `inception/domain-design/components.md` e `decisions.md`, `inception/requirements-analysis/requirements.md`.

Este trabalho não muda nenhum contrato externo: os contratos da API (`openapi-guest.yaml`, `openapi-admin.yaml`) e os tipos gerados ficam como estão (C-11). As fronteiras entre as Units são de código dentro do mesmo repositório:

- **U2 e U3 com a U1:** os componentes base, os diálogos base, a moldura e o tema do `apps/web`.
- **U4 com a U1:** a cópia do arquivo de tema e dos componentes.

Há ainda uma fronteira interna crítica: o nonce da CSP, que sai do servidor e chega aos componentes do Radix no navegador. Essa foi a observação principal da revisão do Domain Design.

## Q1. [Arquitetura] Como tratar uma mudança que quebra a interface dos componentes base ou os nomes das variáveis do tema?

A. Os componentes base e o tema pertencem à U1. Uma mudança que quebra a interface entra num único commit, junto com a mudança de todos os usos nos dois apps e com o teste de paridade do tema verde. Acrescentar uma variante ou propriedade opcional é seguro, e quem usa ignora o que não conhece (Recommended)
B. Versionar os componentes base com número de versão e manter as versões antigas por um tempo
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Como o nonce chega aos componentes do Radix que injetam `<style>`?

A. O layout raiz, no servidor, lê o nonce do cabeçalho `x-nonce` e o passa a um componente de cliente (`NonceProvider`). Esse componente registra o nonce uma vez, com o `setNonce` do pacote `get-nonce`, que é o que a trava de rolagem do Radix consulta. O pacote `get-nonce` entra na lista fechada pelo nome exato. O spec da CSP da U1 prova o caminho. No `apps/admin`, cuja CSP aceita estilo inline, o mesmo código roda sem nonce (Recommended)
B. Definir a variável global `__webpack_nonce__` num script inline com o nonce
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
