# Requisitos: fidelidade do app web ao canvas

Entradas: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md`, `ideation/rough-mockups/wireframes.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`codekb/eureka-trader-ai/business-overview.md`, `architecture.md`, `code-structure.md`, com as seções de 2026-12-16), mais as respostas de `requirements-analysis-questions.md`.

## Análise do pedido

- **Objetivo**: cada tela do `apps/web` igual à sua prancheta do canvas aprovado, nos dois temas, para que a reestilização do app possa ser dada como entregue e a publicação e os convites sigam (declaração do intent).
- **Tipo**: melhoria de interface, com leituras novas da API onde a prancheta pede um dado que o app não recebe hoje (Q2, Q8).
- **Alcance**: todas as telas do `apps/web`; leituras pontuais da API; nenhuma mudança de visual no `apps/admin`.
- **Complexidade**: padrão, com volume alto (21 pranchetas, dois temas).
- **Profundidade**: Standard.
- **Mudança de escopo registrada**: a declaração do intent, a viabilidade e o escopo diziam que a API não muda (C-01). Nesta etapa o fundador decidiu que a API muda só para entregar as leituras ou campos que as pranchetas pedem, sem regra de negócio nova (Q2, Q8). As demais exclusões continuam.

## Requisitos funcionais

### FR1 Base visual do app (parte B1)

- **FR1.1** O `globals.css` do app mantém só a entrada do Tailwind, o tema e a base mínima (`html`, `body` e o foco visível); saem as regras de elemento que mudam o visual (sublinhado e cor de todo link, margens de parágrafos, listas e tabelas, marcadores de lista, peso do negrito, borda do `fieldset`, tamanhos de h2 e h3).
- **FR1.2** O arquivo de tema do app traz os valores do canvas: sombras (cartão da entrada e diálogo), raios (cartão 20, entrada e convite 24, campo 12, caixa interna 14, opção 16, selo 6, pílula 999), escala tipográfica (h1 do topo 24/700, h2 de cartão 17/700, texto 15/400, apoio 13, rótulo 13/600, cabeçalho de tabela 12/600), a cor de link dos dois temas e as larguras e alturas que se repetem entre telas.
- **FR1.3** Botão é sempre pílula; o principal tem peso 700; link com aparência de botão nunca é sublinhado; link de texto usa a cor de link do canvas.
- **FR1.4** O kit de `src/components/ui` segue o canvas (botão, cartão, selo, campo, tabela, aviso, segmentado, diálogo); muda nos dois apps só onde o visual do admin fica igual; as variantes só do app ficam em arquivos só do app.
- **FR1.5** A Plus Jakarta Sans 500 entra como arquivo de fonte local e é usada onde a prancheta pede 500 num texto.
- **FR1.6** O guia Estilo é a referência dos valores comuns e é conferido pelas telas da B1.

### FR2 Moldura (WebNav e WebTop)

- **FR2.1** O menu segue WebNav: logo "M" e "MemeTrade", itens com ícone de 20 px, 44 px de altura e raio 12, item ativo com fundo próprio e peso 600, "Carteira do bot" com o selo REAL, sem sublinhado.
- **FR2.2** O topo segue WebTop: h1 24/700 com o selo do modo e, à direita, "Tema escuro", "Enviar feedback", a carteira num chip e "Sair", em pílulas de 40 px.
- **FR2.3** Cada tela mostra o selo da sua prancheta: o painel com os selos PAPER e REAL lado a lado, as telas do PAPER com "MODO PAPER (simulado)" e as do REAL com "REAL" (Q5).
- **FR2.4** No scanner, o topo segue a prancheta dele: só "Tema escuro" e a carteira, sem "Enviar feedback" e "Sair" (Q4).

### FR3 Entrada (Entrar)

- **FR3.1** A entrada segue a prancheta Entrar: painel de apresentação à esquerda e cartão de 420 px com raio 24 e sombra à direita, h1 "Entrar", aviso com ícone e "Conectar Phantom" em largura total.
- **FR3.2** A frase "Ao entrar, você aceita os Termos de uso e a Política de privacidade" volta, como informação, com os dois links (Q3, Q9).
- **FR3.3** O aceite continua explícito no convite e no novo aceite; o login não registra aceite (Q9).

### FR4 Painel (Main e PainelEscuro)

- **FR4.1** O painel segue Main no claro e PainelEscuro no escuro: aviso de fonte simulada, dois cartões de saldo ("Simulado · PAPER" e "Real · carteira do bot", valor 40/700), cartão "P&L PAPER" com 1D/7D/30D, cartão "Do scanner" e cartão "Seus bots" com o botão "Novo bot" e a tabela Nome, Modo, Estado, P&L, Última ordem.
- **FR4.2** Os modos nunca são somados (regra do projeto).

### FR5 Scanner (Scanner e ScannerEscuro)

- **FR5.1** O scanner segue Scanner no claro e ScannerEscuro no escuro: topo com a hora, aviso das fontes, cartão de filtros, cartão "Tokens" com a tabela de 7 colunas (cabeçalho sem maiúsculas) e o cartão de detalhe ao lado.
- **FR5.2** A busca de token e os estados de carregando, vazio, erro e "desconhecido" continuam com o comportamento de hoje, no visual da prancheta.

### FR6 Telas do PAPER restantes (parte B3)

- **FR6.1** `/bots` segue WebBots.
- **FR6.2** `/bots/new` e `/bots/new/[botId]` seguem WebBotNovo.
- **FR6.3** `/bots/[botId]` segue WebBot.
- **FR6.4** `/pnl` segue WebPnl.
- **FR6.5** `/conta` segue WebConta.
- **FR6.6** `/convite` e `/convite/[codigo]` seguem WebConvite.
- **FR6.7** `/novo-aceite` segue WebNovoAceite.
- **FR6.8** `/termos` e `/privacidade` seguem WebTermos.

### FR7 Telas do REAL (parte B4)

- **FR7.1** `/real` segue WebReal (e `/real/carteira` continua redirecionando para lá).
- **FR7.2** `/real/ativacao` segue WebRealAtivacao.
- **FR7.3** `/real/deposito-saque` segue WebRealSaque, com "Sacar" na cor principal (Q7).
- **FR7.4** `/real/modo` segue WebRealModo.
- **FR7.5** `/real/ordens` segue WebRealOrdens, e a aba "Condicionais" segue a mesma tabela.

### FR8 Telas e estados sem prancheta

- **FR8.1** Carregando, vazio e erro seguem os cartões, avisos e selos da prancheta da própria tela.
- **FR8.2** Os diálogos sem prancheta (excluir bot, encerrar bot e os demais) seguem o diálogo de WebRealModo (Q6).
- **FR8.3** A página não encontrada segue o cabeçalho simples e o cartão de WebConvite.

### FR9 Leituras novas da API

- **FR9.1** Onde a prancheta pede um dado que o app não recebe hoje (por exemplo, a "Última ordem" em "Seus bots" e "Comparar com o período anterior" no P&L), a API ganha a leitura ou o campo, sem regra de negócio nova (Q2, Q8).
- **FR9.2** A lista exata das leituras novas sai do design; cada uma é aprovada pelo fundador antes do código.

### FR10 Comparação com as pranchetas

- **FR10.1** A suíte do `captures` aceita a lista de telas da parte (campo `screens`) e grava no registro deste intent; o texto pronto da mudança do `captures.yml` é entregue na B1, e o fundador o aplica antes do run da B2.
- **FR10.2** O run da B1 é completo (todas as telas do app e o admin); da B2 em diante, só as telas da parte.
- **FR10.3** Cada parte entrega, no resumo da Unit, uma tabela por tela (captura, prancheta e desvios), com a lista de conferência da FR10.4.
- **FR10.4** A lista de conferência de cada tela, nos dois temas: layout (regiões, ordem e colunas), cartões (raio, borda, sombra e espaçamento interno), tipografia (família, tamanho e peso), cores (papéis do canvas), links e botões (forma, cor e sublinhado), selos e textos. Uma diferença de até 2 px numa medida não conta; qualquer outra é corrigida ou vira desvio aprovado pelo fundador (Q1).

## Requisitos não funcionais

- **NFR1 CSP**: a CSP estrita do `apps/web` não muda; nada usa estilo inline; todo valor do canvas vem de classes do Tailwind e variáveis do tema.
- **NFR2 Admin**: o visual do `apps/admin` não muda (regra do projeto); os arquivos dele mudam só para manter a paridade (linhas novas no tema, cópia da fonte 500, `OFL.txt`), e o admin não carrega o peso 500.
- **NFR3 Acessibilidade**: teclado, foco visível, rótulos visíveis, contraste de 4,5:1 no texto e de 3:1 em borda de campo e anel de foco nos dois temas, um h1 por tela, cor nunca como único sinal; a cor de link nova passa no teste de contraste nos dois temas.
- **NFR4 Larguras**: a partir de 1280 px a tela segue a prancheta; abaixo disso o layout se adapta com os mesmos cartões, tipografia e cores; em 360 px a página nunca rola para o lado.
- **NFR5 Testes**: ficam os `data-testid`, os `id`, os papéis e a estrutura que os specs leem; textos mudados pelo canvas mudam com os testes; nenhum caso se perde contra a referência medida no commit de partida da B1; o piso de 80% de cobertura continua.
- **NFR6 Guardas**: `styles-guard.test.ts`, `theme.test.ts`, `font-guard.test.ts` (teto de 122.880 bytes), `layout.test.tsx` e o teste de paridade mudam por decisão registrada, nunca para baixar uma exigência.
- **NFR7 Prova no navegador**: casos novos no spec só de leitura `canvas-fidelity-slice` (botão que é link sem sublinhado, nenhuma violação de CSP, nos dois temas); o `verify.sh` não muda.
- **NFR8 API**: cada leitura nova entra no `openapi-guest.yaml` com os tipos do app gerados, os testes de contrato e o isolamento por conta (devolve 403 ou 404 para outra conta); uma leitura pesada entra num cenário de carga e passa pelo portão de carga antes da publicação.
- **NFR9 Fontes**: fontes só por arquivos WOFF2 locais; nenhum pacote novo de produção.
- **NFR10 Textos**: todo texto de interface vem do catálogo e passa pela varredura de termos proibidos.

## Restrições

- Ficam fora o banco, as migrações, a infraestrutura e as regras de negócio; a API muda só pela FR9.
- Só o fundador muda os arquivos de `.github/workflows/`.
- A prova de cada parte é o `ci` verde do commit e o `captures` da parte aprovado (regra do projeto).
- Sem data marcada; a publicação e os convites esperam o fim do intent.

## Premissas

- As pranchetas `.dc.html` trazem os valores que podem ser levados ao tema e às classes (A-01 da viabilidade).
- A paleta escura do canvas vale para as telas sem prancheta escura separada (A-02 da viabilidade).

## Fora do escopo

- O visual do `apps/admin`.
- Regras de negócio, banco e infraestrutura.
- Afrouxar a CSP.
- Publicar na AWS (fora do escopo `mvp`).

## Perguntas em aberto

- A lista exata das leituras novas da API (FR9.2), que sai do design.
- O tempo do run completo do `captures` com o admin (B1), a medir.
- A diferença entre 110 e 125 casos levantada no intent anterior, a apurar na B1.
