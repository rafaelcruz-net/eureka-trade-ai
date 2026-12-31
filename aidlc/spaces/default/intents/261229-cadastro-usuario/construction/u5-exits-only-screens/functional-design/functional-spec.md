# Especificação funcional: U5 `u5-exits-only-screens`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C2 e C4) e `functional-design-questions.md`. O desenho das telas é o aprovado: `mockups.md`, `interaction-spec.md` e as pranchetas 8, 9, 11, 18, 19, 20, 21 e 22.

Histórias (`stories.md`): US3.1, US3.2 e US3.3, nas telas. A regra de cada uma está na API, feita na U4.

Este arquivo manda nos fluxos e nas mudanças de tela. As peças, as leituras e os textos novos estão em `frontend-components.md`. Só o `apps/web` muda.

## Ideia central

O app pergunta uma vez à API qual é a situação da conta e escolhe a tela por essa resposta. Ele não recalcula a regra. Quem manda continua sendo a API, que recusa o que não pode.

| Situação informada pela API | Modo do app |
|---|---|
| `ACTIVE` | completo: tudo como hoje |
| `REGISTRATION_PENDING` | só saídas, com o formulário (tela 8) |
| `REGISTRATION_REFUSED` | só saídas, com a recusa (tela 9) |
| `BLOCKED` | só saídas; a U7 acrescenta a tela 10. Até lá a API não responde isso |
| sem resposta | completo, com um aviso que mantém o saque à vista |
| novo aceite pendente (`403 TERMS_REACCEPTANCE_REQUIRED`) | completo; vale o caminho de hoje para o novo aceite |

Com o cadastro desligado a API responde `ACTIVE`, e nada muda para ninguém.

## Fluxos

### F1. Descobrir a situação

1. A pessoa entra, ou recarrega a página e a sessão é renovada.
2. O app lê a situação. Até a resposta, cada tela mostra o próprio "Carregando" de hoje e não pede nenhum outro dado.
3. A leitura espera até 3 segundos e não se repete sozinha. Vencido o prazo, vale "sem resposta".
4. Ela nunca leva a pessoa ao novo aceite. Se a API responde que ele falta, a situação fica "aceite pendente", e cada tela segue como hoje: o painel leva ao novo aceite; o saque, os termos e a política continuam abertos.
5. A resposta fica na memória até a pessoa sair, a sessão vencer ou o app ler de novo (F2, F3 e F4).
6. Entrada, convite, documentos e novo aceite não esperam essa leitura.
7. Ler de novo nunca apaga o que foi digitado, e a tela aberta continua à vista. Se a nova leitura falha, vale a última situação conhecida; "sem resposta" só existe quando nunca houve uma.

### F2. Entrar com o cadastro pendente

1. Login. O app lê a situação e fica com "aceite pendente".
2. A tela que abre leva ao novo aceite, como hoje.
3. Depois de aceitar, a tela do novo aceite lê a situação de novo, antes de sair dali. Se não houver resposta, vale F8.
4. Pendente: a pessoa vai para `/cadastro`, tela 8. Ativa: para onde ia, como hoje.

Quem já aceitou a versão vigente vai do login direto para a tela 8.

### F3. Completar o cadastro

1. A tela 8 mostra o formulário vazio, com Brasil escolhido, e abaixo a lista de saídas.
2. A pessoa envia. O navegador confere os campos, com as regras da entrada; quem decide é a API.

| Resposta | O que a tela faz |
|---|---|
| `204` | descarta os dados, lê a situação e vai para o painel |
| `409 REGISTRATION_ALREADY_COMPLETE` | igual ao sucesso: outra aba ou um envio anterior já gravou |
| `422 VALIDATION_FAILED` | marca os campos, mantém o digitado e leva o foco ao primeiro erro |
| `422 UNDERAGE` | descarta os dados, lê a situação e mostra a tela 9 com o texto da idade |
| `409 REGISTRATION_NOT_ACCEPTED` | descarta os dados, lê a situação e mostra a tela 9 com o texto neutro |
| `429` | "Muitas tentativas. Tente de novo em N s."; mantém o digitado |
| `403` do novo aceite | leva ao novo aceite; o digitado se perde |
| `404` (cadastro desligado) | lê a situação e segue para o painel |
| `401` | leva à entrada, como hoje; o digitado se perde |
| sem resposta, `503` ou outra falha | aviso com "Tentar de novo"; mantém o digitado |

3. Um envio nunca se repete sozinho. Enquanto espera, o botão ignora outro toque.
4. A resposta do envio já diz a situação: ativa no sucesso, recusada com o motivo na recusa. O app passa a usá-la na hora e confirma com a leitura. Se a leitura falha, vale a do envio.

### F4. Ler a recusa e tentar de novo

1. A tela 9 diz que o cadastro não foi concluído, que os bots não compram mais e que as saídas continuam, com o contato do suporte.
2. Por idade, o texto é "O MemeTrade é só para maiores de 18 anos." No outro caso, é a mensagem neutra. A tela nunca fala em CPF repetido.
3. "Preencher de novo" abre o formulário vazio no mesmo lugar, com "Voltar" para a recusa.
4. Um cadastro aceito tira a recusa e leva ao painel. Uma recusa nova mostra o motivo novo.

### F5. Escolher uma saída

1. A lista aparece nas telas 8 e 9 (e 10, na U7). Nenhum dinheiro se move a partir dela.
2. "Ver os seus bots" e "Pedidos sobre os seus dados" aparecem sempre, desde o começo.
3. O resto depende da carteira do bot:

| Leitura da carteira | O que aparece |
|---|---|
| em andamento | só os dois itens fixos |
| existe | "Sacar" e "Vender tudo e sacar", sempre |
| não existe | "Você não tem saldo no REAL", sem link |
| falhou | "Sacar", com um aviso e "Tentar de novo". Falha nunca vira "sem saldo". A procura do passo 4 também roda |

4. Com carteira, o app procura uma venda para assinar e uma saída automática que ainda possa ser cancelada. Cada item só aparece quando há uma.
5. Se essa procura falha, um item só, "Ver ordens e saídas automáticas", fica no lugar dos dois, com "Tentar de novo".

### F6. Encerrar um bot e vender

1. Bots (tela 11): todos os bots, com nome, modo e estado. Um rascunho aparece sem link, porque nunca operou.
2. Bot (tela 19): estado, posições com token e quantidade e, no simulado, o número de ordens.
3. "Encerrar" aparece com o bot ativo ou pausado, com a confirmação de hoje. Se as posições não puderam ser lidas, a confirmação diz isso, e não "sem posições".
4. Com o encerramento em andamento, a tela lê o bot de novo até ele parar, por no máximo 2 minutos. Depois disso, oferece "Atualizar".
5. No REAL encerrado, "Encerrar posições" abre o diálogo de hoje, sem "Excluir bot" e sem falar em excluir no fim. O botão aparece se há posição, se há um pedido em andamento ou se as posições não puderam ser lidas.
6. No simulado, a tela diz que não há venda manual.

### F7. Sacar, assinar e cancelar

1. Saque (tela 20): saldo, sacar, sacar tudo, vender tudo e sacar, como hoje, sem depósito. O que sobrou de "vender tudo" vem da leitura de posições liberada.
2. Ordens (tela 21): as abas de hoje, sem exportação. "Ver saídas" abre direto em Condicionais. Depois de "Cancelar saída", a lista é lida de novo até a saída terminar, por no máximo 2 minutos.
3. Venda para assinar: aparece no aviso de hoje, em todas as telas do modo só saídas e nas telas 8 e 9. O canal ao vivo está fechado, então o app procura uma venda a cada 2 segundos. Isso só acontece com a aba à vista e para quem assina cada ordem, ou quando não deu para saber o modo. A procura olha até 50 ordens à espera, para uma compra nunca esconder uma venda.
4. Uma compra que espera assinatura não aparece no aviso e vence sozinha.
5. Se a carteira do bot não existe, as telas 20 e 21 voltam para `/cadastro`, nunca para a ativação.
6. REAL desligado ou kill switch: o saque funciona, e uma venda recusada mostra o texto de hoje.

### F8. Situação sem resposta

1. O app fica no modo completo, com um aviso no topo das telas: não foi possível conferir a situação, o saque continua. Ele tem "Sacar" e "Tentar de novo".
2. As telas que a API recusar mostram o próprio erro de hoje.
3. "Tentar de novo" lê a situação e troca o modo, se for o caso.
4. A tela de saque espera no máximo os 3 segundos e abre como hoje.

### F9. A situação muda com a tela aberta

1. A API recusa uma chamada com `403 REGISTRATION_REQUIRED` ou `403 REGISTRATION_REFUSED`, ou fecha o canal ao vivo.
2. O app lê a situação de novo, uma vez por recusa, mesmo que várias chamadas falhem juntas.
3. Não ativa: vai para `/cadastro`. Ativa ou sem resposta: fica onde está, com o erro da tela. Assim o app nunca entra em círculo.
4. A recusa ao assinar uma compra segue o mesmo caminho.

### F10. Conta

Só os pedidos sobre os dados e os links dos termos e da política (tela 22). Nenhuma leitura dos dados da conta.

## Mudanças de tela

```mermaid
stateDiagram-v2
  [*] --> Lendo: sessão aberta
  Lendo --> Completo: ativa
  Lendo --> SemResposta: falha ou prazo
  Lendo --> AceitePendente: falta o aceite
  Lendo --> Pendente: sem cadastro
  Lendo --> Recusado: recusado
  AceitePendente --> Lendo: aceitou
  SemResposta --> Lendo: tentar de novo
  Pendente --> Completo: cadastro aceito
  Pendente --> Recusado: recusa
  Recusado --> Recusado: nova recusa
  Recusado --> Completo: cadastro aceito
  Completo --> Lendo: a API recusou pela situação
```

Texto do diagrama: com a sessão aberta, o app lê a situação e vai para o modo completo, para a tela 8, para a tela 9 ou para "aceite pendente", que se comporta como hoje. Depois do aceite, lê de novo. Um cadastro aceito leva ao modo completo; uma recusa leva à tela 9. Uma recusa da API no modo completo faz o app ler outra vez.

## Qual tela abre em cada endereço

| Endereço | Modo completo | Só saídas |
|---|---|---|
| `/cadastro` | vai para o painel | telas 8 ou 9 |
| `/bots` | hoje | tela 11 |
| `/bots/<id>` | hoje | tela 19 |
| `/real/deposito-saque` | hoje | tela 20 |
| `/real/ordens` | hoje | tela 21 |
| `/conta` | hoje | tela 22 |
| `/`, `/scanner`, `/pnl`, `/bots/new`, `/bots/new/<id>`, `/real`, `/real/carteira`, `/real/modo`, `/real/ativacao` | hoje | vai para `/cadastro` |
| `/entrar`, `/convite`, `/termos`, `/privacidade`, `/novo-aceite` | hoje | hoje |

Uma página nova que não declarar o que faz no modo só saídas vai para `/cadastro`, e um teste percorre todas as páginas do app para garantir isso.

## Regras das telas

| ID | Regra |
|---|---|
| R1 | A situação vem só da API. O app não deduz a situação por outra resposta, salvo a resposta do próprio envio do cadastro (F3, passo 4). |
| R2 | No modo só saídas, nenhuma tela chama rota fechada. Um teste compara as chamadas de cada tela com a lista liberada. |
| R3 | O digitado no cadastro fica só na memória da página: nada em armazenamento do navegador, cookie, endereço ou registro. Sair da página, recusar ou concluir descarta. |
| R4 | O saque nunca é barrado pela situação nem pelo formulário. A tela espera a situação por no máximo 3 segundos; depois precisa só da carteira do bot e dos saques. |
| R5 | Falta de resposta nunca vira "sem saldo", "sem posições" nem "sem ordens". |
| R6 | O modo só saídas não sabe qual é o motivo, a não ser para escolher a faixa e a tela de `/cadastro`. É o que permite à U7 só acrescentar a situação. |
| R7 | `/cadastro` sai com `no-store`. |
| R8 | Teclado, dois temas, 360 px sem rolagem lateral e a CSP de hoje valem em todas as telas. |

## Conferência das leituras

As telas 19 a 22 foram comparadas com a lista liberada na U4. Não falta nenhuma leitura, e a API não muda. As chamadas fechadas que as telas de hoje fazem, e que saem no modo só saídas, são: dados da conta, liberação do REAL, P&L por modo e por bot, último ciclo, filtro padrão, exportação fiscal, envio de feedback e canal ao vivo.

## Prova de ponta a ponta

Um spec novo, `e2e/registration-pending`, cria a própria conta sem cadastro, com um bot do simulado ativo e uma carteira do bot com saldo no validador local. Ele:

1. entra e chega à tela 8, com o menu reduzido nas telas de saída;
2. abre o painel pelo endereço e volta para `/cadastro`;
3. encerra o bot e saca para a carteira principal;
4. informa uma data de menor de idade, lê a tela 9 e saca de novo;
5. preenche de novo com dados válidos e chega ao painel;
6. confere 360 px, os dois temas, nenhuma violação de CSP e nada guardado no navegador.

A linha dele no `verify.sh` vai como texto pronto, e o responsável a aplica no mesmo commit. Assinar uma venda e cancelar uma saída automática são provados nos testes das telas, com a API simulada.

## Pontos da revisão

A revisão deu o desenho como não pronto, com seis pontos, todos corrigidos aqui e em `frontend-components.md`:

| Ponto | O que mudou |
|---|---|
| Maior: ler a situação sem o novo aceite podia tirar a pessoa do saque | a leitura não leva a lugar nenhum e guarda "aceite pendente" (F1, F2) |
| Uma compra podia esconder a venda | a procura olha até 50 ordens (F7) |
| Aviso de venda sem lugar nas telas 8 e 9 | uma peça só procura a venda e abre o diálogo, em todas as telas do modo |
| Ler de novo podia perder a situação ou o digitado | vale a última conhecida, e nada é apagado (F1, F3) |
| Prazo sem número | 3 segundos (F1, F8, R4) |
| Carteira sem resposta deixava a venda de fora | a procura roda também nesse caso (F5, F7) |

## Suposições

- Se alguém recarrega a página num modo reduzido, o menu de hoje aparece por um instante, até a resposta da situação.
- Quem assina cada ordem tem 8 segundos por venda. Com a procura a cada 2 segundos, sobram cerca de 6. É menos do que com o canal ao vivo, e "Vender tudo e sacar" continua disponível.
- O contato do suporte é o da política de privacidade. Se o ambiente não o define, a tela leva à política, como na entrada.
