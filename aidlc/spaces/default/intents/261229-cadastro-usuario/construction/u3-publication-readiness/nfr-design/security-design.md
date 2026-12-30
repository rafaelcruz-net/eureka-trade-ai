# Desenho de segurança: U3 `u3-publication-readiness`

Fontes: `security-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` e `rules.md` da U1 e da U2, `contract-summary.md` C11 e C12, `rascunho-politica-v6.md` e `nfr-design-questions.md`.

Esta parte não tem `performance-requirements.md`, `scalability-requirements.md`, `reliability-requirements.md` nem `observability-requirements.md`: ela não cria serviço. O que há de volta e de aviso está em `security-requirements.md`.

## SD-1. Política v6 em preparação

- `terms/v6/` nasce como a v5 nasceu: `current=false`, `legacy=false`, uma data distante e sem os campos de revisão. `LegalActivation` a ignora em qualquer data e registra um aviso na subida.
- `terms.txt`, `terms-summary.txt` e `risk-notice.txt` são cópias da v5, byte a byte. `privacy.txt`, `privacy-summary.txt` e `retention.tsv` são os da v5 mais os trechos novos.
- O trecho das cópias de segurança diz 30 dias, e um teste compara esse número com `daily_backup_retention_days` de `backup.tf`.
- Cada trecho do rascunho entra na seção que ele indica. O texto não leva as marcas do documento do advogado.
- Acréscimos ao rascunho [Q2], copiados também para o documento do advogado, marcados como novos:
  - em "Base legal", a base proposta de cada dado, para ele confirmar. Ela vai para uma seção que o rascunho não tinha;
  - em "Dados que tratamos e finalidade", que um cadastro recusado impede compras e mantém as saídas e o saque.
- Pôr em vigor é um commit próprio, depois da resposta: campos de revisão, data, a v5 deixa de ser a atual, a versão que o REAL exige e os testes que `docs/api/u1-legal-documents.md` lista. O documento ganha a receita da v6.

## SD-2. Prazos iguais no texto e no sistema

- `RetentionCatalog` ganha cinco regras, de 24 a 28, todas a partir da v6: cadastro, e-mail do convite, cadastro recusado, bloqueio, e motivo de correção e desbloqueio.
- Quatro são do tipo "enquanto a conta existir", cada uma com o texto de prazo da tabela dos requisitos. O e-mail do convite aponta para a limpeza `invite-email-purge`, de 24 horas depois do vencimento, que a U2 já declara.
- `RetentionConformanceTest` só exige um começo igual de uma versão que não é a atual. Por isso um teste próprio compara as 28 linhas da v6 com o catálogo, uma a uma, como já existe para a v4 (22) e a v5 (23).
- O cadastro recusado, os motivos e o bloqueio só nascem na U4, na U6 e na U7. Cada uma apaga os seus dados na exclusão e testa isso. O runbook e a receita da v6 dizem que ela só entra em vigor com as três entregues, e também a U5, que traz as telas de completar o cadastro, vender e sacar.

## SD-3. Entrega das chaves

- Três segredos: `registration-cpf-key`, `registration-cpf-hmac-key` e `request-digest-hmac-key`. O Terraform cria só o segredo, nunca o valor.
- Entram na lista de segredos do contêiner `api`, sempre [requisitos, Q3]. Nenhum outro contêiner os recebe.
- O papel de execução `api-worker` ganha a leitura dos três. Ele é assumido pelo ECS ao subir a tarefa, nunca pelo código.
- As duas chaves do CPF ficam num recurso à parte, com 30 dias para desfazer uma exclusão. A da marca fica com as demais, em 7 dias e na troca de 90.
- A descrição de cada segredo diz quem usa e se pode ser trocado.
- `services_secrets.tftest.hcl` passa a proibir os três nomes como variável comum, a conferir a lista de todos os contêineres e a dar um endereço próprio a cada segredo, para provar o que cada papel lê. Um teste da API lê os arquivos `.tf` e falha se algum gravar valor de segredo.
- Um segredo sem valor impede a tarefa nova de subir, e o ECS mantém a antiga. A API ainda confere, na subida, tamanho e repetição de chave (U1).

## SD-4. Guarda e perda

- O fundador gera cada chave na própria máquina, grava no segredo e guarda uma cópia das duas do CPF no gerenciador de senhas dele, com a data e a versão. Nenhum comando do runbook escreve a chave na tela nem no histórico.
- Conferir a cópia faz parte da preparação: comparar o resumo SHA-256 do valor guardado com o do segredo.
- Perder a chave da cifra é perder os CPFs, não as contas: a pessoa continua entrando, e o CPF precisa ser informado de novo por um plano próprio.
- Trocar uma chave do CPF exige um plano escrito e ensaiado; o runbook diz isso e não traz atalho.

## SD-5. Ligar e desligar

- A variável `registration_enabled` do Terraform nasce falsa e vira `MEMETRADE_REGISTRATION_ENABLED` no bloco comum da API e do worker, para os dois terem sempre o mesmo valor.
- A API recusa subir com o cadastro ligado sem as chaves ou sem a v6 valendo. O runbook repete a ordem.
- Ligar e desligar são três passos: mudar a variável, `apply` e `deploy.yml` com o SHA que já está em serviço. O `apply` sozinho só registra a tarefa. O runbook confere o resultado pela abertura de um convite e pelo resumo do deploy. Desligar não apaga cadastro, chave nem prazo, e não toca no saque.

## SD-6. Depois de uma volta ou de uma restauração

O banco da AWS não tem acesso direto. Os dois passos abaixo entram no `bootstrap.sh` [Q1], desligados por padrão, e usam o login da aplicação, que a tarefa `db-bootstrap` já recebe. O login mestre não tem direito garantido sobre as tabelas. Cada passo mostra só a contagem.

- **E-mail do convite numa volta de mais de 24 horas**: `BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS=true` apaga o e-mail onde o convite foi usado, revogado ou venceu, com a mesma condição da limpeza da API.
- **Exclusão feita pela API antiga**: a versão antiga não conhece o cadastro. Ao voltar a versão nova, o fundador repete as exclusões do período; a repetição apaga o que sobrou, sem mudar o resto (U1).
- **Restauração**: as exclusões feitas depois da cópia somem do banco restaurado, e às vezes o próprio pedido também. Antes de abrir o acesso:
  1. A lista sai do banco original, que o plano de incidentes manda guardar até o fim da revisão. Se ele não abrir, sai do log da API, guardado por 90 dias. A linha "Account anonymized" passa a levar o identificador interno da conta, que não é dado de contato e não aparece em tela.
  2. `BOOTSTRAP_REOPEN_DELETIONS` recebe esses identificadores e cria, para cada conta que voltou, um pedido de exclusão em andamento. Conta já excluída ou com pedido aberto é pulada, e um identificador desconhecido faz o passo falhar sem gravar nada.
  3. O fundador conclui cada pedido na tela de pedidos do admin, pelo caminho normal. O passo anterior roda também, para os convites.

Os testes rodam o script com o login da aplicação no banco de teste, ligado e desligado. Na AWS, o fundador publica a imagem nova do preparo, atualiza a versão dela no Terraform e confere a contagem: uma imagem antiga ignora a variável e termina com sucesso, sem contagem.

## SD-7. Aviso de falha ao ler um CPF

- Regra local e alarme na AWS com a mesma condição: qualquer aumento da contagem em 15 minutos, severidade alta. Sem dado, não dispara, porque a API parada já tem o seu próprio aviso.
- A métrica não tem rótulo. O aviso diz só que há falha e aponta para o runbook, que manda não trocar a chave, desligar o cadastro se a falha se repetir e conferir a versão da chave.
- O ambiente local não tem quem envie o aviso: lá a regra serve para conferir, com `promtool`, a mesma condição da AWS.
- A regra fica em `waitlist-alerts.yml` e o alarme em `waitlist.tf`, com o nome em `alarm_resource_names`. O teste de paridade desses arquivos passa a aceitar as métricas do cadastro e o runbook novo na descrição, e a contar seis regras.
- As contagens de cadastros concluídos e recusados também vão para o CloudWatch, por caminho e por motivo, sem alarme. `memetrade_accounts`, que a U4 e a U7 publicam, já entra na lista do agente.

## Avaliação de risco da mudança de papel

| Mudança | Risco | Controle |
|---|---|---|
| O papel `api-worker` lê três segredos a mais | quem puder trocar a definição da tarefa pode injetá-los noutro contêiner | é o mesmo risco dos segredos de hoje: só o deploy aprovado pelo fundador registra a tarefa |
| Chave no ambiente da API | quem ler a memória do processo lê a chave | sem acesso remoto ao contêiner; a página de gestão não mostra variáveis |

## Onde cada requisito é atendido

| Requisito | Desenho |
|---|---|
| NFR1.1 | SD-3 |
| NFR1.2 | SD-3 |
| NFR1.3 | SD-3, SD-4 |
| NFR1.4 | SD-3, SD-4 |
| NFR1.5 | SD-3, SD-4 |
| NFR2.1 | SD-1 |
| NFR2.2 | SD-2 |
| NFR2.3 | SD-1 |
| NFR2.4 | SD-1 |
| NFR2.5 | SD-1, SD-5 |
| NFR2.6 | SD-1 |
| NFR2.7 | SD-1 |
| NFR8.1 | SD-5 |
| NFR8.2 | SD-5 |
| NFR8.3 | SD-6 |
| NFR8.4 | SD-6 |
| NFR8.5 | SD-3, SD-5 e o runbook |
| NFR8.6 | Avaliação de risco da mudança de papel |
| NFR10.1 | SD-7 |
| NFR10.2 | SD-7 |
| NFR10.3 | SD-7 |
| NFR11.1 | ordem do plano de código |
| NFR11.2 | JaCoCo de hoje |
| NFR11.3 | SD-3, SD-5 e SD-7, conferidos à mão |
| NFR11.4 | nenhum spec muda |
| NFR11.5 | lista de testes do plano de código |

## Pontos da revisão

A revisão pediu mudanças em sete pontos, três deles maiores, e todos foram corrigidos: ligar e desligar pedem também o `deploy.yml`, a exclusão perdida numa restauração passa a poder ser refeita, os passos do banco usam o login da aplicação, a publicação da imagem do preparo, o teste de paridade dos alarmes, o teste do prazo das cópias e as Units que precisam estar prontas antes da v6.
