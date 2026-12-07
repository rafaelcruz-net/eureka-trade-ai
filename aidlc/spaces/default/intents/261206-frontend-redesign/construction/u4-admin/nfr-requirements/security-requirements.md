# Requisitos de segurança — U4 `u4-admin`

Base:

- `inception/requirements-analysis/requirements.md` (NFR2, NFR3, NFR4, NFR5, NFR10);
- `construction/u4-admin/functional-design/rules.md` (BR4.4 a BR4.6, BR4.9, BR4.13, BR4.22, BR4.23);
- `construction/u4-admin/nfr-requirements/nfr-requirements-questions.md` (Q1);
- `aidlc/spaces/default/memory/project.md`: Forbidden ("NEVER expor segredo em variável `NEXT_PUBLIC_*`…") e Mandated (lockfiles versionados);
- `aidlc/spaces/default/memory/team.md`: "Lista fechada de dependências", "Controles que os testes dirigem" e Code Style.

## Ameaças consideradas

| Ameaça | Onde | Controle |
|---|---|---|
| Pacote novo malicioso ou desnecessário no admin | `apps/admin/package.json` | lista fechada pelo nome exato (Q1); versões exatas iguais às do web; `pnpm audit` na CI |
| SDK Solana ou biblioteca de transação entrando pela troca de visual | `apps/admin/package.json` | a lista fechada continua recusando os dois |
| Texto vindo da API virando HTML (nome de convite, feedback, motivo de pedido) | telas A2 a A15 | o React escapa o texto; ESLint com `react/no-danger` |
| Diálogo de ação administrativa (kill switch, anonimização, REAL) fechado sem querer ou com passo a mais | diálogos do admin | Radix com o mesmo comportamento de hoje: sem fechar com clique fora, título como nome acessível, nenhum passo novo |
| Estado do sistema confundido por componente que escreve o próprio `data-state` | `SystemStatusPage` | o elemento com `data-state` continua simples, com teste Jest |

## Requisitos

| ID | Requisito | Verificação |
|---|---|---|
| NFR4.7 | As `dependencies` do admin aceitam exatamente as de hoje mais `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-slot`, `@radix-ui/react-label`, `@radix-ui/react-separator`, `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`, nas mesmas versões exatas do web; o `get-nonce` não entra como dependência direta (decisão do responsável, Q1) | `real-lint.test.ts` do admin |
| NFR4.8 | O SDK Solana e qualquer biblioteca de transação continuam recusados | `real-lint.test.ts` do admin |
| NFR4.9 | Tailwind, `@tailwindcss/postcss` e o PostCSS ficam em `devDependencies` do admin, com versões exatas e o `postcss` do `pnpm.overrides` | revisão; `pnpm install --frozen-lockfile` na CI |
| NFR4.10 | Nenhum segredo em variável `NEXT_PUBLIC_*` do admin; as que existem hoje (a origem da API em `layout.tsx` e em `legal-api.ts`) são públicas por natureza, e a U4 não acrescenta nenhuma | revisão das variáveis `NEXT_PUBLIC_*` usadas em `apps/admin/src`; Gitleaks no pré-commit e na CI |
| NFR3.9 | Nenhuma propriedade `style` nem `dangerouslySetInnerHTML` no admin (`react/forbid-dom-props`, `react/forbid-component-props`, `react/no-danger` em erro), com amostras que provam as regras | ESLint e `real-lint.test.ts` do admin |
| NFR3.10 | A CSP do admin não muda. Ela mantém `style-src 'self' 'unsafe-inline'` pela limitação já aceita R-07 (comentário do `apps/admin/src/middleware.ts`: o Next injeta estilo inline, e um estilo nunca executa script). A regra do `project.md` que proíbe afrouxar a CSP vale para o `apps/web`; mesmo assim, o admin segue sem `style` no código (NFR3.9) | teste Jest de hoje do `buildCsp` do admin |
| NFR5.2 | O admin usa só as cores do `theme.css` copiado: texto com pelo menos 4,5:1 e borda de campo e anel de foco com pelo menos 3:1 sobre `background`, `card` e `popover`; toda ação do admin é alcançável só pelo teclado, com o foco visível; todo campo tem rótulo visível; o elemento com `data-state` do estado do sistema continua conferido | teste de contraste e de paridade do admin com os limites 4,5:1 e 3:1; testes Jest da moldura (teclado e `Sheet`), dos diálogos (foco) e dos formulários (`Label` ligado ao campo); teste do `SystemStatusPage` |
| NFR2.2 | O Jest do admin mantém 80% de linhas, contando `src/components/ui`, sem exclusão nova | `jest --coverage` no job `admin` |
| NFR10.4 | TypeScript `strict`, ESLint, Prettier e `check:api` do admin verdes | CI (`admin`) |

## Fora desta Unit

- A CSP do `apps/web` não muda.
