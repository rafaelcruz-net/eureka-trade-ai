# Instruções de testes de integração — intent `261206-frontend-redesign`

Data: 2026-12-08. Commit de referência: `43aa917`. Test Strategy `Standard` ("testes de unidade mais testes de integração nas fronteiras principais").

O intent não cria fronteira nova entre serviços: nenhuma chamada à API, contrato ou evento mudou. As fronteiras que a troca de visual pode quebrar são outras, e é nelas que os testes de integração deste intent se concentram.

## 1. Fronteiras cobertas

| Fronteira | Risco | Teste |
|---|---|---|
| Navegador → web sob a CSP estrita (`style-src 'self' 'nonce-…'`) | um componente do Radix injeta `<style>` sem nonce e o navegador o bloqueia em silêncio | `e2e/csp-radix` (U1, 5 casos) e `e2e/u3-real-csp` (U3, 6 casos): escutam `securitypolicyviolation` e os erros de CSP do console e falham em qualquer um |
| Middleware → layout → `NonceProvider` → Radix | o nonce do pedido (`x-nonce`) não chega à trava de rolagem | `src/middleware.test.ts`, `src/lib/csp/NonceProvider.test.tsx` (Jest) e os dois specs acima |
| Web → API → banco (as telas com os dados reais da conta do smoke) | a marcação nova muda um `data-testid`, um texto, um papel ou a estrutura que os specs leem | os 79 casos da linha de base que rodam no `verify.sh`, sem nenhuma mudança (`git diff 182af9b HEAD -- apps/web/e2e` só mostra as quatro pastas novas) |
| Admin → API (navegação, diálogos e listas do admin) | o `Sheet`, os diálogos do Radix ou as tabelas novas quebram uma ação administrativa | `u8-admin-feedback`, `real-ui`, `real-ops`, `anonymization`, `data-requests` e `e2e/u4-admin-width` (U4, 6 casos) |
| Telas em 360 px | uma tabela ou um texto `sr-only` alarga a página | `e2e/zz-u2-screen-width` (U2, 9 casos), `e2e/u4-admin-width`, `e2e/u3-real-csp` e os specs de largura de hoje (`zz-paper-real-unico`, `zz-bot-deletion`, `zz-discovery-paper`, `legal-documents`, `real-ui`) |
| Web ↔ admin (tema e componentes copiados) | os dois apps divergem | `apps/web/src/app/theme.test.ts` ("is equal to the theme of apps/admin") e o teste de paridade do admin; nesta etapa conferido também com `diff` do `theme.css` e `cmp` dos 13 componentes de `src/components/ui` |
| Tipos do frontend ↔ OpenAPI | uma tela escrita à mão diverge do contrato | `check:api` nos dois apps e o job `contract` (`GuestOpenApiContractTest`, `AdminOpenApiContractTest`) |
| Separação PAPER e REAL na tela | a troca de visual soma os modos ou mistura as unidades | `zz-paper-real-unico` (20 casos), testes Jest do P&L, `real-look.test.tsx` |

## 2. Ferramentas e configuração

- **Playwright 1.56** no `apps/web/e2e/`, um worker, Chromium, `trace: 'retain-on-failure'`. Os specs leem `WEB_BASE_URL`, `ADMIN_BASE_URL`, `API_BASE_URL` e as variáveis do smoke que o `scripts/verify.sh` exporta.
- **Jest 30 + Testing Library** em cada app para as fronteiras dentro do app (middleware, provider, layout, diálogos).
- **Ambiente:** a composição de teste do `scripts/verify.sh` (Docker Compose com PostgreSQL, API, worker, web, admin, TxSigner, validador Solana local e o KMS simulado). Nenhuma rede real, carteira real nem fornecedor real.

## 3. Como rodar

Suíte completa (é a mesma da CI, jobs `smoke` e `e2e`):

```bash
bash scripts/verify.sh
```

Com o ambiente de pé, um spec por vez:

```bash
cd apps/web
./node_modules/.bin/playwright test e2e/csp-radix
./node_modules/.bin/playwright test e2e/zz-u2-screen-width
./node_modules/.bin/playwright test e2e/u4-admin-width
./node_modules/.bin/playwright test e2e/u3-real-csp
```

Listagem sem ambiente (só confere que os specs carregam):

```bash
cd apps/web && ./node_modules/.bin/playwright test --list "spec.ts"
```

Nesta etapa: 107 casos em 31 arquivos. O `verify.sh` roda 105: ficam de fora o `e2e/runner` (1, apoio) e o `e2e/zz-admin-default-filter` (1), que nunca esteve na lista do `verify.sh` (desde o intent `261201-bot-delete-discovery`; ver "Limitações" no `build-and-test-summary.md`).

## 4. Ordem e dados de teste

- O Playwright roda os arquivos em ordem alfabética. Os specs que mudam a conta do smoke levam `zz-` e rodam por último (`project.md`, Testing Posture). Os quatro specs novos só leem, exceto o `zz-u2-screen-width`, que cria e apaga um rascunho e por isso é o último da lista.
- O `e2e/u4-admin-width` depende dos dados deixados por `data-requests` e pelos `real-*` (pedido de dados e usuário REAL para A9 e A11); o cabeçalho do spec registra isso.
- O `e2e/u3-real-csp` espera uma janela do limite de login (`LOGIN_WINDOW_MS`) no `afterAll`, para não tirar o orçamento de login do `u9-dashboard` (correção do D-U3-2).
- A carteira do smoke e os convites são gerados a cada execução pelo `verify.sh`, só no código de teste.

## 5. Meta de cobertura

- Integração não tem piso de cobertura próprio. O piso é o de 80% de linhas do Jest em cada app (`team.md`).
- A meta desta estratégia é: toda fronteira da seção 1 com pelo menos um teste que roda em toda mudança (jobs `smoke` e `e2e`) e os 79 casos da linha de base verdes sem mudança.

## 6. Resultado nesta etapa

Run `ci` 47966412347 do `43aa917`: `smoke` 105 passed (22,0 min) e `e2e` 105 passed (23,8 min), os dois com `walking skeleton verified` e a varredura de logs limpa. Detalhes no `test-results.md`.
