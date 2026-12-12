# Aprovação e passagem — Gráficos do canvas — Perguntas

Base:
- `ideation/intent-capture/intent-statement.md` e `stakeholder-map.md`;
- `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md` e `raid-log.md`;
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md`;
- `ideation/rough-mockups/wireframes.md` e `user-flow.md`.

Já decidido e não perguntado de novo:
- **Interessados:** o fundador decide sozinho, e não há outro interessado a alinhar (`stakeholder-map.md`).
- **Equipe:** não há equipe nem mob a formar, porque o projeto é de um desenvolvedor só (Team Formation pulado).
- **Pesquisa de mercado:** não houve, porque esta é uma melhoria interna (Market Research pulado).
- **Esboços:** foram aprovados, com as diferenças da prancheta na lista do fundador (`wireframes.md`).

## Q1. [Produto] Os riscos da viabilidade estão aceitos com as mitigações propostas?

O `raid-log.md` lista sete riscos, R-01 a R-07. Os maiores são:
- o portão do `load-test` nas duas rotas novas (R-01);
- o crescimento da tabela de preço no cenário `growth` (R-02);
- o pouco histórico no primeiro contato dos convidados (R-05).

A. Sim: os sete riscos estão aceitos com as mitigações do `raid-log.md`
B. Sim, mas um risco precisa de outra mitigação (diga qual)
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Há compromisso de recurso para este intent?

A viabilidade não pede recurso AWS novo nem chamada nova ao CoinGecko, e o teto de US$ 400 por mês não muda (`feasibility-assessment.md`). O cenário de carga novo usa o workflow `load-test` de hoje, que gasta minutos do Actions.

A. Sim: o fundador assume o tempo de construção e os minutos do Actions do `load-test`, sem recurso AWS novo
B. Sim, com um limite (diga qual)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: os sete riscos da viabilidade (R-01 a R-07) estão aceitos com as mitigações do `raid-log.md`.
- Q2: o fundador assume o tempo de construção e os minutos do Actions do `load-test`, sem recurso AWS novo.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
