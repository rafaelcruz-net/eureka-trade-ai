# CI e entrega: U2 `u2-invite-email`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md` ED-2, `reliability-design.md` RD-4, `observability-design.md` OD-2, `logical-components.md`, `components.md`, `functional-spec.md`, `contract-summary.md` C5 e `infrastructure-design-questions.md`.

O `.github/` e o `verify.sh` não mudam, e não há texto pronto para aplicar [Q2].

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `backend` | teste, cobertura, formatação, composição ou regra de alerta falha |
| `admin` | teste, cobertura, tipos, lint ou `check:api` do `apps/admin` falha |
| `frontend` | tipos ou lint dos specs do `apps/web` falham |
| `contract` | o contrato gerado diverge |
| `smoke` e `e2e` | `u8-admin-feedback`, `site-waitlist` ou `u4-admin-width` falha com o cadastro ligado |
| `security` | segredo, ou achado alto ou crítico |

## O que roda à mão antes do commit

- `promtool test rules` do arquivo de alertas.
- `terraform fmt`, `validate` e `test`, e o Checkov, em contêiner e sem conta da AWS.

O resultado fica no resumo da Unit.

## Fechamento da Unit

1. Código e testes locais prontos.
2. O responsável pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros.
4. O responsável aprova o ponto de controle.

## Publicação e volta

Nada é publicado nesta parte. A versão dela só pode ir para a mainnet depois dos segredos da U3, nesta ordem:

1. `terraform apply`, com o agendador em 26 e o alarme novo. A imagem que está no ar aceita 26.
2. `deploy.yml` com a imagem nova. Na ordem inversa, a API não sobe.

O alarme nasce disparado, porque a imagem no ar ainda não faz a limpeza. A janela desse primeiro deploy pode terminar vermelha só por ele; não é defeito, e o run se repete quando o alarme voltar a OK, cerca de 1 hora depois.

A volta é da imagem, sem mexer no banco (RD-4). Enquanto a imagem anterior estiver no ar, a regra local e o alarme ficam disparados, como esperado. O runbook `site-publication.md` ganha os três casos, na tabela de alarmes e na de "Alarme e implantação do app", com a contagem de alarmes corrigida.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e três menores, todos corrigidos: a ordem da primeira implantação, os alertas durante a volta, os arquivos que ainda diziam 25 e o tempo até o alarme voltar a OK.
