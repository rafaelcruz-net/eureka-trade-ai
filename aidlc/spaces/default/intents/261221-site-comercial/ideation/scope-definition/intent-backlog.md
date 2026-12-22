# Backlog do intent: site comercial público do MemeTrade

## Sources

- Entradas: `scope-document.md` deste estágio; `intent-statement.md` (estágio `intent-capture/`); `feasibility-assessment.md`, `constraint-register.md` e `raid-log.md` (estágio `feasibility/`).
- Respostas: `scope-definition-questions.md`, Q1 a Q5.
- Regras do projeto: `team.md#Walking Skeleton` (esqueleto primeiro) e `project.md#Corrections` (fases pela estratégia, WSJF dentro de cada fase, respeitando as dependências).

## Método

MoSCoW define o que é Must e Should [Q1]. A ordem segue a estratégia "risco primeiro" [Q3]: o esqueleto vem antes de tudo, e o WSJF ordena o restante dentro de cada classe, respeitando as dependências. As notas do WSJF são relativas entre os itens deste backlog (escala 1, 2, 3, 5, 8, 13).

WSJF = (valor + urgência + redução de risco) ÷ tamanho

## Backlog

| Ordem | Item | Capacidades | MoSCoW | Valor | Urgência | Risco | Tamanho | WSJF | Depende de |
|---|---|---|---|---|---|---|---|---|---|
| 1 | B1. Esqueleto: página mínima e pedido ponta a ponta | P1 (parte), P2 | Must | 8 | 8 | 13 | 5 | 5,8 | — |
| 2 | B2. Texto da política para o advogado | P5 | Must | 5 | 8 | 8 | 2 | 10,5 | B1 (frase do formulário) |
| 3 | B3. Lista de espera no admin | P3 | Must | 8 | 5 | 2 | 3 | 5,0 | B1 |
| 4 | B4. Página completa do canvas | P1 | Must | 13 | 5 | 3 | 8 | 2,6 | B1 |
| 5 | B5. Infraestrutura na AWS e texto da publicação | P6 | Should | 3 | 5 | 5 | 3 | 4,3 | B1 |
| 6 | B6. Contagem de visitas e conversão | P4 | Should | 3 | 2 | 1 | 3 | 2,0 | B1, B3 |

B1 fica em primeiro, mesmo com WSJF menor que o de B2, porque a estratégia é risco primeiro e o time constrói o esqueleto antes das demais partes. B2 vem logo depois porque a revisão do advogado é o caminho crítico da publicação (`raid-log.md` R-02, D-01).

## Itens

### B1. Esqueleto: página mínima e pedido ponta a ponta

- O que entrega: a página estática com o topo e a chamada principal do canvas, os dois temas (claro na primeira visita, escolha guardada, aplicada antes da primeira pintura), a CSP por hash sem `'unsafe-inline'`, e o formulário de pedido chegando à rota pública da API e ao banco, com o limite por IP e por e-mail, um pedido por e-mail e CORS só para o domínio raiz.
- Também entrega: a escolha do gerador do site (critério de `raid-log.md` R-01), a guarda de 90 dias com a limpeza, e o texto pronto do job da CI para o site.
- Prova: o run verde do `ci` do commit, com o job do site aplicado pelo fundador, e o run do `captures` da fatia nos dois temas comparado com a prancheta.
- Restrições: C-01 a C-09, C-13, C-14, C-22, C-23.

### B2. Texto da política para o advogado

- O que entrega: o texto da finalidade "pedido de convite" e do prazo de 90 dias, nos trechos da política que mudam, e a frase curta do formulário com o link; a versão e o momento decididos nos requisitos.
- Prova: o texto entregue ao fundador para o advogado; a publicação só depois da aprovação.
- Restrições: C-13, C-14, C-15.

### B3. Lista de espera no admin

- O que entrega: a lista de pedidos (e-mail, data, situação); emitir o convite a partir de um pedido, com o código mostrado uma vez e o pedido apagado; apagar um pedido à mão.
- Prova: o run verde do `ci`; captura da tela do admin sem mudança do visual do kit.
- Restrições: C-12, C-16, C-19.

### B4. Página completa do canvas

- O que entrega: todas as seções do canvas nos dois temas, as perguntas em acordeão, o rodapé, os links "Entrar" e legais para o app e a versão em telas pequenas sem rolagem lateral.
- Prova: o run verde do `ci` e o run do `captures` da página nos dois temas, comparado lado a lado com as pranchetas e aprovado pelo fundador.
- Restrições: C-03 a C-07, C-11, C-15, C-18, C-23.

### B5. Infraestrutura na AWS e texto da publicação

- O que entrega: o código Terraform do S3, do CloudFront com o cabeçalho da CSP, do certificado, do DNS e do redirecionamento do `www`, e o texto pronto do workflow de publicação; sem `apply`.
- Prova: os testes do Terraform e o `terraform validate`, que hoje rodam à mão.
- Restrições: C-02, C-20, C-21, C-22.

### B6. Contagem de visitas e conversão

- O que entrega: a chamada da página à API ao abrir, a contagem por dia sem cookie e sem guardar IP, e a conversão no admin.
- Prova: o run verde do `ci`.
- Restrições: C-04, C-08, C-10, C-12.

## Assumptions & Open Questions

- As notas do WSJF são estimativas relativas desta etapa; o planejamento de entrega pode refiná-las.
- A divisão final em Units é decidida na geração de Units; este backlog dá os candidatos.
