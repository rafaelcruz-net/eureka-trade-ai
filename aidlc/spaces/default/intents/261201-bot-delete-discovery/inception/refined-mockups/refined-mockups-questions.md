# Mockups Refinados — Perguntas

Os esboços T1 a T6 da Ideação, os requisitos (FR1 a FR10) e as histórias (US1.1 a US5.4) já decidem quase tudo. As perguntas abaixo fecham o que falta para os mockups.

## Q1. [Design] Que componentes as telas novas usam?

Hoje os apps usam CSS próprio (`globals.css`), sem biblioteca de componentes. O novo visual comercial (Tailwind e shadcn/ui) ficou para um intent próprio.

A. Os componentes e estilos que os apps já têm. Os componentes novos (aviso "Desfazer", diálogo de exclusão, painel de filtros) seguem o mesmo padrão, para o intent do visual trocar tudo de uma vez depois
B. Começar a usar shadcn/ui nas telas novas deste trabalho
X. Other (please specify)

[Answer]: A

## Q2. [Design] Para quais larguras de tela os mockups são desenhados?

A. As duas que o app já usa: celular (360 px) e computador (1024 px ou mais), com o tablet seguindo o layout do celular até 1023 px
B. Três: celular, tablet (768 px) e computador
X. Other (please specify)

[Answer]: A

## Q3. [Design] Onde fica a ação "Encerrar posições" de um bot parado com posição aberta?

A. No diálogo que recusa a exclusão (botão "Encerrar posições", que abre a própria confirmação) e na tela do bot parado, junto das outras ações
B. Só na tela do bot; o diálogo de exclusão apenas explica o que fazer
X. Other (please specify)

[Answer]: A

## Q4. [Design] Como é a confirmação do administrador ao afrouxar o filtro padrão?

A. Um diálogo que lista cada campo afrouxado (valor atual e valor novo) e quantos bots PAPER e REAL em descoberta serão afetados, com "Cancelar" focado e "Salvar mesmo assim"
B. Só uma frase de aviso com a contagem de bots, sem listar os campos
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- As telas novas usam os componentes e estilos atuais dos apps; os componentes novos seguem o mesmo padrão, e o intent do visual comercial troca tudo depois (Q1)
- Mockups para celular (360 px) e computador (1024 px ou mais); o tablet segue o celular até 1023 px (Q2)
- "Encerrar posições" fica no diálogo que recusa a exclusão e na tela do bot parado com posição aberta (Q3)
- Ao afrouxar o filtro padrão, o administrador vê um diálogo com cada campo afrouxado (atual e novo) e quantos bots PAPER e REAL serão afetados, com "Cancelar" focado (Q4)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
