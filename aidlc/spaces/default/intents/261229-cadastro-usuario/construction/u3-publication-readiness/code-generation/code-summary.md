# Resumo do código: U3 `u3-publication-readiness`

## O que foi construído

O que falta para o cadastro poder ser publicado um dia, sem publicar nada:

- **A política v6**, em preparação. Ela não aparece, não pode ser aceita e não deixa ligar o cadastro.
- **Cinco prazos novos** no catálogo, iguais aos do texto.
- **As três chaves** no Terraform, sem valor, entregues só à API.
- **O liga/desliga** do cadastro na AWS, desligado.
- **Dois passos no preparo do banco**, desligados: apagar e-mails de convites encerrados e refazer exclusões perdidas numa restauração.
- **O aviso** de CPF que não pôde ser lido, com a regra local e o alarme da AWS.
- **O roteiro** `docs/runbooks/cadastro-publicacao.md`.

Commit de partida: `6276b135a3fd519189aa22ee5951fba414c97d98`. Nada foi commitado, publicado nem aplicado.

## O que você precisa fazer

1. **Mandar ao advogado** `inception/delivery-planning/rascunho-politica-v6.md`. Há cinco trechos marcados como novos e uma pergunta nova, a 9. A redação deles é minha.
2. **Decidir o que fazer com a v4 antes de a v6 valer.** Veja "Achados".
3. **Pedir o commit e o push.**

Não há texto para aplicar no `ci.yml` nem no `verify.sh`.

## Arquivos

A lista completa está em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| `privacy` | regras 24 a 28 do catálogo de prazos; o log da exclusão leva o identificador interno da conta |
| `terms/v6/` | termos, resumo dos termos e aviso de risco iguais aos da v5; política, resumo dela e prazos com os trechos novos |
| `infra/postgres/bootstrap/bootstrap.sh` | os dois passos opcionais |
| `infra/terraform` | três segredos, leitura por um papel, variável `registration_enabled`, um alarme e quatro métricas |
| `infra/observability` | regra `RegistrationCpfUnreadable` e quatro casos |
| `docs` | roteiro novo; aviso no `site-publication.md`; receita da v6 no `u1-legal-documents.md` |
| Documentos do cadastro | "7 dias" de cópia de segurança passou a "30 dias" em cinco arquivos |

Sem migração, rota, tela ou pacote novo. A pasta da v5 não mudou em nenhum byte.

## Passos

| Step | Situação |
|---|---|
| 1 | feito: 137 casos em 35 arquivos no `verify.sh` |
| 2 a 5 | feitos, com os testes escritos antes |
| 6 a 8 | feitos, com os testes logo depois |
| 9 | feito; o roteiro não foi ensaiado na AWS |
| 10 | feito: resultados abaixo |

## Testes antes do código

| Step | Falha vista antes | Causa |
|---|---|---|
| 2 | 49 rodados, 7 falhas e 2 erros | as cinco regras e a v6 não existiam; um caso usava um prazo de limpeza que a configuração não aceita, erro meu, corrigido |
| 3 | `TermsV6ContentTest`: 9 rodados, 8 falhas | a v6 não existia; só passou a conferência da v5 |
| 4 | nenhuma: a regra que ignora um texto sem revisão já existia | provado ao contrário: com a v6 marcada e revisada por uma rodada, os 7 testes falharam; desfeito em seguida |
| 5 | 11 rodados, 9 falhas | os passos do preparo e o identificador no log não existiam; um caso também esperava que o preparo não escrevesse nada, erro meu, corrigido |

Nos Steps 6 a 8, uma chave dada de propósito ao worker fez dois testes do Terraform falharem, como deviam. A mudança ficou só na cópia temporária.

## Testes ajustados

Nenhum caso foi apagado.

| Teste | Ajuste |
|---|---|
| `RetentionCatalogTest` | de 23 para 28 regras; a v5 continua comparada com as 23 dela |
| `RetentionConformanceTest`, `TermsV3ContentTest` | a lista de versões ganha a v6 |
| `AnonymizationObservabilityIT` | confere o identificador da conta e o formato inteiro da linha |
| `WaitlistAlarmParityTest` | de cinco para seis pares; aceita a métrica e o roteiro do cadastro, e janela em minutos |
| `offline_plan.tftest.hcl` | de 13 para 16 segredos |
| `services_secrets.tftest.hcl` | a lista da API ganha as três chaves; a proibição de variável comum alcança `_CPF_KEY` e mais três tarefas avulsas |

## Resultados

| Suíte | Resultado |
|---|---|
| API, `mvnw verify` | verde: 3.450 testes de unidade e 2.321 de integração; 92,96% das linhas; formatação e piso de 80% conferidos |
| `promtool check` e `test` | todas as regras válidas; 6 no arquivo do cadastro; os quatro arquivos de teste passam |
| Terraform `fmt`, `validate` e `test` | verdes; 57 testes |
| Checkov | 581 passam, 0 falham, 96 ignorados (na U2: 580, 0 e 90) |
| Termos proibidos do app, Jest | 13 testes verdes |
| Casos do `verify.sh` | 137 em 35 arquivos, igual ao commit de partida |

Os 6 ignorados a mais são dos três segredos: chave de cifra própria e troca automática, com a mesma justificativa dos outros.

A primeira rodada completa da API falhou em 1 de 3.450 testes: `RealOpsAlarmParityTest` lê uma linha exata de `app-metrics.tf`, que eu tinha mudado. A métrica nova foi para uma linha própria, e o teste ficou como estava.

## Achados

- **A v4 volta quando a v6 for marcada.** Ela tem revisão registrada e data de 2027-01-01, e hoje só a marca da v5 a deixa de fora. Com a marca na v6, a v4 aparece no histórico, embora ninguém a tenha usado. Se a v6 for marcada antes da própria data, vale a v4, e não a v5. Mudar a regra de ativação está fora deste plano; um teste mostra o comportamento, e a receita da v6 o traz como condição.
- **Uma exclusão feita pela imagem antiga não pode ser repetida pela tela.** O desenho manda repeti-la quando a versão nova volta, mas o admin esconde o botão quando a conta já está anonimizada. A API aceita a repetição; a tela não a oferece. O roteiro manda não concluir exclusões durante uma volta. Uma tela para isso é trabalho novo.
- **Conta de menor de idade.** A política diz que ela "é encerrada", e o cadastro recusado ainda deixa vender e sacar. Virou a pergunta 9 ao advogado.

## Avaliação de risco

| Mudança | Risco | Controle |
|---|---|---|
| O papel `api-worker` lê três segredos a mais | quem puder trocar a definição da tarefa pode levá-los a outro contêiner | o mesmo dos segredos de hoje: só o deploy aprovado por você registra a tarefa; um teste confere que nenhum outro papel os lê |
| As chaves ficam no ambiente da API | quem ler a memória do processo lê a chave | sem acesso remoto ao contêiner; a página de gestão não mostra variáveis |
| Perder ou trocar uma chave do CPF | CPFs ilegíveis ou contas repetidas | 30 dias para desfazer, cópia conferida fora da AWS, nenhuma troca sem plano |
| O preparo do banco cria pedidos e apaga e-mails | uso com a lista errada | desligado; só você o roda, com MFA; usa o login da aplicação; um identificador errado não grava nada; excluir ainda pede a confirmação no admin |
| O log leva o identificador da conta | ligar uma linha a uma pessoa | é interno, não aparece em tela e sai em 90 dias |

Volta: `registration_enabled = false`. Os segredos só saem da tarefa depois de a API voltar a uma versão sem o cadastro, e nunca são apagados.

## Não provado

- **Nada rodou na AWS.** Os comandos do roteiro que usam `aws` não foram executados; esta máquina nem tem o programa. Testei à parte o script do banco, a consulta da lista de exclusões e as transformações com `jq`.
- **O texto da v6** espera o advogado.
- **A restauração** precisa do ensaio previsto no plano de incidentes.
- **`smoke` e `e2e`** só a CI roda.

## Decisões de implementação

- O preparo do banco confere os valores das duas variáveis antes de se conectar. Um valor errado para tudo, e a mensagem diz a posição, nunca o texto.
- O pedido refeito nasce como um pedido feito na Conta, já em andamento, com prazo de 15 dias.
- Conta de administrador é recusada, como na exclusão normal.
- Restauração: o roteiro refaz os pedidos antes de subir a API e manda concluí-los logo depois. O app fica no ar, para ninguém perder a tela de saque.

## Desvios do plano

Nenhum no comportamento. Parte das edições foi feita por scripts curtos no terminal, e não pela ferramenta de edição, como o pedido queria; o resultado foi conferido no `git diff`. `offline_plan.tftest.hcl` e `waitlist_api.tftest.hcl` não estavam citados pelo nome e mudaram por causa dos segredos e do alarme novos.

## Depois da revisão

O detector de segredos barrou três chaves de teste em Base64 no `TermsV6ActivationTest`. O teste passou a montá-las a partir de um texto legível; os 7 casos continuam verdes e o detector não mudou.

A CI do commit `a8393ee` ficou vermelha em 1 dos 2.321 testes de integração, em `BootstrapMaintenanceIT`. A correção R-04 mudou a consulta do roteiro, e esse teste, que a lê, não foi rodado de novo antes do push. A consulta estava certa. O cenário passou a ter contas anteriores à cópia e ganhou uma criada depois dela, que não pode aparecer na lista. Rodaram de novo os 113 testes que leem documentos, textos e infraestrutura, todos verdes.

## Pontos da revisão

A revisão deu o código como pronto. Ela trouxe dois pontos importantes e cinco menores, todos nos documentos e todos corrigidos; nenhum arquivo de código mudou.

| Ponto | Correção |
|---|---|
| R-01, importante | a U5 entrou nas condições para pôr a v6 em vigor e para ligar o cadastro |
| R-02, importante | na restauração o app fica no ar, porque o saque é sempre garantido; as exclusões são refeitas logo que a API sobe |
| R-03 | o roteiro manda concluir toda exclusão aberta da lista e conferir no fim |
| R-04 | a lista deixa de fora contas criadas depois da cópia |
| R-05 | `terraform apply` depois de trocar a imagem do preparo; reler o log antes de concluir |
| R-06 | a resposta do advogado sobre contas de menores virou condição |
| R-07 | o banco antigo e as cópias finais dele são apagados em até 30 dias |
