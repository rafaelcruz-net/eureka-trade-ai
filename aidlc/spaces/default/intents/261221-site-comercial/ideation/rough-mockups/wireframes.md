# Esboços de tela: site comercial público do MemeTrade

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Entradas: `intent-statement.md` (estágio `intent-capture/`), `scope-document.md` e `intent-backlog.md` (estágio `scope-definition/`), e o canvas `docs/design/site-comercial/canvas/` (pranchetas "Site · tema claro" e "Site · tema escuro", 1440 px).
- Respostas: `rough-mockups-questions.md`, Q1 a Q7, confirmadas pelo fundador.
- [memory:M1] `project.md#Corrections`: WCAG 2.1 AA completo antes de abrir ao público.
- [memory:M2] `team.md#Code Style`: a prancheta vale; cada tela é refeita a partir dela.

## Como ler estes esboços

O canvas é a referência visual do site em 1440 px, nos dois temas [memory:M2]; estes esboços não o redesenham. Eles registram a estrutura e cobrem o que o canvas não desenha: a tela pequena [Q1] [Q2], os estados do formulário [Q3] [Q4] e a lista de espera do admin [Q5]. As cores, as fontes e os espaçamentos vêm do canvas.

## Arquitetura da informação

```
Site (domínio raiz, página única)
├── Topo: marca · Funcionalidades · Como funciona · Segurança · Perguntas · Tema escuro · Entrar · Pedir convite
├── #topo        Chamada principal + formulário #convite + prévia do app (dados fictícios)
├── Em resumo    4 pontos
├── #funcionalidades  6 cartões
├── #como-funciona    4 passos
├── Simulado e real
├── #seguranca   faixa escura, 4 cartões
├── Facilidades  4 itens
├── #perguntas   6 perguntas em acordeão
├── Chamada final "Comece no simulado. Decida depois." → #convite
└── Rodapé: Produto · Legal (Termos, Privacidade, Aviso de risco → app) · Contato · aviso de risco · Cubo Tecnologia

Admin
└── Lista de espera (tela nova no menu)
```

## S1. Site em 1440 px (tema claro e escuro)

```
+--------------------------------------------------------------------------------+
| [M] MemeTrade   Funcionalidades  Como funciona  Segurança  Perguntas            |
|                                    [Tema escuro] [Entrar] [Pedir convite]       |
+--------------------------------------------------------------------------------+
| Memecoins da Solana, com dados        +-----------------------------------+    |
| que você pode conferir.  (h1)         | Scanner      Fonte: ... · há 2 min |    |
| Texto de apoio                        | GATO  LUA  FOGO  ONDA (fictícios)  |    |
| Seu e-mail [_______________] [Pedir convite]  | PAPER US$ ...   REAL ... SOL |    |
| Para maiores de 18 anos. ...          +-----------------------------------+    |
+--------------------------------------------------------------------------------+
| Em resumo: [ponto] [ponto] [ponto] [ponto]                                      |
| Funcionalidades (h2): 6 cartões em grade                                        |
| Como funciona (h2): 1 → 2 → 3 → 4                                               |
| Simulado e real (h2)                                                            |
| Segurança (h2): faixa escura, 4 cartões                                         |
| Facilidades (h2): 4 itens                                                       |
| Perguntas (h2): [+ pergunta] x6 (acordeão)                                      |
| Comece no simulado. Decida depois. [Pedir convite → #convite]                   |
+--------------------------------------------------------------------------------+
| Produto | Legal: Termos · Privacidade · Aviso de risco | Contato | aviso de risco |
+--------------------------------------------------------------------------------+
```

- "Entrar" e os links legais abrem o host do app; "Pedir convite" do topo e da chamada final levam ao formulário `#convite` e põem o foco no campo de e-mail.
- O botão "Tema escuro" troca o tema e guarda a escolha no aparelho; o tema claro vale na primeira visita.
- A prévia do app é ilustração, com dados fictícios, anunciada como uma imagem com nome acessível ("Prévia do app").
- Acessibilidade: um h1 (chamada principal), h2 por seção, h3 nos cartões; marcos `header`, `nav` ("Seções do site"), `main`, `footer`; o primeiro Tab vai a um link "Pular para o conteúdo", depois à marca e à navegação. WCAG 2.1 AA nos dois temas [Q6].

## S1-m. Site em telas pequenas (até 360 px)

```
+------------------------------+
| [M] MemeTrade  [☾] [Entrar]  |
|              [Pedir convite] |
+------------------------------+
| Memecoins da Solana, com     |
| dados que você pode conferir.|
| Texto de apoio               |
| Seu e-mail                   |
| [__________________________] |
| [      Pedir convite       ] |
| Para maiores de 18 anos. ... |
| +--------------------------+ |
| | Prévia do app (empilhada)| |
| +--------------------------+ |
| Em resumo (1 coluna)         |
| Cartões em 1 coluna          |
| Passos em 1 coluna           |
| ... demais seções empilhadas |
| Perguntas (acordeão)         |
| Chamada final                |
| Rodapé em 1 coluna           |
+------------------------------+
```

- Coluna única, adaptada das pranchetas de 1440 px; aprovada pelo fundador nas capturas [Q1].
- O topo mostra marca, tema, "Entrar" e "Pedir convite"; os links das seções somem [Q2]. Em 360 px o botão de tema pode mostrar só o ícone, com o nome acessível "Tema escuro".
- A página nunca rola para o lado; alvos de toque com pelo menos 44 px, como no canvas.
- Acessibilidade: a mesma estrutura de títulos e marcos de S1; sem `nav` de seções nesta largura.

## S1-f. Formulário de pedido de convite: estados

```
Padrão                         Enviando
Seu e-mail                     Seu e-mail
[voce@exemplo.com_____]        [ana@exemplo.com______] (só leitura)
[Pedir convite]                [Enviando…] (desativado)
Frase da política (link)       Frase da política (link)

Recebido (Q3)                  E-mail inválido (Q4)
+---------------------------+  Seu e-mail
| ✓ Pedido recebido.        |  [ana@exemplo_________]
| Os convites saem aos      |  ! Digite um e-mail válido, como voce@exemplo.com
| poucos, sem data marcada. |  [Pedir convite]
+---------------------------+

Limite atingido / falha da API (Q4)
Seu e-mail
[ana@exemplo.com______]   (o e-mail continua no campo)
! Não foi possível enviar agora. Tente de novo mais tarde.
[Pedir convite]
```

- Recebido: o formulário dá lugar à mensagem; a mesma mensagem aparece quando o e-mail já tinha pedido, para não revelar quem pediu [Q3].
- E-mail inválido: a mensagem fica junto do campo e nada é enviado; limite atingido ou falha da API: a mensagem fica acima do botão [Q4].
- Cada erro tem texto e ícone, nunca só cor; a mensagem é ligada ao campo (`aria-describedby`) e anunciada (região viva); o foco volta ao campo com erro.
- A frase da política com o link fica junto do formulário (P5 no `scope-document.md`); o texto exato vem dos requisitos e do advogado.
- A idade mínima fica como no canvas: só a frase "Para maiores de 18 anos…", sem caixa de confirmação [Q7].
- Acessibilidade: o formulário tem nome acessível ("Pedir convite"); rótulo visível "Seu e-mail"; o botão é `submit`.

## S2. Admin: Lista de espera

```
+------------------------------------------------------------------------------+
| [menu do admin]  | Lista de espera (h1)                                       |
|  ...             | Pedidos de convite feitos no site. Cada pedido é apagado   |
|  Convites        | 90 dias depois de feito, ou quando vira convite.           |
|  Lista de espera |                                                            |
|  ...             | E-mail            Pedido em     Apagado em   Ações         |
|                  | ana@exemplo.com   21/12 10:04   21/03        [Emitir convite] [Apagar] |
|                  | bia@exemplo.com   21/12 11:30   21/03        [Emitir convite] [Apagar] |
|                  | [‹ anterior]  [próxima ›]                                  |
+------------------------------------------------------------------------------+
```

Estados:

- Vazia: "Nenhum pedido na lista de espera. Os pedidos feitos no site aparecem aqui." (sem botão de ação).
- Carregando: linhas de esqueleto na tabela.
- Erro: mensagem em texto com "Tentar de novo"; nunca código técnico.
- Muitos pedidos: paginação, mais recentes primeiro.

Diálogos:

```
Emitir convite                                  Apagar pedido
+-------------------------------------------+   +-------------------------------------+
| Convite para ana@exemplo.com              |   | Apagar o pedido de bia@exemplo.com? |
| Código: XXXX-XXXX   [Copiar]              |   | O e-mail sai da lista e não volta.  |
| Este código aparece só agora. Entregue-o  |   | [Cancelar]        [Apagar pedido]   |
| à pessoa por fora. O pedido foi apagado.  |   +-------------------------------------+
| [Fechar]                                  |
+-------------------------------------------+
```

- "Emitir convite" emite o convite como a tela de convites de hoje: o código aparece uma vez, e o pedido é apagado da lista [Q5].
- "Apagar" pede confirmação [Q5].
- O visual é o do kit do admin como está; nada no admin muda de aparência.
- Acessibilidade: nível básico do beta, como o resto do admin [Q6]: um h1, tabela com cabeçalhos de coluna, diálogos com nome acessível e foco preso, foco visível; o primeiro Tab segue o menu do admin.

## Assumptions & Open Questions

- [assumption] A coluna "Apagado em" mostra a data do fim da guarda de 90 dias; os requisitos confirmam se ela fica.
- O texto exato da frase da política no formulário vem dos requisitos e do advogado.
- A contagem de visitas (P4, Should) não tem tela neste esboço; a conversão no admin é desenhada quando P4 entrar.
