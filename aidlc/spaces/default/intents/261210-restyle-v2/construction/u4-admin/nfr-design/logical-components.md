# Componentes lógicos — U4 `u4-admin`

Base: `construction/u4-admin/nfr-requirements/performance-requirements.md`, `security-requirements.md` e `tech-stack-decisions.md`; `construction/u4-admin/functional-design/functional-spec.md` e `frontend-components.md`; `inception/contract-design/contract-summary.md`; `performance-design.md` e `security-design.md`.

A U4 não cria serviço, fila, banco nem infraestrutura. Os componentes lógicos são partes do `apps/admin` e rodam no mesmo processo Next.js de hoje.

| Componente lógico | Onde | Falha possível | Alcance da falha | Isolamento |
|---|---|---|---|---|
| Tema | `app/theme.css` | cor reprovada no contraste; diferença com o web fora do grafite | todas as telas do admin | testes de contraste e de paridade |
| Runtime do tema | `lib/theme/*`, `ThemeToggle` | script bloqueado pela CSP; leitura que lança; texto alterado | a primeira pintura e a troca do tema | nonce de hoje; `try/catch`; teste de guarda; paridade com o web |
| Layout raiz | `app/layout.tsx` | nonce não lido; script fora do `<head>` | a primeira pintura | teste do layout |
| Kit e selo | `components/ui/*` | uso restante de variante antiga; cor fora do tema | qualquer tela do admin | `tsc --noEmit`; guarda de cor solta; paridade do kit |
| Mapa de estados | módulo de funções puras do estado para a variante | estado sem variante; estado novo pintado como sucesso | os selos de estado | `Record` tipado pelo `schema.d.ts` nas quatro famílias com união gerada; lista de chaves conferida contra o catálogo na liberação do REAL e na divergência; `neutral` para o valor fora do mapa; teste por família |
| Moldura | `features/layout/*` | perda de "Administração", do aviso de dados pessoais ou do menu | toda a navegação | `AdminFrame.test.tsx`, `layout.test.tsx`, specs `u4-admin-width` e `u8-admin-feedback` |
| Telas sem moldura | `AdminEntryHeader`, `AdminSignIn`, `RestrictedAccess`, `LegalPage` | menu aparecendo nos documentos; botão sem nome acessível | entrada, 403, A16 e A17 | spec `legal-documents`; testes do cabeçalho |
| Kill switch | `KillSwitchPage`, `RealKillSwitchScreen`, `KillSwitchBanner` | estado só por cor; confirmação mudada | o controle de parada do PAPER e do REAL | texto de hoje no selo; diálogos sem mudança; spec `real-ui` |
| Estado do sistema | `SystemStatusPage` | `data-state` reescrito por componente do Radix | o painel de operação | `div` própria; teste Jest do atributo; spec `u8-admin-feedback` |
| Telas | `features/*` | texto ou estrutura lida por teste mudada | a tela afetada | testes Jest das telas e specs de hoje |

## Recursos compartilhados

- **Com o web:** o `theme.css` (exceto o grafite), o runtime do tema, o botão e o kit são cópias, sem pacote compartilhado. Os testes de paridade ficam nos dois apps.
- **Origem:** a escolha do tema do admin fica no `localStorage` da origem do admin, separada da do web, com a mesma chave `memetrade.theme`.
- **Textos:** os catálogos de mensagens (`lib/i18n/messages.ts`, `features/real/messages.ts`, `features/legal/messages.ts`) não ganham texto novo. A exceção é o nome acessível do botão "Tema escuro", copiado do catálogo do web para o do admin.

## Fronteira com as Units seguintes

- A U5 cuida dos gráficos do canvas no `apps/web` e não toca o admin.
- Vão para a lista do fundador:
  - o h1 no topo e as mudanças de texto das pranchetas;
  - os estados que ficam como texto;
  - os símbolos mantidos;
  - o `'unsafe-inline'` do admin;
  - a falta de specs de CSP e de primeira pintura do admin no `verify.sh`.

## Assumptions & Open Questions

None.
