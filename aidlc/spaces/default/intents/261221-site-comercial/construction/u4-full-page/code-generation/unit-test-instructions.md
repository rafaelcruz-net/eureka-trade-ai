# Instruções de teste: U4 `u4-full-page`

Fontes: `code-generation-plan.md`, `functional-spec.md` e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

Jest com Testing Library no site; Playwright com axe para ponta a ponta. Todas já estão configuradas.

## Comandos desta Unit

Todos rodam da raiz do repositório, com o Bash. O pnpm de cada app só é o certo dentro da pasta dele, e por isso cada comando entra na pasta.

**Conferência antes do primeiro teste (Step 1), com testes que já existem:**

```bash
(cd apps/site && corepack pnpm exec jest src/Page.test.tsx src/app/theme.test.ts)
```

**Testes da Unit no site:**

```bash
(cd apps/site && corepack pnpm exec jest src/Page.test.tsx src/app/theme.test.ts src/lib/i18n src/components src/features scripts)
```

**Build com a guarda da CSP e do peso:**

```bash
(cd apps/site && SITE_API_ORIGIN=http://localhost:8080 SITE_APP_ORIGIN=http://localhost:3000 corepack pnpm build)
```

**Lista dos casos de ponta a ponta:**

```bash
(cd apps/web && corepack pnpm exec playwright test --list e2e/site-waitlist)
```

Os casos que não dependem da API nem do app podem rodar na máquina local, com o site gerado e no ar na porta 3002. Os demais rodam na CI, nos jobs `smoke` e `e2e`. O `verify.sh` não roda na máquina local.

## Cobertura esperada

O piso é de 80% de linhas no site, sem exclusão nova. Build and Test o confere na suíte completa.

## Volume

| Componente | Testes novos |
|---|---|
| Textos e tema, fora os pares de contraste gerados por tabela | 5 |
| Página gerada | 9 |
| Perguntas | 8 |
| Região da prévia | 5 |
| Links "Pedir convite" | 3 |
| Ponta a ponta | 5 casos novos e 3 ajustados |

## Dublês e dados

- **Página**: o HTML que o build escreve, com endereços fictícios; a ativação é a do navegador.
- **Medida da região**: larguras e o observador de tamanho são dublês no Jest; a medida real é conferida no Playwright.
- **API**: nenhum caso novo a chama.
- **Dados pessoais**: só e-mails `@example.com`.

## Regras

- Um teste ajustado confere a regra nova, não perde caso e é listado no resumo.
- Nenhum limite de peso, contraste ou cobertura muda para um teste passar.
- Um teste instável é defeito e nunca é ignorado.
