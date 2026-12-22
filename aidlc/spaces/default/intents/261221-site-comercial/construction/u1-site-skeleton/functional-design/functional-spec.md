# Especificação funcional: U1 `u1-site-skeleton`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md`, `mockups.md` (T1 a T5), `interaction-spec.md` e `functional-design-questions.md`.

Histórias (`stories.md`): US1.1 a US1.6 na parte da página mínima (o resto é da U4), US1.7, US2.1 a US2.3, US2.4 e US8.3 na parte da rota do pedido (a contagem é da U6), US3.1, US6.2, US8.1 e US8.2.

Este arquivo manda nos fluxos e nos estados. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`.

## Fluxos

### F1. Abrir a página

1. O navegador recebe a página estática com a CSP do arquivo do build (BR5.1).
2. O script do tema lê a escolha guardada e aplica o tema antes da primeira pintura (BR4.1, BR4.2).
3. A página aparece: "Pular para o conteúdo", topo (marca, botão de tema, "Entrar", "Pedir convite") e chamada principal (h1, texto, formulário, frase da política, frase de maiores de 18 anos e risco).
4. O script do site ativa o formulário e o botão de tema. Até lá o campo e o botão de envio ficam desativados.
5. Sem JavaScript, ou se o script do site não carrega, vale BR4.9.

As seções seguintes, os links delas no topo, a prévia e o rodapé entram na U4.

### F2. Pedir convite no navegador

1. A pessoa digita o e-mail e envia, por clique ou Enter.
2. Se há um envio em andamento, nada acontece (BR4.4).
3. O navegador confere o formato (BR1.1). Se falha, mostra o erro no campo (BR4.7) e termina.
4. O navegador cria uma chave de repetição, bloqueia o formulário e envia o pedido.
5. Resposta `202`: mensagem de recebido (BR4.5).
6. Qualquer outro resultado, ou 10 segundos sem resposta: mensagem de falha (BR4.6). A pessoa pode tentar de novo, com uma chave nova.

Se a API gravou o pedido e a resposta se perdeu, a pessoa vê a falha e tenta de novo. A nova tentativa cai em BR1.4 e recebe a mesma mensagem de recebido.

### F3. Receber o pedido na API

1. Conferir a origem (BR2.6). A verificação prévia do navegador termina aqui, sem contar.
2. Conferir a trava (BR2.1). Desligada: `404`.
3. Contar no limite por IP (BR2.2). Estourado: `429`.
4. Conferir o tamanho do corpo (BR1.9). Acima de 1 KiB: `400`.
5. Passar pela guarda de modo de hoje (BR2.3). Modo declarado: `403`.
6. Conferir a chave de repetição (BR1.7). Inválida: `400`.
7. Conferir a forma do corpo (BR1.9), normalizar o e-mail (BR1.2) e conferir o formato (BR1.1). Inválido: `400`.
8. Numa transação, criar o pedido se o e-mail ainda não tem um (BR1.4) e, se criou, somar no total do dia (BR1.6).
9. Responder `202` com o mesmo corpo nos dois casos (BR1.5).

A borda da rota conta o resultado final de cada pedido na métrica (BR2.8). Uma falha técnica no passo 8 desfaz a transação e responde `5xx`, sem o e-mail no erro nem no log (BR2.7).

| Situação | Resposta | Conta no IP | Grava |
|---|---|---|---|
| Origem diferente | `403` | não | não |
| Trava desligada | `404` | não | não |
| Limite por IP | `429` | não | não |
| Corpo grande demais | `400` | sim | não |
| Modo declarado | `403` | sim | só o evento de auditoria da guarda, sem dado de quem pede |
| Chave ausente ou inválida | `400` | sim | não |
| Corpo ou e-mail inválido | `400` | sim | não |
| E-mail que já tem pedido | `202` | sim | não |
| E-mail novo | `202` | sim | pedido e total do dia |
| Falha técnica | `5xx` | sim | não |

### F4. Dois pedidos do mesmo e-mail ao mesmo tempo

1. Os dois passam pelos passos 1 a 7 de F3.
2. O armazenamento aceita um e descarta o outro, sem erro.
3. Só o que criou soma no total do dia. Os dois recebem `202` (BR1.5, BR1.6).

### F5. Limpar os pedidos vencidos

1. Logo depois da partida e de hora em hora, a limpeza tenta ser a única em execução (BR3.2).
2. Lê a hora do relógio injetável e apaga um lote de pedidos vencidos (BR3.1), na própria transação.
3. Repete até não haver mais pedido vencido.
4. Registra o resultado na métrica, só com a quantidade (BR2.8).
5. Se um lote falha, para, registra a falha e deixa o resto para a próxima execução.

Se a limpeza e a emissão de convite (U3) pegam o mesmo pedido ao mesmo tempo, só uma apaga. A emissão que perde descobre que o pedido não existe e desfaz o convite (BR3.3).

### F6. Gerar e conferir a CSP

1. O build gera a página.
2. O passo da CSP lê a saída, calcula os hashes e escreve o arquivo único (BR5.1).
3. A guarda confere a saída contra o arquivo (BR5.2, BR5.3). Uma falha derruba o build.
4. O servidor local da fatia lê o arquivo e manda a CSP no cabeçalho.

### F7. Conferir a retenção

1. O catálogo tem 23 linhas: as 22 de hoje e a do pedido, marcada "próxima versão" (BR3.5).
2. A conferência com as limpezas usa as 23 linhas (BR3.4).
3. A conferência com as tabelas da v2, da v3 e da v4 e a tabela que o app mostra usam só as 22 linhas de hoje.
4. A U2 troca "próxima versão" pela versão aprovada e põe a mesma linha na tabela dela.

### F8. Consultar a lista e os totais (para a U3 e a U6)

1. A rota da U3 abre uma transação e pede uma página da lista, um pedido pelo identificador ou o apagamento (BR3.3, BR3.6).
2. A lista vem do pedido mais antigo para o mais novo, com o cursor da próxima página.
3. A administração da U6 pede os totais por um intervalo de dias UTC (BR3.7).

A U1 entrega e testa essas operações, sem rota que as use. O escopo de idempotência público do C7 não é construído aqui: só a contagem de visitas pode precisar dele, e ele passa para a U6.

## Estados

### Pedido de convite

| De | Evento | Para | Regra |
|---|---|---|---|
| (não existe) | pedido aceito | Na lista | BR1.4 |
| Na lista | pedido repetido | Na lista, sem mudança | BR1.4, BR1.5 |
| Na lista | completou 90 dias e a limpeza rodou | (não existe) | BR3.1 |
| Na lista | convite emitido ou apagado à mão (U3) | (não existe) | BR3.3 |

Não há estado guardado: o pedido existe ou não existe.

### Formulário

```mermaid
stateDiagram-v2
  [*] --> Inativo
  Inativo --> Padrao: script do site ativa
  Inativo --> NaoCarregou: 10 s sem ativar
  NaoCarregou --> Padrao: script do site ativa
  Padrao --> ErroNoCampo: envio com e-mail inválido
  ErroNoCampo --> ErroNoCampo: envio ainda inválido
  ErroNoCampo --> Enviando: envio válido
  Padrao --> Enviando: envio válido
  Enviando --> Recebido: 202
  Enviando --> Falha: outro resultado ou 10 s
  Falha --> Enviando: envio válido
  Falha --> ErroNoCampo: envio com e-mail inválido
  Recebido --> [*]
```

Texto do diagrama: o formulário começa inativo e vai ao padrão quando o script do site o ativa, ou mostra que não carregou depois de 10 segundos; um envio inválido leva ao erro no campo e um válido leva a enviando; de enviando sai para recebido com `202` ou para falha nos demais casos; de falha e de erro no campo a pessoa pode enviar de novo; recebido é o fim nesta abertura da página.

| Estado | Campo | Botão | Mensagem | Foco |
|---|---|---|---|---|
| Inativo | desativado | "Pedir convite", desativado | — | não muda |
| Não carregou | desativado | "Pedir convite", desativado | "Não foi possível carregar o formulário. Recarregue a página." | não muda |
| Padrão | editável | "Pedir convite" | — | não muda |
| Erro no campo | editável, marcado como inválido | "Pedir convite" | junto do campo | campo |
| Enviando | só leitura | "Enviando…", desativado | — | não muda |
| Recebido | não aparece | não aparece | no lugar do formulário | mensagem |
| Falha | editável, com o e-mail | "Pedir convite" | acima do botão | botão |

### Tema

| De | Evento | Para |
|---|---|---|
| Claro (primeira visita) | botão "Tema escuro" | Escuro, escolha guardada |
| Escuro | botão "Tema escuro" | Claro, escolha guardada |
| Qualquer | escolha ilegível na abertura | Claro |

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  INVITE_REQUEST {
    uuid requestId
    text normalizedEmail
    instant requestedAt
  }
  INVITE_REQUEST_DAILY_TOTAL {
    date day
    integer newRequests
  }
  RETENTION_RULE {
    text id
    text period
    text sinceTermsVersion
  }
  INVITE_REQUEST }o--|| INVITE_REQUEST_DAILY_TOTAL : "soma no dia"
  RETENTION_RULE ||--o{ INVITE_REQUEST : "define o prazo"
```

Texto do diagrama: cada pedido novo soma no total do dia dele, sem guardar referência; a linha de retenção define o prazo dos pedidos. Tentativas por IP, configuração, CSP e tema não vão para o banco.

## Regras (derivado de `rules.md`)

| Grupo | Regras | Fluxos |
|---|---|---|
| Pedido | BR1.1 a BR1.9 | F2, F3, F4 |
| Proteção | BR2.1 a BR2.10 | F3, F5 |
| Guarda | BR3.1 a BR3.7 | F5, F7, F8 |
| Página | BR4.1 a BR4.13 | F1, F2 |
| Segurança da página | BR5.1 a BR5.4 | F1, F6 |
| Entrega | BR6.1 a BR6.7 | fechamento da Unit |

## Mudanças em documentos anteriores

- `stories.md`, AC1.2.4: o site e o app usam o mesmo mecanismo de tema, cada um com a própria escolha [Q2].
- `requirements.md` NFR4, `stories.md` AC2.4.1 e AC2.4.2, `components.md` e ADR-006: sai o limite por e-mail [Q3].
- `contract-summary.md`: C1 perde o `409` e o limite por e-mail e ganha o `403`; C7 passa para a U6; C9 usa os campos reais do catálogo; o CORS diz o que expõe [Q1, Q3].
- `rascunho-politica-pedido-de-convite.md`: sai a pergunta sobre o código do e-mail guardado por 24 horas, porque ele deixa de existir, e a frase do tema muda.

## Suposições

- O gerador do site, os limiares dos alertas, o tamanho do lote da limpeza e a pasta de saída do build são decididos nos estágios de requisitos não funcionais desta Unit.
- O contador por IP vale por processo da API. Com mais de um processo, o limite efetivo cresce na mesma proporção, como nos limites de hoje.
- O tempo de resposta de um pedido novo e de um repetido pode diferir em poucos milissegundos, porque só o novo grava. Quem mede com cuidado pode tentar usar essa diferença; o limite por IP dificulta, mas não impede. O risco é aceito.
- Quem troca de IP pode encher a lista com e-mails de terceiros. O alerta de volume avisa, a trava desliga a rota, e nenhum e-mail recebe convite sem o fundador emitir um por um.
