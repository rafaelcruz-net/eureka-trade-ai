# Requisitos de segurança: U3 `u3-publication-readiness`

Fontes: `functional-spec.md` e `rules.md` da U1 e da U2, `technology-stack.md`, `requirements.md` FR8.4, FR9, FR10 e NFR1, NFR2, NFR8 e NFR10, `contract-summary.md` C11 e C12, `rascunho-politica-v6.md` e `nfr-requirements-questions.md`.

## Dados e ameaças

Esta parte não cria tela, rota nem tabela. Ela prepara o texto legal, os prazos, as chaves e o aviso de falha.

| Ameaça | Resposta |
|---|---|
| O texto prometer o que o sistema não faz, ou calar o que ele faz | NFR2.1, NFR2.2, NFR2.3 |
| A v6 valer antes da aprovação do advogado | NFR2.4, NFR2.5 |
| A chave do CPF chegar a quem não precisa dela | NFR1.1, NFR1.2, NFR1.3 |
| Perder a chave e, com ela, os CPFs | NFR1.4, NFR1.5 |
| Dado pessoal pedido antes da política | NFR8.1, NFR8.2 |
| Um CPF adulterado, ou a chave errada, passar sem ninguém ver | NFR10.1, NFR10.2 |
| Uma volta ou uma restauração trazer dado que já tinha saído | NFR8.3, NFR8.4 |

## Texto e prazos

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | A v6 diz quais dados são pedidos, para quê, com que base legal, por quanto tempo, quem os vê e como corrigir ou excluir | teste escrito antes do texto, com cada trecho na sua seção |
| NFR2.2 | As cinco linhas novas de prazo são iguais no texto e no catálogo, valem só a partir da v6, e a limpeza declarada no código tem o mesmo prazo | teste compara as 28 linhas da v6 com o catálogo, uma a uma; linha que falta ou prazo trocado falha |
| NFR2.3 | A v6 diz que as cópias de segurança guardam o dado apagado por até 30 dias, que é o prazo real delas na AWS | teste compara o texto com `backup.tf` |
| NFR2.4 | A v5 não muda em nenhum byte, e os termos de uso e o aviso de risco da v6 são os da v5 | teste compara os arquivos |
| NFR2.5 | Sem revisão registrada, a v6 é ignorada em qualquer data: não aparece, não pode ser aceita e não deixa ligar o cadastro fora do teste | teste com o catálogo real |
| NFR2.6 | O texto só fala de pessoas em geral e não traz dado de ninguém real | revisão |
| NFR2.7 | Cada trecho da v6 que não estava no rascunho aparece no documento do advogado marcado como novo [Q2] | teste do texto lista os acréscimos; revisão |

O prazo escrito de cada linha é o do rascunho da política:

| Linha | Prazo no texto | Como o sistema cumpre |
|---|---|---|
| Cadastro | Enquanto a conta existir | a exclusão da conta apaga |
| E-mail do convite | Até o convite ser usado, cancelado ou vencer; no vencimento, em até 24 horas | uso, revogação e limpeza de hora em hora |
| Cadastro recusado | Até o cadastro ser aceito ou a conta ser excluída | a U4 apaga nos dois casos |
| Bloqueio da conta e motivo | Até o desbloqueio ou a exclusão da conta | a U7 apaga nos dois casos |
| Motivo de correção e de desbloqueio [Q1] | Enquanto a conta existir | a U6 apaga na exclusão |

No catálogo, todas menos a do e-mail são do tipo "enquanto a conta existir", com o texto próprio de cada uma.

## Chaves

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | As três chaves chegam só ao contêiner da API; o worker, os apps, o TxSigner, as migrações e os preparos de banco não recebem nenhuma | `services_secrets.tftest.hcl` confere a lista de cada contêiner |
| NFR1.2 | Só o papel de execução da API e do worker lê os três segredos; nenhum outro papel ganha acesso | teste do Terraform, com um endereço diferente para cada segredo |
| NFR1.3 | Nenhum valor de chave aparece no repositório, no estado do Terraform nem em variável comum | o teste do Terraform proíbe os três nomes como variável comum, inclusive o que termina em `_CPF_KEY`; um teste confere que nenhum arquivo `.tf` grava valor de segredo; Gitleaks |
| NFR1.4 | Uma exclusão por engano das chaves do CPF pode ser desfeita por 30 dias, e existe uma cópia fora da AWS [Q4] | teste do Terraform; passo do runbook |
| NFR1.5 | As chaves do CPF ficam fora da troca de 90 dias; a chave da marca do corpo pode ser trocada | descrição do segredo e runbook |

O worker e a API usam o mesmo papel de execução, que só o ECS assume para subir a tarefa. O código dos contêineres não o alcança. O que separa os dois é a lista de segredos de cada contêiner, conferida pelo teste.

## Ligar, desligar e voltar

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.1 | O cadastro nasce desligado na AWS e tem o mesmo valor na API e no worker | teste do Terraform |
| NFR8.2 | A ordem de publicação está escrita: segredos com valor, API e apps com o cadastro desligado, v6 em vigor, cadastro ligado sozinho | runbook. A API só recusa subir com chave ausente ou inválida, ou com o cadastro ligado sem a v6; o resto da ordem depende do runbook |
| NFR8.3 | O runbook tem o comando que apaga os e-mails de convites encerrados, para uma volta de mais de 24 horas | teste roda o comando do runbook no banco |
| NFR8.4 | Depois de restaurar uma cópia, as exclusões feitas depois dela são repetidas antes de abrir o acesso. A lista sai do banco antigo ou, se ele não abrir, do log da API, guardado por 90 dias | runbook, com a consulta e o que fazer se faltar algum pedido |
| NFR8.5 | O runbook traz o passo a passo da volta e o aviso de que nenhum commit com o cadastro vai para a mainnet antes dos segredos, nem para publicar o site | revisão; `site-publication.md` aponta para ele |
| NFR8.6 | A mudança de papéis e segredos tem avaliação de risco escrita | desenho de segurança e resumo da Unit |

Desligar o cadastro nunca apaga cadastro nem chave, e o saque continua disponível em toda a volta.

## Aviso de falha

| ID | Requisito | Como se confere |
|---|---|---|
| NFR10.1 | Qualquer falha ao ler um CPF cifrado avisa o fundador em até 20 minutos na AWS. A regra local é igual, mas o ambiente local não tem quem envie o aviso | `promtool test` à mão, com o resultado no resumo da Unit; teste de paridade na CI |
| NFR10.2 | O aviso não traz pessoa, conta nem valor | revisão da métrica, que não tem rótulo |
| NFR10.3 | O fundador vê na AWS quantos cadastros foram concluídos e quantos foram recusados, por motivo. A contagem de contas pendentes, recusadas e bloqueadas já fica autorizada no agente, e aparece quando a U4 e a U7 a publicarem | teste do Terraform |

NFR3 (navegador), NFR4 (separação entre contas), NFR5 (saque), NFR6 (tentativas), NFR7 (desempenho) e NFR9 (acessibilidade) não têm trabalho aqui.

## Conformidade

- **LGPD**: a coleta só começa com a v6 aprovada e em vigor. A base legal de cada dado é uma proposta até a resposta do advogado.
- **Decisão R-05**: o motivo escrito pelo admin ao corrigir ou desbloquear fica enquanto a conta existir e sai na exclusão. A U6 constrói a tabela e a exclusão; a U7 usa as mesmas. Nenhuma limpeza por prazo é necessária.
- **Correção**: os requisitos e a U1 falam em 7 dias de cópia de segurança. O Terraform guarda também uma cópia diária por 30 dias, e a v5 já diz 30. A v6 usa 30.
- **Risco aceito**: depois da exclusão, o dado cifrado fica até 30 dias nas cópias. Elas não servem para consulta.

## Pontos da revisão

A revisão pediu mudanças em dez pontos, cinco deles maiores, e todos foram corrigidos: a chave da cifra que o teste do Terraform não pegava, a conferência das linhas da v6, os prazos do cadastro recusado e do bloqueio, o aviso local que não existe, a origem da lista de exclusões, a prova dos papéis, a avaliação de risco e os avisos do runbook, os acréscimos ao texto, o que a API recusa de fato e a contagem de contas.
