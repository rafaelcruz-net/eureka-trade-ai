# Instruções de teste: U5 `u5-exits-only-screens`

Fontes: `code-generation-plan.md`, `functional-spec.md`, os requisitos não funcionais desta Unit e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **App**: Jest com Testing Library, já configurado, com piso de 80%.
- **Navegador**: Playwright, só na CI.

## Comandos desta Unit

Todos rodam da raiz do repositório. No Git Bash do Windows, `corepack pnpm` no lugar de `pnpm`.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
pnpm --dir apps/web exec jest --coverage=false src/features/auth src/features/reacceptance src/lib/api
```

**Jest da Unit:**

```bash
pnpm --dir apps/web exec jest --coverage=false src/features/standing src/features/auth src/features/registration src/features/reacceptance src/features/bots src/features/real src/features/account src/features/data-requests src/features/live src/features/dashboard src/components/shell src/lib/api src/app src/content src/middleware.test.ts e2e-captures
```

**Spec**: `e2e/registration-pending` roda só na CI, nos jobs `smoke` e `e2e`. Localmente, só a lista de casos:

```bash
pnpm --dir apps/web exec playwright test --list e2e/registration-pending
```

## Cobertura esperada

O piso é de 80% de linhas no `apps/web`, sem exclusão nova. Build and Test o confere na suíte completa.

## Volume

| Componente | Testes |
|---|---|
| Chamadas novas e tempo limite | 9 |
| Situação na sessão e novo aceite | 16 |
| Recusa com a tela aberta e canal ao vivo | 12 |
| Tela de cada endereço e rotas chamadas | 14 |
| Página do cadastro | 24 |
| Lista de saídas e venda para assinar | 20 |
| Moldura | 9 |
| Bots | 14 |
| Saque e ordens | 13 |
| Conta | 3 |
| Capturas | 1 |
| Spec de navegador | 5 casos |

## Dublês e dados

- **API**: de mentira, no padrão dos testes de hoje, anotando cada chamada.
- **Tempo**: relógio de mentira do Jest em toda espera e procura periódica.
- **Pessoas**: só inventadas; CPF do ajudante de teste e e-mails em `example.test`.
- **Spec**: banco de teste, validador Solana local e carteira gerada na hora. Nenhuma rede nem chave real.

## Regras

- Os testes dos Steps 2 a 5 falham antes do código, e a falha é registrada em `code-summary.md`.
- Um teste de hoje só muda quando uma peça foi extraída; ele confere o mesmo comportamento, nenhum caso é apagado e a mudança entra no resumo.
- Um teste instável é defeito e nunca é ignorado.
