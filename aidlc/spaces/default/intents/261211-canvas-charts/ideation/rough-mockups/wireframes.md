# Esboços — Gráficos do canvas

Base:
- `ideation/intent-capture/intent-statement.md`;
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1 a B3);
- `rough-mockups-questions.md` (Q1 a Q3);
- as pranchetas `Main`, `PainelEscuro`, `Scanner` e `ScannerEscuro` (`docs/design/reestilizacao-v2/canvas/`) e o guia de estilo `Estilo.dc.html`.

As pranchetas já desenham os três gráficos com dados. Estes esboços cobrem só o que elas não mostram: os estados sem dado, o trecho `unknown` e as diferenças decididas neste intent. O visual de cada estado segue o guia de estilo, nos dois temas.

## Regras comuns aos três gráficos

- **Dado ausente:** nenhum gráfico desenha linha onde não há dado, nem plana, nem no zero. O trecho sem dado aparece como `unknown`, com o mesmo selo neutro e o mesmo texto do `unknown` de hoje (C-03).
- **Rótulo do início do histórico:** "histórico desde HH:mm" quando a janela é de até 1 dia (o 1D do P&L e o 1h, o 4h e o 1D do detalhe); "histórico desde dd/mm" quando a janela passa de 1 dia (o 7D e o 30D do P&L). A hora e a data estão no fuso do usuário.
- **Sem nenhum ponto:** a mesma frase nos dois gráficos com eixo, "Ainda não há histórico. O primeiro ponto aparece em até <prazo>.". O prazo é "1 hora" no P&L, porque o retrato é por hora, e "5 minutos" no detalhe do token, porque a amostra é de 5 em 5 minutos.
- **Carregando e erro:** cada gráfico carrega e falha sozinho. Uma falha da série nunca derruba a tela nem a tabela em volta.

## E1 — Gráfico do P&L PAPER no painel (B1)

Com dados, segue a prancheta `Main` (W2), com uma diferença: abre no 1D, não no 7D [Q1].

```
+--------------------------------------------------------------+
| P&L PAPER                         [ 1D* ] [ 7D ] [ 30D ]     |
|                                                              |
|      .-.                                                     |
|   .-'   '-.       .--.                                       |
| -'         '-...-'    '--.__                                 |
| ............................................................ |
| 00h        06h        12h        18h        agora            |
+--------------------------------------------------------------+
  * botão escolhido (aria-pressed="true")
```

Estados:

- **Sem nenhum ponto ainda** [Q3]: aparece na primeira hora depois da implantação ou numa conta nova. Os botões continuam visíveis.

  ```
  +--------------------------------------------------------------+
  | P&L PAPER                         [ 1D* ] [ 7D ] [ 30D ]     |
  |                                                              |
  |   Ainda não há histórico. O primeiro ponto aparece em até    |
  |   1 hora.                                                    |
  +--------------------------------------------------------------+
  ```

- **Histórico mais curto que o período** [viabilidade, Q5]: por exemplo, o 7D com 2 dias de dado. O trecho sem dado aparece como `unknown`, sem linha, e a linha começa no primeiro ponto.

  ```
  +--------------------------------------------------------------+
  | P&L PAPER                         [ 1D ] [ 7D* ] [ 30D ]     |
  |                                                              |
  |  unknown · histórico desde 12/12            .--.   .-'       |
  |  - - - - - - - - - - - - - - - - - - - -  -'    '-'          |
  | seg   ter   qua   qui   sex   sáb   dom                      |
  +--------------------------------------------------------------+
  ```

- **Ponto `unknown` no meio** [viabilidade, Q5]: quando falta preço numa hora, a linha se interrompe naquele ponto e não toca o zero.
- **Carregando:** o texto de carregamento de hoje, no texto de apoio, dentro do cartão.
- **Erro:** o selo de erro com o texto de hoje e a ação de tentar de novo, se existir.

Acessibilidade [Q2]:
- o gráfico tem `role="img"` e um nome acessível com o período e a direção, por exemplo "Gráfico do P&L PAPER no último dia, em alta";
- quando não há dado suficiente, o nome termina em "sem dados suficientes";
- o título do cartão é h2;
- os botões de período ficam num grupo com rótulo "Período", são alcançáveis pelo teclado e mostram o escolhido com `aria-pressed`;
- o grupo é a entrada do teclado no cartão.

Em 360 px: o gráfico ocupa a largura do cartão, os botões quebram linha se preciso, e a página não rola para o lado.

## E2 — Tendência e 24h no scanner (B2)

Com dados, segue a prancheta `Scanner` (W3): duas colunas novas na tabela, "24h" e "Tendência" [escopo, Q3].

```
+------------+----------+---------+---------+------------------+
| Token      | Preço    | 24h     | ...     | Tendência        |
+------------+----------+---------+---------+------------------+
| TOKEN A    | 0,0123   | ▲ 12,4% | ...     |   __/\_/‾‾       |
| TOKEN B    | unknown  | unknown | ...     |   ————————       |
+------------+----------+---------+---------+------------------+
```

Estados:
- **Sem amostras de 24 h:** a variação e a tendência mostram o `unknown`, no selo neutro, sem linha (regra comum). A prancheta desenha uma linha plana nesse caso. Aqui ela sai, porque leria como variação zero, e a diferença vai para a lista do fundador.
- **Amostras parciais:** a tendência desenha só o trecho que existe. A variação de 24h é `unknown` enquanto não houver o ponto de 24 h atrás.
- **Carregando:** se a série vier numa leitura separada da lista, as duas colunas mostram o texto de carregamento de hoje, em texto de apoio, e o resto da linha já aparece.
- **Erro da série:** as duas colunas mostram "—" e um aviso acima da tabela, "Não foi possível carregar a tendência.", com "Tentar de novo". O resto do scanner continua funcionando. A falha nunca vira `unknown`, que é dado ausente, e não erro.

Acessibilidade:
- o desenho da tendência é `aria-hidden`; a célula leva, em texto só para leitor de tela, a direção ("em alta", "em baixa", "estável" ou "sem dados suficientes"), então a coluna nunca é lida como vazia, nem com amostras parciais;
- o cabeçalho "Tendência" continua visível e como `columnheader`;
- a variação de 24h leva o sinal escrito ("▲ +" e "▼ −") além da cor;
- as colunas novas têm cabeçalho (`columnheader`).

Em 360 px: as duas colunas entram na tabela que já rola dentro do `TableScroll`, e a página não rola para o lado.

## E3 — Preço no detalhe do token (B3)

Com dados, segue o painel de detalhe da prancheta `Scanner`, com as janelas 1h, 4h e 1D. O 5m sai [viabilidade, Q4].

```
+--------------------------------------------+
| TOKEN A                       0,0123       |
|                               ▲ 12,4%      |
|  [ 1h* ] [ 4h ] [ 1D ]                     |
|      .--.     .-'                          |
|  .--'    '---'                             |
+--------------------------------------------+
```

Estados:
- **Janela sem dado:** por exemplo, o 1D com só 3 horas de histórico. A linha começa no primeiro ponto, e o trecho antes dele aparece como `unknown`, com "histórico desde HH:mm" (regra comum).
- **Sem nenhum ponto:** "Ainda não há histórico. O primeiro ponto aparece em até 5 minutos.", com os botões visíveis (regra comum).
- **Carregando:** o texto de carregamento de hoje, em texto de apoio, dentro do painel de detalhe; o preço atual e a avaliação do token aparecem sem esperar o gráfico.
- **Erro da série:** o selo de erro com "Não foi possível carregar o gráfico de preço." e "Tentar de novo". O resto do painel de detalhe continua funcionando.

Acessibilidade:
- o gráfico tem `role="img"` e um nome acessível com o token, a janela e a direção;
- os botões de janela ficam num grupo com rótulo "Intervalo" e usam `aria-pressed`;
- o foco do painel de detalhe e o Esc de volta à linha continuam como hoje.

## Diferenças em relação às pranchetas

Vão para a lista do fundador:
1. O gráfico do P&L PAPER abre no 1D, não no 7D [Q1].
2. O 5m sai do gráfico de preço do detalhe [viabilidade, Q4].
3. Os estados sem dado, com histórico parcial e com ponto `unknown` não têm prancheta e seguem o guia de estilo [Q3; viabilidade, Q5].
4. A tendência de um token sem amostras mostra o `unknown` no lugar da linha plana da prancheta, que leria como variação zero (regra comum; C-03).

## Assumptions & Open Questions

None.
