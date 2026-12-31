# Requisitos de desempenho: U5 `u5-exits-only-screens`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1, F5, F6 e F7, `frontend-components.md`, `contract-summary.md` C2 e C4, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Leitura da situação | uma por sessão aberta no navegador, mais as que F2, F3, F8 e F9 pedem; várias recusas ao mesmo tempo geram uma leitura só | teste conta as chamadas |
| NFR7.2 | Espera pela situação | no máximo 3 segundos, sem repetir sozinha; depois a tela abre | teste com relógio de mentira |
| NFR7.3 | Carteira do bot no modo só saídas | uma leitura partilhada por menu, topo, aviso e lista | teste conta as chamadas |
| NFR7.4 | Procura de vendas | uma a cada 2 segundos, nunca duas ao mesmo tempo, tempo limite de 2 segundos, sem repetir sozinha. Só no modo só saídas, com a aba à vista, para quem assina cada ordem ou quando o modo não pôde ser lido; nenhuma sem carteira do bot | teste com relógio de mentira |
| NFR7.5 | Bot encerrando e saída cancelando | uma leitura a cada 3 segundos, por no máximo 2 minutos | teste com relógio de mentira |
| NFR7.6 | Modo completo | além da leitura da situação, as mesmas chamadas de hoje em cada tela | testes de hoje das telas |

## Carga

Não há cenário novo [Q1]. A lista de ordens à espera tem no máximo 50 itens e já é lida hoje. O `charts` e o `real` do commit final do intent continuam valendo.
