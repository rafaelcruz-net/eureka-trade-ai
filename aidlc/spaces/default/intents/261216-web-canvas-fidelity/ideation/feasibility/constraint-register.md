# Registro de Restrições: fidelidade do app web ao canvas

Origem: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` e as regras do projeto em `aidlc/spaces/default/memory/`.

## Técnicas

| ID | Restrição | Origem |
|---|---|---|
| C-01 | Só o visual do `apps/web` muda; ficam fora o `apps/admin`, a API, o backend, o banco, os contratos e as regras de negócio | Declaração do intent (Q7 da captura) |
| C-02 | As 21 pranchetas do app entram, cada tela nos dois temas; o escuro segue a prancheta escura quando existe e, nas demais, a paleta escura do canvas | Q1 |
| C-03 | As regras de base do `globals.css` do app que mudam o visual saem, como no admin; o foco visível fica | Q2 |
| C-04 | O kit de `src/components/ui` só muda nos dois apps onde o visual do admin fica igual; nos demais casos, variante própria do app, listada no teste de paridade | Q3 |
| C-05 | A CSP estrita do `apps/web` não é afrouxada; nada usa estilo inline; o visual é feito com classes do Tailwind e variáveis do tema; o que não der vai para a lista de desvios do fundador | Q6; `project.md` (Forbidden); `team.md` (Sem estilo inline) |
| C-06 | Cores, fontes, raios e espaçamentos ficam no arquivo de tema; nenhuma cor solta numa classe | `team.md` (Tema num lugar só) |
| C-07 | Fontes só por `next/font/local`, a partir dos arquivos WOFF2 do próprio app; nenhum pacote novo de produção sem decisão do fundador | `team.md` (Ícones e fontes; Lista fechada de dependências) |
| C-08 | Textos só no catálogo do app, inclusive `aria-label`; a varredura de termos proibidos continua | `team.md` (Textos só no catálogo) |
| C-09 | Em 360 px, a página nunca rola para o lado; tabela larga rola na própria região | `project.md` (Code Style) |

## Qualidade e testes

| ID | Restrição | Origem |
|---|---|---|
| C-10 | Ficam os `data-testid`, os `id`, os papéis e a estrutura que os specs leem; textos e rótulos seguem o canvas e os testes mudam junto | Q5; `team.md` (Troca de visual que segue um canvas aprovado) |
| C-11 | Nenhum caso se perde contra a referência medida no commit de partida deste intent; o piso de 80% de cobertura continua | Q5; `team.md` (Piso de cobertura) |
| C-12 | Cada parte fecha com um run do `captures` só com as telas da parte, nos dois temas, comparado com as pranchetas e aprovado pelo fundador; no fim do intent, um run completo | Q4; declaração do intent (Q10 da captura) |
| C-13 | As telas do REAL são comparadas pelo `captures`, com respostas simuladas | Q7 |
| C-14 | A prova de cada ponto de controle continua sendo o run verde do `ci` do commit, somada à comparação visual da C-12 | `team.md` (Verificação dos pontos de controle) |

## Organizacionais

| ID | Restrição | Origem |
|---|---|---|
| C-15 | Sem data marcada; a publicação na AWS e os convites esperam o fim do intent | Q8 |
| C-16 | Os minutos do Actions dos runs do `captures` ficam por conta do fundador | Q8 |
| C-17 | Só o fundador altera os arquivos de `.github/workflows/` | `team.md` (Cobertura da CI) |

## Regulatórias

Nenhuma restrição regulatória nova: o intent não toca dado pessoal, termos, LGPD, dinheiro nem a carteira. Os textos de termos e privacidade continuam vindo do catálogo da API.
