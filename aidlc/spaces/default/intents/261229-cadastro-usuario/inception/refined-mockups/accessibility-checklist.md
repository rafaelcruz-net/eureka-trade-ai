# Acessibilidade das telas do cadastro

Fontes: NFR9 de `requirements.md`, os critérios AC2.1.5, AC3.1.3, AC4.2.7, AC5.3.3, AC6.1.8 e AC6.3.3 de `stories.md`, e `team-practices.md`. A lista segue a WCAG 2.1 AA.

## Conferido nas pranchetas em 2026-12-29

| Item | Resultado |
|---|---|
| Contraste dos textos, 4,5:1, nos dois temas | Passou em 1130 textos por tema; botões desativados ficam de fora |
| Página sem rolagem lateral em 1200 e 360 px | Passou nas 44 molduras |
| Botões e campos com pelo menos 44 px de altura | Passou |
| Rótulo visível em todo campo | Passou |

A conferência foi automática, no Chromium, sobre as pranchetas. Teclado e leitor de tela não foram testados nelas.

## A conferir no código

| Item | WCAG | Como |
|---|---|---|
| Erro escrito e ligado ao campo | 3.3.1, 3.3.3, 1.3.1 | Teste de cada campo |
| Foco no primeiro campo com erro | 2.4.3 | Teste do formulário e spec de ponta a ponta |
| Título recebe o foco ao mudar de passo | 2.4.3 | Teste da entrada |
| Avisos anunciados sem mover o foco | 4.1.3 | `role="status"` e `role="alert"` |
| Situação dita em texto, não só na cor | 1.4.1 | Texto do selo |
| Diálogo prende o foco e o devolve | 2.1.2, 2.4.3 | Teste de cada diálogo |
| Tabela com cabeçalhos e região com foco | 1.3.1, 2.1.1 | `TableScroll` |
| Botões da lista com o nome da pessoa | 2.4.6 | Nome acessível de cada botão |
| Foco visível, 3:1 | 2.4.7, 1.4.11 | Teste de contraste de hoje |
| Campo CPF que aparece ou some avisa | 3.2.2 | A ajuda do país diz isso antes |
| Finalidade dos campos | 1.3.5 | `autocomplete` com `name`, `email`, `country` e `bday` |
| 320 e 360 px sem rolagem da página | 1.4.10 | Spec de ponta a ponta |

O CPF usa `autocomplete="off"`, para pedir ao navegador que não o guarde.

## O que não atende à WCAG 2.1 AA

| Item | WCAG | Situação |
|---|---|---|
| Borda dos campos do app abaixo de 3:1 | 1.4.11 | Decisão anterior do fundador para todo o visual do app; as telas novas seguem o mesmo campo. Cada campo tem rótulo, e o erro tem borda de 2 px e texto. |

Deve ser resolvido antes de abrir o produto ao público, quando a WCAG 2.1 AA completa passa a valer (`project.md`).
