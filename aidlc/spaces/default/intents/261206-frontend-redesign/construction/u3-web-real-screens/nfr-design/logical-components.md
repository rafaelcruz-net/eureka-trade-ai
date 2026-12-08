# Componentes lógicos — U3 `u3-web-real-screens`

Base: `security-design.md`, `performance-design.md`, `inception/domain-design/components.md` e `construction/u3-web-real-screens/functional-design/frontend-components.md`.

A Unit roda inteira no contêiner `web` (Next.js) e no navegador. Não há serviço, fila nem banco novos, e nenhuma chamada à API muda.

| Componente lógico | Onde roda | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| Telas do REAL (W15 a W20) | navegador | tela | uma tela do REAL; o saque precisa continuar disponível | testes de hoje do REAL; specs `real-*`; spec novo |
| Diálogos de dinheiro | navegador | diálogo | ação com dinheiro sem confirmação clara | testes de hoje; `real-*`; nonce conferido no spec novo |
| `globals.css` sem `legacy.css` | build do `web` | build | todas as telas, inclusive as da U1 e da U2, perdem um estilo por elemento | teste de guarda; spec novo nas telas `/`, `/scanner`, `/bots` e `/conta`; specs de largura de hoje |
| Teste de guarda do CSS | Jest (CI) | build | CSS escrito à mão volta sem aviso | falha a CI |
| Spec `e2e/u3-real-csp` | Playwright (`verify.sh`) | execução do spec | nenhum dado de negócio muda | só leitura; não confirma ações |

## Recursos compartilhados

- **`globals.css`:** é a entrada de estilo de todas as telas do `apps/web`.
- **Conta do smoke:** o spec novo só lê dela, depois dos `real-*`.

## Fronteira com as outras Units

- **U1 e U2:** as telas delas recebem a troca das classes antigas que ainda usavam.
- **U4:** não depende da U3.
