# Resultados de build e testes: intent `261221-site-comercial`

SHA: `95a1da2`. Data: 2026-12-25.

## Build

| O quê | Resultado | Onde |
|---|---|---|
| `ci` | 8 de 8 jobs verdes | run 51714292061 |
| `security` | 4 de 4 jobs verdes | run 51714292256 |
| Build do site | verde: 75.846 bytes de JavaScript, 5.996 de CSS e 113.420 de fontes | CI e local |

## Testes na CI

| Suíte | Testes | Falhas | Pulados | Linhas cobertas |
|---|---|---|---|---|
| API, unidade | 3.257 | 0 | 0 | 92,86% (35.870 de 38.626), com integração |
| API, integração | 2.230 | 0 | 0 | idem |
| API, contrato | 41 | 0 | 0 | não se aplica |
| TxSigner | 244 e 17 | 0 | 0 | limite de 80% aprovado |
| Site, Jest | 371 | 0 | 0 | 94,32% (515 de 546) |
| Admin, Jest | 905 | 0 | 0 | 93,7% (2.591 de 2.765) |
| App, Jest | 2.103 | 0 | 0 | 94,9% (7.196 de 7.582) |
| Carga, `node:test` | 178 | 0 | 0 | não se aplica |
| Ponta a ponta, `smoke` | 131 | 0 | 0 | não se aplica |
| Ponta a ponta, `e2e` | 131 | 0 | 0 | não se aplica |

O Jest roda em jsdom. Só o ponta a ponta roda num navegador real, o Chromium.

As coberturas vêm das suítes completas: `mvnw verify` na API e `jest --coverage` em cada app, todas com saída 0.

## Testes nesta etapa, na máquina local

| Comando | Resultado |
|---|---|
| Classes da API das seis partes, juntas e sem repetição | 610 testes, 0 falhas |
| Jest do site, inteiro | 371, 0 falhas |
| Jest do admin, pastas das partes U3 e U6 | 553, 0 falhas |
| Jest do filtro de capturas | 12, 0 falhas |
| `check:api` do admin | tipos iguais ao contrato |
| `node --test` de `scripts/site` e `scripts/load` | 195, 0 falhas |
| Lista de `site-waitlist` e `u4-admin-width` | 25 casos |
| `terraform fmt`, `validate` e `test` | verdes; 50 testes, 0 falhas |
| Checkov | 579 aprovadas, 0 falhas, 90 exceções com motivo |
| `promtool`, alertas do pedido e das visitas | 4 e 2 regras válidas; testes verdes |

Os comandos da API das partes foram unidos num só, porque muitas classes se repetem entre eles.

**Uma falha que não era do código.** O primeiro `terraform test` parou num caso, porque rodei numa cópia sem o arquivo do site que esse caso lê. Com o arquivo, os 50 passaram.

## Carga

Run 51728146051 do `load-test`, cenário `waitlist`, no `95a1da2`: aprovado. O job levou 8 min 56 s, com 5 min de carga de 20 pessoas.

| Medida | Valor | Limite |
|---|---|---|
| p95 do pedido de convite | 57 ms | 1.000 ms |
| p95 da visita | 54 ms | 1.000 ms |
| Pedidos fora de `202` ou com falha de rede | 0 de 3.000 | 0 |
| Visitas fora de `204` ou com falha de rede | 0 de 3.000 | 0 |
| Visitas contadas pela API | 3.000 | 3.000 |
| Memória máxima da API | 364 MB | menos de 900 MB |
| Maior espera por conexão | 0,678 s | 2 s |
| Maior pausa do coletor | 0,008 s | só registro |
| Maior heap usado | 99 MB | só registro |

A limpeza apagou 1.200 pedidos vencidos durante os envios.

## Capturas do site

Run 51728149320 do `site-captures`, no `95a1da2`: 48 capturas, 48 casos verdes. O job levou 1 min 42 s. São quatro estados da página, nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit.

Comparei a página padrão do Chromium com `Main.dc.html`, lado a lado, nos dois temas e nas duas larguras. Os outros estados e navegadores foram conferidos entre si.

| Seção | Resultado em 1280 px | Desvios |
|---|---|---|
| Topo | igual | 73 px de altura, contra 75 |
| Chamada principal | igual na estrutura | frase da política (D4); borda do campo mais escura, pelo contraste mínimo |
| Prévia do app | igual na estrutura | etiqueta "Exemplo ilustrativo" (D1); no escuro, selos com as cores do app |
| Em resumo | igual | nenhum |
| Funcionalidades | igual na estrutura | texto do P&L (D9), que deixa a segunda linha mais alta |
| Como funciona | igual | nenhum |
| Simulado e real | igual | nenhum visível |
| Segurança, Facilidades, Perguntas, chamada final | igual | nenhum |
| Rodapé | igual | nenhum visível; "Aviso de risco" abre a seção dos termos (D11) |

O canvas foi desenhado para 1440 px. Em 360 px, o site segue o desenho aprovado das telas estreitas:

- O topo tem duas linhas, sem os links das seções, e o botão de tema só com o ícone (D3, D8).
- O botão de convite ocupa a largura toda.
- A tabela da prévia rola dentro dela, e os dois saldos ficam um sobre o outro. No canvas, a tabela passa da borda do cartão.
- Os links do rodapé têm mais espaço, para o toque (D10).

Algumas linhas quebram em outra palavra. A causa é o desenho da letra em cada navegador: no Firefox e no WebKit, a linha "Histórico registrado sem edição" cabe inteira, como no canvas.

Os estados de erro no campo, falha e recebido seguem os esboços aprovados. Nenhum desvio novo apareceu.

## Capturas do app e do admin

Run 51728153158 do `captures`, no `95a1da2`: **vermelho**, com 12 casos verdes e 6 com falha. O job levou 37 min 29 s e deixou 526 imagens.

**Admin:** tudo verde, com 78 capturas em cada navegador.

- A "Lista de espera" (A18) saiu nos dois temas, em 1280 e 360 px, nos três navegadores. A página não rola para o lado; as tabelas rolam dentro delas.
- O resto do admin só ganhou o item novo do menu.
- Em várias fotos, "Convites" aparece realçado junto com o item ativo. É o cursor da suíte, parado ali depois de abrir o menu em 360 px, e não um defeito.

**App:** neste intent, só os tipos gerados do contrato mudaram em `apps/web/src`. As falhas não vêm do site.

| Falha | Navegadores | Causa | Situação |
|---|---|---|---|
| P&L não ficou pronto (W08) | Chromium e Firefox | a suíte esperava `pnl-modes`, que saiu da tela no intent `261216-web-canvas-fidelity` | suíte corrigida |
| Botão do scanner sem contorno de foco | os três | o botão do canvas mostra o foco com um anel, e a suíte só aceitava contorno | suíte corrigida |
| Tela do bot no escuro, e as telas seguintes sem foto | WebKit | o WebKit mostrou a página com os bytes ainda comprimidos e depois deu erro interno. O trace mostra a resposta do servidor correta (200, `content-encoding: gzip`), igual às duas aberturas da mesma página no segundo anterior. A falha foi do navegador; aconteceu uma vez | sem correção; um novo run mostra se repete |

A suíte não rodava desde 2026-12-09, por isso ficou desatualizada. `W06-assistente` não saiu porque a conta de teste não tem rascunho; isso não conta como falha.

A correção está em `apps/web/e2e-captures/captures.spec.ts` (commit `bd9c33a`). Passaram a formatação, os tipos e os 12 testes do filtro. O critério novo do foco foi provado no Chromium com o CSS do build: muda com o anel e não muda sem ele.

### Segundo run

Run 51753972238, no `bd9c33a` (`ci` 51745658716 e `security` 51745658436 verdes): **vermelho**, com 16 casos verdes e 2 com falha, os dois no WebKit. O job levou 44 min 35 s e deixou 542 imagens. O P&L e o foco do scanner passaram nos três navegadores, e a tela do bot no escuro saiu.

| Falha no WebKit | Causa | Situação |
|---|---|---|
| "Lista de espera" (A18) não ficou pronta | A suíte saiu de "Termos" com a renovação da sessão em andamento. O navegador perdeu o cookie novo e mandou o antigo; a API encerrou a sessão, como foi desenhada para fazer. A tela abriu na entrada do admin. No run anterior a A18 saiu no WebKit | suíte corrigida (commit `c21d49e`) |
| Página fechada ao abrir o scanner (W03) | O navegador caiu numa troca rápida de tela; o servidor respondeu bem até ali. O motivo da queda não está provado | a mesma correção reduz as trocas rápidas; não se repetiu no terceiro run |

A suíte agora espera a tela anterior ficar sem pedidos à rede antes de abrir a próxima (`apps/web/e2e-captures/open-page.ts`). Uma prova local no Chromium, com um servidor que troca o cookie como a API, perdeu a sessão sem a espera e a manteve com ela. A formatação, o lint, os tipos e os 12 testes do filtro passaram.

### Terceiro run

Run 51814580048, no `c21d49e` (`ci` 51779671688 com 8 de 8 jobs e `security` 51779671605 com 4 de 4, verdes): **verde**, 18 de 18 casos nos três navegadores. O job levou 36 min 30 s e deixou 564 imagens, as mesmas 188 telas em cada navegador. A "Lista de espera" saiu inteira no WebKit, nos dois temas e nas duas larguras. O WebKit não caiu; isso não prova que a queda do segundo run não volta.

**Limitação da suíte, que continua:** o scanner (W03) é fotografado assim que os filtros aparecem, sem esperar a lista. Por isso algumas fotos saem com "Carregando a lista…": neste run, a clara de 1280 px no WebKit e a escura de 360 px no Chromium. A escura de 360 px no WebKit tem uma faixa branca no fim; a causa provável é a altura da foto ter sido medida antes de a lista terminar de montar. O mesmo aconteceu nos dois runs anteriores. Cada variação do scanner saiu com a lista em pelo menos um navegador. A tela não mudou neste intent.

## Textos do canvas

Comparei os 139 textos de `Main.dc.html` com a página gerada. Só quatro são diferentes, e nenhum falta por engano:

| Texto do canvas | No site |
|---|---|
| "MemeTrade · site" | é o título da prancheta, não da página |
| "Prévia do app", nome acessível | "Prévia do app, exemplo ilustrativo" |
| "Resultado por modo", nome acessível | "Resultado por modo, valores ilustrativos" |
| "Resultado de cada bot com gráficos de 1 dia, 7 dias e 30 dias." | "Resultado de cada bot em números e um gráfico do total do simulado em 1 dia, 7 dias e 30 dias." É o desvio D9, já registrado na U4 |

Isso prova os textos. O visual está em "Capturas do site".

## Casos de ponta a ponta

| Momento | Casos |
|---|---|
| Partida do intent | 112 |
| Fim da U1 | 121 |
| Fim da U3 | 123 |
| Fim da U4 | 128 |
| Fim da U6 | 131, em 34 arquivos |

Nenhum caso se perdeu.

## Matriz de metas

A matriz final está em `build-and-test-summary.md`: 142 metas, 137 `Met`, nenhuma `Not Met`, 4 `Unverified` e 1 `N/A`.

## Diagnóstico

Nenhum comando está vermelho. A etapa ainda conta como falha por um motivo: 5 metas não têm prova.

| Grupo | O que falta |
|---|---|
| AC8.2.2 | a aprovação da comparação pelo fundador |
| U1-NFR8.1, U5-NFR1.5, U5-NFR1.6 e U6-NFR8.1 | a primeira publicação e, para as duas de disponibilidade, 30 dias de uso |

O fundador escolheu rodar os três workflows agora, em 2026-12-25. As quatro metas de produção já estavam avisadas como pendentes nas duas opções.

O fundador escolheu `Retry with fix` duas vezes, em 2026-12-25; o terceiro run do `captures` ficou verde. O que falta não se resolve com outra correção: a AC8.2.2 depende da aprovação da comparação, e as quatro metas de produção, da publicação.

Em seguida, o fundador escolheu `Accept failure`: a etapa vai para a aprovação com as 5 metas `Unverified`, sem baixar nenhuma. O fundador aprovou a comparação (AC8.2.2) junto com a etapa, em 2026-12-25; as quatro de produção ficam para a primeira publicação.
