# Documento de escopo — Novo visual do frontend

Base: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md`, `ideation/feasibility/constraint-register.md` e `scope-definition-questions.md` (Q1 a Q4).

## Objetivo

Dar às 37 telas dos dois apps um visual de produto final, com Tailwind CSS v4 e shadcn/ui, antes da publicação na AWS e dos convites do beta. O motivo é que as telas parecem protótipo e tiram a confiança dos convidados num produto que mexe com dinheiro (intent-statement, Problem Statement).

## Dentro do escopo

- **Todas as 37 telas** (Q1):
  - 20 telas no `apps/web`, inclusive as 6 do REAL (Q4);
  - 17 telas no `apps/admin`, inclusive as 6 do REAL.
- **Obrigatório (Must)** (Q2):
  - o tema escuro novo (cores, fontes, espaçamentos), definido nos mockups e aprovado pelo fundador (C-14);
  - o layout de cada app com a navegação;
  - os componentes do shadcn/ui copiados em `src/components/ui` de cada app (C-04);
  - o novo visual em todas as telas;
  - a remoção do CSS antigo de cada app.
- **Desejável (Should)** (Q2): esqueleto de carregamento, transições suaves e ícones nos menus e botões.

## Fora do escopo

- **Pode ficar para depois (Could)** (Q2): tema claro.
- **Fora (Won't)** (Q2, C-11):
  - telas ou funcionalidades novas;
  - página de apresentação para quem não está logado;
  - mudança de regra de negócio, de contrato da API ou de rota;
  - mudança de texto legal.

## Limites que não mudam

Os detalhes estão no `constraint-register.md`:

- os `data-testid`, papéis, rótulos e textos que os 79 specs usam (C-05);
- o piso de 80% de cobertura (C-06);
- a CSP estrita (C-03);
- os 360 px sem rolagem lateral (C-08);
- os avisos obrigatórios: simulado, `unknown` e sem promessa de lucro (C-12);
- PAPER e REAL nunca somados (C-13);
- a acessibilidade básica do beta (C-15).

## Ordem das partes

A ordem é pela dependência e pelo risco (Q3, C-17):

1. **Base e fatia de ponta a ponta:**
   - o tema, o layout com navegação e os componentes;
   - as telas entrar, painel e scanner do `apps/web`.

   O scanner tem tabela, filtros e tooltips, então prova o risco da CSP com estilo inline (R-1 do `raid-log.md`).
2. **Telas do PAPER no `apps/web`**, na ordem de uso dos convidados: bots (lista, criação e detalhe), P&L, conta, convite, novo aceite, termos e privacidade. O CSS antigo do `apps/web` só sai depois da parte 3.
3. **Telas do REAL no `apps/web`:** visão geral, ativação, carteira, depósito e saque, modo e ordens. Ao fim desta parte, o CSS antigo do `apps/web` sai.
4. **Todo o `apps/admin`:**
   - a cópia dos componentes e do tema;
   - as 17 telas;
   - a remoção do CSS antigo do `apps/admin`.

Cada parte termina com o `verify.sh` e a CI verdes (C-17).

## Prazo

Não há data fixa; o trabalho termina antes da publicação na AWS (feasibility-assessment, "Prazo, custo e equipe").

## Assumptions & Open Questions

None.
