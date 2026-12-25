# Resumo da geração de código: U4 `u4-full-page`

A página do site está completa, nos dois temas: os links das seções no topo, a prévia do app, as seções do canvas, as perguntas que abrem e fecham, a chamada final e o rodapé.

- **Commit de partida:** `e4c72f3`.
- **Pronto na máquina local:** build, testes do site e 13 dos 15 casos de ponta a ponta, no Chromium.
- **Falta provar:** dois casos que precisam da API e do admin, e os três links legais contra o app de verdade. Os dois pontos saem no `ci`.
- **Fica para o fim do intent:** o run das capturas nos três navegadores e a aprovação da comparação com o canvas.

## O que mudou

| Onde | O quê |
|---|---|
| `apps/site/src/sections/` | topo, chamada principal, seções e rodapé, um arquivo por grupo |
| `apps/site/src/features/preview/` | prévia do app e o foco da região que rola |
| `apps/site/src/features/faq/` | perguntas |
| `apps/site/src/components/` | selo, ícones do canvas e marca |
| `apps/site/src/Page.tsx`, `activate.tsx`, `islands.ts` | montagem da página e o que o script liga |
| `apps/site/src/features/invite/` | o destino `#convite` passou do formulário para o bloco em volta dele |
| `apps/site/src/lib/i18n/messages.ts` | todos os textos novos |
| `apps/site/src/app/site-theme.css` | cores e medidas só do site |
| `apps/site/captures/`, `apps/site/README.md` | conferência das seções antes da foto; links do rodapé |
| `apps/web/e2e/site-waitlist/` | cinco casos novos e três ajustados |

Nada mudou na API, no `apps/admin`, em `apps/web/src`, nos workflows, no `verify.sh` nem nos pacotes.

## Decisões

- **Perguntas:** a página sai do build com tudo aberto e sem botão. O script transforma os títulos em botões e deixa só a primeira aberta.
- **Prévia:** a região sai do build com foco. O script o tira quando a tabela cabe.
- **"Pedir convite":** o script acha os dois links pelo atributo `data-ask-invite` e falha com erro se nenhum existir.
- **Medida da coluna da chamada principal:** `--container-hero-column` saiu do tema do site, porque abaixo de 1120 px a coluna usa a largura toda.
- **Topo em 1120 px:** cabe numa linha, então o corte de largura do desenho ficou.

## Resultados

| Conferência | Resultado |
|---|---|
| Jest do site, suíte completa | 361 testes verdes em 14 suítes; 306 em 12 na partida |
| Cobertura de linhas do site | 93,89% (piso de 80%); 91,51% na partida |
| Tipos, lint e formatação do site e do `apps/web` | verdes |
| Build do site com a guarda da CSP | verde |
| Ponta a ponta do site, Chromium local | 13 verdes |
| Casos do `verify.sh` | 128; eram 123, nenhum perdido |

| Peso | Antes | Depois | Limite |
|---|---|---|---|
| Scripts, comprimidos | 72.219 | 75.630 | 100.000 |
| Estilos, comprimidos | 4.905 | 5.996 | 20.000 |
| Fontes | 113.420 | 113.420 | 122.880 |

**Contraste:** nenhuma cor do canvas precisou mudar. O menor valor entre os pares novos é 4,78, no rótulo de seção.

## Testes escritos e não executados

| Teste | Motivo |
|---|---|
| Pedido real e pedido repetido | precisa da API; roda no `ci` |
| Pedido do site que chega ao admin | precisa da API e do admin; roda no `ci` |
| Links legais contra o app | localmente abriram uma página de imitação; o `ci` abre as páginas reais |
| Capturas no Firefox e no WebKit | navegadores não instalados; run no fim do intent |

## Testes ajustados

Nenhum caso saiu.

| Arquivo | Ajuste |
|---|---|
| `InviteForm.test.tsx` | o formulário não tem mais o `id` `convite` |
| `Page.test.tsx` | `#convite` é o bloco; o foco é conferido nos dois links; a ativação confere as perguntas |
| `theme.test.ts` | a lista fechada passa de 1 para 11 cores mais uma sombra, com um leitor que aceita nome com número |
| `site-waitlist.spec.ts`, teclado | percorre também os links de seção, as perguntas, a chamada final e o rodapé |
| `site-waitlist.spec.ts`, sem JavaScript | confere as seis respostas abertas e o destino `#convite` |
| `site-waitlist.spec.ts`, larguras | ganha 1120 e 1280 px e a altura de toque de 44 px |

## Comparação com o canvas

Comparação local em 1440 px, nos dois temas, para achar erros. A que vale para a sua aprovação usa o run 51728149320 do `site-captures`, no `95a1da2`: 48 capturas em 1 min 42 s, sem desvio novo. A tabela está em `build-and-test/test-results.md`.

| Seção | Captura | Prancheta | Desvios |
|---|---|---|---|
| Topo | `padrao-*` | Site, claro e escuro | 73 px de altura, contra 75; ícone do tema sozinho em tela estreita |
| Chamada principal e prévia | `padrao-*`, `erro-no-campo-*`, `falha-*`, `recebido-*` | as mesmas | frase da política (cerca de 26 px); etiqueta "Exemplo ilustrativo" (D1); borda do campo mais escura; no escuro, os selos Completa, Parcial, PAPER e REAL usam as cores do app |
| "Em resumo" | `padrao-*` | as mesmas | nenhum |
| Funcionalidades | `padrao-*` | as mesmas | texto do P&L (D9), que deixa a segunda linha 23 px mais alta |
| Como funciona | `padrao-*` | as mesmas | nenhum |
| Simulado e real | `padrao-*` | as mesmas | nome acessível diz "valores ilustrativos" |
| Segurança, Facilidades | `padrao-*` | as mesmas | nenhum |
| Perguntas | `padrao-*` | as mesmas | sem JavaScript, todas abertas |
| Chamada final | `padrao-*` | as mesmas | nenhum |
| Rodapé | `padrao-*` | as mesmas | "Aviso de risco" abre a seção nos termos (D11); toque de 44 px abaixo de 1120 px (D10) |

D2 a D8 estão em `mockups.md`, e D9 a D12, em `functional-spec.md`. O D3 e a tela T2 de `mockups.md` ainda citam 1440 e 1024 px: vale 1120 px, como você decidiu no desenho desta Unit.

## Pontos conhecidos

- Quando o script carrega, cinco respostas se fecham e a página encurta abaixo delas. Quem abre direto em `#perguntas` pode notar. É o que o desenho pede.
- O espaço entre os textos de "Simulado e real" foi corrigido de 14 para 16 px depois da comparação lado a lado.

## Desvios

- **Do plano:** nenhum.
- **Do mapa do sistema de design:** o selo e os cartões são do próprio site, com as cores do tema do app, e não cópias do kit do app. Nenhum teste compara o selo com o do app.

## Para a U6

- O teste dos textos confere que todo texto do site está no canvas. Falta conferir o contrário: que todo texto do canvas está no site. A revisão conferiu isso à mão e nada falta hoje.
