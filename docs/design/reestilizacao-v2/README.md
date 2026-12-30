# Reestilização v2 — canvas

Fontes do canvas "Reestilização MemeTrade", feito no Claude Design em 2026-12-09 e copiado para cá da versão publicada (https://claude.ai/artifact/DVzCAtDTW1cVKD7zoa5iph, privado do fundador). É a referência visual do próximo intent de reestilização dos apps `apps/web` e `apps/admin`.

As decisões do canvas em texto (fontes, paletas com os hex, selos, componentes e decisões em aberto) estão em `aidlc/spaces/default/knowledge/documents/reestilizacao-v2-canvas.md`, que o AI-DLC lê.

## O que tem em `canvas/`

- `canvas.json`: o índice do canvas, com as duas páginas ("App do usuário" e "Admin"), a posição e o título de cada prancheta.
- Um arquivo `.dc.html` por prancheta, 41 no total:
  - **App do usuário:** `Main` (painel), `PainelEscuro`, `Scanner`, `ScannerEscuro`, `Entrar`, `Estilo` (guia de estilo) e as telas `Web*` (bots, novo bot, bot, P&L, conta, convite, novo aceite, termos, REAL: visão geral, ativação, depósito e saque, modo, ordens).
  - **Admin:** as telas `Admin*` (entrada, estado, convites, feedback, filtro padrão, metas, kill switch, pedidos LGPD e as telas do REAL).
  - **Componentes compartilhados:** `WebNav`, `WebTop`, `AdminNav`, `AdminTop` e `AdminRealTabs`, importados pelas telas.

## Como abrir

Os arquivos `.dc.html` são o formato de prancheta do Claude Design: o layout está em HTML com estilo inline e a lógica num `<script type="text/x-dc">` (tema claro ou escuro, listas de exemplo). Eles dependem do runtime do Claude Design (`support.js`), então não abrem direto no navegador. Para ver e editar, use o canvas pelo link acima; para ler cores, espaçamentos e textos, abra os arquivos aqui.

## Regras de uso

- **É referência de visual, não código do app.** O estilo inline e as cores soltas existem só no canvas; nos apps a regra continua: sem `style`, tema num arquivo só e classes do Tailwind (team.md, Code Style).
- **Dados de exemplo.** Tokens, valores, bots e carteiras são fictícios; onde faltava conteúdo real, há marcadores entre colchetes.
- **Mudança depois do canvas.** Por decisão do fundador em 2026-12-29, a tela Entrar do app não mostra as duas etiquetas da prancheta `Entrar` ("Beta por convite" e "Simulado em US$, real em SOL, nunca somados").
- **O canvas é a fonte; esta pasta é uma cópia.** Depois de mudar o canvas, copie os arquivos de novo para cá.
