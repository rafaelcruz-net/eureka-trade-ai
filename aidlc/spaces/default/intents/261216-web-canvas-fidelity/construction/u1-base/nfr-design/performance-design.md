# Design de desempenho da U1 (u1-base)

Entradas: `construction/u1-base/nfr-requirements/performance-requirements.md` (NFR4.1, NFR4.2, NFR7.1, NFR9.2) e `construction/u1-base/functional-design/frontend-components.md`.

- **Larguras (NFR4.1, NFR4.2)**: a moldura e a entrada usam as medidas do canvas a partir de 1280 px (`xl:`); abaixo disso, o painel lateral e as colunas empilhadas de hoje; tabela larga continua dentro do `TableScroll`. Os specs de 320 e 360 px e o run do `captures` em 360 px conferem.
- **Fontes (NFR9.2)**: o peso 500 entra no mesmo `next/font/local` da Plus Jakarta Sans, com `display: 'swap'`; nenhum pedido à rede antes da pintura; a soma dos arquivos fica em cerca de 113 KB, abaixo do teto.
- **Run do captures (NFR7.1)**: o run da U1 é completo (app e admin, dois temas, três motores); o tempo é registrado no resumo da Unit; se passar de 180 minutos, a forma de dividir o run volta ao fundador com o tempo medido. Das Units seguintes em diante, o filtro `CAPTURE_SCREENS` encurta o run.
- **Sem custo novo de servidor**: a U1 não muda a API nem leitura pesada; o portão de carga não se aplica.

## Assumptions & Open Questions

None.
