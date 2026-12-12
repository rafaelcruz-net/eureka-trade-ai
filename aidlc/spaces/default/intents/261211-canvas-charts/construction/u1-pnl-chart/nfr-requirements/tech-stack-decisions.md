# Decisões de tecnologia — U1 `u1-pnl-chart`

Base:
- a base de conhecimento do código (`technology-stack.md`, `dependencies.md`);
- `team.md` (Code Style, Testing Posture);
- `inception/domain-design/decisions.md` (ADR-003, ADR-005);
- `inception/contract-design/contract-summary.md`.

Nenhuma tecnologia nova entra. A U1 usa só o que o projeto já tem.

| Camada | Escolha | Por quê |
|---|---|---|
| Linguagem e framework do servidor | Java 21 e Spring Boot, que já existem | O módulo `pnl` e o `worker` já rodam nele |
| Agendamento | `@Scheduled` com cron UTC e ShedLock, que já existem | O padrão dos jobs de hoje, com uma execução por vez entre instâncias (NFR7.1, NFR7.5) |
| Banco | PostgreSQL, com changeset novo do Liquibase (`db/changelog/changes/`), que já existe | A tabela de retratos com chave única e índice (conta, hora); expand-contract |
| Testes do servidor | JUnit 5, Testcontainers (PostgreSQL real), ArchUnit e JaCoCo com 80%, que já existem | Determinismo e regras de fronteira (`team.md`) |
| Métricas | Micrometer, que já existe | O padrão das métricas de hoje (NFR8) |
| Contrato | OpenAPI do convidado (`openapi-guest.yaml`), com tipos gerados no `apps/web`, que já existem | Os tipos nunca são escritos à mão (`team.md`) |
| Tela | Next.js, Tailwind CSS v4, os componentes do kit e SVG desenhado no app, que já existem | Sem biblioteca de gráfico: a lista fechada não muda, e a CSP não muda (ADR-005) |
| Testes da tela | Jest com Testing Library e Playwright, que já existem | O piso de 80% e o spec da fatia no `verify.sh` |
| Carga | `node:test` em `scripts/load/`, que já existe | O padrão dos cenários de hoje |

## Acessibilidade, tela estreita e testes (requisitos que as ferramentas acima conferem)

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | O gráfico tem `role="img"` e um nome com o período e a direção, terminando em "sem dados suficientes" ou ", com horas sem dado" quando cabe | Jest |
| NFR9.2 | Os botões de período ficam em `role="group"` com o rótulo "Período" e `aria-pressed`, e funcionam por Tab, Enter e Espaço. A área de toque tem pelo menos 44×44 px | Jest e o spec da fatia |
| NFR9.3 | Nos dois temas, o texto tem contraste de pelo menos 4,5:1, e a linha, a linha do zero e o anel de foco têm pelo menos 3:1 contra o cartão. A grade é decorativa | testes de contraste do tema |
| NFR9.4 | A cor nunca é o único sinal: o `unknown` e a lacuna têm texto fora do SVG | Jest |
| NFR10.1 | Em 360 px, o gráfico ocupa a largura do cartão, com 160 px de altura e 4 rótulos no eixo, e a página não rola para o lado | o spec da fatia (largura de 360 px) |
| NFR12.1 | O teste vem antes do código no retrato, no `unknown`, no agrupamento de 4 h, no fechamento em `hh:20` e na limpeza (BR1.1 a BR1.6, BR2.3 a BR2.6, BR3.1, BR4.2) | ordem dos commits e o plano da geração de código |
| NFR12.2 | O piso de 80% de linhas vale no backend e no `apps/web`, sem exclusão nova | JaCoCo e `coverageThreshold` |
| NFR12.3 | O relógio é injetável, e os testes não usam rede real: Testcontainers para o banco e o mercado simulado | ArchUnit (sem `now()` no domínio) e revisão |
| NFR12.4 | O spec novo da fatia (pasta `zz-`) passa e confere a lacuna, a legenda e nenhuma violação de CSP | `verify.sh`, com a linha que o fundador acrescenta |
| NFR12.5 | Os specs atuais e os testes de segurança que leem o código continuam verdes | `verify.sh` e Jest |

## Rejeitadas

- **Biblioteca de gráfico (por exemplo, Recharts ou Chart.js):** exigiria decisão do fundador para entrar na lista fechada e costuma usar estilo inline (ADR-005).
- **Um agendador externo, como um job do ECS:** mais um ponto de implantação, sem ganho sobre o `worker`.

## Assumptions & Open Questions

None.
