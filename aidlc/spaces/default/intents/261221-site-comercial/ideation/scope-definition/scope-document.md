# Documento de escopo: site comercial público do MemeTrade

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- Entradas: `intent-statement.md` (estágio `intent-capture/`), `feasibility-assessment.md`, `constraint-register.md` e `raid-log.md` (estágio `feasibility/`).
- Respostas: `scope-definition-questions.md`, Q1 a Q5, confirmadas pelo fundador.
- [memory:M1] `team.md#Walking Skeleton`: a primeira Unit é a menor fatia integrada que funciona de verdade.
- [memory:M2] `team.md#Way of Working`: nenhum workflow muda pelas mãos do AI-DLC.

## Objetivo

Pôr no ar, no domínio raiz, a página pública do MemeTrade do canvas aprovado, nos temas claro e escuro, que explica o produto a quem não o conhece e recebe pedidos de convite para o beta, guardados no MemeTrade e tratados pelo fundador no admin [intent-statement.md].

## Dentro do escopo

| Capacidade | Prioridade | O que inclui | Fonte |
|---|---|---|---|
| P1. Página do site | Must | A página única do canvas (topo, chamada principal, resumo, funcionalidades, como funciona, simulado e real, segurança, facilidades, perguntas, chamada final, rodapé), nos dois temas, estática, com a CSP por hash, em 1440 px e em telas pequenas | [Q1], `constraint-register.md` C-01 a C-07 |
| P2. Pedido de convite | Must | Formulário com e-mail e a frase da política; rota pública na API com limite por IP e por e-mail, um pedido por e-mail, CORS só para o domínio raiz; guarda de 90 dias com limpeza | [Q1], C-08, C-09, C-13, C-14 |
| P3. Lista de espera no admin | Must | Ver os pedidos; emitir o convite a partir de um pedido (o código aparece uma vez e o pedido é apagado); apagar um pedido à mão | [Q1], [Q2], C-16, C-19 |
| P5. Política de privacidade | Must | O texto da finalidade "pedido de convite" e do prazo, nos trechos da política que mudam, entregue ao advogado; o site só vai ao ar depois da aprovação dele | [Q1], [Q5], C-13 |
| P4. Contagem de visitas | Should | Contagem por dia, sem cookie e sem guardar IP; conversão (pedidos ÷ visitas) no admin. Pode entrar depois da publicação | [Q1], C-10 |
| P6. Infraestrutura na AWS | Should | Código Terraform do S3, do CloudFront (com o cabeçalho da CSP), do certificado, do DNS e do redirecionamento do `www`, e o texto pronto da publicação; sem `apply` | [Q4], C-20, C-21 |

Junto da primeira fatia entra o texto pronto do job da CI para o site novo (lint, testes e build), que o fundador aplica [memory:M2]; sem ele, o run do `ci` não prova o site.

## Fora do escopo

| Item | Por quê | Fonte |
|---|---|---|
| Outros idiomas e páginas além da página única (blog, preços, imprensa) | Fronteira confirmada na captura | `intent-statement.md` |
| CAPTCHA, ferramentas de análise de terceiros, cookies e pixels | Contradizem a CSP estrita e a política v4 | `feasibility-assessment.md`, C-04 |
| Envio de e-mail (confirmação do pedido ou entrega do convite) | O projeto não tem serviço de envio; o fundador entrega o código por fora | `feasibility-assessment.md`, [Q2] |
| `apply` na AWS e publicação | A publicação segue o fluxo de implantação de hoje, depois deste trabalho | [Q4] |
| Envio dos convites | Preso à fatia verde na mainnet e às pendências SP-09, SP-10, SP-16, SP-17 e SP-18 | C-17 |
| Mudança no visual do `apps/admin` | A lista usa o kit do admin como está | C-19 |
| Meta numérica das métricas | Definida depois das 4 primeiras semanas de dados | `raid-log.md` R-07 |
| Alterar os workflows | Só o fundador altera, a partir do texto pronto | [memory:M2], C-22 |

## Escopo mínimo viável

P1, P2, P3 e P5 [Q1]. Com elas, um visitante lê a página nos dois temas e pede um convite, o fundador vê a lista e emite o convite, e a política cobre o dado coletado. P4 e P6 completam a medição e a publicação e podem chegar depois.

## Sequência

Risco primeiro [Q3] [memory:M1]: a primeira fatia é a página mínima no visual do canvas, estática, com o tema e a CSP por hash (o risco R-01), e o formulário chegando à API e ao banco. Depois dela, as demais capacidades seguem a ordem do `intent-backlog.md`.

## Mapa do fluxo de valor

```mermaid
flowchart LR
  V[Visitante] --> S[Página do site<br/>P1]
  S --> F[Formulário de pedido<br/>P2]
  F --> A[API: pedido guardado<br/>limite e guarda de 90 dias]
  A --> L[Lista de espera no admin<br/>P3]
  L --> C[Convite emitido<br/>código entregue por fora]
  C --> E[Entrada no app<br/>PAPER]
  S -. contagem de visitas P4 .-> M[Conversão no admin]
  A -.-> M
  P[Política com a finalidade<br/>P5, advogado] -. libera a publicação .-> S
```

Texto do fluxo: o visitante abre a página (P1) e pede um convite pelo formulário (P2); a API guarda o pedido; o fundador vê a lista de espera no admin (P3) e emite o convite, que ele entrega por fora; com o código, a pessoa entra no app no modo PAPER. A contagem de visitas (P4) e os pedidos dão a conversão. A política com a finalidade nova (P5), aprovada pelo advogado, libera a publicação.

## Prazo

Sem data fixa; pronto antes da publicação na AWS e dos convites (`feasibility-assessment.md`). Nenhuma capacidade tem prazo próprio.

## Assumptions & Open Questions

- [assumption] P6 é Should porque a Q1 não a listou entre as Must; ela continua dentro deste trabalho [Q4].
- A versão da política e o efeito no aceite dos usuários do app ficam para os requisitos (`raid-log.md` I-01, R-03).
