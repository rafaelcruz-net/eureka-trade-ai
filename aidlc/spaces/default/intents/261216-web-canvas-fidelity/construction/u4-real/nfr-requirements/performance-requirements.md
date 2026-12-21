# Requisitos de desempenho da U4 (u4-real)

Entradas:
- `construction/u4-real/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`;
- `inception/requirements-analysis/requirements.md` (NFR4, NFR8);
- `inception/contract-design/contract-summary.md` (sem contrato novo);
- as práticas de desempenho do `team.md` ("uma mudança só de visual nos apps web, mesmo nas telas do REAL, não aciona o portão");
- as respostas de `nfr-requirements-questions.md`.

A U4 não muda nenhuma rota do servidor. Por isso não há cenário de carga novo nem portão de carga próprio desta Unit.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.6 | Em 360 px, nenhuma das cinco telas do REAL (`/real`, `/real/ativacao`, `/real/deposito-saque`, `/real/modo`, `/real/ordens`) rola para o lado nos dois temas. A tabela das ordens e a das condicionais rolam na própria região (`TableScroll`). Abaixo de 768 px, as ordens aparecem em cartões | spec `u3-real-csp` (rolagem lateral, cartões em 360 px e tabela em 1280 px) e run completo do `captures` |
| NFR4.7 | A partir de 1280 px, cada tela segue a sua prancheta. Abaixo disso, os mesmos cartões se empilham e os blocos do saque continuam em duas colunas | run completo do `captures` no fim do intent, com a tabela de comparação por tela |
| NFR8.28 | Cada tela faz as mesmas leituras de hoje, sem nenhuma nova: a visão geral lê a liberação, a carteira e o P&L REAL; a tela de saque lê a carteira, mais a sonda de termos e o P&L só durante a venda total; as ordens fazem uma leitura ao abrir; as condicionais são lidas só ao abrir a aba. Nenhuma rota pesada entra, e o portão do `load-test` não é acionado pela U4. Os portões que o `team.md` já exige para a publicação continuam valendo: `charts` e `u5` no SHA final | testes Jest das telas que contam as chamadas da API simulada (os de hoje continuam); `check:api` sem diferença |

## Assumptions & Open Questions

None.
