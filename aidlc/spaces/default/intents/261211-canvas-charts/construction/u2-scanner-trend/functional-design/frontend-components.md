# Componentes de tela — U2 `u2-scanner-trend`

Base:
- `rules.md` (BR1.6, BR2.4, BR4.1 a BR4.6, BR5.1);
- `inception/contract-design/contract-summary.md` (C2, C3, C7);
- `inception/refined-mockups/` (M2 e `Sparkline`).

## Hierarquia

```
ScannerScreen (existe)
├── DataSourceNotice-style aviso da tendência (novo uso do padrão de hoje)
└── ScannerTable (existe)
    └── linha
        ├── célula Token (existe; seleção da linha)
        ├── célula Preço (existe; focável, com a dica)
        ├── célula 24h  (nova; Change24hCell, sem foco)
        ├── ... células de hoje
        └── célula Tendência (nova; TrendCell → Sparkline do ChartKit, sem foco)
```

## Change24hCell

- **Props:** `change: PriceChange24h` (tipo gerado do contrato C2).
- **Saída:** `KNOWN` com razão positiva, "▲ +x,xx%" em `--gain`; negativa, "▼ −x,xx%" em `--loss`; zero exato, "0,00%" sem seta em `--text-secondary`; `UNKNOWN`, selo neutro do `unknown` (BR1.6).
- **Formatação:** a razão de 8 casas chega como texto decimal; o percentual com duas casas e vírgula é montado sem ponto flutuante, com um arredondamento meio para o par, por uma função pura testada pelo Jest; a seta e a cor seguem o sinal da razão, e só a razão zero fica sem seta (BR1.6).
- **Foco:** nenhum elemento focável (BR4.1).
- **Teste:** `data-testid` `scanner-change24h-<mint>` com `data-status` `KNOWN` ou `UNKNOWN`.

## TrendCell

- **Props:** `state: 'loading' | 'ready' | 'error'`, `trend?: TokenTrend`.
- **Saída:** `loading`, a frase de carregamento do catálogo; `error`, "—"; `ready` com pontos, `Sparkline`; `ready` sem pontos, selo neutro do `unknown` (BR2.4, BR4.3).
- **Teste:** `data-testid` `scanner-trend-<mint>` com `data-state` `loading`, `ready`, `none` ou `error`.

## Sparkline (ChartKit, C7)

- **Props:** `state`, `points: Array<{ at: string; price: string }>`, `direction`, `directionText`.
- **Desenho:** SVG 96×28 com `aria-hidden="true"`; a geometria (escala, caminho, lacunas entre horas) vem da função pura do `chart-geometry.ts` da U1, estendida para pontos com instante; uma hora sem ponto interrompe a linha; um ponto isolado vira um círculo pequeno (`circle` com `cx`, `cy` e `r` como atributos) na cor da direção, e a célula fica `data-state="ready"` (BR4.5).
- **Cor:** classe do tema por direção (`--gain`, `--loss`, `--muted-foreground`); nenhum atributo `style` (BR4.5).
- **Texto:** só o `directionText` recebido, num `span` `sr-only`; nenhum texto escrito no componente (BR4.4).

## Leitura da tendência na tela

- Um hook do scanner pede `getScannerTrends` com os tokens da página visível depois da lista; relê na troca de página, filtro e ordem e a cada 5 min; ignora a resposta de um pedido que não é o último (BR4.2). Se o cenário de carga mostrar que a URL de 100 tokens é cortada, o hook passa a pedir dois lotes de 50, com o mesmo descarte por lote.
- A falha liga o aviso "Não foi possível carregar a tendência." com "Tentar de novo", que repete só esse pedido (BR4.3).

## Validação de formulário

Não há formulário novo: as colunas são só de leitura e não entram nas opções de ordem (BR1.7).

## Testes da camada

- Jest: `Change24hCell` (os quatro casos e a formatação), `TrendCell` (quatro estados), `Sparkline` (aria-hidden, texto sr-only, sem `style`, lacuna interrompida, cor por direção), o hook da tendência (releitura, descarte de resposta atrasada, retry) e o `ScannerScreen` com a falha da tendência sem derrubar a lista.
- Ajustes listados no resumo da Unit: o teste do Tab de `ScannerScreen.test.tsx` continua passando sem mudança, porque as colunas novas não têm foco; o `fakeApi` ganha `getScannerTrends`; as fixtures de linha ganham `change24h` (BR5.3).
- Ponta a ponta: o `u1-walking-skeleton/smoke.spec.ts` ganha as conferências de BR5.1; o `keyboard.spec.ts` continua igual.

## Assumptions & Open Questions

- [assumption] Os `data-testid` novos seguem o padrão `scanner-<campo>-<mint>` de hoje.
