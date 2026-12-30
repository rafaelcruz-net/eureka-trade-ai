# CI e entrega: U3 `u3-publication-readiness`

Fontes: `security-design.md`, `components.md`, `functional-spec.md` da U1 e da U2, `contract-summary.md` C11 e `infrastructure-design-questions.md`.

O `.github/` e o `verify.sh` não mudam, e não há texto pronto para aplicar [Q1].

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `backend` | texto da v6, prazo, paridade do alarme, script do banco, cobertura ou regra de alerta falha |
| `smoke` e `e2e` | algum spec de hoje falha; nenhum muda |
| `security` | segredo, ou achado alto ou crítico |

## O que roda à mão antes do commit

- `promtool test rules` do arquivo de alertas.
- `terraform fmt`, `validate` e `test`, e o Checkov, em contêiner e sem conta da AWS.

O resultado fica no resumo da Unit.

## Fechamento da Unit

1. Código, textos e testes locais prontos.
2. O responsável pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros.
4. O responsável aprova o ponto de controle. Se o advogado ainda não respondeu, a parte fecha com a v6 em preparação.

## Publicação

Nada é publicado aqui. O runbook `docs/runbooks/cadastro-publicacao.md` abre com o aviso: nenhum commit com o cadastro vai para a mainnet antes de os três segredos terem valor, nem para publicar o site. A API já exige a chave da marca com o cadastro desligado. `site-publication.md` ganha o mesmo aviso, com o caminho para o runbook novo, antes do primeiro passo de implantação.

A ordem:

1. `terraform apply` só dos três segredos (`-target`), vazios. Nenhuma tarefa muda.
2. Gravar os valores, sem mostrá-los na tela nem no histórico, e guardar a cópia das duas chaves do CPF. Conferir a cópia pelo resumo SHA-256.
3. `terraform apply` completo, com o cadastro desligado. Ele só registra a tarefa nova; a que está no ar continua.
4. O passo do fundador com MFA: imagem do TxSigner e imagem do preparo do banco, com `db_bootstrap_image_tag` atualizado.
5. `deploy.yml` com a migração, a API e os apps. Só aqui as tarefas passam a receber as chaves.
6. A v6 em vigor, num commit próprio, com a U4, a U5, a U6 e a U7 prontas e depois da resposta do advogado, com outro `deploy.yml`.
7. `registration_enabled = true`, `apply` e `deploy.yml` com o SHA que já está em serviço.

Os passos 1 e 2 vêm antes do 3 porque o `deploy.yml`, inclusive numa volta, parte da tarefa registrada por último, e uma tarefa que pede um segredo vazio não sobe. Se a mainnet ainda não existir, estes segredos entram na lista do primeiro `apply`.

## Volta

1. `registration_enabled = false`, `apply` e `deploy.yml` com o SHA em serviço. Ninguém mais preenche nem é barrado, e os dados ficam.
2. Só se não bastar, a imagem anterior. Banco e chaves ficam. Se a v6 já valia, uma imagem sem ela volta a pedir o aceite da versão anterior; o saque não depende disso.
3. Volta de mais de 24 horas: o fundador, com MFA, roda o preparo do banco com o passo dos e-mails de convites e confere a contagem.
4. Ao voltar a versão nova: repetir as exclusões do período.

## Restauração de uma cópia

Antes de abrir o acesso: levantar as exclusões feitas depois da cópia, no banco original ou no log; rodar o preparo do banco com `BOOTSTRAP_REOPEN_DELETIONS` e com o passo dos convites; concluir cada pedido no admin; só então abrir.

O saque continua disponível em todos os passos.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e quatro menores, todos corrigidos: o aviso no runbook do site, os segredos com valor antes da tarefa que os pede, o passo do fundador com MFA e a restauração na ordem, as chaves na lista que o fundador preenche e a exceção à troca de 90 dias.
