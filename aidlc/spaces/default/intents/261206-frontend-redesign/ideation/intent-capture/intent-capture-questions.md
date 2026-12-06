# Intent Capture & Framing — Perguntas

## Sources

- [desc] Initial description: "Refatorar o frontend (apps/web e apps/admin) para usar frameworks de mercado, Tailwind CSS e shadcn/ui, para não ter cara de protótipo; novo visual antes de publicar na AWS, sem mudar regras de negócio nem contratos da API"
- [scope] Workflow-selected scope: `mvp`.
- [memory:M1] `aidlc/spaces/default/memory/project.md#Forbidden`: "NEVER prometer lucro ou garantia de detecção de fraude em telas ou comunicações. (origem: C-16) (affirmed 2026-10-26)"
- [memory:M2] `aidlc/spaces/default/memory/project.md#Mandated`: "ALWAYS representar dado de mercado ausente como `unknown`, nunca como zero, exibindo fonte, timestamp, frescor e cobertura. (origem: C-05, PRD §4) (affirmed 2026-10-26)"

Contexto levantado no código: os dois apps usam Next.js 15 e React com CSS escrito à mão (`globals.css` com cerca de 900 linhas no `apps/web` e 460 no `apps/admin`), sem biblioteca de componentes. São cerca de 130 componentes no `apps/web`, 63 no `apps/admin` e 79 specs de ponta a ponta no Playwright que passam pelas telas.

## Q1. [Produto] Qual é o principal problema que o novo visual resolve?

A. As telas parecem protótipo, e isso tira a confiança dos convidados do beta num produto que mexe com dinheiro (Recommended)
B. As telas são inconsistentes entre si e entre os dois apps
C. O CSS escrito à mão é difícil de manter e de evoluir
D. Todos os anteriores, nessa ordem de importância
E. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Para quem é o novo visual?

A. Para os convidados do beta (até 20 pessoas, só PAPER) no `apps/web`, e para o fundador no `apps/admin` (Recommended)
B. Só para os convidados do beta (`apps/web`); o admin fica como está
C. Para o público geral, já pensando na abertura depois do beta
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Como sabemos que o novo visual deu certo?

A. Todas as telas dos dois apps usam Tailwind CSS e componentes shadcn/ui, sem o CSS antigo; os 79 specs de ponta a ponta continuam verdes; a acessibilidade básica do beta continua valendo (teclado, foco visível, rótulos, contraste no tema escuro); e nenhuma tela rola para o lado em 360 px (Recommended)
B. As mesmas de A, mais uma nota de acessibilidade do Lighthouse de pelo menos 90 em cada tela
C. A aprovação visual do fundador, sem métrica
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Por que agora?

A. O próximo passo é publicar na AWS e enviar os convites do beta; a primeira impressão dos convidados já deve ser a do produto final (Recommended)
B. Para atrair investidores ou parceiros
C. Para reduzir o custo de manter o CSS
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Quem decide e quem precisa ser ouvido?

A. O fundador decide o escopo e aprova o visual; não há outras partes interessadas nesta fase (Recommended)
B. O fundador decide, ouvindo alguns convidados do beta antes de fechar o visual
C. Not identified
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Precisa de algum relatório ou ritmo de comunicação?

A. Not applicable: as aprovações em cada etapa bastam (Recommended)
B. Um resumo no fim de cada Unit, com capturas de tela
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q7. [Produto] O que fica fora desta primeira versão do novo visual?

A. Ficam fora: mudança de regra de negócio, contrato da API, telas ou funcionalidades novas, rotas e textos legais. Os textos de interface só mudam onde o novo componente pedir, sem mudar o sentido; os avisos obrigatórios (simulado, `unknown`, sem promessa de lucro) continuam (Recommended)
B. As mesmas de A, e também o `apps/admin`, que fica para depois
C. None
X. Other (please specify)

[Answer]: A

## Q8. [Design] Qual é a direção visual?

A. Manter o tema escuro como base, com paleta, tipografia e espaçamentos novos definidos nos mockups, e os mesmos componentes nos dois apps (Recommended)
B. Tema claro e escuro, com troca pelo usuário
C. Seguir uma identidade visual que você já tem (logo, cores)
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
