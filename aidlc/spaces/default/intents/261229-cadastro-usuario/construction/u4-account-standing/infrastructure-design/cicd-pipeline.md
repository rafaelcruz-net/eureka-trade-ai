# CI e entrega: U4 `u4-account-standing`

Fontes: `security-design.md`, `performance-design.md` PD-8, `scalability-design.md` ED-3, `reliability-design.md` RD-4 e RD-5, `observability-design.md` OD-4, `logical-components.md`, `components.md`, `functional-spec.md` F10, `contract-summary.md` C2 e C4 e `infrastructure-design-questions.md`.

O `.github/` e o `verify.sh` não mudam, e não há texto pronto para aplicar [Q2].

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `backend` | teste, cobertura, formatação, composição ou regra de alerta falha |
| `frontend` | tipos, lint, Jest, o build do convidado ou os testes de `scripts/load` falham |
| `contract` | o contrato gerado diverge |
| `smoke` e `e2e` | algum spec de hoje falha com a trava ligada: todas as contas de teste precisam ter cadastro |
| `security` | segredo, ou achado alto ou crítico |

## O que roda à mão antes do commit

- `promtool test rules` do arquivo de alertas.
- Os testes `node:test` de `scripts/load`, com o cadastro nas contas do `charts` (PD-8).
- `terraform fmt`, `validate` e `test`, e o Checkov, em contêiner e sem conta da AWS.

## Fechamento da Unit

1. Código e testes locais prontos.
2. O responsável pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros.
4. O responsável aprova o ponto de controle.

## Publicação e volta

Nada é publicado nesta parte. O cadastro só pode ser ligado com a U5 no ar, porque sem as telas dela quem já tem conta ficaria preso. A ordem da primeira publicação é a do runbook: `terraform apply` com o agendador em 27, depois a imagem nova com o cadastro desligado. Antes dela, os runs `u3`, `charts` e `real` do `load-test` precisam estar verdes no mesmo commit; eles ficam para o commit final do intent.

A migração `0041` roda antes da imagem e serve às duas versões. Para voltar:

1. desligar o cadastro, na API e no worker juntos;
2. só se não bastar, voltar a imagem, sem mexer no banco. As listas de recusas e de ordens REAL, o painel ao vivo e a visão do admin podem falhar para quem tiver uma linha com o motivo novo; saque, vendas e ciclos seguem.

O runbook `cadastro-publicacao.md` ganha esses dois passos, o alarme novo e o que olhar quando ele dispara.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e cinco menores, todos corrigidos: o teste que compara regras e alarmes, um runbook com o agendador antigo, o destino do alerta local, o que conta como falha de leitura, as métricas que já vão para o CloudWatch e os três runs de carga antes de publicar.
