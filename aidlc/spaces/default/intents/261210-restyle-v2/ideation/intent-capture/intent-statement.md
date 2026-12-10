# Declaração do objetivo — Reestilização v2

## Problem Statement

O pedido é reestilizar os apps web e admin conforme o canvas: tema claro padrão com tema escuro opcional, Plus Jakarta Sans e uma nova paleta de selos [desc].

O problema principal é a confiança: o tema escuro de hoje parece pesado e técnico, e um tema claro e suave, com cara de produto financeiro de mercado, passa mais confiança aos convidados [Q1].

## Target Customer

- Os convidados do beta usam o `apps/web` [Q2].
- O fundador usa o `apps/admin` [Q2].

## Success Metrics

| Métrica | Como medir | Fonte |
|---|---|---|
| As telas dos dois apps seguem o canvas no tema claro e no tema escuro | revisão do fundador sobre as capturas de todas as telas dos dois apps, nos dois temas, em 1280 e 360 px, no fim de cada parte | [Q3] [Q10] |
| O contraste passa nos dois temas | testes de contraste dos dois apps | [Q3] |
| Os 105 casos de ponta a ponta continuam verdes, sem mudar specs | `bash scripts/verify.sh` e a CI | [Q3] |
| A CSP estrita do `apps/web` continua igual | teste da CSP e specs de CSP no navegador | [Q3] [memory:M1] |
| As capturas do `captures` passam no Chromium, no Firefox e no WebKit, nos dois temas | workflow manual `captures` | [Q3] |

## Initiative Trigger

O fundador desenhou e aprovou o canvas e quer o visual novo antes da publicação na AWS e do envio dos convites [Q4].

## Initial Scope Signal

**Escopo do fluxo (workflow-selected):** `mvp` [scope].

**Limite do produto confirmado pelo fundador [Q8] [Q9]:**

- Não mudam: regras de negócio, rotas, contrato da API, os textos e `data-testid` que os specs leem, nem os specs de ponta a ponta [Q8].
- Nenhum pacote novo de produção entra sem decisão do fundador [Q8].
- A CSP não é afrouxada [Q8] [memory:M1].
- Telas que o canvas não desenhou não ganham layout novo [Q8] [Q9].
- Essas telas também recebem o tema novo nos dois temas, seguindo o guia de estilo do canvas (fontes, cores, selos e componentes), para o app não ficar misturado [Q9].
- As regras que as telas mostram continuam: PAPER e REAL nunca somados [memory:M2]; dado de mercado ausente como `unknown`, nunca zero [memory:M3].

**Direção visual:** tema claro padrão, tema escuro opcional, Plus Jakarta Sans e a nova paleta de selos, conforme o canvas [desc].

## Assumptions & Open Questions

None.
