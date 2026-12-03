# Mockups Refinados — Excluir bot e descoberta automática

Base: `ideation/rough-mockups/wireframes.md` (T1 a T6), `ideation/rough-mockups/user-flow.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md` e `refined-mockups-questions.md` (Q1 a Q4).

Valem para todas as telas: tema escuro, textos em português do Brasil, componentes e estilos atuais dos apps (Q1), larguras de 360 px e de 1024 px ou mais (Q2), foco visível, rótulos visíveis, cor sempre com texto ou ícone, e nenhuma rolagem lateral em 360 px (tabelas largas rolam dentro de `TableScroll`). Nenhum texto promete lucro nem bons tokens (FR4.4).

Os cinco campos do filtro aparecem sempre com o mesmo nome, ordem e unidade (FR4.3):

| Ordem | Rótulo | Unidade | Regra |
|---|---|---|---|
| 1 | Liquidez | US$ | mínimo (≥) |
| 2 | Volume 24 h | US$ | mínimo (≥) |
| 3 | Holders | quantidade | mínimo (≥) |
| 4 | Idade | minutos | mínimo (≥) |
| 5 | Risco | pontuação 0 a 100 | máximo (≤) |

## M1 — Assistente, etapa 2 de 5: como o bot escolhe os tokens (US1.1, US1.4)

Celular (360 px):

```
+----------------------------------+
| Novo bot          [SIMULADO]     |
| Etapa 2 de 4: Tokens             |
+----------------------------------+
| Como o bot escolhe os tokens?    |
| (o) Descoberta automática        |
|     Recomendado para começar.    |
|     O bot procura tokens no      |
|     scanner a cada ciclo, até 10.|
|   Filtro padrão (versão 1)       |
|   Liquidez     >= US$ 50.000     |
|   Volume 24 h  >= US$ 100.000    |
|   Holders      >= 200            |
|   Idade        >= 60 min         |
|   Risco        <= 45             |
|   [ Usar meus filtros ]          |
| ( ) Escolher tokens pelo mint    |
|                                  |
| [ Voltar ]        [ Continuar ]  |
+----------------------------------+
```

- O PAPER tem 4 etapas; o REAL tem 5, porque ganha a etapa de confirmação (M3). O cabeçalho mostra o total do modo escolhido.
- "Descoberta automática" vem marcada (FR1.1). O valor do risco mostrado é o número guardado na versão vigente (FR3.4); "45" é ilustrativo.
- "Usar meus filtros" abre o editor de filtros (M2) com os valores do padrão já preenchidos.
- Computador (1024 px ou mais): as duas opções ficam lado a lado em cartões; o filtro padrão aparece dentro do cartão "Descoberta automática".
- Estados: carregando o filtro (esqueleto das cinco linhas); erro ao ler o filtro (mensagem, "Tentar de novo" e "Continuar" desativado); valor ausente aparece como `unknown`, nunca 0.

## M2 — Editor de filtros próprios (US1.4)

```
+----------------------------------+
| Meus filtros (até 5)             |
| Liquidez     [>=] [ 50000     ]  |
| Volume 24 h  [>=] [ 100000    ]  |
| Holders      [>=] [ 200       ]  |
| Idade (min)  [>=] [ 60        ]  |
| Risco        [<=] [ 45        ]  |
| Campo vazio = regra não usada.   |
| [ Usar filtro padrão ]           |
+----------------------------------+
```

- Até 5 regras; cada campo tem rótulo visível e erro escrito abaixo dele (número não negativo, decimal).
- Aviso fixo: "Tokens com dado `unknown` em qualquer campo ficam fora da descoberta." (FR2.3; Q5 das histórias).
- "Usar filtro padrão" volta ao padrão vigente (FR1.4).
- Todos os campos vazios: o bot usa o filtro padrão, e o editor mostra "Sem regras próprias: o bot vai usar o filtro padrão." (FR1.2).

## M3 — Assistente, etapa 5 de 5: confirmação do bot REAL em descoberta (US4.1)

```
+----------------------------------+
| Novo bot              [REAL]     |
| Etapa 5 de 5: Confirmar          |
+----------------------------------+
| ! Este bot escolhe sozinho os    |
|   tokens que compra, com o seu   |
|   SOL, dentro do filtro, dos     |
|   limites e da lista de bloqueio.|
| [ ] Entendo que o bot escolhe    |
|     sozinho os tokens que compra |
|     com o meu SOL                |
|                                  |
| [ Voltar ]   [ Criar bot ] (off) |
+----------------------------------+
```

- O aviso usa a caixa de alerta atual (borda âmbar e ícone "!"). "Criar bot" fica desativado até a caixa ser marcada, com o motivo lido pelo leitor de tela (FR5.1, FR5.2).
- A mesma confirmação aparece ao passar um bot REAL para o filtro padrão (FR5.3).

## M4 — Tela do bot (US1.2, US1.5, US2.1, US2.3)

Celular:

```
+----------------------------------+
| < Bots                           |
| Momentum 1  [SIMULADO]  Ativo    |
| [Pausar] [Parar] [Excluir]       |
+----------------------------------+
| Seleção: Descoberta automática   |
| Filtro padrão (versão 1)         |
| Liquidez >= US$ 50.000 · ...     |
| [ Ver os 5 filtros ]             |
+----------------------------------+
| Último ciclo: 02/12 11:32        |
| +------------------------------+ |
| | Token|Liq.|Vol|Hold|Idade|   | |  <- rola dentro
| |      |    |24h|    |     |Ris| |     da região
| | ABC  |120k|145k|900| 3 h | 30| |
| |  fonte: scanner, 11:31       | |
| +------------------------------+ |
| Operações | P&L do modo          |
+----------------------------------+
```

- Filtro em uso (padrão com versão, ou "Filtros próprios") e tokens do último ciclo com fonte, horário do dado e horário do ciclo (FR4.1, FR4.2).
- A tabela mostra os cinco campos do filtro, na ordem fixa, e, abaixo de cada token, a fonte e o horário do dado. Todos os horários aparecem no fuso do usuário (o servidor grava e envia em UTC), com o fuso no título da seção.
- Ação "Editar seleção" ao lado do filtro em uso, que abre M10.
- Estados da seção de tokens: antes do primeiro ciclo ("Ainda procurando tokens. O primeiro ciclo roda em alguns minutos."); ciclo sem token ("Nenhum token passou no filtro no último ciclo." — FR2.6); erro de leitura (mensagem e "Tentar de novo").
- Bot parado com posição aberta: aparece a ação "Encerrar posições" junto de "Excluir" (Q3), e a seção "Posições abertas" mostra cada posição, inclusive de tokens que saíram da seleção, marcados "fora da seleção" (FR2.8).
- "Excluir" aparece sempre; o que acontece ao clicar depende do estado (M5).

## M5 — Diálogos de exclusão (US2.1, US2.2, US2.3, US4.3)

Bot que pode ser excluído (`VALIDATED` ou `STOPPED`, sem posição):

```
+--------------------------------------+
| Excluir "Momentum 1"? (SIMULADO)     |
| O bot sai da sua lista. As operações |
| e o resultado já registrados         |
| continuam guardados e aparecem no    |
| P&L como "Excluído".                 |
|          [ Cancelar ]  [ Excluir ]   |
+--------------------------------------+
```

Rascunho que nunca operou:

```
+--------------------------------------+
| Apagar o rascunho "Rascunho 3"?      |
| Esta ação não pode ser desfeita.     |
|          [ Cancelar ]  [ Apagar ]    |
+--------------------------------------+
```

Bot que ainda não pode ser excluído (ativo, pausado, fechando ou com posição):

```
+--------------------------------------+
| Ainda não dá para excluir            |
| "Faixa 2" (REAL)                     |
| O bot precisa estar parado e sem     |
| posições abertas.                    |
| Agora: Parado, 2 posições abertas.   |
| [ Fechar ]  [ Encerrar posições ]    |
+--------------------------------------+
```

- O diálogo diz o nome, o modo e o que acontece com o histórico (FR6.2).
- A ação do diálogo "Ainda não dá para excluir" depende do estado:

  | Estado | Texto "Agora:" | Botão de ação |
  |---|---|---|
  | `ACTIVE` ou `PAUSED` | "Ativo" ou "Pausado" | "Parar o bot" |
  | `STOPPED` com posição | "Parado, N posições abertas" | "Encerrar posições" (Q3) |
  | `CLOSING_PENDING` | "Fechando posições" | nenhum; o texto diz "Espere o fechamento terminar e tente de novo." |

- Em todas as variantes, o foco começa em "Fechar" (ou "Cancelar"), Esc fecha, e enquanto o pedido está em envio ("Excluindo…") Esc e o clique fora não fecham o diálogo.
- Falha de rede: mensagem dentro do diálogo e "Tentar de novo". Conflito com outra ação ao mesmo tempo (409): "Este bot mudou enquanto você confirmava. Atualize e tente de novo." (Q6 das histórias).

## M6 — Encerrar posições (US2.3)

```
+--------------------------------------+
| Encerrar as posições de "Faixa 2"?   |
| O bot vende as 2 posições abertas,   |
| dentro dos limites e controles de    |
| risco. Pode levar alguns minutos.    |
|          [ Cancelar ]  [ Encerrar ]  |
+--------------------------------------+
```

- Depois de confirmar, a tela do bot mostra "Encerrando posições…" por posição e, quando terminam, habilita "Excluir".
- Se uma venda falha (RPC, Jupiter, sem rota de troca), a posição mostra o motivo escrito e "Tentar de novo"; o pedido repetido usa a mesma chave de idempotência.
- Com o REAL desligado ou o kill switch acionado, "Encerrar posições" continua disponível, como o saque. O diálogo avisa: "O REAL está pausado para novas compras; encerrar posições continua permitido."
- Posição que não consegue ser vendida depois das tentativas (token sem liquidez): a posição fica marcada "Sem rota de venda", o bot não pode ser excluído enquanto ela existir, e a tela explica isso. A decisão final sobre esse caso fica para o Functional Design.

## M7 — Lista de bots e aviso "Desfazer" (US2.1, US2.4, US3.2)

```
+----------------------------------+
| Bots   Ativos 1 · Total 2        |
| [Todos] [Simulado] [Real] [+Novo]|
+----------------------------------+
| Momentum 1  SIMULADO  Ativo [...]|
| Faixa 2     REAL      Parado[...]|
+----------------------------------+
| Bot "Teste 4" excluído.          |
| [ Desfazer ]               9 s   |
+----------------------------------+
```

- O menu [...] de cada linha tem "Excluir" (FR6.1). Bots excluídos não aparecem e não entram nas contagens (FR6.11).
- O aviso "Desfazer" fica 10 segundos, com contagem visível, e pausa com foco ou mouse (FR7.1, FR7.2). Não aparece para o rascunho apagado.
- Depois de excluir, o foco vai para o botão "Desfazer" do aviso; quando o aviso some, o foco vai para o título da lista "Bots".
- Uma segunda exclusão dentro dos 10 segundos substitui o aviso: só o último bot excluído pode ser desfeito, e o aviso diz qual.
- Desfazer que chega tarde: "Não foi possível desfazer: o tempo acabou." (FR7.4).
- Lista vazia: "Você ainda não tem bots." com "Criar bot".

## M8 — P&L com bot excluído (US3.1, US4.3)

```
+----------------------------------+
| Simulado (US$)                   |
| Momentum 1          +12,40       |
| Teste 4  [Excluído 01/12] -3,10  |
| Total do modo        +9,30       |
+----------------------------------+
| Real (SOL)                       |
| Faixa 2  [Excluído 30/11] +0,021 |
| Total do modo        +0,021      |
+----------------------------------+
```

- A marca "Excluído" é texto, não só cor, e traz a data da exclusão, que distingue bots com o mesmo nome. A linha do bot excluído não tem link (FR8.4). Os blocos nunca são somados (FR8.3).
- Um bot excluído que nunca teve ordem não aparece no P&L: ele não tem resultado. Desfazer a exclusão tira a marca "Excluído".

## M9 — Admin: filtro padrão (US5.1, US5.2)

```
+--------------------------------------------+
| Filtro padrão da descoberta    Versão 3    |
+--------------------------------------------+
| Liquidez mínima (US$)   [ 50000    ]       |
|   mínimo permitido: 10.000                 |
| Volume 24 h mín. (US$)  [ 100000   ]       |
|   mínimo permitido: 10.000                 |
| Holders mínimos         [ 200      ]       |
|   mínimo permitido: 50                     |
| Idade mínima (min)      [ 60       ]       |
|   mínimo permitido: 10                     |
| Risco máximo            [ 45       ]       |
|   não pode passar da faixa MÉDIA (45)      |
| A mudança vale no próximo ciclo para todos |
| os bots que usam o filtro padrão.          |
|                               [ Salvar ]   |
+--------------------------------------------+
| Histórico                                  |
| Versão | Quando (UTC)    | Quem   | Mudança|
| 3      | 02/12 14:00     | admin  | ...    |
+--------------------------------------------+
```

- Mínimos mostrados abaixo de cada um dos cinco campos; valor abaixo do mínimo é recusado com a mensagem abaixo do campo (FR10.5). Os cinco campos são obrigatórios; campo vazio mostra "Informe um valor.".
- Se outro administrador salvou uma versão nova enquanto a tela estava aberta, salvar é recusado com "O filtro mudou para a versão N enquanto você editava. Recarregue para ver a versão atual.".
- Ao afrouxar algum campo, abre o diálogo de confirmação (Q4):

```
+--------------------------------------+
| Afrouxar o filtro padrão?            |
| Liquidez: US$ 50.000 -> US$ 20.000   |
| Idade: 60 min -> 30 min              |
| Bots afetados: 14 PAPER, 1 REAL      |
| [ Cancelar ]   [ Salvar mesmo assim ]|
+--------------------------------------+
```

## M10 — Editar a seleção de um bot existente (US1.4, US4.1)

```
+----------------------------------+
| Editar seleção — Momentum 1      |
+----------------------------------+
| (o) Filtro padrão (versão 1)     |
| ( ) Meus filtros   -> editor M2  |
| ( ) Tokens pelo mint             |
|                                  |
| [ Cancelar ]        [ Salvar ]   |
+----------------------------------+
```

- Abre pela ação "Editar seleção" da tela do bot (M4).
- Vale nos estados em que a edição do bot já é permitida hoje (`DRAFT`, `VALIDATED`, `PAUSED` e `STOPPED`); num bot `ACTIVE`, a ação aparece desativada com o motivo "Pause o bot para editar a seleção.".
- Num bot REAL, passar para o filtro padrão (ou deixar a seleção vazia) mostra antes de salvar o mesmo aviso e a mesma caixa obrigatória da M3 (FR5.3). Se a API recusar por falta do aceite, a tela mostra "Confirme que entende que o bot escolhe sozinho os tokens antes de salvar.".
- Ao salvar, a tela do bot mostra a seleção nova; a mudança vale a partir do próximo ciclo.

## M11 — Bot excluído aberto por link

```
+----------------------------------+
| Bot não encontrado               |
| Ele pode ter sido excluído.      |
| [ Ver meus bots ]                |
+----------------------------------+
```

- Abrir pelo link a tela de um bot excluído (ou de outra conta) responde 404 e mostra esta tela, sem nenhum dado do bot (FR6.11, FR9.1).

## Responsividade

| Largura | Layout |
|---|---|
| até 1023 px | uma coluna; ações em linha que quebra; tabelas rolam dentro de `TableScroll` |
| 1024 px ou mais | conteúdo em largura máxima atual; cartões lado a lado no assistente; tabelas inteiras |

## Assumptions & Open Questions

- O número "45" do limite de risco é ilustrativo; o valor real vem do conjunto de pesos vigente na criação da versão. [assumption]
- O texto final de cada mensagem é ajustado no Functional Design sem mudar o sentido. [assumption]
