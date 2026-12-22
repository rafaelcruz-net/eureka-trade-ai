# Especificação funcional: U4 `u4-full-page`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md`, `mockups.md` (T1 a T4), `interaction-spec.md`, `design-system-mapping.md`, `functional-design-questions.md` e o canvas `docs/design/site-comercial/canvas/Main.dc.html`.

Histórias (`stories.md`): o resto de US1.1, US1.3, US1.4, US1.5 e US1.6. A U1 já entregou o topo, a chamada principal, o formulário, o tema e a CSP.

A Unit é só de interface: não tem entidade, rota nem regra de negócio nova. Este arquivo manda nos fluxos, nos estados e nas regras de tela; `frontend-components.md` descreve os componentes.

## Regras de tela

| Regra | O que vale |
|---|---|
| T1. Ordem | Topo, chamada principal, "Em resumo", funcionalidades, como funciona, simulado e real, segurança, facilidades, perguntas, chamada final e rodapé |
| T2. Títulos | Um h1. Um h2 por seção. "Em resumo" não tem título visível, só nome acessível. Cartões, passos e perguntas usam h3 |
| T3. Textos | Os do canvas, palavra por palavra, no catálogo do site. A única troca é a do cartão "P&L por bot e por modo" (T4) |
| T4. Texto do P&L | "Resultado de cada bot em números e um gráfico do total do simulado em 1 dia, 7 dias e 30 dias. Simulado e real aparecem em blocos separados, cada um na própria moeda." [Q2] |
| T5. Larguras | A partir de 1120 px, o arranjo do canvas; de 640 a 1119 px, grades de 2 colunas; abaixo de 640 px, 1 coluna [Q1] |
| T6. Rolagem | Nenhuma largura de 320 a 1440 px faz a página rolar para o lado, nos dois temas |
| T7. Dados fictícios | Os números da prévia e do "Resultado por modo" são imagem para o leitor de tela, com nome que diz que são ilustrativos. PAPER e REAL ficam em blocos separados, sem total |
| T8. Dado ausente | Na prévia, o token ONDA mostra "desconhecido", nunca zero |
| T9. Sem script | Todo o conteúdo aparece, e nenhum controle que não funciona aparece |
| T10. Origem | Nada de terceiro, nenhum atributo `style`, nenhum script inline novo |
| T11. Alvos | Botões, perguntas e links do topo têm pelo menos 44 px de altura em toda largura; os links do rodapé, abaixo de 1120 px |

## Arranjo por largura

| Bloco | A partir de 1120 px | De 640 a 1119 px | Abaixo de 640 px |
|---|---|---|---|
| Topo | Marca, quatro links de seção, tema, "Entrar", "Pedir convite" | Sem os links de seção | Sem os links; abaixo de 480 px o botão de tema é só o ícone |
| Chamada principal | Texto e formulário à esquerda, prévia à direita | Prévia abaixo do formulário, largura toda | Igual |
| Saldos PAPER e REAL da prévia | Lado a lado | Lado a lado | Empilhados |
| "Em resumo", passos, segurança e facilidades | 4 colunas | 2 colunas | 1 coluna |
| Funcionalidades | 3 colunas | 2 colunas | 1 coluna |
| Simulado e real | Texto à esquerda, "Resultado por modo" à direita | Empilhado | Empilhado |
| Rodapé | Marca, Produto, Legal e Contato lado a lado | 2 colunas | 1 coluna |

A margem lateral é de 24 px, e de 16 px abaixo de 480 px.

## Fluxos

### F1. Abrir a página

1. A página chega pronta do build, com todas as seções. Todas as respostas estão abertas e as perguntas são só títulos.
2. O tema é aplicado antes da primeira pintura, como na U1.
3. O script do site ativa o tema e o formulário, como na U1, e depois as perguntas (F3) e a região da prévia (F4).
4. Se o script não carrega, as perguntas continuam abertas e legíveis. O aviso do formulário é o da U1.

Entre a chegada da página e o passo 3, as respostas podem aparecer abertas por um instante. As perguntas ficam no fim da página, e o conteúdo acima delas não muda de lugar.

### F2. Ir a uma seção ou ao formulário

1. Os links "Funcionalidades", "Como funciona", "Segurança" e "Perguntas", no topo e no rodapé, levam à seção pelo próprio navegador, com ou sem script.
2. "Pedir convite", no topo e na chamada final, leva ao formulário e põe o foco no campo de e-mail. Depois do pedido recebido, o foco vai à mensagem.
3. Sem script, "Pedir convite" leva ao lugar do formulário, onde está a frase sobre o JavaScript.

O lugar `#convite` precisa existir também sem script. Hoje ele é o próprio formulário, que fica escondido nesse caso, e o navegador não rola até um elemento escondido. O destino passa para o bloco que contém o formulário e a frase. O formulário continua com o nome acessível "Pedir convite".

### F3. Abrir e fechar uma pergunta

1. Ao ativar, os títulos viram botões: a primeira pergunta fica aberta, e as outras cinco, fechadas.
2. A pessoa ativa uma pergunta fechada, por clique, toque, Enter ou Espaço: ela abre e a que estava aberta fecha.
3. A pessoa ativa a pergunta aberta: ela fecha, e nenhuma fica aberta.
4. O foco fica no botão ativado. O leitor de tela anuncia expandido ou recolhido.

### F4. Ver a prévia em tela estreita

1. A tabela da prévia fica numa região própria, com nome acessível, fora da imagem.
2. Se a tabela não cabe, a região rola para o lado e recebe foco pelo teclado; as setas a movem.
3. Se cabe, a região não recebe foco. O script confere isso ao abrir e quando a largura muda.
4. Sem script, a região sempre recebe foco, para a tabela nunca ficar fora do alcance do teclado.

### F5. Ler as regras no app

| Link | Destino no app |
|---|---|
| Termos de uso | `/termos` |
| Política de privacidade | `/privacidade` |
| Aviso de risco | `/termos#legal-risk-heading` |

O app não tem uma página só do aviso de risco: ele é uma seção da página dos termos, e o link abre nela. O spec de ponta a ponta abre os três destinos, para uma mudança no app não quebrar o link em silêncio.

O contato abre o programa de e-mail da pessoa, com o endereço do canvas.

## Estados

### Perguntas

| De | Evento | Para |
|---|---|---|
| Estático (todas abertas, sem botão) | o script ativa | Primeira aberta |
| Pergunta N aberta | ativar N | Nenhuma aberta |
| Pergunta N aberta | ativar M | Pergunta M aberta |
| Nenhuma aberta | ativar N | Pergunta N aberta |

O estado não é guardado: recarregar volta à primeira aberta.

### Região da prévia

| De | Evento | Para |
|---|---|---|
| Com foco (como sai do build) | o script confere e a tabela cabe | Sem foco |
| Sem foco | a tela estreita e a tabela não cabe | Com foco |

## Casos de borda

| Caso | O que acontece |
|---|---|
| Texto ampliado a 200% | Os blocos crescem para baixo; nenhum tem altura fixa |
| Pergunta longa em 320 px | O botão quebra linha e o sinal fica à direita |
| Endereço de contato longo em 320 px | Quebra dentro da coluna |
| Navegador sem o recurso que mede a região | A região continua com foco |
| Endereço com `#perguntas` | A página abre na seção; o fechamento das respostas não muda a posição do título |

## Desvios do canvas

Continuam D1 a D8 de `mockups.md`, com o D3 valendo abaixo de 1120 px. Entram os desta Unit, para a aprovação do fundador nas capturas:

| # | Desvio | Motivo |
|---|---|---|
| D9 | Texto do cartão "P&L por bot e por modo" | O app só tem o gráfico do total do simulado [Q2] |
| D10 | Links do rodapé com alvo de 44 px abaixo de 1120 px | Toque |
| D11 | "Aviso de risco" abre a seção dentro dos termos | O app não tem página só dele |
| D12 | A prévia é anunciada como duas imagens: a tabela e os saldos | Uma região que rola não pode ficar dentro de uma imagem |

## Como se confere

| O quê | Onde |
|---|---|
| Ordem, títulos, textos, destinos e nomes acessíveis | Testes da página gerada |
| Acordeão, foco e região da prévia | Testes dos componentes |
| Larguras de 320, 360, 768, 1120, 1280 e 1440 px, teclado, axe nos dois temas, sem script e CSP | Casos do spec do site que o `verify.sh` já roda |
| Contraste dos pares novos (faixa de segurança, etiquetas e fundos) | Teste de contraste do site, nas duas paletas |
| Comparação com as pranchetas | Tabela no resumo da Unit; o run das capturas é um só, no fim do intent |

## Assumptions & Open Questions

- [assumption] A largura de 1120 px deixa o topo inteiro numa linha com as fontes do site. O spec confere isso em 1120 px; se não couber, o corte sobe até caber e a mudança é registrada no resumo da Unit.
