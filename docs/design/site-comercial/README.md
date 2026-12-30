# Site comercial — canvas

Fontes do canvas "MemeTrade site comercial", feito no Claude Design em 2026-12-21 e copiado para cá da versão publicada (https://claude.ai/artifact/DjtCXtvjzzuX8qA7Hzhq6f, privado do fundador). É a referência visual do intent que vai construir o site comercial público do MemeTrade. Usa a mesma base do canvas da reestilização v2 (`docs/design/reestilizacao-v2/`): Plus Jakarta Sans e JetBrains Mono, as mesmas duas paletas, botões em pílula, cartões de raio 20 px e os selos PAPER e REAL; a estrutura de página de produto tem a Coinbase como inspiração.

## O que tem em `canvas/`

- `canvas.json`: o índice do canvas, com a posição e o título de cada prancheta.
- `Main.dc.html`: o site no tema claro, com o botão "Tema escuro" funcionando e as perguntas frequentes que abrem e fecham. Seções: topo, abertura com o pedido de convite e a prévia do app, resumo em quatro pontos, funcionalidades, como funciona, simulado e real, segurança, facilidades, perguntas frequentes, chamada final e rodapé.
- `SiteEscuro.dc.html`: o mesmo site no tema escuro (importa `Main`).

## Como abrir

Os arquivos `.dc.html` são o formato de prancheta do Claude Design: o layout está em HTML com estilo inline e a lógica num `<script type="text/x-dc">`. Eles dependem do runtime do Claude Design (`support.js`), então não abrem direto no navegador. Para ver e editar, use o canvas pelo link acima; para ler cores, espaçamentos e textos, abra os arquivos aqui.

## Regras de uso

- **É referência de visual, não código do app.** O estilo inline, as cores soltas e o link do Google Fonts existem só no canvas; no código valem as regras do `team.md` (Code Style): sem `style`, tema num arquivo só, classes do Tailwind, fontes servidas pelo próprio app e textos no catálogo.
- **Dados de exemplo.** Os tokens (GATO, LUA, FOGO, ONDA) e os saldos da prévia são fictícios. No site, por decisão do fundador em 2026-12-29, o quadro mostra memecoins reais (WIF, BONK, USELESS, PENGU) com o preço da CoinGecko e a data em que ele foi lido; os saldos continuam fictícios e a etiqueta "Exemplo ilustrativo" saiu.
- **Em aberto:** o destino do formulário de convite e dos links legais e "Entrar".
- **O canvas é a fonte; esta pasta é uma cópia.** Depois de mudar o canvas, copie os arquivos de novo para cá.
