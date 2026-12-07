# Componentes lógicos — U4 `u4-admin`

Base: `security-design.md`, `performance-design.md`, `inception/domain-design/components.md` e `construction/u4-admin/functional-design/frontend-components.md`.

A Unit roda inteira no contêiner `admin` (Next.js) e no navegador. Não há serviço, fila nem banco novos, e nenhuma chamada à API muda.

| Componente lógico | Onde roda | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| `theme.css` copiado + Tailwind do admin | build do `admin` | build | visual quebrado em todo o admin; nenhum efeito em dados | teste de contraste e de paridade |
| `src/components/ui` do admin (cópia) | navegador | componente | uma tela ou diálogo sem visual ou foco | testes copiados do web; lista fechada |
| `AdminLayout` (moldura nova) | navegador | página | navegação ou "Sair" quebrados em todo o admin | testes da moldura; specs de hoje que passam pelo admin |
| Diálogos (`Dialog.tsx`, `AdminActionDialog`) | navegador | diálogo | ação administrativa (kill switch, anonimização, REAL) sem confirmação ou com foco perdido | testes Jest de hoje; specs `u8-admin-feedback`, `real-ui`, `anonymization` |
| Telas A1 a A17 | navegador | tela | uma tela | testes Jest de hoje; spec novo de largura |
| `SystemStatusPage` (`data-state`) | navegador | tela | estado do sistema lido errado | teste Jest do atributo |
| `real-lint.test.ts` do admin | Jest (CI) | build | pacote indevido no admin | falha a CI |
| Spec `e2e/u4-admin-width` | Playwright (`verify.sh`) | execução do spec | nenhum dado muda | só leitura |

## Recursos compartilhados

- **`theme.css`:** o tema é igual nos dois apps, e o teste de paridade amarra as duas cópias.
- **Carteira de administrador do smoke:** usada pelo spec novo só para leitura.

## Fronteira com as outras Units

- **U1:** fornece o código que o admin copia: componentes, tema e `TableScroll` com `relative`.
- **U3:** não depende da U4.
