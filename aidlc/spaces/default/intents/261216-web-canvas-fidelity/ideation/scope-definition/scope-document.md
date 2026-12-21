# Documento de Escopo: fidelidade do app web ao canvas

Entradas: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md` e `ideation/feasibility/constraint-register.md`, mais as respostas de `scope-definition-questions.md`.

## Objetivo

Fazer cada tela do `apps/web` seguir a sua prancheta do canvas de forma fiel, nos dois temas, com a comparação lado a lado aprovada pelo fundador no fim de cada parte (declaração do intent; C-02, C-12).

## Dentro do escopo

- As 21 pranchetas do app em `docs/design/reestilizacao-v2/canvas/`, cada tela nos dois temas (C-02): Entrar, Estilo, WebNav, WebTop, Main, PainelEscuro, Scanner, ScannerEscuro, WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos, WebReal, WebRealAtivacao, WebRealModo, WebRealOrdens e WebRealSaque.
- A saída das regras de base do `globals.css` do app que mudam o visual, como no admin; o foco visível fica (C-03).
- Os valores do canvas no arquivo de tema do app: sombras, raios, pesos, tamanhos e a cor de link (C-06).
- Os ajustes do kit de `src/components/ui` onde o admin fica igual, e variantes próprias do app nos demais casos, listadas no teste de paridade (C-04).
- O arquivo WOFF2 da Plus Jakarta Sans 500, como arquivo de fonte, com a lista fechada do teste de fontes mudando junto (Q3).
- Os desvios do app aceitos no intent anterior deixam de valer; vale a prancheta. Só ficam os desvios que a CSP, as regras do projeto ou a estrutura lida pelos specs exigem, cada um revisto de novo pelo fundador (Q2).
- Os testes Jest e os specs de ponta a ponta que leem textos mudados pelo canvas, ajustados sem apagar caso nem baixar a cobertura (C-10, C-11).
- Um filtro de telas na suíte do `captures`, para rodar só as telas de uma parte, com o texto pronto da mudança do `captures.yml` para o fundador aplicar (Q4; C-17).

## Fora do escopo

- O `apps/admin`, a API, o backend, o banco, os contratos e as regras de negócio (C-01).
- Afrouxar a CSP ou usar estilo inline (C-05).
- Mudar arquivos de `.github/workflows/` pelas mãos do AI-DLC (C-17).
- Publicar na AWS (a fase de operação fica fora do escopo `mvp`; C-15).

## Partes e ordem

| Parte | Conteúdo | Pranchetas |
|---|---|---|
| B1 | A base: regras de base fora, tema (sombras, raios, pesos, cor de link), ajustes do kit, fonte 500, moldura, entrada e guia de estilo | WebNav, WebTop, Entrar, Estilo |
| B2 | Painel e scanner | Main, PainelEscuro, Scanner, ScannerEscuro |
| B3 | O resto do PAPER | WebBots, WebBot, WebBotNovo, WebPnl, WebConta, WebConvite, WebNovoAceite, WebTermos |
| B4 | As telas do REAL | WebReal, WebRealAtivacao, WebRealModo, WebRealOrdens, WebRealSaque |

A base vem primeiro porque tirar as regras de base e mudar o tema alcança todas as telas; as demais partes seguem por área (Q1).

## Critério de pronto de cada parte

- Run verde do `ci` do commit (C-14).
- Run do `captures` só com as telas da parte, nos dois temas, comparado com as pranchetas e aprovado pelo fundador (C-12).
- Casos do `verify.sh` contados contra a referência do commit de partida, sem perda; piso de 80% (C-11).

## Fluxo de valor

Prancheta → valores levados ao tema e às classes da tela → testes ajustados → `ci` verde → `captures` da parte → comparação lado a lado → aprovação do fundador → próxima parte. No fim de B4, um run completo do `captures` e a publicação liberada (C-12, C-15).
