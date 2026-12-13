# Especificação funcional — U2 `u2-scanner-trend`

Base:
- `entities.md` e `rules.md` desta pasta (fonte da verdade do dado e das regras);
- `inception/user-stories/stories.md`: US2.1, US2.2 e US2.3, e a parte da U2 em US4.3;
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e C7);
- `inception/refined-mockups/` (M2, `Sparkline` e fluxo 2 do `interaction-spec.md`);
- `functional-design-questions.md` (Q1, Q2).

A Unit acrescenta ao scanner a variação de 24 h, que vem na própria lista, e a tendência das últimas 24 h, que vem numa leitura separada da página visível. As duas são calculadas a partir das amostras de 5 min que já existem, no instante da leitura, sem tabela nova e sem passada nova. O cálculo vive no módulo `marketdata` (`MarketPriceHistory`), e o scanner só o lê pela interface pública (C6).

## Fluxos

### F1 — Variação de 24 h na lista (`GET /api/v1/scanner/tokens`)

1. A lista é montada como hoje: filtro, ordem (sem ordem nova, BR1.7) e página de até 100 tokens.
2. Para os tokens da página, o scanner entrega ao `marketdata`, de uma vez, cada token com o preço resolvido que a linha mostra (valor, fonte e se está velho), mais o mesmo instante `agora` do relógio injetável. A interface do C6 muda de forma aditiva: `change24h` recebe esse preço atual por token, e o `marketdata` não o recalcula (BR1.2).
3. Para cada token:
   1. sem preço atual resolvido, ou com ele velho (mais de 5 min), a variação é `UNKNOWN(NO_CURRENT_PRICE)` (BR1.2);
   2. senão, procura a amostra válida da mesma fonte do preço atual, a mais antiga com `observedAt` entre `agora − 24 h` e `agora − 23 h 50 min` (BR1.1, BR1.3); sem nenhuma, `UNKNOWN(NO_REFERENCE)`;
   3. referência não positiva dá `UNKNOWN(NON_POSITIVE_REFERENCE)` (BR1.4);
   4. senão, `KNOWN` com a razão de 8 casas e o instante da referência (BR1.5).
4. Cada linha sai com o campo `change24h` (C2). O resto da linha e o limite de leitura não mudam.

### F2 — Leitura da tendência (`GET /api/v1/scanner/trends?tokens=`)

1. Confere sessão, termos e o limite de leitura do scanner (BR3.3).
2. Valida a lista: de 1 a 100 itens distintos, cada um `chain:mint`; repetidos contam uma vez. Fora disso, 400 `VALIDATION_FAILED`, sem ecoar o valor (BR3.1).
3. Para cada token distinto, na ordem da primeira ocorrência:
   1. para cada hora UTC, da hora corrente menos 23 até a hora corrente, toma a última amostra válida da hora até `agora`; hora sem amostra fica sem ponto (BR2.1);
   2. calcula a direção pelo primeiro e pelo último ponto (BR2.2);
   3. token desconhecido sai com `points` vazio e `INSUFFICIENT` (BR3.2).
4. Responde `asOf` igual a `agora` e os itens (C3).

### F3 — Colunas na tela do scanner

1. A lista chega e a tabela aparece já com a coluna "24h" preenchida (BR1.6) e a coluna "Tendência" em carregamento (BR4.3).
2. A tela pede a tendência dos tokens da página visível (BR4.2).
3. Na resposta, cada célula desenha a `Sparkline` com o texto da direção só para leitor de tela (BR4.4, BR4.5), ou o selo neutro do `unknown` para token sem ponto (BR2.4).
4. Na falha, cada célula mostra "—" e o aviso com "Tentar de novo" aparece acima da tabela; o botão repete só a tendência e tira o aviso quando ela dá certo (BR4.3).
5. Troca de página, de filtro ou de ordem dispara nova leitura; a cada 5 min a tendência é relida; a atualização de 15 s da lista não a relê; resposta atrasada de pedido anterior é descartada (BR4.2).

## Estados da coluna "Tendência"

```mermaid
stateDiagram-v2
  [*] --> loading: lista carregada
  loading --> ready: resposta com pontos
  loading --> none: resposta sem pontos
  loading --> error: falha da leitura
  error --> loading: Tentar de novo
  ready --> loading: troca de página, filtro, ordem ou 5 min
  none --> loading: troca de página, filtro, ordem ou 5 min
```

Texto alternativo: a coluna começa em carregamento quando a lista chega. Com a resposta, vai para pronta (com pontos), sem pontos (selo `unknown`) ou erro. Do erro, "Tentar de novo" volta ao carregamento. De pronta ou sem pontos, a troca de página, filtro ou ordem e o relógio de 5 min voltam ao carregamento.

| Estado | Célula | Leitor de tela |
|---|---|---|
| `loading` | frase de carregamento do catálogo, em texto de apoio | a mesma frase |
| `ready` | `Sparkline` 96×28 na cor da direção | "em alta", "em baixa", "estável" ou "sem dados suficientes" |
| `none` | selo neutro com o `unknown` | o texto do selo |
| `error` | "—", e o aviso acima da tabela | "—" e o aviso |

## Exemplos de cálculo (para os testes antes do código)

| Caso | Entrada | Saída |
|---|---|---|
| Alta de 10% | atual 0,0110, referência 0,0100 de 23 h 55 min atrás | `KNOWN`, razão 0.10000000, tela "▲ +10,00%" |
| Sem referência | só amostras de até 23 h 49 min | `UNKNOWN(NO_REFERENCE)` |
| Referência na ponta | amostra de exatamente 24 h | é a referência (ponta incluída) |
| Preço velho | preço resolvido de 6 min atrás | `UNKNOWN(NO_CURRENT_PRICE)` |
| Referência zero | referência 0 | `UNKNOWN(NON_POSITIVE_REFERENCE)` |
| Estável | primeiro 1,0000, último 1,0099 | `FLAT` |
| Alta no limite | primeiro 1,0000, último 1,0100 | `UP` |
| Um ponto | só a hora corrente | `INSUFFICIENT`, um círculo pequeno em `--muted-foreground`, célula pronta |
| Duas fontes | fonte A: atual 0,0110 e referência 0,0100; fonte B: referência 0,0105; a linha mostra o preço da fonte A | referência da fonte A, razão 0.10000000 (nunca 0,0110 sobre 0,0105) |
| Razão mínima | atual 1,00000001, referência 1,00000000 | razão 0.00000001, tela "▲ +0,00%" em `--gain` |
| Sem pontos | nenhuma amostra em 24 h | `points` vazio, `INSUFFICIENT`, selo `unknown` |
| Lacuna | horas 3 e 4 sem amostra | sem ponto nessas horas, a linha é interrompida |

## Relação entre as entidades

```mermaid
erDiagram
  Token ||--o{ ObservationSample : "tem amostras de 5 min"
  Token ||--|| PriceChange : "calculada na leitura"
  Token ||--|| TokenTrend : "calculada na leitura"
  TokenTrend ||--o{ TrendPoint : "0 a 24 pontos"
```

Texto alternativo: um token tem várias amostras de 5 min. A cada leitura, ele tem uma variação de 24 h e uma tendência, que tem de 0 a 24 pontos. Só as amostras são gravadas.

## Resumo das regras

Derivado de `rules.md`, que é a fonte da verdade:
- **Variação (BR1.1 a BR1.7):** amostra válida, preço atual com frescor de 5 min, referência de 23 h 50 min a 24 h, motivos em ordem, 8 casas, sinal escrito, sem ordem nova.
- **Tendência (BR2.1 a BR2.4):** 24 horas UTC, última amostra da hora, direção de 1% sem divisão e numa só função, `unknown` sem linha plana.
- **Leitura (BR3.1 a BR3.4):** 1 a 100 tokens, desconhecido sem erro, GLOBAL, limite do scanner, só pela interface do `marketdata`.
- **Tela (BR4.1 a BR4.6):** posições sem foco, releitura, carregamento e falha, acessibilidade, cores, 360 px.
- **Testes e carga (BR5.1 a BR5.3):** spec atual ampliado, cenário de carga, fixtures de contrato.

## Ações do fundador nesta Unit

- Colar no `load-test.yml` o texto atualizado do cenário de carga com a lista e a tendência (BR5.2).
- Nenhuma linha nova no `verify.sh` (BR5.1).

## Assumptions & Open Questions

- [assumption] A janela da referência inclui as duas pontas (23 h 50 min e 24 h). A limpeza de hoje apaga só o que passou de 24 h, então a amostra de exatamente 24 h ainda existe na leitura.
- [assumption] O ponto da tendência leva o instante da amostra (`observedAt`), não o início da hora, para a linha terminar no momento da leitura (FR2.4).
- [assumption] A razão usa 8 casas com arredondamento meio para o par (BR1.5); a regra da seta e da cor pelo sinal da razão está em BR1.6.
- A interface `change24h` do C6 muda de forma aditiva: o preço atual da linha entra como parâmetro por token (BR1.2). O contrato C2 da rota não muda.
