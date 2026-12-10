# Registro de restrições — Reestilização v2

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` (Q1 a Q7), o documento do canvas (`aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`) e as regras do projeto (`team.md`, `project.md`).

## Técnicas

| ID | Restrição | Origem |
|---|---|---|
| C-01 | Continuar com Tailwind CSS v4 e shadcn/ui (Radix, `lucide-react`) nos dois apps; a mudança é de visual, não de biblioteca | canvas; `team.md` Code Style |
| C-02 | As duas paletas (clara e escura) ficam no arquivo de tema de cada app (`src/app/theme.css`), com os mesmos papéis de cor, ligadas ao Tailwind pelo `@theme`; nenhuma cor solta numa classe | `team.md` Code Style ("Tema num lugar só"); canvas |
| C-03 | A CSP do `apps/web` continua estrita, sem `'unsafe-inline'`; o script do tema leva o nonce da requisição | `project.md` Forbidden; Q3 |
| C-04 | Sem estilo inline (`style=`) e sem `<style>` sem nonce nos dois apps; o ESLint continua proibindo `style` | `team.md` Code Style |
| C-05 | Nenhum pacote novo de produção sem decisão registrada do fundador; o tema é feito sem `next-themes` | intent-statement (Q8); Q3; `team.md` Testing Posture (lista fechada) |
| C-06 | Plus Jakarta Sans e JetBrains Mono servidas pelo próprio app via `next/font`, porque a CSP só aceita fonte do próprio site | canvas; `team.md` Code Style ("Ícones e fontes") |
| C-07 | Os textos, `data-testid`, papéis e a estrutura que os specs leem não mudam; os 105 casos de ponta a ponta continuam verdes sem mudar specs | intent-statement (Q3, Q8); `team.md` Testing Posture |
| C-08 | O piso de 80% do Jest continua em cada app; o teste de contraste passa a cobrir as duas paletas | `team.md` Testing Posture; intent-statement (Q3) |
| C-09 | Nenhuma tela rola para o lado em 360 px, nos dois temas | `project.md` Code Style; `team.md` Testing Posture |
| C-10 | A escolha do tema fica no navegador (`localStorage`), por aparelho; nada novo no servidor, na API nem no banco | Q2 |

## Produto e escopo

| ID | Restrição | Origem |
|---|---|---|
| C-11 | Tema claro sempre na primeira visita; o escuro só pelo botão "Tema escuro" | Q1 |
| C-12 | O `apps/admin` tem o mesmo comportamento de tema, com a marca grafite do canvas | Q4 |
| C-13 | Os selos seguem as seis variantes do canvas, sem ícone; o símbolo de hoje só sai onde nenhum spec nem teste Jest lê aquele texto, e os demais casos ficam listados para o fundador | canvas; Q5 |
| C-14 | Telas fora do canvas recebem o tema novo nos dois temas, pelo guia de estilo, sem layout novo | intent-statement (Q9) |
| C-15 | Regras de negócio, rotas e contrato da API não mudam; PAPER e REAL nunca somados; dado ausente como `unknown`, nunca zero | intent-statement (Q8); `project.md` Forbidden e Mandated |
| C-16 | Acessibilidade básica do beta nos dois temas: teclado, foco visível, rótulos visíveis, contraste legível e cor sempre com texto | `project.md` Corrections; intent-statement (Q3) |

## Organizacionais

| ID | Restrição | Origem |
|---|---|---|
| C-17 | Sem data fixa, mas antes da publicação na AWS e dos convites; a publicação espera a reestilização | Q6 |
| C-18 | Um run do `captures` por parte e um antes da publicação, nos dois temas (cerca de 1,5 a 2 h de minutos do Actions cada) | Q7 |
| C-19 | Só o fundador altera `.github/workflows/` e as linhas de spec do `scripts/verify.sh` | `team.md` Way of Working |
| C-20 | A revisão visual é do fundador, sobre as capturas de todas as telas, nos dois temas, no fim de cada parte | intent-statement (Q10) |

## Regulatórias

Nenhuma nova: a troca é só de visual, sem dado pessoal novo nem mudança na AWS. Os textos legais e os avisos obrigatórios continuam como estão (C-15).
