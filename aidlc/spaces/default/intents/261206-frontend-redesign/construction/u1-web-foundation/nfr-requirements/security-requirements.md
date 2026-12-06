# Requisitos de segurança — U1 `u1-web-foundation`

Base:

- `inception/requirements-analysis/requirements.md` (NFR3, NFR4, NFR10);
- `inception/contract-design/contract-summary.md` (C5);
- `construction/u1-web-foundation/functional-design/rules.md` (BR1.7, BR1.10, BR1.19, BR1.20);
- `aidlc/spaces/default/memory/project.md`: Forbidden ("NEVER afrouxar a CSP do `apps/web`…" e "NEVER expor segredo em variável `NEXT_PUBLIC_*`…") e Mandated (lockfiles versionados);
- `aidlc/spaces/default/memory/team.md`: Testing Posture, "Lista fechada de dependências", e Way of Working, "Segurança na CI".

## Ameaças consideradas

| Ameaça | Onde | Controle |
|---|---|---|
| Injeção de estilo ou de script por conteúdo vindo da API (nome de token, endereço) | telas W1 a W3 | o React escapa o texto; nenhum `dangerouslySetInnerHTML`; a CSP estrita bloqueia estilo e script sem nonce |
| Componente de terceiros que injeta `<style>` sem nonce e faz alguém afrouxar a CSP para "consertar" | `src/components/ui` (Radix) | nonce pelo `get-nonce` e pelo `useNonce()`; o spec da CSP falha em qualquer violação; afrouxar a CSP é proibido sem decisão do fundador |
| Pacote novo malicioso ou desnecessário no navegador | `package.json` do `apps/web` | lista fechada de `dependencies` pelo nome exato; versões exatas no lockfile; Dependabot com espera de 5 dias; `pnpm audit` na CI |
| Segredo exposto ao navegador | layout e provider novos | o nonce é público por natureza (vai no HTML); nenhum segredo em `NEXT_PUBLIC_*` nem no código do cliente |
| Biblioteca de transação ou SDK Solana entrando pela troca de visual | `package.json` | a lista fechada continua recusando os dois |

## Requisitos

| ID | Requisito | Verificação |
|---|---|---|
| NFR3.1 | A CSP do `apps/web` continua `style-src 'self' 'nonce-…'` e `script-src` como hoje, sem `'unsafe-inline'` nem `'unsafe-eval'` | teste de hoje do middleware continua verde, sem mudança na política |
| NFR3.2 | Todo componente do Radix em uso que injeta `<style>` recebe o nonce do pedido: Dialog, AlertDialog e Sheet pelo `setNonce`; os componentes com propriedade `nonce` (Select, quando entrar) pelo `useNonce()` | spec da CSP (BR1.20) e teste Jest do `NonceProvider` |
| NFR3.3 | O `NonceProvider` registra o nonce uma vez e não faz nada com nonce ausente; nunca lança erro | teste Jest |
| NFR3.4 | Nenhuma propriedade `style` nos dois apps (`react/forbid-dom-props` e `react/forbid-component-props` em erro) | ESLint na CI |
| NFR3.5 | Nenhum `dangerouslySetInnerHTML` em código novo | revisão; a regra do ESLint `react/no-danger` em erro no `apps/web` |
| NFR3.6 | O spec da CSP escuta o evento `securitypolicyviolation` e os erros de CSP do console e falha em qualquer um | o próprio spec |
| NFR4.1 | A lista fechada de `dependencies` do `real-lint.test.ts` aceita exatamente as dependências de hoje mais os pacotes de interface usados: os `@radix-ui/*` usados na U1, `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority` e `get-nonce` (este como dependência direta, porque o `NonceProvider` o importa) | `real-lint.test.ts` |
| NFR4.2 | O SDK Solana e qualquer biblioteca de transação continuam recusados | `real-lint.test.ts` |
| NFR4.3 | Tailwind, `@tailwindcss/postcss` e o PostCSS ficam em `devDependencies`, com versões exatas e o `postcss` respeitando o `pnpm.overrides` de hoje | revisão; `pnpm install --frozen-lockfile` na CI |
| NFR4.4 | Toda versão nova escolhida foi publicada há mais de 5 dias | revisão (regra do Dependabot do time) |
| NFR4.5 | Nenhum segredo em `NEXT_PUBLIC_*` nem no código do cliente; o nonce não é segredo | Gitleaks no pré-commit e na CI |
| NFR10.1 | TypeScript `strict`, ESLint, Prettier e verificação de tipos verdes; tipos da API ainda gerados do OpenAPI (`check:api` verde) | CI (`frontend`, `contract`) |

## Fora desta Unit

- A CSP do `apps/admin` (que aceita `'unsafe-inline'`) não muda; a U4 usa o mesmo `NonceProvider`, que lá não faz nada.
