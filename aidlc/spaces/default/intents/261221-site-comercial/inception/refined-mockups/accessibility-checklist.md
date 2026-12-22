# Lista de acessibilidade

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` NFR2 (estágio `requirements-analysis/`); `stories.md` US1.4 e US4.1 (estágio `user-stories/`); `team-practices.md` (estágio `practices-discovery/`), WCAG 2.1 AA no site e nível básico do beta no admin; `wireframes.md` (estágio `rough-mockups/`).
- `mockups.md` e `interaction-spec.md` deste estágio; respostas Q2 a Q4.

## Site (WCAG 2.1 AA, nos dois temas)

| Critério | Como o desenho atende | Como se confere |
|---|---|---|
| 1.1.1 Conteúdo não textual | Prévia e "Resultado por modo" com `role="img"` e nome acessível; ícones decorativos com `aria-hidden` | axe; leitura do HTML |
| 1.3.1 Informação e relações | Um h1; h2 por seção (menos "Em resumo", com nome acessível); h3 nos cartões e perguntas; `header`, `nav` "Seções do site", `main`, `footer`; listas em `ul`/`ol` | axe; spec confere a árvore de títulos |
| 1.3.5 Propósito do campo | `autocomplete="email"` no campo | teste Jest |
| 1.4.1 Uso de cor | Mensagens com ícone e texto; variação com ▲/▼ e sinal | revisão das capturas |
| 1.4.3 Contraste | Texto 4,5:1 nas duas paletas, inclusive faixa de segurança, etiquetas e mensagens | teste de contraste do site |
| 1.4.10 Refluxo | Sem rolagem lateral em 320 e 360 px; prévia rola na própria região | spec em 320, 360 e 768 px |
| 1.4.11 Contraste de não texto | Borda do campo e anel de foco 3:1 | teste de contraste |
| 1.4.12 Espaçamento do texto | Sem altura fixa em blocos de texto | revisão |
| 2.1.1 Teclado | Todo controle alcançável e operável pelo teclado | spec de teclado |
| 2.4.1 Pular blocos | "Pular para o conteúdo" como primeiro foco | spec (AC1.4.1) |
| 2.4.3 Ordem do foco | Segue a ordem visual (`mockups.md` T3) | spec |
| 2.4.7 Foco visível | Anel do tema em todo controle | captura com foco; axe |
| 2.5.5 Alvo (boa prática) | 44 px nos controles, como o canvas | revisão |
| 3.1.1 Idioma da página | `lang="pt-BR"` | axe |
| 3.3.1 Identificação do erro | Mensagem em texto junto do campo, `aria-invalid` | Jest e spec |
| 3.3.2 Rótulos | Rótulo visível "Seu e-mail" | axe |
| 4.1.2 Nome, função, valor | Botão de tema com `aria-pressed`; perguntas com `aria-expanded` e `aria-controls` | axe; Jest |
| 4.1.3 Mensagens de status | Sucesso e falha em `role="status"`; foco conforme `interaction-spec.md` | spec com leitura da região |

Portão: o spec de ponta a ponta roda o axe na página nos dois temas e falha em qualquer violação (`team-practices.md`, Q8).

## Admin: Lista de espera (nível básico do beta)

| Item | Como o desenho atende |
|---|---|
| Teclado | Todas as ações e diálogos operáveis pelo teclado; Esc fecha o diálogo |
| Foco visível | Anel do kit do admin |
| Rótulos | Botões com nome que inclui o e-mail ("Emitir convite para …") |
| Estrutura | Um h1; tabelas com cabeçalhos de coluna e `caption`; diálogos com nome acessível e foco preso |
| Foco depois da ação | Linha seguinte ou h1 (AC4.2.5, AC4.3.4) |
| Avisos | Sucesso, erro e "pedido já saiu" em `role="status"` |
| Cor | Erros com texto, nunca só cor |
| 360 px | Resumo e lista em `TableScroll` com nome acessível; página sem rolagem lateral |

## Sem JavaScript

- Todo o conteúdo legível; perguntas abertas como títulos; frase no lugar do formulário; nenhum controle que não funciona aparece (US1.6).
