# Esboços de Tela — Excluir bot e descoberta automática pelo scanner

Base: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md`, `ideation/scope-definition/intent-backlog.md` e `rough-mockups-questions.md`.

Valem para todas as telas: tema escuro, português do Brasil, foco visível, rótulos visíveis, cor sempre com texto ou ícone, e largura de 360 px sem rolagem lateral (tabelas largas rolam dentro de `TableScroll`). Os nomes de botão abaixo são provisórios.

## T1 — Assistente de criação, etapa 2 de 5: Estratégia e tokens (`/bots/new/[botId]`) — P1, P4

```
+------------------------------------------------+
| Etapa 2 de 5: Estratégia e tokens   [SIMULADO] |
+------------------------------------------------+
| Como o bot escolhe os tokens?                  |
| (o) Descoberta automática (recomendado)        |
|     O bot procura tokens no scanner a cada     |
|     ciclo, até 10 por vez.                     |
|     Filtros em uso:                            |
|       Liquidez >= [valor padrão]               |
|       Volume 24 h >= [valor padrão]            |
|       Idade >= [valor padrão] min              |
|       Risco <= [valor padrão]                  |
|     [ Usar meus filtros ]                      |
| ( ) Escolher tokens pelo mint                  |
|     Mint [______________] [Adicionar]          |
|                                                |
|            [ Voltar ]   [ Continuar ]          |
+------------------------------------------------+
```

- "Descoberta automática" vem marcada por padrão (Q3). "Usar meus filtros" abre os mesmos campos com os valores padrão já preenchidos para o usuário editar (até 5 filtros).
- Estados: carregando os filtros padrão (esqueleto), erro ao ler os filtros (mensagem e "Tentar de novo"; "Continuar" desativado), filtro padrão com valor ausente (`unknown` escrito, nunca 0).
- No REAL, o selo mostra `[REAL]` e a mesma opção vale (scope-document).
- Nenhum texto promete bons tokens nem lucro.
- Acessibilidade: h1 "Novo bot", h2 da etapa; landmarks header, main, nav; a entrada pelo teclado começa no grupo de rádio "Como o bot escolhe os tokens?".

## T2 — Tela do bot (`/bots/[botId]`) — P1, P2, P4, P5

```
+------------------------------------------------+
| < Bots   Momentum 1    [SIMULADO]  Ativo       |
| [Pausar] [Parar] [Excluir]                     |
+------------------------------------------------+
| [Descoberta automática]                        |
| Filtros em uso: Liquidez >= X, Volume >= Y ... |
| Tokens do último ciclo (fonte: scanner,        |
| 01/12 14:32):                                  |
|  +------------------------------------------+  |
|  | Token  | Liquidez | Volume 24h | Risco   |  |
|  | ABC    | 120.000  | 45.000     | baixo   |  |
|  | DEF    | 98.000   | unknown    | médio   |  |
|  +------------------------------------------+  |
| Operações | P&L (bloco do próprio modo)        |
+------------------------------------------------+
```

- O selo "Descoberta automática", os filtros em uso e os tokens do último ciclo, com fonte e horário (Q4). Um campo sem dado aparece como `unknown`.
- Antes do primeiro ciclo: "Ainda procurando tokens. O primeiro ciclo roda em alguns minutos."
- Um ciclo sem token que passe nos filtros: "Nenhum token passou nos filtros neste ciclo."
- "Excluir" fica junto de pausar e parar (Q1). No REAL, ele fica desativado enquanto o bot não está parado ou tem posição aberta, com o motivo escrito ao lado.
- Acessibilidade: h1 com o nome do bot; a tabela tem cabeçalhos de coluna e rola dentro de uma região própria em 360 px.

## T3 — Lista de bots (`/bots`) — P2

```
+------------------------------------------------+
| Bots          [Todos] [Simulado] [Real]  [+Novo]|
+------------------------------------------------+
| Momentum 1   SIMULADO  Ativo    [...]          |
| Faixa 2      REAL      Parado   [...]          |
| Rascunho 3   SIMULADO  Rascunho [...]          |
+------------------------------------------------+
  [...] -> menu: Abrir | Pausar | Parar | Excluir
```

- Cada linha tem um menu com "Excluir" (Q1). Bots excluídos saem da lista.
- Lista vazia: "Você ainda não tem bots." com "Criar bot".

## T4 — Confirmação de exclusão (diálogo) — P2, P3

```
+--------------------------------------------+
| Excluir "Momentum 1"?                      |
| O bot sai da sua lista. As operações e o   |
| resultado já registrados continuam         |
| guardados.                                 |
|            [ Cancelar ]  [ Excluir bot ]   |
+--------------------------------------------+
```

Para o rascunho que nunca operou:

```
+--------------------------------------------+
| Apagar o rascunho "Rascunho 3"?            |
| Esta ação não pode ser desfeita.           |
|            [ Cancelar ]  [ Apagar ]        |
+--------------------------------------------+
```

- Todo bot pede confirmação (Q2). O foco começa em "Cancelar"; Esc fecha; ao fechar, o foco volta ao botão que abriu o diálogo.
- Erros: bot REAL não parado ou com posição aberta ("Pare o bot e espere as posições fecharem antes de excluir."); falha de rede (mensagem e "Tentar de novo").

## T5 — Aviso "Desfazer" — P3

```
+--------------------------------------------+
| Bot "Momentum 1" excluído.   [ Desfazer ]  |
+--------------------------------------------+
```

- Aparece logo depois de excluir um bot marcado, por alguns segundos (Q3 do Escopo); não aparece para o rascunho apagado.
- Anunciado por `aria-live="polite"`; "Desfazer" é alcançável pelo teclado.
- Desfazer devolve o bot à lista no mesmo estado de antes.

## T6 — Admin: filtro padrão (tela nova) — P6

```
+------------------------------------------------+
| Filtro padrão da descoberta automática         |
+------------------------------------------------+
| Liquidez mínima   [________]                   |
| Volume 24 h mín.  [________]                   |
| Holders mínimos   [________]                   |
| Idade mínima (min)[________]                   |
| Risco máximo      [________]                   |
|                          [ Salvar ]            |
+------------------------------------------------+
| Histórico                                      |
| 01/12 14:00  admin 8C9D…waLR  Liquidez 10k->20k|
+------------------------------------------------+
```

- Tela nova, com os campos do filtro e o histórico das mudanças (Q5). Cada mudança é auditada.
- Validação em cada campo (número não negativo, decimal), com a mensagem abaixo do campo.
- Acessibilidade: h1 da tela; rótulo visível em cada campo; o histórico é uma tabela com cabeçalhos.

## Assumptions & Open Questions

- Os valores iniciais do filtro padrão, mostrados como "[valor padrão]", serão escolhidos na etapa de requisitos. [assumption]
- O que o P&L mostra de um bot excluído será decidido na etapa de requisitos. [assumption]
- Quantos segundos o aviso "Desfazer" fica na tela será decidido na etapa de requisitos. [assumption]
