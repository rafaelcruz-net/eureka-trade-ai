# Pessoas — Gráficos do canvas

Base:
- `ideation/intent-capture/intent-statement.md` e `stakeholder-map.md`;
- `inception/requirements-analysis/requirements.md`;
- `user-stories-questions.md` (Q1, Q2).

## P1 — Convidado do beta (prioridade 1)

- **Papel:** pessoa convidada para o beta. Usa o `apps/web` no navegador, no computador e no celular, só no modo PAPER (simulado) nesta fase.
- **Objetivos:**
  - saber se os bots dele vão bem ao longo do tempo, e não só agora;
  - escolher tokens vendo a variação do dia e a tendência, sem abrir um por um.
- **Dores de hoje:**
  - lê número por número;
  - não tem como comparar o resultado de hoje com o de ontem ou o da semana passada;
  - não sabe se um token está subindo ou caindo.
- **Contexto:**
  - chega com pouco histórico, porque os gráficos começam a contar na implantação;
  - pode usar o tema claro ou o escuro, teclado ou leitor de tela, e telas de 360 px;
  - nunca pode ler uma falta de dado como resultado zero.

## P2 — Fundador (prioridade 2)

- **Papel:** responsável único pelo produto. Usa o `apps/web` como qualquer convidado e opera o servidor sozinho, como único on-call.
- **Objetivos:**
  - ver os gráficos como o convidado vê, para aprovar nas capturas;
  - ter as séries gravadas e limpas sozinhas, com métricas para os alarmes;
  - provar a carga antes de publicar.
- **Dores de hoje:** não há série nenhuma guardada, e uma rotina nova sem métrica seria uma falha silenciosa.
- **Contexto:**
  - decide sozinho;
  - altera os workflows e as linhas de spec do `verify.sh`;
  - não pode subir recurso AWS nem custo de fornecedor por causa dos gráficos.

## Relação e prioridade

O convidado é a razão do intent, e as histórias dos grupos 1 a 3 são para ele. O fundador é convidado no uso do app e operador no grupo 4: os jobs, as métricas, a carga e os dados pessoais.
