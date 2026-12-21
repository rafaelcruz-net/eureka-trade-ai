# Perguntas dos Requisitos Não Funcionais da U1 (u1-base)

Contexto: a U1 não muda a API, o banco nem a infraestrutura. Os requisitos não funcionais dela vêm das decisões já tomadas (CSP, admin sem mudança, acessibilidade, larguras, fontes e textos); a pergunta abaixo confirma as metas que viram teste.

## Q1. [Qualidade] Estas são as metas não funcionais da U1?

- CSP sem mudança e sem estilo inline; valores do canvas só por variáveis do tema; nenhuma violação de CSP no spec da fatia, nos dois temas.
- Admin sem mudança visual: kit compartilhado igual nos dois apps; kit do canvas em `src/components/ui/canvas/`; variáveis novas com a mesma linha no tema do admin.
- Contraste de 4,5:1 no texto e 3:1 no anel de foco, nas duas paletas; a borda de campo do kit do app sem exigência de 3:1 (sua decisão).
- Em 360 px nenhuma rolagem lateral; a partir de 1280 px as pranchetas.
- Fontes: sete arquivos locais, até 122.880 bytes, o peso 500 com `swap`.
- O run completo do `captures` da U1 dentro de 180 minutos, com o tempo medido no resumo.

A. Sim, são essas
B. Não: ajustar alguma meta
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: as metas não funcionais da U1 são as listadas: CSP sem mudança e sem estilo inline; admin sem mudança visual; contraste de 4,5:1 no texto e 3:1 no foco, com a borda de campo do app sem 3:1; 360 px sem rolagem lateral; fontes locais até 122.880 bytes com o peso 500; run completo do `captures` dentro de 180 minutos.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
