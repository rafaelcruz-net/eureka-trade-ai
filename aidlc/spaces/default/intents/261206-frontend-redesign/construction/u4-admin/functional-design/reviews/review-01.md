## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-07T10:44:33Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/functional-design/functional-spec.md > F2 Moldura do admin; rules.md > BR4.7 | A moldura nova só cita barra lateral, topo com "Administração" e carteira, e o banner. O `AdminLayout` de hoje também tem `admin-app-name` ("MemeTrade Admin", lido por `layout.test.tsx`), o botão `admin-sign-out` ("Sair", usado por `u8-admin-feedback`, `zz-admin-default-filter` e `auth.test.tsx`), a nota `admin-no-personal-data` (lida por `u8-admin-feedback`) e o `SiteFooter` com os links legais. O `RootLayout` ainda tem o `skip-link` (`admin-skip-to-content`), cujo CSS está no `globals.css` que F5 esvazia. Nada disso aparece na hierarquia nem nas regras, e "Administração" no topo substitui o texto que o teste Jest confere. Um desenvolvedor que siga o texto pode apagar elementos que specs que "não mudam" leem. | Listar em F2, em BR4.7 e em `frontend-components.md` onde ficam `admin-sign-out`, `admin-no-personal-data`, `SiteFooter` e o skip link (com o visual em classes do Tailwind e foco visível). Dizer se `admin-app-name` continua (e com qual texto) ou se o `layout.test.tsx` é ajustado e listado no resumo da Unit. | New |
| R-02 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/functional-design/functional-spec.md > F1 Base copiada do web; rules.md > BR4.1 | O `theme.css` copiado byte a byte define `--font-sans` e `--font-mono` a partir de `--font-inter` e `--font-jetbrains-mono`, que no web o `layout.tsx` põe no `<html>` por `next/font`. O `layout.tsx` do admin não tem `next/font` e a especificação não o cita. Sem isso o admin cai na fonte do sistema, e o `team.md` exige as fontes servidas pelo próprio app. Também falta dizer que o build da imagem do admin baixa as fontes. | Acrescentar a F1 e a uma regra o `next/font` (Inter e JetBrains Mono) no `RootLayout` do admin, com as mesmas variáveis do web, e a nota do download no build. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/functional-design/functional-spec.md > F3 Diálogos; rules.md > BR4.9 | O `Dialog.tsx` de hoje não fecha com clique fora (o fundo não tem tratador). O `Dialog` do Radix fecha ao clicar no fundo ou fora. Os diálogos de convite e anonimização têm campos, então um clique solto perderia o que foi digitado. BR4.9 diz "sem passo novo", mas não cobre esse comportamento. Falta também a regra do título e da descrição acessíveis que o Radix pede. | Dizer em BR4.9 que o clique fora não fecha o `Dialog.tsx` (como no `AlertDialog`) e que cada diálogo mantém o título ligado por `aria-labelledby`, com teste Jest. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/functional-design/functional-spec.md > F6 Prova de largura, item 3; rules.md > BR4.17 | As telas de detalhe (`/pedidos/[id]`, `/real/usuarios/[id]`) só são medidas quando há item na lista. Na conta do smoke podem não existir pedidos nem usuários REAL, e o caso é pulado em silêncio, deixando o AC4.1.3 sem prova nessas duas telas. | Definir o que o spec faz sem item: ou o spec cria o dado só de leitura de outro modo, ou o resumo do ponto de controle traz a medida à mão de 360 px dessas telas. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/functional-design/traceability.json > coverage AC5.1.1, AC5.1.2, AC5.1.9 | Três ACs apontam só para BR4.18, regra genérica que reúne vários critérios, o que não mostra qual verificação cobre cada um. | Separar em BR4.18 os alvos por AC (specs, cobertura, lint) ou mapear cada AC para o trecho que o verifica. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Nenhuma ferramenta listada | n/a | Conferi por busca em `apps/admin/src` e `apps/web/e2e`: testids de `AdminLayout`, CSP do admin (`style-src 'unsafe-inline'`, sem nonce necessário), `Dialog.tsx` e `AdminActionDialog` (testes de Esc usam `alertdialog` e `Escape`), `globals.css` com 457 linhas, componentes de `apps/web/src/components/ui` e o `it.todo` de paridade do tema. |

### Summary

O desenho é implementável e coerente com as decisões de Inception, a CSP e as regras do `team.md`. Faltam dois pontos que um desenvolvedor precisaria adivinhar: os elementos de hoje da moldura que os specs leem, e as fontes do admin. Os dois são correções de texto sem mudar a arquitetura.
