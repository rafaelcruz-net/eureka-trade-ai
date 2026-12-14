# Lista de acessibilidade — Fidelidade ao canvas

Respostas Q1 a Q5 com A e resumo confirmado em 2026-12-13 [Q1] [Q5].

Base: `refined-mockups-questions.md` desta pasta (Q1 a Q5, todas com A, e o resumo confirmado) [Q1] [Q2] [Q3] [Q4] [Q5], `inception/requirements-analysis/requirements.md` (FR4 a FR10, FR20, FR23; NFR11, NFR12), `inception/user-stories/stories.md`, `inception/practices-discovery/team-practices.md` (Testing Posture: "Contraste nos dois temas", "Acessibilidade", "Troca de visual que segue um canvas aprovado"), `ideation/rough-mockups/wireframes.md` ("Acessibilidade em todas as telas") e `mockups.md`, `interaction-spec.md` e `design-system-mapping.md` desta pasta [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: as perguntas de `refined-mockups-questions.md`, nesta pasta.

O alvo do beta é a acessibilidade básica nos dois temas: teclado, foco visível, rótulos visíveis, contraste legível e cor sempre com texto ou ícone (`project.md`, Corrections). O WCAG 2.1 AA completo é exigido antes de abrir ao público e fica fora deste intent. Não há portão automático de acessibilidade na CI (`team.md`, Testing Posture). Cada item diz como é conferido.

## Perceptível

| Item | Critério | Como é conferido |
|---|---|---|
| Contraste do texto | 4,5:1 em todo par de texto e fundo, nas duas paletas, inclusive os pares das variáveis novas (`--hero`, `--row-selected`, `--segment-active`, `--option-selected`) | teste de contraste do Jest de cada app |
| Contraste de controles | 3:1 na borda de campo e botão e no anel de foco, nas duas paletas | teste de contraste do Jest |
| Paridade das paletas | as duas paletas declaram as mesmas variáveis, inclusive as novas | teste de paridade do `theme.test.ts` |
| Cor nunca sozinha | variação com ▲ ou ▼ e sinal; selos com texto; erro do campo com texto; tendência com texto e seta | revisão das capturas; testes Jest |
| Ícones | `lucide-react` com `aria-hidden`, sempre ao lado de texto ou dentro de controle com nome [Q1] | testes Jest do menu; ESLint |
| "desconhecido" | texto visível no selo neutro, nunca zero | testes Jest e spec da fatia |
| Texto-base | 15 px com altura de linha 1,5, legível nos dois temas [Q2] | revisão das capturas |

## Operável

| Item | Critério | Como é conferido |
|---|---|---|
| Pular para o conteúdo | primeira parada do Tab em toda tela dos dois apps, inclusive a entrada | specs existentes; spec da fatia |
| Teclado | toda ação funciona pelo teclado: busca com Enter, "Mais filtros" com Enter e Espaço, linhas da tabela, link do detalhe, "Limpar busca" | specs de ponta a ponta; testes Jest |
| Ordem do Tab | a da seção "Teclado e foco" de `interaction-spec.md`, igual à ordem visual nas duas larguras [Q3] [Q4] | spec da fatia; testes Jest |
| Foco visível | anel de 2 px na cor primária (grafite no admin), 2 px de afastamento, nas duas paletas | teste de contraste; revisão das capturas |
| Foco previsível | escolher uma linha não move o foco [Q4]; "Limpar busca" devolve o foco ao campo; erro do campo leva o foco ao campo | testes Jest |
| Diálogos e painel | captura do foco, Esc fecha, o foco volta ao gatilho | specs existentes |
| Alvos | itens do menu, botões e campos com pelo menos 44 px; seletor de período com 32 px, como na prancheta | revisão das capturas em 360 px |
| Movimento | nenhuma animação nova; `prefers-reduced-motion` zera as de hoje [Q5] | revisão do `theme.css` |

## Compreensível

| Item | Critério | Como é conferido |
|---|---|---|
| Idioma | `lang="pt-BR"` no `<html>` | testes existentes |
| Rótulos visíveis | "Buscar token" e os 6 campos de "Mais filtros" com rótulo acima; o placeholder nunca é o nome | testes Jest |
| Erro de entrada | mensagem do catálogo abaixo do campo, que diz o formato aceito, ligada por `aria-describedby`, com `aria-invalid="true"` | testes Jest do scanner |
| Textos no catálogo | todo texto, inclusive `aria-label`, vem do catálogo e entra na varredura de termos proibidos dos dois apps | `prohibited-terms.test.ts` nos dois apps |
| Navegação consistente | o mesmo menu, com os mesmos ícones, e o mesmo topo em todas as telas com sessão [Q1] | revisão das capturas |

## Robusto

| Item | Critério | Como é conferido |
|---|---|---|
| Estrutura | um h1 por tela, no `header`; `nav`, `main` e `footer`; tabelas com `tbody`, `tr` e `td` | specs existentes; spec da fatia |
| Elementos nativos | o campo de busca é `<input type="search">`; "Mais filtros" é `<button>`; os campos que os testes dirigem continuam nativos | testes Jest; ESLint |
| Abas que são páginas | as abas legais e as do REAL do admin são links num `nav` com `aria-current="page"`, não `role="tab"` | testes Jest do admin |
| Sem estilo inline | nenhum `style=`, nenhum `<style>` sem nonce; ícones com atributos SVG | ESLint (`react/forbid-dom-props`) e spec de CSP |

## Larguras

| Item | Critério | Como é conferido |
|---|---|---|
| 360 px e 320 px | nada rola para o lado nos dois temas; tabelas largas rolam dentro de `TableScroll` (`role="region"`, `aria-label`, `tabIndex=0`) | specs de largura existentes; capturas em 360 px (NFR11) |
| Entrada em 360 px | painel compacto em cima, cartão embaixo, na ordem do HTML; nenhum texto escondido [Q3] | spec da fatia; capturas |
| Scanner abaixo de 1280 px | detalhe abaixo da tabela, sem acompanhar a rolagem [Q4] | capturas em 360 px |
| Zoom | o texto continua legível com zoom de 200% em 1280 px | revisão do fundador; sem portão automático |

## Por parte (B1 a B5)

### B1 — Base comum (US1.1 a US1.6)

- [ ] Contraste das duas paletas com as seis variáveis novas criadas por decisão do fundador de 2026-12-13 [desc] (`--hero`, `--hero-border`, `--row-selected`, `--segment-active`, `--option-selected`, `--trend-flat`) passando no Jest dos dois apps, antes de qualquer tela usar a variável.
- [ ] "Pular para o conteúdo" como primeira parada do Tab na entrada e nas telas com sessão.
- [ ] Menu do web com os seis ícones de 20 px e traço 1,8, todos com `aria-hidden`; o nome de cada link é o texto do item; `aria-current="page"` no item ativo [Q1].
- [ ] h1 no `header`, único por tela, com o selo do modo em texto ao lado (FR4.1, FR4.6).
- [ ] "desconhecido" em texto visível no selo neutro.
- [ ] Entrada: `section` "Sobre o MemeTrade" com nome do catálogo; a frase do painel não é heading; único h1 "Entrar"; lista "Carteiras disponíveis" com nome do catálogo; os links "Termos de uso" e "Política de privacidade" abrem as páginas públicas; 360 px compacto sem rolagem lateral [Q3].
- [ ] Rodapé legal em `<footer>` com os links alcançáveis pelo teclado.

### B2 — Scanner e painel (US2.1 a US2.5)

- [ ] Campo "Buscar token" com rótulo visível, Enter aplicando, erro com `aria-invalid` e `aria-describedby`, foco no campo ao errar.
- [ ] "Mais filtros" com `aria-expanded` e `aria-controls`; o bloco com `role="group"` e nome; foco no botão ao abrir e fechar; bloco logo depois do botão no Tab.
- [ ] "Carregando a lista…" anunciado por `aria-live="polite"`; "Nenhum token encontrado para "<termo>"." visível; "Limpar busca" devolvendo o foco ao campo.
- [ ] Linha escolhida com `aria-selected="true"` e o fundo de linha escolhida, sem mover o foco [Q4].
- [ ] Detalhe como `aside` com `aria-labelledby` no h2 do token; seletor 1h, 4h e 1D com `aria-pressed`; Risco sem número quando a cobertura é insuficiente.
- [ ] "Criar bot PAPER com este token" é link (anunciado como link), alcançável no fim do detalhe nas duas larguras.
- [ ] Painel: cartões PAPER e REAL com selo em texto, sem soma; variação com seta e sinal.

### B3 — O resto do PAPER (US3.1 a US3.3)

- [ ] Etapa 1 do assistente com `fieldset` e `legend` em Modo, Estratégia modelo e "Como o bot escolhe os tokens"; rádios nativos; cartão marcado com `--option-selected` e o rádio marcado visível.
- [ ] P&L com os blocos PAPER e REAL em h2 próprios e selos em texto; total em Mono 500 com sinal.
- [ ] Convite e novo aceite com as caixas de aceite nativas e rótulos visíveis.
- [ ] Termos e privacidade com o índice "Nesta página" num `nav` com nome.

### B4 — As 5 telas do REAL do web (US4.1)

- [ ] Selo "REAL" em texto junto do h1 em todas as telas.
- [ ] Abas "Ordens" e "Condicionais" como `tablist`, com `aria-selected` e o teclado de hoje, e a aba ativa em `--segment-active`.
- [ ] Valores em SOL com sinal e seta, nunca só cor; o saque para a carteira principal sempre alcançável pelo teclado.
- [ ] Diálogo "Voltar para Assinada" com captura do foco e Esc.

### B5 — O `apps/admin` (US5.1 a US5.4)

- [ ] Menu do admin com os ícones de hoje em traço 1,8, `aria-hidden`, `aria-current="page"` no item ativo [Q1].
- [ ] Nota fixa ligada ao h1 por `aria-describedby`.
- [ ] Abas do REAL e abas legais como links num `nav` com `aria-current="page"`.
- [ ] Contraste da cor grafite da marca nas duas paletas (texto 4,5:1, anel 3:1).
- [ ] Páginas legais públicas com "Pular para o conteúdo", `header`, `main` e `footer`, sem a moldura logada.
- [ ] O elemento `data-state="known|unknown"` do `SystemStatusPage` continua próprio, com o estado também em texto.

## Fora do alvo do beta

- Auditoria automática (axe, Lighthouse) na CI.
- Teste com leitor de tela em cada tela: o critério do beta são os anúncios das peças novas (busca, "Mais filtros", detalhe, link do botão, entrada), conferidos nos testes Jest.

## Assumptions & Open Questions

None.
