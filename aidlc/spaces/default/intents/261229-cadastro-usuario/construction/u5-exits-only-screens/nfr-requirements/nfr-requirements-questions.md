# Requisitos não funcionais da U5: perguntas

Fontes: `functional-spec.md`, `frontend-components.md` e a revisão deles, `requirements.md` (NFR1 a NFR11), `contract-summary.md` (C2, C4), `technology-stack.md` e o código do `apps/web`.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Carga] A procura de vendas a cada 2 segundos precisa de um cenário de carga novo?

A. Não. Ela roda só com a aba à vista, para quem está no modo só saídas e assina cada ordem; com 20 pessoas são até 10 leituras por segundo de uma lista curta (Recomendado)
B. Sim, um cenário próprio
X. Other (please specify)

[Answer]: A

## Q2. [Acessibilidade] Usar uma verificação automática de acessibilidade nas telas novas?

A. Não. O `apps/web` não tem esse portão hoje; valem os testes de teclado, foco, rótulo e contraste (Recomendado)
B. Sim, o axe no spec novo, com um pacote de teste a mais no `apps/web`
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q2 segue `team.md`: só o site tem verificação automática.
