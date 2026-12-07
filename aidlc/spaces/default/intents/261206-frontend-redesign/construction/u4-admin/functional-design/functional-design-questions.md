# Functional Design (U4 `u4-admin`) — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U4), `unit-of-work-story-map.md` (US4.1 a US4.4, US5.1, US5.2), `inception/user-stories/stories.md`, `inception/refined-mockups/mockups.md` (A1 a A17), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, o `team.md` e o código de hoje do `apps/admin` (`src/components/Dialog.tsx`, `src/features/real/components/AdminActionDialog.tsx`, `src/features/layout/AdminShell.tsx`, `src/lib/theme/tokens.ts` e `src/app/globals.css`, com 457 linhas).

Já está decidido na Inception e no `team.md`:

- a U4 copia o `theme.css` e os componentes de `src/components/ui` do web, com o mesmo código;
- a U4 liga o teste de paridade do tema e amplia a lista fechada de dependências do admin;
- o ESLint do admin passa a proibir `style`;
- a CSP do admin não muda;
- o elemento com `data-state` da tela de estado do sistema não vira componente do Radix;
- o admin não ganha o aviso de computador;
- o CSS antigo do admin sai no fim da Unit.

Estas perguntas fecham dois pontos que a leitura do código abriu.

## Q1. [Arquitetura] Como ficam os dois diálogos do admin?

Hoje o admin tem dois diálogos próprios. O `src/components/Dialog.tsx` prende o foco à mão e é usado por convites, kill switch e anonimização. O `AdminActionDialog`, das telas do REAL, usa o `<dialog>` nativo. Os specs `u8-admin-feedback`, `real-ui`, `anonymization` e `data-requests` abrem esses diálogos.

A. Os dois passam a usar o Radix por dentro, como os diálogos base do web na U1 (contrato C3): o `Dialog.tsx` sobre o `Dialog` do Radix e o `AdminActionDialog` sobre o `AlertDialog`. Propriedades, títulos, papéis, textos, `data-testid`, foco inicial e devolução do foco continuam os de hoje, e os testes Jest de hoje dos dois continuam verdes; um ajuste só entra onde o teste lê o atributo `open` do `<dialog>` nativo e fica listado no resumo da Unit (Recommended)
B. Manter os dois diálogos como estão, só com as classes do Tailwind
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Como provar que as telas do admin não rolam para o lado em 360 px (AC4.1.3)?

Hoje nenhum spec mede a largura das telas do admin. A U2 resolveu o mesmo problema com um spec novo.

A. Um spec novo e só de leitura, `e2e/u4-admin-width`, entra com a carteira de administrador do smoke e mede em 360 px as telas A1 a A17. Nas telas de detalhe (`/pedidos/[id]`, `/real/usuarios/[id]`), ele abre o primeiro item da lista quando existir. Ele também abre o menu em painel e confere que o foco volta ao botão. Como só lê e não muda nenhuma conta, a pasta não leva o prefixo `zz-`. O responsável o acrescenta ao `verify.sh` (Recommended)
B. Só a conferência à mão e as capturas em 360 px no ponto de controle
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
