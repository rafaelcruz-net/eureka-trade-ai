# Declaração do objetivo — Novo visual do frontend

## Problem Statement

O pedido é refatorar o frontend dos dois apps (`apps/web` e `apps/admin`) para usar frameworks de mercado, Tailwind CSS e shadcn/ui, e assim deixar de ter cara de protótipo [desc].

O problema principal é a confiança: as telas parecem protótipo, e isso tira a confiança dos convidados do beta num produto que mexe com dinheiro [Q1].

## Target Customer

- Os convidados do beta (até 20 pessoas, só no modo PAPER) usam o `apps/web` [Q2].
- O fundador usa o `apps/admin` [Q2].

## Success Metrics

| Métrica | Como medir | Fonte |
|---|---|---|
| Todas as telas dos dois apps usam Tailwind CSS e componentes shadcn/ui, sem o CSS antigo | revisão do código: nenhuma folha de estilo escrita à mão além da base do Tailwind | [Q3] |
| Os 79 specs de ponta a ponta continuam verdes | `bash scripts/verify.sh` e a CI | [Q3] |
| A acessibilidade básica do beta continua valendo: navegação por teclado, foco visível, rótulos visíveis e contraste legível no tema escuro | testes de componentes e specs de ponta a ponta | [Q3] |
| Nenhuma tela rola para o lado em 360 px | specs de ponta a ponta com largura de 360 px | [Q3] |

## Initiative Trigger

O próximo passo do produto é publicar na AWS e enviar os convites do beta. A primeira impressão dos convidados já deve ser a do produto final [Q4]. Por isso o novo visual vem antes da publicação na AWS [desc].

## Initial Scope Signal

**Escopo do fluxo (workflow-selected):** `mvp` [scope].

**Limite do produto confirmado pelo fundador:**

- Não mudam as regras de negócio nem os contratos da API [desc] [Q7].
- Ficam fora: telas ou funcionalidades novas, mudança de rotas e textos legais [Q7].
- Os textos de interface só mudam onde o novo componente pedir, sem mudar o sentido [Q7].
- Os avisos obrigatórios continuam [Q7]:
  - o aviso de dinheiro simulado do PAPER;
  - o dado ausente como `unknown`, com fonte e horário [memory:M2];
  - nenhuma promessa de lucro ou de detecção de fraude [memory:M1].

**Direção visual:** o tema escuro continua como base, com paleta, tipografia e espaçamentos novos definidos nos mockups, e os mesmos componentes nos dois apps [Q8].

## Assumptions & Open Questions

None.
