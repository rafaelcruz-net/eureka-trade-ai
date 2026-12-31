# Resumo do código: U5 `u5-exits-only-screens`

## O que foi construído

Com o cadastro ligado, quem já tem conta passa a ter onde completá-lo e, enquanto não completa, vê só o que serve para sair:

- **Completar o cadastro**, em `/cadastro`: o formulário e, para quem foi recusado, o motivo, o contato do suporte e "Preencher de novo".
- **O que a pessoa ainda pode fazer**: sacar, vender tudo e sacar, assinar uma venda, cancelar uma saída automática, ver e encerrar bots e fazer pedidos sobre os dados.
- **Telas próprias para só sair**: bots, um bot, saque, ordens e conta, com menu curto e uma faixa que diz o motivo.
- **Uma escolha só por endereço.** Cada página do app diz o que mostra em cada situação da conta, e ninguém fica indo e voltando entre telas.
- **Situação sem resposta não prende o dinheiro.** Depois de 3 segundos o app abre as telas de hoje, com um aviso e o botão "Sacar".

Com o cadastro desligado, ou para uma conta ativa, as telas são as de hoje.

Commit de partida: `ae1756ec52d9cd5932b9eaff421937bd599a474b`. Nada foi commitado nem publicado.

## O que você precisa fazer

1. **Aplicar o texto do `verify.sh`** (abaixo) no mesmo commit, ou me pedir para aplicá-lo. Sem ele, o spec novo não roda.
2. **Pedir o commit e o push.** Não há texto para o `ci.yml`.

## Texto pronto do `verify.sh`

Conferido com `bash -n` numa cópia temporária, já apagada. São quatro mudanças.

**1.** Depois da linha `[ "${#SMOKE_REGISTRATION_CPF}" -eq 11 ] || { log "synthetic CPF generation failed"; exit 1; }`, acrescentar:

```bash
# 261229-cadastro-usuario U5 (NFR11.4): the CPF of e2e/registration-pending, from another seed of the same tool.
SMOKE_PENDING_CPF="$(sh apps/api/mvnw -q -B -ntp -f apps/api/pom.xml exec:java \
  -Dexec.classpathScope=test \
  -Dexec.mainClass=com.memetrade.tools.SmokeWalletTool \
  -Dexec.args="--cpf 2" | tr -d '\r\n')"
[ "${#SMOKE_PENDING_CPF}" -eq 11 ] || { log "second synthetic CPF generation failed"; exit 1; }
```

**2.** Depois da linha `  SMOKE_REGISTRATION_CPF="$SMOKE_REGISTRATION_CPF" \`, acrescentar:

```bash
  SMOKE_PENDING_CPF="$SMOKE_PENDING_CPF" \
```

**3.** Na lista de pastas do Playwright, trocar `e2e/user-registration e2e/zz-paper-real-unico` por:

```bash
e2e/user-registration e2e/registration-pending e2e/zz-paper-real-unico
```

**4.** Na última busca nos logs, antes da linha que tem `"Pessoa de Teste" "$SMOKE_INVITE_EMAIL"; do`, acrescentar:

```bash
  "$SMOKE_PENDING_CPF" \
  "${SMOKE_PENDING_CPF:0:3}.${SMOKE_PENDING_CPF:3:3}.${SMOKE_PENDING_CPF:6:3}-${SMOKE_PENDING_CPF:9:2}" \
```

O nome e o e-mail da pessoa do spec já são procurados pela busca de hoje.

## Arquivos

Só `apps/web` mudou. A lista completa está em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| Sessão e API do app | a situação da conta, quatro chamadas novas e o tratamento da recusa com a tela aberta |
| Páginas | a escolha da tela em 13 páginas e a página nova `/cadastro` |
| Cadastro | a página com as telas 8 e 9; o formulário do convite ganhou o modo de quem já tem conta |
| Saídas | a lista de saídas, a procura de vendas para assinar e as telas 11 e 19 a 22 |
| Moldura | menu curto, faixa do motivo e aviso de situação sem resposta |
| Extraídos sem mudar o que mostram | o cartão Sacar, a lista de ordens, a confirmação de encerrar bot, a carteira do topo e o contato do suporte |
| Spec e capturas | `e2e/registration-pending` e sete telas novas na suíte de capturas |

## Passos

| Step | Situação |
|---|---|
| 1 | feito: 237 testes verdes; 137 casos em 35 arquivos no `verify.sh` |
| 2 a 5 | feitos, com os testes escritos antes |
| 6 a 11 | feitos, com os testes logo depois |
| 12 | feito: spec escrito e listado, sem rodar; texto do `verify.sh` conferido |
| 13 | feito: capturas escritas, sem rodar |
| 14 | feito; o build foi provado num contêiner Linux |

## Testes antes do código

| Step | Falha vista antes | Causa |
|---|---|---|
| 2 | 8 de 9 falharam | as chamadas não existiam |
| 3 | 19 de 19 falharam | a sessão não conhecia a situação |
| 4 | 9 de 12 falharam | a recusa não pedia releitura, e o canal ao vivo tentava de novo |
| 5 | 20 de 61 falharam | nenhuma página escolhia pela situação, e `/cadastro` não existia nem saía com `no-store` |

Os testes que já passavam nessa hora conferem o que não podia mudar. O Step 5 achou também que o gráfico do P&L e o extrato PAPER pediam dados antes de a situação chegar; agora esperam.

## Testes novos

| Assunto | Arquivo em `apps/web/src` |
|---|---|
| Chamadas novas | `lib/api/standing-routes.test.ts` |
| Situação na sessão, recusa e tela de cada endereço | `features/standing/session-standing.test.tsx`, `refusal.test.tsx`, `pages.test.tsx` |
| Página do cadastro | `features/registration/RegistrationPage.test.tsx` |
| Lista de saídas e venda para assinar | `features/real/exits/exits.test.tsx` |
| Saque e ordens | `features/real/exits/exit-money-screens.test.tsx` |
| Bots | `features/bots/exit-bots.test.tsx` |
| Moldura e Conta | `components/shell/ExitShell.test.tsx`, `features/account/ExitAccount.test.tsx` |
| Respostas simuladas das capturas abrem a tela certa | `features/standing/captures.test.tsx` |

## Testes ajustados

Nenhum caso foi apagado.

| Teste | Ajuste |
|---|---|
| `middleware.test.ts` | `/cadastro` na lista das páginas com `no-store` |
| `prohibited-terms.test.ts` | os três catálogos de texto novos |
| `e2e-captures/screens.test.ts` | um caso a mais, para as sete telas novas |
| `features/auth/test-support.tsx` (apoio) | as chamadas novas, com conta ativa por padrão |
| `e2e/real-v2-exits` | só o comentário sobre a ordem dos specs |

## Resultados

| Suíte | Resultado |
|---|---|
| `apps/web`, Jest completo | 2.377 testes em 179 arquivos, verdes, acima do piso de 80%; 95,53% das linhas na medida anterior à revisão (na U4: 2.182, 168 e 95,04%) |
| `apps/admin`, Jest completo | 969 testes em 57 arquivos, verdes; 93,82% das linhas; nenhum arquivo mudou |
| `apps/web`, lint, formatação, tipos e `check:api` | verdes, sem aviso |
| Listas fechadas (`prohibited-terms`, `middleware`, `real-lint`, `registration-lint`) | verdes |
| Build do convidado | verde até o fim num contêiner Linux, antes das correções da revisão; no Windows desta máquina a última etapa falha |
| `check:bundle` | verde sobre o que esse build gerou: 924 arquivos, nenhuma rota administrativa |
| `node:test` de `scripts/load` e `scripts/site` | 200 verdes |
| Casos do `verify.sh` | 137 em 35 arquivos, como no commit de partida; com o texto aplicado, 142 em 36 |

O Jest completo, os tipos, o lint e a formatação rodaram de novo depois das correções da revisão. O spec de navegador foi lido linha a linha contra as telas e a API, sem erro encontrado.

## Não provado

- **O spec `registration-pending` nunca rodou.** Só a CI o roda, com o texto aplicado. Dependem dele o saque de verdade no validador, os 360 px, a CSP no navegador e o caminho só com o teclado.
- **As capturas não rodaram.** Ficam para o run único do fim do trabalho. Um teste confere que cada resposta simulada abre a tela certa.

## Diferenças para os documentos

| Onde | O que ficou | Por quê |
|---|---|---|
| Tela 20, NFR7.3 | o saque lê a carteira do bot por conta própria, além da leitura partilhada pela moldura | é o cartão de hoje, que atualiza o saldo durante o saque |
| Telas 20 e 21 | têm o selo REAL ao lado do título | as telas de hoje têm; as pranchetas mostram só o título |
| Falha na procura de venda ou de saída automática | o item vira "Ver ordens e saídas automáticas"; uma venda que já estava na tela continua | nunca dizer "não há" sem saber |
| Conta bloqueada | a faixa diz só "Só saídas disponíveis" | o texto do bloqueio é da U7 |
| Bot REAL parado, sem o excluir | o fim da venda diz que tudo foi vendido e que o SOL está na carteira do bot | o texto de hoje fala em excluir o bot |

## Limites conhecidos

- Ao recarregar a página, a moldura de hoje pode aparecer por um instante antes de a situação chegar. O desenho aceita isso.
- A procura de uma saída automática para cancelar olha até 500 itens da lista.

## Desvios do plano

Nenhum no comportamento. Os arquivos foram escritos pela ferramenta de edição e, em parte, por scripts curtos no terminal; o resultado foi conferido com o formatador, os testes e o `git status`.

## Revisão

A revisão deu o código como pronto, com quatro pontos menores, todos corrigidos. Os testes das correções 1, 2 e 4 falham sem elas.

| Ponto | Correção |
|---|---|
| A procura de vendas parava se a venda saísse da tela com o diálogo aberto | o diálogo é esquecido junto com a venda, e a procura segue |
| Depois do novo aceite, uma leitura que falhava não mostrava o aviso | a situação passa a "sem resposta", com "Sacar" e "Tentar de novo" |
| O teste das rotas liberadas não tocava nos botões | dez ações das telas de saída são feitas no teste, e cada chamada é conferida com a lista da API |
| "Encerrar" com as posições ainda carregando falava em falha | o diálogo diz "Lendo as posições…" |

## CI vermelha do commit 1909222

No run 52985781796, o spec novo passou inteiro (5 casos), e 9 casos antigos falharam no job `smoke`. O spec novo tem `trace: 'off'`, e o Playwright junta os arquivos com as mesmas opções de worker: ele rodou no primeiro grupo, antes dos specs do REAL.

- Ele criou a primeira carteira do bot do ambiente e ficou com a chave para a qual as respostas de compra estão gravadas. Por isso `real-swap` e os specs que dependem dele falharam.
- Com duas carteiras REAL, a reconciliação ficou sem resposta da rede quase sempre, e `real-ops` não viu a divergência a tempo. Isso é um defeito antigo do servidor: a cota de `RECONCILIATION` do `RpcBudget` (2 chamadas por segundo em cada provedor) só dá para as 4 chamadas de uma carteira. Ele não foi corrigido aqui.
- O caso do admin em `site-waitlist` parou na entrada do admin. A causa provável é o limite de logins por IP, gasto mais depressa porque os specs do REAL acabaram cedo.

**Correção**: o spec novo ganhou uma opção de worker própria (`runsLast`) e roda por último. Uma simulação com as mesmas pastas deu a ordem do run verde de `ae1756e`, com `registration-pending` no fim. Só a CI prova o resultado.

## CI vermelha do commit 1f6aaa2

No run 53018377609, 141 dos 142 casos do `smoke` passaram, com `registration-pending` por último e os 9 casos do run anterior verdes. Falhou só o caso do menu do admin em `e2e/u4-admin-width`, que esta Unit não tinha mudado.

**Causa**: uma corrida antiga do teste. As páginas legais do admin aparecem antes de a sessão terminar de renovar. O teste saiu de `/privacidade` 46 ms depois de o pedido de renovação começar, o pedido de renovação foi interrompido, o navegador ficou com o cookie já trocado, e a renovação seguinte respondeu 401.

**Correção**: o spec abre cada tela com `openRenewingSession`, que espera a renovação e já era usado nos specs do app; o ajudante passou a aceitar a rota do admin. Nenhum código dos apps mudou.
