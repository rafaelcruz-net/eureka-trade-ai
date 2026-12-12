# Especificação de interação — Gráficos do canvas

Base: `mockups.md` (M1 a M3), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md` e `refined-mockups-questions.md`. O formato segue o modelo de especificação de componente do design.

## LineChart

O componente de linha comum ao P&L e ao preço. É SVG com classes do Tailwind e sem `style`. Fica numa pasta da feature ou em `src/components`, e não em `src/components/ui`, porque precisa de texto do catálogo.

### States

| Estado | Quando | O que aparece |
|---|---|---|
| `ready` | série com pelo menos dois pontos `KNOWN` | linha, grade, eixo X e, se cruzar, a linha do zero |
| `partial` | série com trecho inicial `UNKNOWN` | selo neutro do `unknown` e "histórico desde", com a linha a partir do primeiro ponto |
| `gap` | `UNKNOWN` no meio | interrupção da linha, com traço pontilhado em `--unknown`, e a legenda com o selo neutro e "horas sem dado no período" fora do SVG |
| `empty` | nenhum ponto, ou conta sem bot | a frase de vazio recebida por propriedade |
| `loading` | leitura em andamento | "Carregando o gráfico…", com altura fixa |
| `error` | falha da leitura | o componente de erro recebido por propriedade |

### Props / Inputs

- `points`: lista de `{ at: string (UTC ISO), value: { kind: 'KNOWN', amount: string } | { kind: 'UNKNOWN' } }`. O valor chega como texto decimal do contrato e nunca vira `number` para cálculo de dinheiro. Só a posição no desenho é calculada com uma escala própria, sem arredondar o valor exibido.
- `historySince`: instante ou ausente.
- `label`: nome acessível pronto, com o período e a direção.
- `zeroLine`: verdadeiro só no P&L.
- `tickFormat`: `hour`, `weekday` ou `date`.
- `emptyText`, `errorSlot`, `state`.

### Responsive Behaviour

- Ocupa 100% da largura do pai, com `viewBox` fixo e `preserveAspectRatio="none"`.
- Altura por classe: `h-56` (224 px) a partir de 640 px e `h-40` (160 px) abaixo, no painel; `h-36` (144 px) no detalhe.
- Os rótulos do eixo X seguem a janela (`mockups.md`, M1.1 e M3). Abaixo de 640 px, o painel mostra 4 rótulos e o detalhe 3.
- O traço não engrossa com a escala: `vector-effect="non-scaling-stroke"`.

### Accessibility

- `<svg role="img" aria-label={label}>`.
- Nenhum elemento interno é focável e não há dica (Q2).
- O selo `unknown` e o "histórico desde" ficam fora do SVG, como texto lido normalmente.

### Usage Example

```tsx
<LineChart state="ready" points={series} historySince={first} zeroLine
  tickFormat="hour" label="Gráfico do P&L PAPER no último dia, em alta" />
```

## PeriodToggle

### States

O botão escolhido tem `aria-pressed="true"`. Os outros têm `"false"`, e durante a leitura todos continuam ativos.

### Props / Inputs

- `options`: por exemplo `['1D','7D','30D']` ou `['1h','4h','1D']`.
- `value`, `onChange`.
- `groupLabel`: "Período" ou "Intervalo".

### Responsive Behaviour

Os botões ficam em linha e quebram para baixo do título em telas estreitas. A área de toque tem pelo menos 44×44 px.

### Accessibility

- O contêiner é `role="group"`, com `aria-label` igual ao rótulo do grupo.
- Os botões são `<button>` nativos, com Tab entre eles e Enter ou Espaço para escolher.
- O foco usa o anel do tema (`--ring`).

### Usage Example

```tsx
<PeriodToggle groupLabel="Período" options={['1D','7D','30D']} value="1D" onChange={setPeriod} />
```

## Sparkline (tendência do scanner)

### States

- **`up`, `down`, `flat`:** a linha fica em `--gain`, `--loss` ou `--muted-foreground`.
- **`none`:** o selo neutro do `unknown`.
- **`loading`:** "Carregando a tendência…".
- **`error`:** "—".

### Props / Inputs

- `points`: até 24 pontos, com lacunas.
- `direction`: `UP`, `DOWN`, `FLAT` ou `INSUFFICIENT`.
- `state`.

### Responsive Behaviour

O tamanho é fixo, 96×28, dentro da célula. A tabela rola no `TableScroll`.

### Accessibility

O SVG tem `aria-hidden="true"`. A célula leva um `<span class="sr-only">` com "em alta", "em baixa", "estável" ou "sem dados suficientes".

### Usage Example

```tsx
<Sparkline state="ready" points={trend} direction="UP" />
```

## Fluxos de interação

1. **Trocar o período do P&L:** o clique ou o teclado no botão leva o gráfico a `loading` e dispara a leitura do período. Na resposta, o gráfico vai para `ready`, `partial`, `empty` ou `error`. Se a pessoa troca de novo antes da resposta, a leitura anterior é descartada e só a última conta.
2. **Abrir o scanner:** a lista carrega, com a variação de 24 h. Em seguida, a leitura da tendência pede os tokens da página visível. Trocar de página, de filtro ou de ordem dispara uma nova leitura da tendência para a página nova. A atualização de 15 s da lista não relê a tendência a cada vez; a tendência é relida a cada 5 minutos.
3. **"Tentar de novo" da tendência:** repete só a leitura da tendência e tira o aviso quando ela dá certo.
4. **Abrir o detalhe do token:** o preço e a avaliação aparecem já, e o gráfico abre no 1h e carrega à parte. O Esc fecha o detalhe e devolve o foco à linha, como hoje.
5. **Trocar o tema:** os gráficos mudam de cor sem nova leitura, porque as cores vêm das variáveis do tema.

## Assumptions & Open Questions

- [assumption] Reler a tendência a cada 5 minutos, a cadência das amostras, mantém a carga baixa sem deixá-la velha. Isso vai para a lista do fundador e é confirmado no desenho não funcional.
