# Avaliação — Histórias de Usuário

## Decisão

**Execute.**

## Justificativa

- A mudança é visível ao usuário: assistente de criação, tela do bot, lista de bots, diálogos de exclusão, aviso "Desfazer", P&L e uma tela nova no admin (`requirements.md`, FR1, FR4 a FR8, FR10).
- Há mais de um tipo de usuário com objetivos diferentes: convidado do beta, fundador (que também usa o REAL com a carteira própria) e administrador.
- A lógica de negócio é complexa e toca dinheiro: seleção automática de tokens no REAL, regras de exclusão por estado e posição, desfazer com janela de tempo e limites do filtro padrão.

## Fatores considerados

- Tipo de trabalho: melhoria de produto existente (escopo `feature`), com API, worker, app web e admin.
- Escopo visível: 10 grupos de requisitos funcionais, quase todos com tela.
- Sinais de complexidade: separação PAPER e REAL, ledger append-only, isolamento entre contas, auditoria.

## Onde as histórias ajudam mais

- Fixar critérios Given/When/Then para as regras de exclusão (estado, posição, rascunho apagado) e para o desfazer.
- Deixar claro o que o usuário vê na descoberta (filtros em uso, tokens do último ciclo, zero tokens).
- Separar o que é do convidado, do fundador no REAL e do administrador.

## Assumptions & Open Questions

None.
