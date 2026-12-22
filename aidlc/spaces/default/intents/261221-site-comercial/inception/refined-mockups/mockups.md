# Telas refinadas: site comercial e lista de espera

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Canvas: `docs/design/site-comercial/canvas/Main.dc.html` ("Site · tema claro") e `SiteEscuro.dc.html` ("Site · tema escuro"), 1440 × 5900 px.
- `wireframes.md` e `user-flow.md` (estágio `rough-mockups/`); `stories.md` e `personas.md` (estágio `user-stories/`); `requirements.md` (estágio `requirements-analysis/`); `team-practices.md` (estágio `practices-discovery/`).
- Respostas deste estágio: `refined-mockups-questions.md`, Q1 a Q4.
- Detalhe dos componentes em `interaction-spec.md`, cores e componentes em `design-system-mapping.md` e acessibilidade em `accessibility-checklist.md`, todos neste estágio.

## Como ler

A prancheta vale (`team.md#Code Style`): em 1440 px a página é o canvas, nos dois temas, e este documento não o redesenha. Ele fixa o que o canvas não mostra: a estrutura de cada tela por história, as larguras menores, os estados, os textos que faltam e a lista de desvios que vai à aprovação do fundador nas capturas.

## Mapa das telas por história

| Tela | Histórias |
|---|---|
| T1 Página em 1440 px | US1.1, US1.2, US1.5, US1.7 |
| T2 Página em 768 px e 360 px | US1.3 |
| T3 Teclado e leitor de tela | US1.4 |
| T4 Página sem JavaScript | US1.6 |
| T5 Formulário de pedido de convite | US2.1, US2.2, US2.3 |
| T6 Lista de espera (admin) | US4.1, US5.2 |
| T7 Diálogos da lista de espera | US4.2, US4.3 |

US2.4, US3.1, US5.1, US6.1, US6.2, US7.1, US7.2 e US8.1 a US8.3 não têm tela própria: são regras da API, textos e infraestrutura.

## T1. Página em 1440 px (tema claro e escuro)

```
+----------------------------------------------------------------------------------+
| [M] MemeTrade  Funcionalidades  Como funciona  Segurança  Perguntas              |
|                                       [☾ Tema escuro] [Entrar] [Pedir convite]   |
+----------------------------------------------------------------------------------+
| (fundo hero)                                                                     |
| Memecoins da Solana, com dados que       +-------------------------------------+ |
| você pode conferir.            (h1)      | Exemplo ilustrativo                 | |
| Descubra tokens com fonte, horário...    | Scanner   Fonte: CoinGecko · há 2min| |
|                                          | Token  Preço        24h     Cobert. | |
| Seu e-mail                               | GATO   US$ 0,004812 ▲+12,4% Completa| |
| [voce@exemplo.com________] [Pedir convite]| LUA   US$ 0,000931 ▼−3,1%  Completa| |
| Usamos o seu e-mail só para mandar o    | FOGO  US$ 0,0127   ▲+4,8%  Parcial | |
| convite. Veja a Política de privacidade. | ONDA  desconhecido  —   desconhecido| |
| Para maiores de 18 anos. Criptoativos    | [PAPER Simulado US$ 10.482,16]      | |
| têm alto risco: não há promessa de lucro.| [REAL Carteira do bot 2,450000 SOL] | |
|                                          +-------------------------------------+ |
+----------------------------------------------------------------------------------+
| Em resumo: [Entrada com a carteira] [Simulado em US$] [Real em SOL] [Saque]      |
+----------------------------------------------------------------------------------+
| FUNCIONALIDADES  Tudo o que você precisa para analisar, testar e operar. (h2)    |
| [Scanner com cobertura] [Descoberta automática] [Bots no modo simulado]          |
| [Bots REAL em SOL]      [P&L por bot e por modo] [Controles de risco]            |
+----------------------------------------------------------------------------------+
| COMO FUNCIONA  Do convite ao primeiro bot em quatro passos. (h2)                 |
| (1) Entre com a sua carteira (2) Explore o scanner (3) Crie um bot PAPER (4) ... |
+----------------------------------------------------------------------------------+
| SIMULADO E REAL  Lado a lado, nunca misturados. (h2)  [Resultado por modo]       |
+----------------------------------------------------------------------------------+
| (faixa escura) SEGURANÇA  O seu dinheiro só tem um caminho de volta... (h2)      |
| [Nunca pedimos a sua chave] [Chave do bot num cofre] [Assinatura] [Saque]        |
+----------------------------------------------------------------------------------+
| FACILIDADES  Simples de usar, no computador ou no celular. (h2)  4 itens         |
+----------------------------------------------------------------------------------+
| Perguntas frequentes (h2)                                                        |
| [O MemeTrade garante lucro?                                              −]      |
|   Não. O MemeTrade é uma ferramenta: ...                                         |
| [Preciso informar a minha frase secreta ou chave privada?                +]      |
| ... (6 perguntas, uma aberta por vez)                                            |
+----------------------------------------------------------------------------------+
| Comece no simulado. Decida depois. (h2)                                          |
| As vagas do beta são limitadas. Peça o seu convite e receba o acesso por e-mail. |
| [Pedir convite]                                                                  |
+----------------------------------------------------------------------------------+
| [M] MemeTrade | Produto | Legal: Termos · Privacidade · Aviso de risco | Contato  |
| Criptoativos têm alto risco e você pode perder todo o valor depositado. ...      |
| Cubo Tecnologia                                                                  |
+----------------------------------------------------------------------------------+
```

- Textos: os do canvas, palavra por palavra, no catálogo do site (US1.1, FR1.6). A chamada final e a frase de maiores de 18 anos ficam como estão no canvas.
- Topo: a marca leva a `#topo`; os quatro links de seção ficam num `nav` "Seções do site"; "Tema escuro" é um botão de alternância (`aria-pressed`) com ícone de lua; "Entrar" abre a entrada do app; "Pedir convite" leva a `#convite` e põe o foco no campo de e-mail (US1.5).
- Chamada principal: o rótulo "Exemplo ilustrativo" aparece no topo da prévia, como etiqueta neutra; a prévia inteira é uma imagem para o leitor de tela ("Prévia do app, exemplo ilustrativo"), e os números ficam escondidos dele [Q3].
- Formulário: o canvas não tem a frase da política; ela entra logo abaixo do campo e do botão, com o link "Política de privacidade" para a página do app (FR2.1, FR6.3). O texto final da frase vem do advogado junto com a política (US6.1).
- "Resultado por modo" segue a mesma regra da prévia: imagem com nome acessível "Resultado por modo, valores ilustrativos".
- Segurança: faixa escura nos dois temas, com as cores próprias do site [Q1].
- Perguntas: como no canvas, uma aberta por vez, a primeira aberta, com o sinal "+" ou "−" escondido do leitor de tela [Q2].
- Rodapé: os links legais abrem as páginas públicas do app; o contato é o e-mail do canvas.
- Tema escuro: as mesmas posições, com as cores da prancheta escura; o botão continua "Tema escuro", agora pressionado.

## T2. Página em 768 px e 360 px

```
768 px                                   360 px
+------------------------------------+   +------------------------------+
| [M] MemeTrade  [☾ Tema escuro]     |   | [M] MemeTrade [☾] [Entrar]   |
|            [Entrar] [Pedir convite]|   |              [Pedir convite] |
+------------------------------------+   +------------------------------+
| h1                                 |   | h1                           |
| Texto de apoio                     |   | Texto de apoio               |
| Seu e-mail                         |   | Seu e-mail                   |
| [______________] [Pedir convite]   |   | [__________________________] |
| Frase da política / 18 anos        |   | [      Pedir convite       ] |
| +--------------------------------+ |   | Frase da política / 18 anos  |
| | Exemplo ilustrativo            | |   | +--------------------------+ |
| | Prévia (largura toda)          | |   | | Exemplo ilustrativo      | |
| +--------------------------------+ |   | | Prévia, rola na própria  | |
| Em resumo: 2 colunas               |   | | região se não couber     | |
| Funcionalidades: 2 colunas         |   | +--------------------------+ |
| Passos: 2 colunas                  |   | Em resumo: 1 coluna          |
| Simulado e real: empilhado         |   | Cartões, passos: 1 coluna    |
| Segurança: 2 colunas               |   | Resultado por modo: empilha  |
| Facilidades: 2 colunas             |   | Segurança, facilidades: 1 col|
| Perguntas, chamada final, rodapé   |   | Perguntas, chamada, rodapé   |
+------------------------------------+   +------------------------------+
```

- Abaixo de 1440 px a página é coluna única nos blocos de texto, e as grades caem para 2 colunas até 640 px e 1 coluna abaixo disso (FR1.3) [`wireframes.md` S1-m].
- O topo esconde os links de seção abaixo de 1024 px; abaixo de 480 px o botão de tema mostra só o ícone, com nome acessível "Tema escuro" e alvo de 44 px.
- A prévia e o "Resultado por modo" ocupam a largura toda; se a tabela da prévia não couber, ela rola dentro da própria região, com nome acessível, e a página nunca rola para o lado (US1.3, AC1.3.3).
- O campo e o botão ficam lado a lado a partir de 480 px e empilham abaixo disso, com o botão na largura toda.

## T3. Teclado e leitor de tela

```
Tab 1: [Pular para o conteúdo]  (aparece só com foco, no canto superior esquerdo)
Tab 2: [M] MemeTrade
Tab 3-6: Funcionalidades · Como funciona · Segurança · Perguntas   (só a partir de 1024 px)
Tab 7: [Tema escuro]   Tab 8: [Entrar]   Tab 9: [Pedir convite]
Tab 10: campo Seu e-mail   Tab 11: [Pedir convite]   Tab 12: link Política de privacidade
... perguntas (um botão por pergunta) ... [Pedir convite] da chamada final ... rodapé
```

- "Pular para o conteúdo" leva o foco ao `main` (US1.4, AC1.4.1). A prévia e o "Resultado por modo" não recebem foco, salvo a região de rolagem da prévia em tela estreita.
- Foco visível em todo controle, com o anel de foco do tema (3:1).

## T4. Página sem JavaScript

```
| Seu e-mail ... (formulário não aparece)                       |
| (i) Para pedir o convite, ative o JavaScript no navegador.    |
| Para maiores de 18 anos. ...                                  |
...
| Perguntas frequentes: todas as respostas abertas, sem botões  |
```

- Com JavaScript, o formulário aparece desde o começo, desativado, e é ativado quando o script do site carrega; sem JavaScript, ele não aparece e a frase aparece no lugar, como aviso neutro (US1.6).
- Perguntas: todas as respostas aparecem abertas e as perguntas são só títulos [Q2].
- Tema: sempre o claro; o botão "Tema escuro" não aparece sem JavaScript.

## T5. Formulário de pedido de convite: estados

```
Padrão                               Erro no campo (AC2.1.2)
Seu e-mail                           Seu e-mail
[voce@exemplo.com___] [Pedir convite] [ana@exemplo______] [Pedir convite]
Frase da política                    (!) Digite um e-mail válido, como voce@exemplo.com.
                                     Frase da política

Enviando (AC2.1.1)                   Recebido (AC2.1.1, AC2.2.1)
Seu e-mail                           +-------------------------------------------+
[ana@exemplo.com___] [Enviando…]     | (✓) Pedido recebido.                      |
(campo só leitura, botão desativado) | Os convites saem aos poucos, sem data     |
                                     | marcada.                                  |
                                     +-------------------------------------------+

Limite ou falha (AC2.3.1, AC2.3.2)
Seu e-mail
[ana@exemplo.com___]
(!) Não foi possível enviar agora. Tente de novo mais tarde.
[Pedir convite]
```

- Recebido usa as cores de sucesso; erro usa as de erro; cada mensagem tem ícone e texto, nunca só cor.
- Os textos das mensagens entram no catálogo do site e na varredura de termos proibidos.
- A mensagem de recebido é a mesma para o pedido novo e para o repetido [`stories.md` US2.2].

## T6. Lista de espera (admin)

```
+-------------------------------------------------------------------------------------+
| [menu do admin]   | Lista de espera (h1)                                            |
|  ...              | Pedidos de convite feitos no site. Cada pedido é apagado até    |
|  Convites         | 90 dias depois de feito, ou quando vira convite.                |
|  Lista de espera  |                                                                 |
|  ...              | Resumo do site                                                  |
|                   | Período            Visitas   Pedidos   Conversão               |
|                   | Hoje                   42         3        7,1%                 |
|                   | Últimos 7 dias        310        21        6,8%                 |
|                   | Últimos 28 dias     1.204        77        6,4%                 |
|                   | Números indicativos. Dias contados em UTC.                      |
|                   |                                                                 |
|                   | E-mail              Pedido em     Apagado em       Ações        |
|                   | ana@exemplo.com     21/12/2026    até 21/03/2027   [Emitir convite] [Apagar] |
|                   | bia@exemplo.com     21/12/2026    até 21/03/2027   [Emitir convite] [Apagar] |
|                   | [‹ Anterior]  Página 1  [Próxima ›]                             |
+-------------------------------------------------------------------------------------+
```

- O resumo é uma tabela pequena do kit do admin, acima da lista, com a nota embaixo [Q4]. Conversão com zero visitas: "sem dados"; acima de 100%: o valor real (US5.2).
- A tabela mostra os mais antigos primeiro (US4.1, AC4.1.1); a coluna "Apagado em" traz "até" e a data do pedido mais 90 dias, no fuso do navegador.
- Estados da lista e do resumo, cada um no próprio bloco: carregando (linhas de esqueleto), erro ("Não foi possível carregar. [Tentar de novo]"), vazia ("Nenhum pedido na lista de espera. Os pedidos feitos no site aparecem aqui.").
- Em 360 px, o resumo e a lista rolam cada um dentro de uma `TableScroll` com nome acessível ("Resumo do site" e "Pedidos de convite") e a página não rola para o lado (AC4.1.5).
- O visual é o do kit do admin como está, sem mudança (NFR9).

## T7. Diálogos da lista de espera

```
Emitir convite (antes)                          Emitir convite (depois)
+----------------------------------------------+ +----------------------------------------------+
| Emitir convite (título)                      | | Convite emitido (título)                     |
| Pedido de ana@exemplo.com  [Copiar e-mail]   | | Link do convite (aparece só agora):          |
| (i) Ao emitir, o pedido sai da lista.        | | https://app.../convite/XXXX    [Copiar link]  |
|     Copie o e-mail antes, se precisar.       | | E-mail: ana@exemplo.com       [Copiar e-mail] |
| Conta (tenant) [selecione ▾]                 | | Mande o link para esse e-mail. O pedido foi   |
| Validade       [7 dias ▾]                    | | apagado da lista.                             |
| (!) erro da validade ou da conta, em texto   | | [Fechar]                                      |
| [Cancelar]                 [Emitir convite]  | +----------------------------------------------+
+----------------------------------------------+

Apagar pedido
+-------------------------------------------+
| Apagar o pedido de bia@exemplo.com?       |
| O e-mail sai da lista e não volta.        |
| (!) erro, em texto, se falhar             |
| [Cancelar]           [Apagar pedido]      |
+-------------------------------------------+
```

- "Emitir convite" usa o diálogo de convite de hoje (conta e validade), com o e-mail do pedido e "Copiar e-mail" em cima e o aviso de que o pedido sai da lista [Q4 de `user-stories-questions.md`]. Depois de emitido, o diálogo mostra o link uma vez e repete o e-mail com "Copiar e-mail", para o fundador não perder o contato.
- Enquanto emite ou apaga, o botão mostra "Emitindo…" ou "Apagando…" e fica desativado; uma falha aparece no diálogo, em texto, e o pedido fica (AC4.2.3, AC4.3.3).
- Pedido que já saiu: o diálogo fecha, a tela avisa "Este pedido já não está na lista." e atualiza.

## Desvios do canvas (para a aprovação do fundador nas capturas)

| # | Desvio | Motivo |
|---|---|---|
| D1 | Rótulo visível "Exemplo ilustrativo" na prévia do app | FR1.4, Q6 dos requisitos |
| D2 | Link "Pular para o conteúdo", visível só com foco | FR1.4, WCAG 2.1 AA |
| D3 | Coluna única e grades menores abaixo de 1440 px; prévia rolando na própria região | FR1.3; o canvas só tem 1440 px |
| D4 | Frase da política com link junto do formulário | FR2.1, C-13 |
| D5 | Estados do formulário (enviando, recebido, erro, falha) e frase sem JavaScript | FR1.8, FR2.1 a FR2.3 |
| D6 | Fontes servidas pelo próprio site, em vez do Google Fonts do canvas | C-04, C-06 |
| D7 | Nome acessível da prévia e do "Resultado por modo" com "exemplo ilustrativo" / "valores ilustrativos" | Q3 |
| D8 | Botão de tema só com ícone abaixo de 480 px | FR1.3 |

## Assumptions & Open Questions

- [assumption] Os pontos de quebra 480, 640 e 1024 px são escolhas deste desenho; o fundador os confere nas capturas de 360 px e 1280 px, e o spec confere 320, 360 e 768 px.
- [assumption] A frase da política no formulário fica provisória ("Usamos o seu e-mail só para mandar o convite. Veja a Política de privacidade."), sem forma de aceite, até chegar o texto do advogado (US6.1).
- A validade padrão do diálogo de convite é a de hoje no admin; o desenho funcional confere.
