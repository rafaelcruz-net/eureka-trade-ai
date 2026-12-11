# Requisitos de segurança — U4 `u4-admin`

Base:
- `construction/u4-admin/functional-design/functional-spec.md` e `rules.md` (BR1.3, BR1.4, BR1.6, BR2.1, BR2.2, BR2.3, BR3.3, BR3.9, BR4.1, BR5.3);
- `inception/requirements-analysis/requirements.md` (NFR3, NFR5, NFR8, NFR9, NFR10, NFR11, NFR13);
- `inception/contract-design/contract-summary.md` (C2: o script do tema e a chave guardada);
- as regras do projeto em `project.md` e `team.md`:
  - a CSP de um app só é afrouxada com decisão registrada do fundador;
  - `react/no-danger` vale em todo `src/**`, com a exceção só para o arquivo do script do tema e um teste de guarda;
  - nenhum componente usa `style=`;
  - o elemento com `data-state` do estado do sistema nunca vira componente do Radix;
  - um pacote novo de produção só entra com decisão registrada do fundador.

O admin é a área do fundador. Nela ficam o kill switch do PAPER e do REAL, a liberação do REAL, as divergências e os pedidos LGPD. A troca de visual não pode mudar nenhuma confirmação, permissão nem dado mostrado. Ela só muda o tema, o kit e a marcação.

## Ameaças consideradas

| Ameaça | Onde | Defesa |
|---|---|---|
| O script do tema vira um ponto de injeção: texto montado na hora, valor guardado interpolado no HTML ou script sem nonce | `app/layout.tsx`, `lib/theme/ThemeScript.tsx` | texto fixo, igual ao do web e conferido pelo teste de guarda; o valor guardado só é comparado com `'dark'`, nunca escrito no documento; o nonce vem do `x-nonce` da requisição; `dangerouslySetInnerHTML` só nesse arquivo |
| A CSP do admin é afrouxada para o script ou para o kit funcionar | `middleware.ts` | o script usa o nonce que o `script-src` já aceita; nenhuma diretiva nova; o `'unsafe-inline'` do `style-src` de hoje fica e vai para as pendências do fundador |
| A troca de visual muda a confirmação do kill switch, do REAL ou da anonimização | A6, A13, A9 e os diálogos | as condições, os textos e os diálogos de confirmação de hoje não mudam; testes Jest do kill switch, do REAL e dos pedidos e o spec `real-ui`, sem mudança |
| O estado do kill switch ou da liberação passa a ser lido só pela cor | A1, A6, A10, A11, A13 | o selo mantém o texto e o símbolo de hoje (BR3.9); cor nunca é o único sinal |
| Um estado novo da API aparece com a cor de "tudo certo" | mapa de estados | um valor fora do mapa vira `neutral` com o texto cru, nunca `success` (BR3.1 a BR3.7) |
| O topo novo mostra dado pessoal ou tira o aviso de que o admin não mostra dados pessoais | `AdminLayout` | `admin-no-personal-data` fica no topo (BR4.1); o topo só mostra a carteira abreviada, como hoje |
| Componente do Radix sobrescreve o `data-state` do estado do sistema | `SystemStatusPage` | o elemento continua uma `div` própria (BR5.3) e o teste Jest dele continua verde |
| Estilo inline ou `<style>` sem nonce no kit copiado | `components/ui` | nenhum `style=`; regras `react/forbid-dom-props` e `react/forbid-component-props`; kit igual ao do web |
| Pacote novo de tema (`next-themes`) ou de interface | `package.json` | nenhum pacote novo; o runtime é copiado do web |

## Requisitos

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR1.1 | O teste de contraste do admin lê as duas paletas do `theme.css` do admin (o `lib/theme/contrast.ts` passa a ser a cópia do web, que lê as duas) e confere, nas duas: texto 4,5:1, inclusive o texto sobre a primária grafite e o item ativo do menu sobre `--muted`; anel de foco grafite e borda de campo 3:1; e os pares de texto e fundo das seis variantes do selo. Uma cor reprovada é ajustada só no `theme.css` e vai ao fundador | `apps/admin/src/app/theme.test.ts` (contraste), com o leitor de duas paletas |
| NFR2.1 | A paleta clara e a escura do admin declaram o mesmo conjunto de variáveis, e o `theme.css` do admin só difere do web nas linhas `admin_*` do contrato C1 (`--primary` e `--ring` nas duas paletas, `--muted` no escuro), listadas pelo nome no teste | os testes de paridade de `apps/admin/src/app/theme.test.ts` e de `apps/web/src/lib/theme/theme.test.ts` |
| NFR3.1 | A CSP do `apps/admin` não ganha fonte nem palavra-chave nova. O script do tema leva o nonce da requisição, e nenhuma página do admin viola a CSP no navegador | `middleware.test.ts` do admin, sem mudança; o diff do `middleware.ts` (nenhuma mudança); as capturas nos três navegadores; a falta de um spec de CSP do admin no `verify.sh` vai para a lista do fundador |
| NFR3.2 | O `'unsafe-inline'` que o `style-src` do admin já tem continua e vai para a lista de pendências do fundador | a lista no resumo da U4 |
| NFR5.1 | Todos os specs do `verify.sh` continuam verdes sem mudança, inclusive os do admin (`u4-admin-width`, `u8-admin-feedback`, `real-ui` e `legal-documents`) | `verify.sh` no ponto de controle da U4, pela CI do commit |
| NFR5.2 | Os textos, os `data-testid`, os `id`, os papéis, os rótulos e a estrutura que specs e testes leem não mudam: o h1 de cada tela, "Administração", `admin-no-personal-data`, `admin-menu-button`, `admin-menu-sheet`, `admin-navigation`, `admin-real-nav-*`, `admin-real-kill-switch-state` e a estrutura `dl`/`dt`/`dd` do estado do sistema | specs e testes Jest de hoje; um teste Jest só é ajustado quando a marcação que ele lê muda, conferindo o mesmo comportamento, e o ajuste entra no resumo da U4 |
| NFR8.1 | Todo selo de estado mostra o texto, nunca só a cor. O selo não leva ícone; um símbolo só fica, no texto e com `aria-hidden`, onde um teste ou spec lê esse texto, como manda `team.md` ("Selo de seis variantes"), e o caso vai para a lista do fundador; o foco fica visível nos dois temas, com o anel grafite passando 3:1; o botão "Tema escuro" tem nome acessível e `aria-pressed` | testes Jest do selo, do mapa e do botão; teste de contraste; capturas |
| NFR9.1 | Nenhum pacote novo de produção entra no admin | o `real-lint.test.ts` do admin (lista fechada das `dependencies`) |
| NFR10.1 | Nenhum componente do admin usa `style=` nem cor fora do tema. A sobreposição dos diálogos passa a `--overlay`, e as variantes antigas saem do selo | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`), `tsc --noEmit` sobre todo o `apps/admin` e o teste de cor fora do tema |
| NFR11.1 | O `features/real/real-lint.test.ts` do admin e os testes de segurança do web (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`, `guest-bundle-test.mjs`) continuam verdes, sem mudança. A única mudança de regra prevista é a exceção da `react/no-danger` no ESLint do admin, só para o arquivo do script do tema, já decidida, com o teste de guarda | Jest, ESLint e CI |
| NFR13.1 | O runtime do tema, o botão, o selo e o kit do admin são iguais aos do web, e o `theme.css` só difere nas linhas de grafite `admin_*` | os testes de paridade entre os apps |

## Assumptions & Open Questions

None.
