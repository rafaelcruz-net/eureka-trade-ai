# Requisitos de segurança — U3 `u3-web-real-screens`

Base:

- `inception/requirements-analysis/requirements.md` (NFR2, NFR3, NFR4, NFR5, NFR10);
- `construction/u3-web-real-screens/functional-design/rules.md` (BR3.1 a BR3.4, BR3.10 a BR3.13);
- `nfr-requirements-questions.md` (Q1);
- `aidlc/spaces/default/memory/project.md`:
  - Forbidden: "NEVER afrouxar a CSP do `apps/web`…" e "NEVER somar os modos PAPER e REAL…";
  - Mandated: saque sempre disponível; REAL e PAPER separados;
- `aidlc/spaces/default/memory/team.md`: "Lista fechada de dependências" e Code Style ("Valores do REAL em inteiros", "Componentes copiados sem texto próprio").

Os requisitos de segurança da U1 e da U2 continuam valendo. A tabela abaixo traz só o que a U3 acrescenta.

## Ameaças consideradas

| Ameaça | Onde | Controle |
|---|---|---|
| Troca de visual que esconde ou desabilita o saque com o kill switch | W15, W18 | saque continua visível e habilitado (BR3.4); os testes de hoje do saque e o `real-ops` |
| Valor em SOL formatado fora do `money.ts` por um componente novo | telas do REAL | os componentes de `src/components/ui` recebem texto já formatado; `real-lint` e revisão |
| Diálogo de dinheiro com passo a menos, valor ou destino escondido | diálogos do REAL | texto, botões e passos de hoje (BR3.2); testes de hoje e os `real-*` |
| Estado do REAL comunicado só por cor | avisos e estados das ordens | ícone e texto em todo aviso e em todo `Badge` |
| A saída do `legacy.css` tira um estilo de foco | todas as telas | camada base com o contorno de `:focus-visible` da U1; testes e specs de teclado |
| `<style>` da trava de rolagem sem nonce nos diálogos do REAL | diálogos do REAL | `NonceProvider` da U1; o spec novo confere o nonce no diálogo de valor |

## Requisitos

| ID | Requisito | Verificação |
|---|---|---|
| NFR3.11 | Nenhuma tela do REAL usa `style`, `dangerouslySetInnerHTML` ou `<style>` sem nonce; nenhuma violação de CSP em W15 a W20 e em `/`, `/scanner`, `/bots` e `/conta` | ESLint; spec novo `e2e/u3-real-csp` |
| NFR3.12 | A CSP do `apps/web` não muda | teste Jest de hoje do `buildCsp` |
| NFR4.11 | Nenhum pacote de produção novo (Q1); se precisar de um, a geração de código para e pede a decisão registrada do responsável | `real-lint.test.ts`, que compara os nomes exatos das `dependencies`; as versões do `package.json` são conferidas na revisão do código da Unit |
| NFR10.5 | Os valores do REAL continuam formatados só por `features/real/money.ts`, o saque continua visível e habilitado com o kill switch, e PAPER e REAL nunca são somados | testes de hoje do REAL e do saque; `real-lint`; `real-ops` e `zz-paper-real-unico` |
| NFR5.3 | Todo aviso e todo estado do REAL tem ícone e texto, nunca só cor; o foco do teclado aparece em todo elemento interativo depois da saída do `legacy.css` | testes Jest dos avisos e do `OrderStateBadge`; specs de teclado de hoje |
| NFR2.3 | O código reescrito da U3 conta no piso de 80% de linhas do Jest, sem exclusão nova | `jest --coverage` no job `frontend` |
| NFR10.6 | TypeScript `strict`, ESLint, Prettier e `check:api` do `apps/web` verdes | CI (`frontend`, `contract`) |
