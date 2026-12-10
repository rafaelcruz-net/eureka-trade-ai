# Feasibility & Constraints — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, o documento do canvas (`aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`, fontes em `docs/design/reestilizacao-v2/canvas/`) e as regras de `team.md` e `project.md`.

O que já se sabe e não depende de pergunta:

- Os dois apps já estão em Next.js 15, React 19, Tailwind CSS v4 e shadcn/ui, com o tema num arquivo só por app (`src/app/theme.css`) e testes de contraste que o leem (intent `261206-frontend-redesign`).
- A CSP do `apps/web` é estrita: nada de estilo inline, e um `<style>` só com o nonce da requisição (`project.md`, Forbidden; `team.md`, Code Style).
- A lista fechada de dependências (`real-lint.test.ts`) recusa pacote novo de produção sem decisão do fundador.
- Não há sistema externo, dado pessoal novo nem exigência regulatória nova: é uma troca de visual. Nada muda na AWS.

## Q1. [Tema] Como o tema é escolhido quando a pessoa abre o app pela primeira vez?

A. Sempre o tema claro; o escuro só pelo botão "Tema escuro" (Recommended)
B. Segue a preferência do sistema operacional (`prefers-color-scheme`), e o botão troca
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Tema] Onde a escolha do tema fica guardada?

A. No navegador (`localStorage`), por aparelho; nenhum dado novo no servidor nem na API (Recommended)
B. Na conta da pessoa, no servidor (exige mudança na API e no banco, fora do limite do intent)
C. Não fica guardada: volta ao claro a cada visita
X. Other (please specify)

[Answer]: A

## Q3. [Segurança] Como aplicar o tema antes de a página aparecer, sem piscar, sob a CSP estrita?

A. Um script próprio e pequeno no `<head>`, com o nonce da requisição, que lê a escolha guardada e põe a classe do tema no `<html>`; sem pacote novo e sem afrouxar a CSP (Recommended)
B. O pacote `next-themes` (pacote novo de produção: exige decisão registrada do fundador e entrar na lista fechada)
C. Sem script: aplica o tema depois de a página carregar, aceitando um piscar rápido do tema claro
X. Other (please specify)

[Answer]: A

## Q4. [Admin] Qual tema o `apps/admin` usa?

A. O mesmo comportamento do web: claro por padrão e o botão "Tema escuro", com a marca grafite do canvas (Recommended)
B. Só o tema claro
C. Só o tema escuro
X. Other (please specify)

[Answer]: A

## Q5. [Testes] Os selos de hoje trazem símbolos no texto (por exemplo, "◆ REAL"). O que fazer quando um spec ou teste lê esse texto?

A. Tirar o símbolo só onde nenhum spec de ponta a ponta nem teste Jest lê aquele texto; onde algum lê, o selo ganha o visual novo e mantém o texto, e o caso fica listado para o fundador decidir depois (Recommended)
B. Tirar todos os símbolos e ajustar os testes Jest que leem o texto (os specs de ponta a ponta não mudam)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Prazo] Qual é o prazo?

A. Sem data fixa, mas antes da publicação na AWS e dos convites; a publicação espera a reestilização (Recommended)
B. Uma data fixa (diga qual)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Custo] Quanto do Actions pode ir para as capturas nos dois temas?

A. Um run do `captures` por parte e um antes da publicação, cada um com cerca de 1,5 a 2 h de minutos do Actions com os dois temas; cabe na cota do plano (Recommended)
B. Só um run no fim, antes da publicação
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
