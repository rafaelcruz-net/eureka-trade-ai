# Lista de acessibilidade — Reestilização v2

Base: `inception/requirements-analysis/requirements.md` (NFR1, NFR7, NFR8), `inception/user-stories/stories.md`, `inception/practices-discovery/team-practices.md` (Testing Posture: "Contraste nos dois temas", Acessibilidade), `ideation/rough-mockups/wireframes.md` (Acessibilidade em todas as telas), `ideation/rough-mockups/user-flow.md`, `mockups.md`, `interaction-spec.md` e `design-system-mapping.md` desta etapa.

O alvo do beta é a acessibilidade básica nos dois temas: teclado, foco visível, rótulos visíveis, contraste legível e cor sempre com texto (`project.md`, Corrections; C-16). O WCAG 2.1 AA completo é exigido antes de abrir ao público e fica fora deste intent. Cada item diz como é conferido.

## Perceptível

| Item | Critério | Como é conferido |
|---|---|---|
| Contraste do texto | 4,5:1 em todo par de texto e fundo, nas duas paletas, inclusive os seis selos | teste de contraste do Jest (NFR1) |
| Contraste de controles | 3:1 na borda de campo e botão e no anel de foco, nas duas paletas | teste de contraste do Jest |
| Cor da marca do admin | grafite a 4,5:1 (texto sobre ela) e a 3:1 (anel), nas duas paletas | teste de contraste do Jest |
| Cor nunca sozinha | selos com texto; variação com ▲ ou ▼ e sinal; erro com texto | revisão das capturas; testes Jest dos selos |
| Ícones | `lucide-react` com `aria-hidden`, sempre ao lado de texto ou dentro de controle com nome | ESLint e testes Jest existentes |
| Glifos no h1 | "◆" e "◇" com `aria-hidden` | testes Jest existentes |
| `color-scheme` | cada paleta declara o próprio, para os controles nativos acompanharem o tema | teste de paridade do tema |

## Operável

| Item | Critério | Como é conferido |
|---|---|---|
| Teclado | toda ação funciona pelo teclado, inclusive o "Tema escuro" (Enter e Espaço) | specs de ponta a ponta existentes; teste Jest do `ThemeToggle` |
| Foco visível | anel de 2 px com 2 px de afastamento na cor primária (grafite no admin), nas duas paletas (Q4) | teste de contraste; revisão das capturas |
| Pular para o conteúdo | o link de hoje continua como o primeiro foco, só com o visual novo | specs existentes |
| Diálogos e painel | captura do foco, Esc fecha, o foco volta ao gatilho | specs existentes |
| Alvos de toque | botões e campos com pelo menos 44 px de altura | revisão das capturas em 360 px |
| Movimento | a troca de tema é imediata, sem animação (Q2) | teste Jest do `ThemeToggle` |

## Compreensível

| Item | Critério | Como é conferido |
|---|---|---|
| Idioma | `lang="pt-BR"` continua no `<html>` | testes existentes |
| Rótulos visíveis | campos com rótulo acima, nunca só placeholder | revisão das capturas |
| Navegação consistente | o mesmo menu e o mesmo topo em todas as telas com sessão | revisão das capturas |
| Erros | texto que diz o que aconteceu e a ação de hoje, no selo Erro | specs existentes |
| Estado do tema | o botão anuncia "pressionado" ou "não pressionado" (`aria-pressed`) | teste Jest do `ThemeToggle` |

## Robusto

| Item | Critério | Como é conferido |
|---|---|---|
| Estrutura | um h1 por tela, as mesmas regiões (`header`, `nav`, `main`) e as tabelas com `tbody`, `tr` e `td` | specs existentes (NFR5) |
| Elementos nativos | `<button>` no "Tema escuro"; `<select>`, rádio e caixa de seleção que os testes dirigem continuam nativos | ESLint e testes Jest |
| Sem estilo inline | nenhum `style=`, nenhum `<style>` sem nonce | ESLint (`react/forbid-dom-props`) e spec de CSP |

## Larguras

| Item | Critério | Como é conferido |
|---|---|---|
| 360 px e 320 px | nada rola para o lado nos dois temas; tabelas largas rolam dentro da própria região (`TableScroll`) | specs de largura existentes; capturas em 360 px (NFR7, NFR12) |
| Zoom | o texto continua legível com zoom do navegador em 200% em 1280 px | revisão do fundador; sem portão automático |

## Fora do alvo do beta

- Auditoria automática (axe, Lighthouse) na CI: não há portão de acessibilidade na CI por enquanto (`team.md`, Testing Posture).
- Teste com leitor de tela em cada tela: o critério do beta é o anúncio do botão do tema e dos selos, conferidos nos testes Jest.

## Assumptions & Open Questions

None.
