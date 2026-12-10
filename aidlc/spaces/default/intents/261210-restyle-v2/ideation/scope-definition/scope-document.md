# Documento de escopo — Reestilização v2

Base: `scope-definition-questions.md` (Q1 a Q4), `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md` e `raid-log.md`, e o canvas (`docs/design/reestilizacao-v2/canvas/`).

## Dentro do escopo

| Capacidade | Prioridade | Origem |
|---|---|---|
| Duas paletas no arquivo de tema de cada app: clara (padrão) e escura, com os mesmos papéis de cor | Must | Q1, Q2; C-02, C-11 |
| Tema aplicado antes da primeira pintura, sem piscar, por um script próprio com o nonce da requisição | Must | Q2; C-03 |
| Botão "Tema escuro" no topo, com a escolha guardada no navegador | Must | Q2; C-10, C-11 |
| Plus Jakarta Sans nos textos e JetBrains Mono nos números, servidas pelo app | Must | Q1, Q2; C-06 |
| Componente de selo com as seis variantes do canvas, sem ícone | Must | Q1, Q2; C-13 |
| Botões, campos, cartões, menu e topo no estilo do canvas | Must | Q2; canvas |
| Todas as telas do `apps/web` (W1 a W20) e do `apps/admin` (A1 a A17) no visual novo, nos dois temas; as telas fora do canvas pelo guia de estilo, sem layout novo | Must | Q1, Q2; C-14 |
| Admin com o mesmo comportamento de tema e a marca grafite | Must | Q1; C-12 |
| Contraste aprovado nos dois temas e capturas nos dois temas, nos três navegadores | Must | Q2; C-08, C-18 |
| Gráfico do P&L no painel e mini gráfico de tendência no scanner, como no canvas | Should | Q2: só se não mudarem dados nem os textos que os specs leem |

## Fora do escopo

| Item | Origem |
|---|---|
| Mudança de regra de negócio, rota, contrato da API, banco ou AWS | C-15; intent-statement (Q8) |
| Mudança nos specs de ponta a ponta e nos textos e `data-testid` que eles leem | C-07 |
| Pacote novo de produção (inclusive `next-themes`) sem decisão do fundador | C-05 |
| Afrouxar a CSP | C-03 |
| Layout novo para telas que o canvas não desenhou | C-14 |
| Guardar a escolha do tema na conta, no servidor | C-10 |

## Ordem de entrega

Por dependência e risco (Q3): base no `apps/web` com a fatia de ponta a ponta (entrar, painel, scanner), depois telas do PAPER, depois telas do REAL, por último o `apps/admin`. Nenhuma parte tem data própria; todas vêm antes da publicação na AWS (Q4; C-17).

## Validação escopo contra prazo

Sem data fixa (C-17); o tamanho é parecido com o do redesign anterior, só que sobre uma base pronta (o tema já está num arquivo só). Não há conflito entre escopo e prazo.

## Assumptions & Open Questions

None.
