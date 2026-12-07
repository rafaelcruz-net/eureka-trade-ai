# Requisitos de segurança — U2 `u2-web-paper-screens`

Base:

- `inception/requirements-analysis/requirements.md` (NFR3, NFR4, NFR10);
- `construction/u2-web-paper-screens/functional-design/rules.md` (BR2.7, BR2.11, BR2.15);
- `construction/u2-web-paper-screens/nfr-requirements/nfr-requirements-questions.md` (Q1);
- `aidlc/spaces/default/memory/project.md`: Forbidden ("NEVER afrouxar a CSP do `apps/web`…", "NEVER somar os modos PAPER e REAL num total geral…") e Mandated ("ALWAYS manter REAL e PAPER estritamente separados…");
- `aidlc/spaces/default/memory/team.md`: Testing Posture ("Lista fechada de dependências", "Troca de visual nos apps web: o que não muda").

Os requisitos NFR3.1 a NFR3.6, NFR4.1 a NFR4.5 e NFR10.1 da U1 continuam valendo para as telas da U2. A tabela abaixo traz só o que a U2 acrescenta.

## Ameaças consideradas

| Ameaça | Onde | Controle |
|---|---|---|
| Texto vindo da API (nome do bot, motivo, nome de token, texto dos termos) virando HTML ou estilo | W4 a W14 | o React escapa o texto; nenhum `dangerouslySetInnerHTML` (`react/no-danger` em erro); a CSP estrita bloqueia estilo e script sem nonce; o spec `legal-documents` já confere que um script no texto dos termos aparece literalmente |
| Troca de visual que soma PAPER e REAL ou mistura as unidades | P&L (W8), lista e detalhe do bot | dois `Card` separados, sem total geral; o REAL formatado só por `features/real/money.ts`; os testes de hoje do P&L continuam |
| Pacote novo entrando "só para o visual" | `package.json` | nenhum pacote novo (Q1); a lista fechada falha em qualquer acréscimo |
| Estilo inline criado para posicionar o índice dos termos ou a barra de atalhos | W7, W13, W14 | `sticky` e grade pelo Tailwind; ESLint sem `style` |

## Requisitos

| ID | Requisito | Verificação |
|---|---|---|
| NFR3.7 | Nenhuma tela da U2 usa a propriedade `style`, `dangerouslySetInnerHTML` ou um elemento `<style>`; nenhuma violação de CSP ao abrir as telas e os diálogos da U2 | ESLint na CI; os specs de hoje passam pelas telas sob a CSP estrita |
| NFR3.8 | A CSP do `apps/web` não muda | teste Jest de hoje do `buildCsp` |
| NFR4.6 | Nenhum pacote de produção novo; se a geração de código precisar de um, ela para e pede a decisão registrada do responsável | `real-lint.test.ts` |
| NFR10.2 | Os blocos Simulado e Real continuam separados, sem total geral, e o REAL só é formatado por `features/real/money.ts`; os componentes de `src/components/ui` não formatam valores | testes de hoje do P&L e revisão |
| NFR2.1 | O código novo e reescrito da U2 (`DetailShortcuts` e as telas W4 a W14) conta no piso de 80% de linhas do Jest, sem exclusão nova no `collectCoverageFrom` | `jest --coverage` com `coverageThreshold.global.lines = 80` no job `frontend` |
| NFR5.1 | As telas da U2 usam só as cores do `theme.css`, cujo contraste o teste da U1 já prova; o foco do teclado aparece em todo elemento interativo, e o atalho do detalhe leva o foco ao h2 da parte | teste de contraste da U1, teste Jest do `DetailShortcuts` e o spec de teclado de hoje |
| NFR10.3 | TypeScript `strict`, ESLint, Prettier e `check:api` verdes | CI (`frontend`, `contract`) |
