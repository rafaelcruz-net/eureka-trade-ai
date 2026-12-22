# Fluxo do usuário: site comercial público do MemeTrade

## Sources

- Entradas: `intent-statement.md` (estágio `intent-capture/`), `scope-document.md` e `intent-backlog.md` (estágio `scope-definition/`), `wireframes.md` deste estágio.
- Respostas: `rough-mockups-questions.md`, Q1 a Q7.

## Fluxo principal: visitante pede um convite

```mermaid
flowchart TD
  A[Visitante abre o site<br/>tema claro ou o guardado] --> B{Quer pedir convite?}
  B -- lê antes --> C[Rola pelas seções<br/>ou usa os links do topo]
  C --> B
  B -- sim --> D[Pedir convite no topo,<br/>na chamada final ou no formulário]
  D --> E[Digita o e-mail e envia]
  E --> F{E-mail válido?}
  F -- não --> G[Erro junto do campo<br/>nada é enviado]
  G --> E
  F -- sim --> H[API recebe o pedido]
  H --> I{Resposta}
  I -- recebido ou já pedido --> J[Mensagem: Pedido recebido,<br/>sem data marcada]
  I -- limite ou falha --> K[Erro acima do botão<br/>e-mail continua no campo]
  K --> E
```

Texto do fluxo: o visitante abre a página e lê as seções, rolando ou pelos links do topo (só na tela larga). Pelo botão "Pedir convite" do topo, pela chamada final ou direto no formulário, ele digita o e-mail e envia. Um e-mail inválido mostra o erro junto do campo e nada é enviado. Com o e-mail válido, a API recebe o pedido: se ele é novo ou se o e-mail já tinha pedido, a mesma mensagem de recebido aparece [Q3]; se o limite foi atingido ou a API falhou, o erro aparece acima do botão, e o e-mail continua no campo para tentar de novo [Q4].

## Fluxo do fundador: da lista de espera ao convite

```mermaid
flowchart TD
  A[Fundador abre Lista de espera no admin] --> B{Há pedidos?}
  B -- não --> C[Explicação de lista vazia]
  B -- sim --> D[Tabela de pedidos]
  D --> E{Ação}
  E -- Emitir convite --> F[Diálogo com o código, uma vez]
  F --> G[Pedido sai da lista]
  G --> H[Fundador entrega o código por fora]
  H --> I[Pessoa entra no app com o código<br/>modo PAPER]
  E -- Apagar --> J[Confirmação]
  J -- confirma --> K[Pedido sai da lista]
  J -- cancela --> D
  D -. 90 dias sem ação .-> L[Pedido apagado pela guarda]
```

Texto do fluxo: o fundador abre a "Lista de espera" no admin [Q5]. Sem pedidos, a tela explica que eles aparecem ali. Com pedidos, ele emite o convite de um deles, e o código aparece uma vez num diálogo. O pedido sai da lista, e o fundador entrega o código por fora; com ele, a pessoa entra no app no modo PAPER. Ele também pode apagar um pedido, com confirmação. Um pedido sem ação é apagado 90 dias depois de feito.

## Fluxos secundários

- **Trocar o tema**: o botão "Tema escuro" troca o tema e guarda a escolha; na próxima visita o tema guardado vale antes da primeira pintura.
- **Entrar no app**: "Entrar" abre a entrada do app, no host dele.
- **Ler os textos legais**: Termos, Privacidade e Aviso de risco, no rodapé e na frase do formulário, abrem as páginas públicas do app.
- **Perguntas**: cada pergunta abre e fecha no lugar (acordeão), pelo teclado ou pelo toque.

## Pontos de entrada

| Entrada | Destino |
|---|---|
| Domínio raiz | O site, no topo |
| `www` | Redireciona ao domínio raiz |
| Link com `#convite` | O formulário |
| Admin, menu "Lista de espera" | S2 |

## Assumptions & Open Questions

- [assumption] O convite emitido pela lista de espera segue as mesmas regras dos convites de hoje (validade, uso único); os requisitos confirmam.
