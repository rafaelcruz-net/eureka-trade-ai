# Requisitos de desempenho da U1 (u1-base)

Entradas: `construction/u1-base/functional-design/functional-spec.md` e `frontend-components.md`; `inception/requirements-analysis/requirements.md`; as práticas de desempenho do `team.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | Em 360 px a página não rola para o lado em nenhuma tela; tabela larga rola na própria região | specs de 320 e 360 px de hoje; run do `captures` em 360 px |
| NFR4.2 | A partir de 1280 px, a moldura e a entrada seguem as pranchetas; abaixo disso, o menu vira painel lateral, como hoje | run do `captures` em 1280 e 360 px |
| NFR9.2 | O total dos arquivos de fonte fica em até 122.880 bytes; o peso 500 é carregado com `swap`, sem esperar a fonte para mostrar o texto | `font-guard.test.ts`; configuração do `next/font/local` |
| NFR7.1 | O run completo do `captures` da U1 (app e admin, dois temas, três motores) cabe no limite de 180 minutos do job; o tempo medido entra no resumo da Unit | tempo do run no Actions |

A U1 não muda código do servidor nem leitura pesada; o portão de carga não se aplica a ela.

## Assumptions & Open Questions

None.
