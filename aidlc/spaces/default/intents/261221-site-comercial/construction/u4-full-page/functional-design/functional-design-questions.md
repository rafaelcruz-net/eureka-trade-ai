# Desenho funcional da U4: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md`, `mockups.md`, `interaction-spec.md`, `rough-mockups-questions.md` (Q1 e Q2).
- Canvas `docs/design/site-comercial/canvas/Main.dc.html`.
- Código: `apps/site/src`, `apps/web/src/features/dashboard/PnlChartCard.tsx`, `apps/web/src/features/pnl`, `apps/web/src/features/legal/LegalDocument.tsx`.

## Q1. [Telas de notebook] Como fica a página entre 1120 px e 1439 px de largura?

Os esboços decidiram coluna única abaixo de 1440 px. As telas refinadas dizem as duas coisas: coluna única abaixo de 1440 px num lugar e, em outro, a prévia ao lado do texto a partir de 1024 px. A maioria dos notebooks fica entre 1280 e 1439 px. O conteúdo do canvas tem no máximo 1200 px e cabe inteiro a partir de 1120 px.

A. Igual ao canvas a partir de 1120 px: a prévia ao lado do texto e os links das seções no topo; coluna única só abaixo disso (Recomendado)
B. Coluna única em toda tela abaixo de 1440 px, com os links das seções só a partir de 1440 px
X. Other (please specify)

[Answer]: A

## Q2. [Texto] O que o cartão "P&L por bot e por modo" deve dizer?

O canvas diz: "Resultado de cada bot com gráficos de 1 dia, 7 dias e 30 dias. Simulado e real aparecem em blocos separados, cada um na própria moeda." No app de hoje, o gráfico de 1, 7 e 30 dias é um só, do total do simulado, no painel. O resultado de cada bot aparece em números, sem gráfico, e o REAL não tem gráfico.

A. Corrigir para o que o app faz: "Resultado de cada bot em números e um gráfico do total do simulado em 1 dia, 7 dias e 30 dias. Simulado e real aparecem em blocos separados, cada um na própria moeda." (Recomendado)
B. Manter o texto do canvas como está
X. Other (please specify)

[Answer]: A
