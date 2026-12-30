# Evidências da descoberta de práticas — intent `261229-cadastro-usuario`

Escrito em 2026-12-29 pelo `aidlc-pipeline-deploy-agent` (rascunho do Passo 2 e integração do Passo 5), sozinho: os colaboradores estão desligados neste intent. Projeto brownfield, nova execução: a base são as cinco seções de `aidlc/spaces/default/memory/team.md` e as regras de `project.md`. Nenhum teste, build ou programa do projeto foi executado. Tudo vem de leitura de arquivos, do histórico do git e da lista de runs do GitHub Actions, no commit `c468efa062f08609c47e28d707fe2576ec8a66d6`.

As marcas `[Q1]` a `[Q8]` com `261229-cadastro-usuario` em `team-practices.md` apontam para as respostas de `practices-discovery-questions.md`, resumidas em "Decisões da entrevista".

## O que foi inspecionado

### Artefatos da engenharia reversa

| Artefato | O que ele informou |
|---|---|
| `code-structure` | Onde vivem as peças do cadastro; a próxima migração livre é a `0040`; uma chave nova segue o desenho do `WalletHasher`; uma página privada nova entra em `isPrivatePage`; um catálogo de textos novo entra no `prohibited-terms.test.ts`. |
| `technology-stack` | A API só tem HMAC e SHA-256 do JDK, sem cifra de campo; os segredos vêm do Secrets Manager por variável de ambiente; o KMS é só do TxSigner; não há biblioteca de formulário, máscara, data ou países. Daí a Q5 e a prática de não acrescentar pacote. |
| `dependencies` | A tabela "teste ↔ código" virou a prática das listas fechadas; o `identity` não alcança o normalizador de e-mail da `waitlist`; 106 arquivos de teste da API usam os três ajudantes de conta. |
| `code-quality-assessment` | O `DISABLED` pela metade, a máscara de log que só conhece carteiras, as contas de teste em três lugares e as cópias do dado (24 horas, 12 meses e 7 dias) viraram itens dos testes obrigatórios por risco. |
| `architecture` | A conta nasce numa única transação depois da assinatura; o `TermsReacceptanceFilter` e o `RealTermsRoutes` são o modelo da trava; a versão legal é escolhida na subida da API. Daí a fatia da Q1 e a ordem da Q6. |
| `business-overview` | O saque sempre disponível, o convite sem e-mail, o apagamento do pedido quando vira convite e o novo aceite a cada versão dos textos. |

A varredura `inception/reverse-engineering/developer-scan.md`, e em especial o `## Handoff Summary`, foi lida por inteiro.

### Repositório e CI

- `git log`: 30 commits de 2026-12-17 a 2026-12-27, do mesmo autor, direto em `main`, com mensagens em inglês e prefixo de tipo. As únicas outras branches são do Dependabot. As tags são `v2026.11.08-1` e `v2026.11.12-1`.
- `.github/workflows/`: `ci`, `security`, `load-test`, `captures` e `site-captures`. Não existem `deploy.yml` nem `site-publish.yml`. O `captures.yml` continua sem a entrada `screens`.
- Runs: `ci` e `security` verdes no `c468efa`. Último `captures` verde em 2026-12-25 (37 minutos). Último `load-test` verde em 2026-12-25 (`waitlist`, no `95a1da2`). Nenhum run do `charts` com sucesso está registrado para o SHA final.
- `scripts/verify.sh`, `docker-compose.yml`, `ci.yml` e `scripts/load-test.sh`: a chave `MEMETRADE_AUDIT_WALLET_HMAC_KEY` mostra todos os lugares por onde uma chave nova passa. O passo "Compose config" do `ci.yml` precisa de um valor de exemplo; sem ele, o job `backend` fica vermelho.
- `infra/terraform/modules/services/secrets.tf`: os segredos têm troca manual a cada 90 dias.
- `application.yml` e `infra/terraform/main.tf`: o pedido de convite já fica atrás de uma chave desligada por padrão, ligada numa implantação só dela. É o modelo da Q6.
- `SmokeAccountSeeder`: já grava o aceite dos termos num passo que pode rodar de novo sem duplicar. É o modelo da Q2.
- `apps/web/e2e/reacceptance/smoke.spec.ts`: um spec cria a própria conta por SQL, sem mudar a do smoke. O spec novo segue o mesmo caminho.
- Existem mudanças não commitadas de `apps/web`, `apps/site` e `docs/design` (a tela Entrar sem as duas etiquetas, por decisão do fundador em 2026-12-29). Elas não mudam nenhuma prática e não foram tocadas.

## Correções na base afirmada

| Afirmação de `team.md` | Correção | Evidência |
|---|---|---|
| O `ci` tem seis jobs antes do `e2e` | São sete, com o `site`; o `frontend` roda também os testes de `scripts/site/` | `ci.yml`; `2fda3ed`; `af86ab7` |
| O job `site`, o audit, o Dependabot e o workflow de capturas do site estão pendentes | Aplicados; falta só o `site-publish.yml` | `2fda3ed`; `ci-config.md` do intent `261221-site-comercial` |
| `pnpm`, `pnpm audit` e Dependabot em dois apps | Três apps web | `security.yml`; `dependabot.yml` |
| Layout do repositório sem `apps/site` e `scripts/site` | Acrescentados | árvore do repositório |
| A proteção do download do Maven está pendente | Aplicada | `7a64d44`; `b810e8a`; `6d0ecfc` |
| O `WorkflowsTest` ainda precisa aceitar `id-token: write` | Já aceita no `deploy.yml` e no `site-publish.yml` | `WorkflowsTest.java` |
| O limite de 180 minutos do `captures` entrou no `6d0ecfc` | Entrou no `9c55737`; os runs medidos levam de 35 a 45 minutos | `git log`; runs de 2026-12-25 |
| O pedido de convite tem limite por e-mail (três lugares) | Só limite por IP e pedido único por e-mail | `project.md`, 2026-12-22 |
| Nenhuma linha liga os pontos vizinhos de uma lacuna | Ponte tracejada no P&L e linha contínua na tendência | `project.md`, 2026-12-21 |
| As capturas do site fecham cada parte | Uma vez só, no fim do intent | `project.md`, 2026-12-22 |
| O cenário de carga do site é novo | Existe, com o nome `waitlist`; verde no `95a1da2` | `load-test.yml`; `quality-gates.md` |
| A publicação do site espera a aprovação do advogado e das capturas | As duas foram dadas (2026-12-22 e 2026-12-25); a chave do pedido de convite é ligada à parte | `terms/v5/version.properties`; `quality-gates.md` |

Fora isso, nenhuma linha afirmada saiu das cinco seções. O texto da devnet e do orçamento já estava certo.

## O que foi inferido

| Tema | Inferência | Base |
|---|---|---|
| Branches e commits | Nada muda: tronco `main`, push direto, commit pedido pelo fundador | `git log`; `team.md` |
| Fatia fina | A entrada de uma pessoa nova é a menor fatia que prova a cifra e a transação única | `architecture`; `developer-scan.md` |
| Anonimização na fatia | A tabela nova já nasce dentro do alcance da exclusão, para `main` nunca guardar dado pessoal que a exclusão não alcança | `team.md` (lógica de dados pessoais) |
| Pasta do spec novo | Sem `zz-`, porque ele cria a própria conta | `project.md`, 2026-11-22 |
| Tabela própria e colunas que aceitam vazio | Durante a troca das tarefas, a API antiga ainda cria contas e convites | `team.md` (Deployment); `MigrationsBackwardCompatIT` |
| Carga do `real` | A trava e o bloqueio alcançam rotas e bots do REAL, o que aciona a regra já afirmada | `project.md`, 2026-12-01 |
| Dado pessoal fora do endereço | Caminhos e parâmetros aparecem em logs do balanceador e da API | `architecture` |
| Pranchetas antes do código | O canvas não tem nenhuma das telas novas | `code-quality-assessment` |

## Decisões da entrevista

As oito perguntas estão com a opção A, a recomendada. O fundador não respondeu uma a uma: as respostas aplicam a instrução permanente dele, de 2026-12-14, de seguir sempre a opção recomendada. Ele confirma ou muda cada uma na aprovação desta etapa.

| Pergunta | Opção | Decisão |
|---|---|---|
| Q1. Fatia fina | A | A entrada de uma pessoa nova, do convite ao banco, é construída e aprovada antes do resto. |
| Q2. Testes de hoje | A | A conta de teste nasce com um cadastro inventado, os testes por convite preenchem o formulário, e um spec novo cria a própria conta. |
| Q3. Testes antes do código | A | Só as regras que protegem a pessoa; o resto tem o teste logo depois do código. |
| Q4. Visual das telas novas | A | Pranchetas aprovadas antes do código e um run só do `captures`, no fim do intent. |
| Q5. Chaves do CPF | A | Duas chaves no Secrets Manager, só para a API, fora da troca de 90 dias até haver um plano ensaiado. |
| Q6. Ordem de publicação | A | Código com o cadastro desligado; depois a v6, aprovada pelo advogado; depois o cadastro ligado, numa implantação separada. |
| Q7. Carga | A | `u3`, `charts` e `real` verdes no mesmo SHA, atualizados com o cadastro, antes da próxima publicação da API. |
| Q8. Regras permanentes | A | As seis regras do fluxo, mais a que proíbe dados de pessoas reais (`discovered-rules.md`). |

## Decisões de produto que ficam para os requisitos

- CPF de quem mora fora do Brasil ou não tem CPF.
- O texto e o código da recusa quando o CPF já tem conta, porque a resposta confirma que alguém usa o produto.
- Os convites já emitidos sem e-mail: valem sem a conferência ou são revogados.
- Por quanto tempo o e-mail do convite é guardado. A política v5 promete apagar o pedido quando ele vira convite.
- A ordem entre o novo aceite e o cadastro para quem já tem conta.
- O que o bloqueio impede, além de manter o saque.
- Se a pessoa pode corrigir o próprio cadastro depois.

"Uma conta por CPF" e "só maiores de 18 anos" foram declaradas pelo fundador, mas são regras do produto. Elas entram como requisitos, não em `discovered-rules.md`.

## Incertezas que continuam

- A regra de 2026-12-17 de `project.md` manda fechar cada parte de uma troca de visual com o run das capturas. A Q4 leva o run para o fim só neste intent, e isso depende da confirmação do fundador na aprovação da etapa.
- O prazo do advogado para a v6 é desconhecido.
- O tempo da cifra e da conferência a cada requisição não foi medido; o desenho e os runs de carga respondem.
- A contagem de 131 casos do `verify.sh` vem do registro do intent `261221-site-comercial`; ela será medida de novo no commit de partida.
- Como o catálogo de retenção aceita uma linha nova antes de a v6 existir, já que a v5 não pode mudar. O desenho escolhe entre a lista `PendingRetention`, que existe e está vazia, e entregar a v6 em preparação junto com a tabela.
- As configurações do repositório no GitHub (proteção de branch, Environments) não foram conferidas agora; o registro do intent anterior diz que não há nenhum Environment.
