# Functional Design (U1 `u1-web-foundation`) — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U1), `unit-of-work-story-map.md` (US1.1 a US1.5, US5.1, US5.2), `inception/user-stories/stories.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1 a C5) e os achados aceitos nas revisões da Inception.

Quase tudo já foi decidido. Estas perguntas fecham três pontos que as revisões deixaram em aberto para esta Unit.

## Q1. [Arquitetura] Como o arquivo de tema e o CSS antigo convivem até a U3?

A. O tema fica em `apps/web/src/app/theme.css`, com as variáveis do contrato C1, as fontes (`--font-sans`, `--font-mono`) e o mapeamento para o Tailwind (`@theme inline`). O `globals.css` passa a importar o Tailwind e o `theme.css`. As regras antigas que ainda servem às telas não migradas vão para `legacy.css`, importado depois, com as cores antigas trocadas pelas variáveis novas. O `tokens.ts` e o `:root` antigo saem já na U1, e o `legacy.css` sai na U3 (Recommended)
B. Manter o `globals.css` antigo inteiro até a U3 e acrescentar o tema novo ao lado
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Como o nonce chega a todo componente do Radix que injeta `<style>`?

A. O layout raiz lê o `x-nonce` e o passa ao `NonceProvider` (componente de cliente). O provider registra o nonce com o `setNonce` do `get-nonce`, que é usado pela trava de rolagem (Dialog, AlertDialog, Sheet, DropdownMenu, Select), e o expõe por um `useNonce()`. O `Select` de `src/components/ui` repassa esse valor na propriedade `nonce` do viewport. Com o nonce ausente (`null`), como no admin, o provider não registra nada e não dá erro, e um teste Jest cobre esse caso. O spec da CSP da U1 prova os dois caminhos (Recommended)
B. Só o `setNonce` do `get-nonce`, sem `useNonce()`
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] O que o teste de paridade do tema faz antes de o admin ter o seu arquivo (U4)?

A. O teste do `apps/web` compara o `theme.css` do web com o do admin. Enquanto o arquivo do admin não existe, o caso fica marcado como pendente (`it.todo`, com a mensagem "liga na U4"), em vez de passar em silêncio. A U4 liga a comparação nos dois apps (Recommended)
B. O teste só entra na U4
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
