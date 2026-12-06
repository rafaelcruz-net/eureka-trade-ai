# Rough Mockups — Perguntas

Base: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md`, `intent-backlog.md` e uma leitura das telas de hoje.

O que já existe e continua valendo:

- **Navegação do `apps/web`:** fica no topo, com Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot (só com o REAL ligado, com o selo âmbar do REAL) e Conta. Há um link para pular ao conteúdo.
- **Telas pequenas:** o app é pensado para telas de 1280 px ou mais. Abaixo disso aparece um aviso de "melhor no computador", mas a tela continua usável e nunca rola para o lado em 360 px. Termos e privacidade se adaptam a partir de 320 px.
- **Cores com significado:**
  - azul para links e ações;
  - amarelo para o foco;
  - vermelho para perigo;
  - âmbar só para o REAL;
  - roxo para `unknown`.
- **Contraste:** um teste já confere pelo menos 4,5:1 entre texto e fundo no tema (`tokens.test.ts`).
- **Nome:** "MemeTrade Analytics", sem logotipo.

## Q1. [Design] Como fica a navegação de cada app?

A. Barra lateral fixa à esquerda, com os mesmos itens e a mesma ordem de hoje e o item atual marcado. No topo ficam o nome do produto, o selo "Simulado" e o selo da carteira. Abaixo de 1280 px a barra vira um menu que abre por um botão. O `apps/admin` usa o mesmo layout com os próprios itens (Recommended)
B. Navegação no topo, como hoje, só com o visual novo
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Design] Quais tamanhos de tela atender?

A. Os mesmos de hoje: o computador (1280 px ou mais) é o principal, e o aviso continua abaixo disso. Toda tela continua usável e sem rolagem lateral em 360 px, e termos e privacidade se adaptam a partir de 320 px (Recommended)
B. Tornar o app completo no celular e tirar o aviso (amplia o escopo)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Design] Qual paleta usar?

A. Neutros frios (cinza-azulado escuro, como os temas "slate" do shadcn/ui), com o azul como cor das ações. Verde e vermelho só para ganho e perda, sempre com sinal (+/−) e texto. O âmbar fica reservado ao REAL e o roxo ao `unknown`, como hoje. O teste de contraste de 4,5:1 continua valendo (Recommended)
B. Um acento verde, comum em produtos de cripto
C. Uma identidade que você já tem (diga quais cores)
X. Other (please specify)

[Answer]: A

## Q4. [Design] Qual tipografia usar?

A. Inter para os textos, com números de largura fixa nas tabelas e nos valores, e uma fonte monoespaçada (JetBrains Mono) para endereços de carteira e de token. As fontes ficam no próprio app (`next/font`), sem chamada a servidor de fontes, o que a CSP exige (Recommended)
B. Geist Sans e Geist Mono
C. A fonte do sistema, como hoje
X. Other (please specify)

[Answer]: A

## Q5. [Design] Como organizar a informação nas telas principais?

A. Padrões fixos em todas as telas:
   - **Painel:** cartões de resumo separados, Simulado (US$) e Real (SOL), nunca somados, com o aviso fixo no simulado.
   - **Listas:** tabelas densas com cabeçalho fixo e rolagem própria em telas estreitas.
   - **Formulários:** em cartões, com o rótulo sempre visível.
   - **Ações que apagam ou mexem com dinheiro:** confirmadas num diálogo.
   - **Estados:** carregando, erro, vazio e `unknown` com visuais próprios.

   (Recommended)
B. Telas mais espaçadas, com menos informação por vez
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q6. [Design] Qual é o critério de acessibilidade?

A. O critério do beta, medido assim:
   - contraste de pelo menos 4,5:1 para texto e 3:1 para bordas de campos e para o anel de foco, conferido no teste do tema;
   - foco visível em todo elemento interativo, conferido nos testes de componentes;
   - navegação completa por teclado e rótulos visíveis.

   O WCAG 2.1 AA completo fica para antes da abertura ao público, como já está decidido (Recommended)
B. Exigir o WCAG 2.1 AA completo já neste trabalho
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Produto] E a marca?

A. Manter o nome "MemeTrade Analytics" com um logotipo só de texto (o nome numa fonte e peso próprios) e um ícone simples para a aba do navegador (Recommended)
B. Você fornece um logotipo
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
