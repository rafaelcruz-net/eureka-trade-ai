# Roteiro de teste local do MemeTrade

Este roteiro serve para você mesmo testar o MemeTrade no navegador, tela por tela, com o ambiente local em Docker.
São duas partes:

- **Parte A**: a verificação automática (`bash scripts/verify.sh`), que prova a fatia inteira sem você clicar em nada.
- **Parte B**: o teste manual, com o ambiente que o `scripts/local-test.sh` sobe e deixa no ar, e com a sua carteira
  Phantom (ou Solflare) **de teste**.

Tudo roda na sua máquina. O mercado é simulado e a rede Solana é o validador local. Nenhum passo deste roteiro usa
mainnet, devnet, KMS real ou fornecedor real.

> **Segurança**: use só contas de carteira criadas para teste, **sem fundos reais**. O app nunca pede seed phrase nem
> chave privada. Se alguma tela pedir, pare e trate como defeito.

---

## 0. Preparação (uma vez só)

Rode todos os comandos no **Git Bash**, a partir da raiz do repositório.

1. Instale o Docker Desktop e abra-o. Ele precisa estar rodando antes de cada teste.
2. Instale o JDK 21 e o Node na versão de `.nvmrc`, e rode `corepack enable`.
3. Ligue o hook de pré-commit:
   ```bash
   bash scripts/setup.sh
   ```
4. Instale a extensão **Phantom** no navegador (Chrome ou Edge) e crie **duas contas novas** só para teste:
   - **Conta Usuário**: entra no app do usuário (porta 3000);
   - **Conta Admin**: entra no app de administração (porta 3001).

   As duas contas precisam ser diferentes, porque uma carteira de administrador não pode ser também de um usuário.
   Para os testes de convite (passo B6), crie também uma **terceira conta** ("Convidado").
5. Para os testes do REAL (passo B9), aponte a Phantom para a rede local: *Configurações → Configurações de
   desenvolvedor → Modo de rede de teste → Solana Localnet* (`http://localhost:8899`). Os nomes do menu podem variar
   conforme a versão da Phantom.
6. Copie o **endereço público** de cada conta, clicando no nome da conta na Phantom. É só o endereço; ele não é
   segredo.

---

## Parte A: verificação automática

```bash
bash scripts/verify.sh
```

**O que esperar:** cerca de 15 a 30 minutos na primeira vez. No fim aparece `[verify] walking skeleton verified` e o
código de saída é 0. Qualquer falha mostra os últimos logs da API, do worker e do admin, e o script sai com erro.

| Resultado | O que fazer |
|---|---|
| `walking skeleton verified` | A fatia está verde. Siga para a Parte B, se quiser testar à mão. |
| Falha num spec do Playwright | Leia o nome do spec e o erro. Rode só ele de novo (veja "Rodar um spec sozinho" abaixo). |
| O processo morre por falta de memória | A prova passa a ser o run verde do workflow `ci` no GitHub para o mesmo commit (`scripts/verify-checkpoint.sh`). |

Os testes por parte, sem navegador, também valem antes de um commit:

```bash
apps/api/mvnw -f apps/api/pom.xml verify                 # API: unitários + integração + cobertura 80%
apps/txsigner/mvnw -f apps/txsigner/pom.xml verify       # TxSigner
pnpm --dir apps/web lint && pnpm --dir apps/web typecheck && pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/admin lint && pnpm --dir apps/admin typecheck && pnpm --dir apps/admin exec jest --coverage
```

---

## Parte B: teste manual no navegador

### B1. Subir o ambiente

Na primeira vez, passe os endereços públicos da **Conta Usuário** e da **Conta Admin**:

```bash
bash scripts/local-test.sh up <endereço-da-conta-usuario> <endereço-da-conta-admin>
```

Nas próximas vezes, basta `bash scripts/local-test.sh up`, porque os endereços ficam guardados.

O script:
- gera senhas e chaves locais em `~/.memetrade-local/secrets.env`, fora do repositório;
- sobe Postgres, API, worker, app do usuário, admin, TxSigner, KMS simulado, validador Solana local e Jupiter
  simulada;
- usa o perfil de teste, que cria a conta BETA_USER da sua Conta Usuário e a deixa com a liberação do REAL já fora da
  quarentena, só neste ambiente local;
- espera todos os serviços ficarem saudáveis e mostra os endereços.

Para testar só o PAPER, sem TxSigner nem validador e mais leve na memória, use
`bash scripts/local-test.sh up --paper`.

**Confira:**
- [ ] O script termina com `ready` e a lista de endereços.
- [ ] `bash scripts/local-test.sh status` mostra todos os serviços `healthy` e `api actuator: UP`.
- [ ] http://127.0.0.1:8081/actuator/health responde `"status":"UP"`.

Comandos úteis durante o teste:

```bash
bash scripts/local-test.sh logs api        # acompanha o log da API (também: worker, web, admin, txsigner)
bash scripts/local-test.sh status          # saúde dos serviços
bash scripts/local-test.sh down            # para tudo e mantém os dados
bash scripts/local-test.sh down --wipe     # para tudo e apaga o banco (recomeça do zero)
```

### B2. Páginas públicas, sem login

Abra http://localhost:3000 numa janela anônima, sem conectar a carteira.

- [ ] `/privacidade` abre sem login e mostra a política com a versão vigente.
- [ ] `/termos` abre sem login e mostra os termos com a versão vigente.
- [ ] Ao abrir `/`, `/scanner` ou `/bots` sem sessão, o app manda para `/entrar`.

### B3. Login por assinatura de carteira (usuário)

1. Abra http://localhost:3000/entrar.
2. Escolha a Phantom e conecte a **Conta Usuário**.
3. Assine a mensagem que a Phantom mostra.

**Confira:**
- [ ] A Phantom pede só uma **assinatura de mensagem**, nunca uma transação nem uma aprovação de gasto.
- [ ] Depois de assinar, você cai no painel (`/`).
- [ ] Se você recusar a assinatura na Phantom, o app mostra um erro claro e continua em `/entrar`.
- [ ] Com a **Conta Admin** conectada, o login no app do usuário é recusado (o administrador entra só pelo admin).
- [ ] O botão de sair encerra a sessão e volta para `/entrar`.

### B4. Painel e scanner

- [ ] `/` (painel) mostra dois blocos separados: **Resultado simulado**, em US$ e com o aviso de simulação, e
      **Resultado real**, em SOL e sem o aviso. **Nunca** aparece um total geral que some os dois.
- [ ] `/scanner` lista tokens da fonte simulada, com fonte e horário da coleta.
- [ ] Um campo sem dado aparece como `unknown` (ou "desconhecido"), **nunca como 0**.
- [ ] Um token com cobertura insuficiente **não** mostra score nem selo de "seguro".
- [ ] Nenhuma tela promete lucro.

### B5. Bot PAPER (simulado)

1. Abra `/bots/new`.
2. Etapa 1: o modo **Simulado** já vem marcado. Escolha uma estratégia (por exemplo, Momentum/Volume), dê um nome e
   clique em **Criar rascunho simulado**.
3. Etapa 2: cole o mint de um token do scanner, ou o mint gravado `Dz9mQ9NzkBcCsuGPFJ3r1bS4wgqKMHBPiVuniW8Mbonk`, e
   clique em adicionar.
4. Etapas 3 e 4: confira os limites (tamanho máximo da ordem e os demais) e avance.
5. Etapa 5: clique em **Iniciar bot PAPER**.

**Confira:**
- [ ] O bot abre na tela própria (`/bots/<id>`) com o estado **Ativo** e o aviso do modo simulado.
- [ ] `/bots` lista o bot com o modo escrito ("Simulado"), e o filtro Simulado/Real mostra só os bots do modo.
- [ ] Pausar o bot impede novas operações: com ele pausado, nenhuma ordem nova aparece.
- [ ] Um limite violado (por exemplo, uma ordem maior que o máximo autorizado) é recusado com uma mensagem clara.
- [ ] `/bots/<um-id-que-não-existe>` mostra só "Bot não encontrado." e nenhum dado.

As decisões do bot dependem dos sinais do mercado simulado, então a primeira compra PAPER pode demorar alguns
ciclos. Se nada acontecer em 10 minutos, veja os logs do worker (`bash scripts/local-test.sh logs worker`).

### B6. P&L

- [ ] `/pnl` mostra o bloco **Simulado (US$)** e o bloco **Real (SOL)**, cada um só com os bots do próprio modo, e
      **sem total geral**.
- [ ] Os filtros de período (Hoje, Últimos 7 dias, Desde o início) mudam o endereço da página e os números.
- [ ] Os valores aparecem com casas decimais exatas, sem arredondamentos estranhos como `0.30000000000000004`.
- [ ] Na largura de 360 px (ferramentas do navegador → modo celular), nem `/pnl` nem `/bots` rolam para o lado. As
      tabelas largas rolam dentro da própria área.

### B7. Conta, dados pessoais e feedback

- [ ] `/conta` mostra os dados da conta e a carteira com o endereço abreviado (`AbCd…WxYz`).
- [ ] Pedir uma cópia dos dados registra o pedido e mostra o prazo de resposta. Um segundo pedido igual, com o
      primeiro aberto, é recusado com uma mensagem clara.
- [ ] O botão de feedback abre o formulário, e o envio confirma o registro.

> Não teste a **exclusão ou anonimização da conta** com a Conta Usuário: ela apaga a conta de teste. Se quiser testar,
> faça no fim e depois rode `bash scripts/local-test.sh down --wipe` e `up` para recomeçar.

### B8. Administração (porta 3001)

Faça o login em http://localhost:3001 com a **Conta Admin**.

- [ ] Com a **Conta Usuário**, o login no admin é recusado.
- [ ] **Convites** (`/convites`): crie um convite e copie o link. Abra o link numa janela anônima, conecte a conta
      **Convidado** e conclua a entrada, aceitando os termos.
  - [ ] O convidado entra no app como novo usuário.
  - [ ] Usar o mesmo convite de novo é recusado.
  - [ ] Revogar um convite ainda não usado funciona; revogar um já usado é recusado.
- [ ] **Feedback** (`/feedback`): o feedback enviado no passo B7 aparece na lista.
- [ ] **Pedidos** (`/pedidos`): o pedido de dados do passo B7 aparece, e dá para abrir o detalhe.
- [ ] **Termos** e **Privacidade**: mostram as versões vigentes. Se publicar uma versão nova dos termos, volte ao app
      do usuário: toda rota passa a exigir o novo aceite (`/novo-aceite`), **exceto** a carteira do bot e o saque do
      REAL.
- [ ] **Kill switch** (`/kill-switch` e `/real/kill-switch`): acionar bloqueia operações novas; o saque do REAL continua
      disponível. Desligue o kill switch ao terminar.
- [ ] **REAL** (`/real`, `/real/divergencias`, `/real/tokens`, `/real/usuarios/<id>`): as telas abrem e mostram o
      estado do REAL local.

### B9. REAL no validador local (só sem `--paper`)

Antes de começar, confira que a Phantom está na **Solana Localnet** (passo 0.5). Para ganhar SOL **de teste** na
Conta Usuário:

```bash
bash scripts/local-test.sh airdrop <endereço-da-conta-usuario> 5
```

1. **Ativação** (`/real/ativacao`): ative a carteira do bot e dê o consentimento com a Conta Usuário.
   - [ ] A tela mostra o endereço da carteira do bot, que fica no KMS simulado. O app nunca mostra nem pede uma chave.
2. **Depósito** (`/real/deposito-saque`): na Phantom, envie 1 SOL da Conta Usuário para o endereço da carteira do bot.
   - [ ] O saldo da carteira do bot sobe 1 SOL em até 2 minutos (`/real/carteira`).
3. **Modo** (`/real/modo`): escolha o modo de operação da carteira do bot.
4. **Bot REAL** (`/bots/new`): marque **Real**, confirme a caixa da confirmação, use o mint gravado
   `Dz9mQ9NzkBcCsuGPFJ3r1bS4wgqKMHBPiVuniW8Mbonk` e clique em **Iniciar bot real**.
   - [ ] A etapa de limites mostra os limites da conta só para leitura, sem saldo virtual.
   - [ ] Em `/real/ordens` aparece **uma única** compra que chega a `CONFIRMED`. Repetir a ação nunca cria uma segunda
         transação.
   - [ ] O P&L mostra o bot REAL só no bloco Real, em SOL.
5. **Saque** (`/real/deposito-saque`): saque tudo de volta.
   - [ ] O SOL volta para a Conta Usuário.
   - [ ] Um saque para **outro** endereço é recusado.
   - [ ] Com o kill switch acionado no admin, o saque **continua funcionando**.

### B10. Encerrar

```bash
bash scripts/local-test.sh down            # mantém o banco para a próxima sessão
bash scripts/local-test.sh down --wipe     # apaga tudo e recomeça do zero na próxima
```

Volte a Phantom para a rede principal se for usá-la para outra coisa, e nunca use as contas de teste com fundos
reais.

---

## Quando algo dá errado

| Sintoma | Causa provável e correção |
|---|---|
| `Docker is not running` | Abra o Docker Desktop e espere ele ficar pronto. |
| `timeout` esperando os serviços | `bash scripts/local-test.sh status` mostra qual não ficou `healthy`; veja o log dele com `logs <serviço>`. Na primeira vez o build demora; rode `up` de novo. |
| Erro de senha do banco depois de apagar `~/.memetrade-local` | O banco antigo usa as senhas antigas: rode `down --wipe` e depois `up`. |
| Porta 3000, 3001, 5432, 8080 ou 8899 ocupada | Pare o outro programa (ou um `pnpm dev` esquecido) e rode `up` de novo. |
| Login recusado com a Conta Usuário | Confira se o endereço passado no `up` é o da conta conectada. Para trocar: `up <novo-usuario> <admin>`. |
| A Phantom não mostra o saldo do airdrop | A Phantom não está na Solana Localnet (passo 0.5). |
| O `verify.sh` morre por memória | Feche outros programas ou aumente a memória do Docker Desktop; senão, use o run verde do `ci` (Parte A). |

### Rodar um spec sozinho

Com o ambiente do `verify.sh` no ar, o spec precisa das variáveis que o script prepara: carteira de smoke, convites,
URLs. Por isso, o caminho mais simples para depurar um spec é rodar o `verify.sh` inteiro e ler o relatório do
Playwright em `apps/web/playwright-report/`:

```bash
pnpm --dir apps/web exec playwright show-report
```
