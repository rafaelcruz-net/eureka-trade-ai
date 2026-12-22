# Requisitos não funcionais da U1: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `functional-spec.md`, `rules.md` e `reviews/review-02.md` da U1; `requirements.md` (NFR1 a NFR11); `contract-summary.md`; `raid-log.md` R-01; `team.md` ("Site estático com CSP por hash": um gerador fora do Next.js entra com decisão registrada do responsável).
- Pacotes conferidos no registro npm em 2026-12-22: `vite` 8.4.5, `astro` 7.5.3, `next` 16.5.3 (o app usa 15.5.28).

## Q1. [Gerador] Que ferramenta gera o site estático?

A. Vite com React, com a página gerada em HTML no build: nenhum script inline além do script do tema, os componentes seguem o padrão do app, e entram pacotes novos só de desenvolvimento (Recomendado)
B. Next.js com exportação estática, como o app: nenhum gerador novo, mas ele põe vários scripts inline que mudam a cada build, e a CSP muda a cada publicação
C. Astro: pouco JavaScript na página, mas é uma ferramenta nova, com 52 dependências diretas, e outro formato de componente
X. Other (please specify)

[Answer]: A

## Assumptions & Open Questions

None.

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Gerador: Vite com React; o HTML sai pronto do build, o único script inline é o do tema, e a CSP leva só o hash dele [Q1].
- Peso da página: até 100 KB de JavaScript e 20 KB de CSS, comprimidos, e as fontes copiadas do app (até 120 KB); o build falha acima disso.
- Rota do pedido: 95% das respostas em até 1 segundo com 20 usuários simultâneos, sem erro 5xx, no cenário de carga.
- Disponibilidade: a rota acompanha a da API, com meta de 99,5% das chamadas sem 5xx em 30 dias; se a API cair, a página continua aberta e o formulário mostra a mensagem de falha.
- Alertas: mais de 100 recusas por limite em 1 hora, mais de 100 pedidos novos num dia (contados pelo total do dia, sem os repetidos) e mais de 3 horas sem uma limpeza com sucesso.
- Limpeza: roda no processo da API, em lotes de 500; o prazo aceita de 1 a 90 dias, nunca mais.
- Um pedido que completou 90 dias e ainda não foi apagado conta como inexistente: um novo pedido do mesmo e-mail toma o lugar dele, com data nova, e a lista não o mostra.
- O navegador manda o e-mail já sem espaços e em minúsculas; a API recusa a rota escrita de outro jeito (por exemplo, com barras repetidas), para ninguém escapar do limite.
- Se o script do site não carregar, a página mostra um aviso depois de 10 segundos, só com CSS, e o botão de tema fica desativado até o script carregar.

- Looks correct
- Request changes

[Answer]: Looks correct
