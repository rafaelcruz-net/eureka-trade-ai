# Resumo da iniciativa — Gráficos do canvas

Base:
- `ideation/intent-capture/intent-statement.md` e `stakeholder-map.md`;
- `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md` e `raid-log.md`;
- `ideation/scope-definition/scope-document.md` e `intent-backlog.md`;
- `ideation/rough-mockups/wireframes.md` e `user-flow.md`;
- `approval-handoff-questions.md` (Q1, Q2).

## Intenção e problema

O convidado do beta não vê a evolução do próprio resultado nem a tendência dos tokens: lê número por número e não sabe se o bot vai bem ao longo do tempo. Os gráficos do canvas resolvem isso no painel e no scanner do `apps/web` e entram antes dos convites do beta (`intent-statement.md`).

## Validação de mercado

Não se aplica. É uma melhoria interna de um produto que já existe, sem posicionamento de mercado novo. Os gráficos são desenhados no app, sem comprar pacote.

## Viabilidade e riscos

**Viável, com trabalho novo no servidor** (`feasibility-assessment.md`):
- nada que existe hoje é série;
- entram um retrato horário do P&L PAPER por conta, guardado por 31 dias, e uma tabela horária de preço, guardada por 7 dias e só para os tokens do scanner;
- o volume cabe no banco de hoje, sem recurso AWS novo nem chamada nova ao CoinGecko.

Os riscos R-01 a R-07 estão aceitos com as mitigações do `raid-log.md` [Q1]. Os maiores são:
- o portão do `load-test` nas rotas novas;
- o crescimento da tabela de preço no cenário `growth`;
- o pouco histórico no primeiro contato dos convidados.

## Limite do escopo

**Dentro**, os três gráficos, todos indispensáveis (`scope-document.md`):
- B1, o P&L PAPER no painel em 1D, 7D e 30D, abrindo no 1D;
- B2, as colunas "24h" e "Tendência" no scanner;
- B3, o preço no detalhe do token em 1h, 4h e 1D;
- mais um cenário de carga para as rotas novas.

**Fora:**
- o P&L REAL;
- o retrato por bot;
- o `apps/admin`;
- o passado antes da implantação;
- pacote novo e estilo inline;
- o 5m do detalhe.

## Visual

- **Pranchetas:** as do canvas da reestilização (`Main`, `Scanner`).
- **Estados sem prancheta:** seguem o guia de estilo, com as regras comuns de `wireframes.md`: nunca uma linha onde não há dado, o rótulo "histórico desde" e a frase "Ainda não há histórico".
- **Diferenças para a lista do fundador:** o 1D no lugar do 7D, a saída do 5m e o `unknown` no lugar da linha plana.

## Equipe

O fundador constrói e decide sozinho. Ele assume o tempo de construção e os minutos do Actions do `load-test`, sem recurso AWS novo [Q2].

## Recomendação

**Seguir (go)** para a fase de concepção, na ordem B1, B2 e B3.

## Assumptions & Open Questions

- [assumption] As premissas A-01 a A-03 do `raid-log.md` ficam para o desenho de domínio:
  - o retrato usa a marcação do `EquityMarkingJob`;
  - os "tokens do scanner" são os da lista no momento da coleta;
  - a anonimização e a exclusão de conta alcançam a tabela de retratos.
