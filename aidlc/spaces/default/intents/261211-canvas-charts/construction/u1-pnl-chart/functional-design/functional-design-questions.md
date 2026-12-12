# Desenho funcional — U1 `u1-pnl-chart` — Perguntas

Base:
- `inception/units-generation/unit-of-work.md` (U1) e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US1.1 a US1.5, US4.1, US4.2, US4.3 e US4.4);
- `inception/requirements-analysis/requirements.md`;
- `inception/domain-design/components.md` e `decisions.md` (ADR-001, ADR-003, ADR-004 e ADR-007);
- `inception/contract-design/contract-summary.md` (C1, C5, C7 e C8);
- `inception/refined-mockups/` (M1);
- no código, os seeders `@Profile("test")` da conta do smoke (`SmokeAccountSeeder`, `RealTestSeeder`).

Já decidido: o valor, o `unknown`, os blocos de 4 h, a hora legível a partir de `hh:20`, a chave única, a limpeza, as passadas a cada 5 min, os estados da tela, as cores, a acessibilidade e a rota. As perguntas abaixo são só o que falta para o comportamento.

## Q1. O gráfico do painel se atualiza sozinho enquanto a tela está aberta?

Uma hora nova fica legível a cada `hh:20`. O painel já tem um canal ao vivo para os outros cartões.

A. Sim, só quando uma hora nova fecha: o cartão relê a série do período escolhido no primeiro instante depois de cada `hh:20`, além da abertura e da troca de período. Ele não consulta a série a cada poucos segundos (recomendada: o gráfico só muda uma vez por hora)
B. Não: o gráfico só lê a série na abertura e na troca de período
C. Junto com o canal ao vivo do painel, a cada atualização dele
X. Other (please specify)

[Answer]: A

## Q2. Como o spec de ponta a ponta da fatia vê pontos e uma lacuna `unknown` sem esperar horas?

O spec precisa conferir no navegador a linha e a lacuna `unknown` (practices Q2). Em produção, um ponto nasce a cada hora.

A. Um seeder só do perfil de teste (`@Profile("test")`, como o `SmokeAccountSeeder`) grava, na subida, retratos das últimas 24 horas fechadas para a conta do smoke: alguns `KNOWN` e uma hora `UNKNOWN` no meio. O spec confere a linha, a lacuna e a legenda "horas sem dado no período". A passada de verdade continua ligada e é coberta pelos testes de integração (recomendada: determinístico, sem relógio falso no navegador, e segue o precedente dos seeders de teste)
B. O perfil de teste encurta a hora para 1 minuto, e o spec espera os pontos nascerem
C. O spec confere só que o cartão aparece; a lacuna fica para o Jest e para a integração
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o cartão relê a série só quando uma hora nova fecha, logo depois de cada `hh:20`, além da abertura e da troca de período; ele não consulta a série a cada poucos segundos.
- Q2: um seeder só do perfil de teste grava, na subida, retratos das últimas 24 horas fechadas para a conta do smoke, com uma hora `UNKNOWN` no meio. O spec confere a linha, a lacuna e a legenda, e a passada de verdade fica coberta pelos testes de integração.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
