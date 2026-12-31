# Componentes de tela: U5 `u5-exits-only-screens`

Fontes: `functional-spec.md`, `unit-of-work.md`, `components.md` (GuestWebApp), `contract-summary.md` (C2 e C4), `stories.md` e `requirements.md`.

Nenhuma peça visual nova em `components/ui`, nenhuma variável de tema e nenhum pacote. As telas usam o kit do canvas de hoje.

## Hierarquia

```text
RootLayout
└─ ApiProvider                      registra o tratamento das recusas por situação
   └─ SessionProvider               lê a situação; as telas esperam por ela
      └─ LiveChannelProvider        fica fechado no modo só saídas
         └─ SaleToSignProvider      procura a venda e abre o diálogo; só no modo só saídas
            └─ página
               ├─ StandingSwitch       escolhe: tela de hoje, tela de saída ou /cadastro
               └─ /cadastro → RegistrationPage
                  ├─ SigningBanner (só vendas)
                  ├─ PendingPanel (8) → RegistrationForm mode="existing"
                  ├─ RefusedPanel (9) → RegistrationForm mode="existing"
                  └─ ExitActions
ExitShell (telas 11, 19, 20, 21 e 22)
├─ menu reduzido, topo sem Feedback
├─ SigningBanner (só vendas)
└─ ExitOnlyNotice
```

## Situação da conta

| Peça | Estado e entradas | O que faz |
|---|---|---|
| Situação na sessão (`SessionProvider`) | `standing`: `null` (lendo), `active`, `acceptance` (falta o novo aceite; conta como completo), `unread`, `pending`, `refused` com motivo, `blocked`; `refreshStanding()` | A leitura usa a API sem tratamento, com espera de 3 s. A sessão continua em "conferindo" até a situação chegar. Uma nova leitura não volta para "conferindo" e, se falha, mantém a última. Sem a leitura ligada (testes de uma tela sozinha), vale `active` |
| `StandingSwitch` | `full`: a tela de hoje; `exits`: a tela de saída, opcional | Modo completo: `full`. Só saídas: `exits` ou, sem ela, `/cadastro` |
| `ReacceptanceScreen` | como hoje | depois do aceite, espera `refreshStanding()` e só então sai |
| Tratamento da recusa | na API principal, ao lado do novo aceite | `403` por situação: chama `refreshStanding()` uma vez e segue F9 |
| `StandingUnreadNotice` | só com `unread` | Aviso com "Sacar" e "Tentar de novo", na moldura de hoje |

A API "sem tratamento" de hoje (saque e aviso de assinatura) continua sem levar ninguém para outra tela sozinha. Nela, só a recusa ao assinar uma compra pede a leitura da situação.

## Página do cadastro

| Peça | Props | Estado |
|---|---|---|
| `RegistrationPage` | nenhuma | `form` (valores), `sending`, `notice` (limite ou falha), `refilling` (tela 9 com o formulário aberto) |
| `RegistrationForm` | ganha `mode`: `invite` (padrão, como hoje) ou `existing` | como hoje |
| `ExitActions` | `standing` | carteira, venda para assinar e saída que se pode cancelar, cada uma com carregando, pronta ou falha |

`mode="existing"` muda três coisas: a ajuda do e-mail, o botão "Salvar e continuar" e a frase sobre recarregar a página. As regras dos campos são as mesmas.

O cabeçalho é o simples, com "Tema escuro" e "Sair". O título recebe o foco ao abrir e quando a tela 8 dá lugar à 9. O contato do suporte sai de `InviteScreen` para uma peça usada nas duas telas.

### Validação

| Campo | No navegador | Na API |
|---|---|---|
| Nome, e-mail, país, data | as conferências da entrada, menos "mesmo e-mail do convite" | `422` com o nome do campo |
| CPF | só com Brasil; dígitos | `422` com o nome do campo |
| Idade | não confere | `422 UNDERAGE` |

### Lista de saídas

| Item | Destino | Quando |
|---|---|---|
| Sacar para a carteira principal | `/real/deposito-saque` | há carteira, ou a leitura falhou |
| Vender tudo e sacar | `/real/deposito-saque` | há carteira |
| Assinar uma venda | diálogo de assinatura de hoje | há venda esperando, com ou sem resposta da carteira |
| Cancelar uma saída automática | `/real/ordens?aba=condicionais` | há saída `OPEN` ou `PENDING_SIGNATURE`, com ou sem resposta da carteira |
| Ver ordens e saídas automáticas | `/real/ordens` | falhou a procura dos dois itens acima |
| Você não tem saldo no REAL | sem link | a API respondeu que não há carteira |
| Ver os seus bots | `/bots` | sempre |
| Pedidos sobre os seus dados | `/conta` | sempre |

"Ver a venda" é um botão, porque abre um diálogo; os demais são links. O valor de `aba` só aceita `condicionais`; qualquer outro abre em Ordens.

## Telas de só saída

| Tela | Peça nova | Reaproveita | Lê | Age |
|---|---|---|---|---|
| 11 | `ExitBotList` | selos de modo e estado, `TableScroll` | `GET bots` | — |
| 19 | `ExitBotDetail` | confirmação de encerrar, `RealCloseDialog` | `GET bots/{id}`, `/positions`, `/trades` (simulado), `/position-close-requests/*` | `POST commands/stop`, `POST position-close-requests` |
| 20 | `ExitWithdraw` | o cartão Sacar de `DepositWithdrawScreen`, extraído | `GET real/bot-wallet`, saques, `GET real/positions` | saque, `POST real/liquidations` |
| 21 | `ExitOrders` | lista de ordens, `ConditionalsTab` | `GET real/bot-wallet`, `real/orders`, `real/conditional-orders` | `DELETE conditional-orders/{id}` |
| 22 | `ExitAccount` | `DataRequestsSection` | `GET privacy/requests` | `POST privacy/requests` |

O cartão Sacar, a lista de ordens e a confirmação de encerrar são extraídos sem mudar a tela de hoje. O cartão recebe de fora a leitura do que sobrou da venda: P&L no modo completo, posições no modo só saídas. A leitura de hoje que confere o novo aceite fica só no modo completo.

`RealCloseDialog` sem `onDeleteBot` troca o texto do fim para "Todas as posições foram vendidas. O SOL está na carteira do bot."

### Moldura

| Parte | Modo só saídas |
|---|---|
| Menu | Início (`/cadastro`), Bots, Saque, Ordens, Conta. Saque e Ordens só quando há carteira do bot ou quando a leitura dela falhou |
| Topo | carteira e "Sair"; sem "Feedback" |
| Carteira | começo e fim da carteira principal, da leitura da carteira do bot; sem ela, "Carteira" |
| Leituras da moldura | só a carteira do bot, uma vez, partilhada pelo menu, pelo topo, pelo aviso e pela lista |
| Faixa | `ExitOnlyNotice`: "Cadastro pendente: só saídas" ou "Cadastro recusado: só saídas", a frase da tela e "Ver o que está disponível" |

A carteira lida aqui é esquecida ao sair e quando a situação muda.

### Venda para assinar

`SaleToSignProvider` guarda a venda encontrada e se o diálogo está aberto. O aviso e o item "Ver a venda" usam a mesma venda e abrem o mesmo diálogo.

| | Modo completo | Só saídas |
|---|---|---|
| Como descobre | canal ao vivo, como hoje | lê `GET real/orders?state=QUOTED&limit=50` a cada 2 s, com a aba à vista |
| O que mostra | a primeira proposta | a primeira venda; compra é ignorada |
| Quando para | — | a carteira respondeu com outro modo ou não existe, aba escondida, sessão encerrada |

Cada leitura só começa depois que a anterior termina. Uma falha mantém o que está na tela e tenta no próximo ciclo.

## Chamadas novas no cliente da API

| Chamada | Rota | Repete sozinha? | Observação |
|---|---|---|---|
| `getAccountStanding` | `GET /account-standing` | não | espera de 3 s, pela API sem tratamento; `404` de uma API antiga vale `active` |
| `completeRegistration` | `POST /registration` | não | uma chave de repetição por envio; a resposta não fica guardada |
| `listBotPositions` | `GET /bots/{id}/positions` | como as leituras de hoje | quantidade em texto decimal |
| `listRealPositions` | `GET /real/positions` | como as leituras de hoje | quantidade em texto decimal |

Os tipos vêm do contrato, já gerado na U4. As quantidades são mostradas a partir do texto, sem ponto flutuante.

## Textos novos

Ficam no catálogo, em arquivos lidos pela conferência de termos proibidos.

| Onde | Texto |
|---|---|
| Tela 8 | os da prancheta 8 |
| Tela 9 | os da prancheta 9; por idade, "O MemeTrade é só para maiores de 18 anos." |
| Situação sem resposta | "Não foi possível conferir a situação da sua conta. O saque continua disponível." |
| Encerrar, posições não lidas | "Não foi possível ler as posições agora. Encerrar o bot continua possível." |
| Bot ainda encerrando depois de 2 minutos | "O bot ainda está encerrando." com "Atualizar" |

## Testes

As telas seguem a ordem do time: primeiro a tela, depois o teste dela. A trava de cadastro pendente é exceção: a escolha do modo, a tabela de endereços, o tratamento da recusa e a lista de chamadas de cada tela são escritos com o teste antes.
