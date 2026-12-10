# Intent Capture & Framing — Perguntas

## Sources

- [desc] Initial description: "Reestilização v2 dos apps web e admin conforme o canvas: tema claro padrão com tema escuro opcional, Plus Jakarta Sans e nova paleta de selos."
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER afrouxar a CSP do `apps/web` (por exemplo, `'unsafe-inline'` em `style-src`) sem uma decisão registrada do fundador. (origem: Q2 do Feasibility, C-03 e Q10 da descoberta de práticas do intent 261206-frontend-redesign) (affirmed 2026-12-06)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER somar os modos PAPER e REAL num total geral, em tela, API ou relatório. (origem: Q8) (affirmed 2026-11-21)"
- [memory:M3] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero, exibindo fonte, timestamp, frescor e cobertura. (origem: C-05, PRD §4) (affirmed 2026-10-26)"

Contexto: o intent `261206-frontend-redesign` acabou de levar os dois apps para Tailwind CSS v4 e shadcn/ui, com um tema escuro único. O canvas "Reestilização MemeTrade" (fontes em `docs/design/reestilizacao-v2/canvas/`, decisões em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`) propõe o visual novo: tema claro inspirado na Coinbase, tema escuro opcional, Plus Jakarta Sans, seis selos sem ícone e grafite como cor do admin.

## Q1. [Produto] Qual é o principal problema que a reestilização v2 resolve?

A. O tema escuro de hoje parece pesado e técnico; um tema claro, suave e com cara de produto financeiro de mercado passa mais confiança aos convidados (Recommended)
B. Os selos de hoje confundem: o REAL usa a mesma cor dos avisos e alguns trazem símbolos que poluem a leitura
C. Os dois acima, nessa ordem
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Para quem é a reestilização v2?

A. Para os convidados do beta no `apps/web` e para o fundador no `apps/admin`, como o redesign anterior (Recommended)
B. Só para os convidados (`apps/web`); o admin fica como está
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Como sabemos que deu certo?

A. As telas dos dois apps seguem o canvas no tema claro e no escuro; o contraste passa nos dois temas; os 105 casos de ponta a ponta continuam verdes sem mudar specs; a CSP estrita continua igual; e as capturas do `captures` passam nos três navegadores nos dois temas (Recommended)
B. As mesmas de A, sem as capturas no tema escuro
C. A aprovação visual do fundador, sem métrica
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Contexto] O que motiva a reestilização agora?

A. O fundador desenhou e aprovou o canvas e quer o visual novo antes da publicação na AWS e dos convites (Recommended)
B. Feedback dos convidados sobre o visual atual
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Stakeholders] Quem são os interessados e o que importa para cada um?

A. O fundador (responsável do projeto, decide escopo, prioridade e aprova cada etapa) e os convidados do beta (usam o `apps/web`; querem um app claro, confiável e fácil de ler) (Recommended)
B. Só o fundador
C. Not identified
X. Other (please specify)

[Answer]: A

## Q6. [Stakeholders] Quem decide escopo e prioridade, e quem influencia?

A. O fundador decide sozinho; os convidados influenciam só pelo feedback do app (Recommended)
B. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Comunicação] Há exigência de comunicação ou de relatório?

A. Não além dos portões do AI-DLC e das capturas no fim de cada parte para o fundador olhar (Recommended)
B. Um resumo semanal ao fundador
C. Not applicable
X. Other (please specify)

[Answer]: A

## Q8. [Limites] O que esta primeira versão deixa de fora? (o plano `mvp` já foi escolhido)

A. Nenhuma regra de negócio, rota, contrato da API, texto que os specs leem nem `data-testid` muda; os specs de ponta a ponta não mudam; nenhum pacote novo de produção sem decisão do fundador; a CSP não é afrouxada; e as telas novas que o canvas não desenhou ficam de fora (Recommended)
B. As mesmas de A, e o tema escuro também fica para depois (só o tema claro agora)
C. None
X. Other (please specify)

[Answer]: A

## Q9. [Limites] O que acontece com as telas que o canvas não desenhou? (pedido de mudança do fundador no portão)

A. Também recebem o tema novo nos dois temas, seguindo o guia de estilo do canvas (fontes, cores, selos e componentes), para o app não ficar misturado; só não ganham layout novo (Recommended)
B. Ficam com o visual de hoje até um próximo intent
X. Other (please specify)

[Answer]: A

## Q10. [Produto] Como se mede que as telas "seguem o canvas"? (pedido de mudança do fundador no portão)

A. Pela revisão do fundador sobre as capturas de todas as telas dos dois apps, nos dois temas, em 1280 e 360 px, no fim de cada parte (Recommended)
B. Só pela revisão das telas que o canvas desenhou
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
