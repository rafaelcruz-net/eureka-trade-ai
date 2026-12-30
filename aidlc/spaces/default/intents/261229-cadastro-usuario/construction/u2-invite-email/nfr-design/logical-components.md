# Componentes lógicos: U2 `u2-invite-email`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `functional-spec.md` e `contract-summary.md` C5, C7 e C12.

## Inventário

| Componente | Onde | O que muda | Desenho |
|---|---|---|---|
| Rotas de convite do admin | `identity.web` | e-mail no corpo e nas respostas, marca com chave, `registrationRequired` | SD-1, SD-3, SD-4 |
| `InviteService` | `identity.domain.invite` | regra do e-mail e releitura do convite | SD-1, SD-3 |
| Repositório de convites | `identity.infra` | revogar e limpar | SD-2 |
| `IdentityAdministration` | `identity.api` | `current` e a página com `registrationRequired` | SD-3 |
| Limpeza | `identity.infra` | peça nova, com métricas, propriedades e declaração do prazo | RD-2, OD-1 |
| Rota da lista de espera | `waitlist.web` | `email` na cópia do corpo `Invite` | SD-3 |
| `WaitlistAdministration` | `waitlist.domain` | passa o e-mail e relê na repetição | RD-1, SD-3 |
| Contrato do admin | `openapi-admin.yaml` e tipos do `apps/admin` | campos do C5 e `registrationRequired` | SD-6 |
| Lista de convites | `apps/admin`, `features/invites` | coluna e textos | SD-7 |
| Diálogo de emissão | `apps/admin`, `features/invites` | campo, reenvio igual e link perdido | SD-7, RD-3 |
| Diálogo da lista de espera | `apps/admin`, `features/waitlist` | rótulo e frase | SD-7 |
| Alerta e alarme | `infra/observability` e `infra/terraform` | regra, alarme e métrica | OD-2 |
| Specs e capturas | `apps/web` | casos com o e-mail | ED-2, SD-7 |

## Fronteiras

- `waitlist` fala com `identity` só por `IdentityAdministration`, como hoje, e não sabe se o cadastro está ligado.
- Só o repositório de convites escreve a coluna do e-mail.
- O app do admin não decide a regra: ele lê `registrationRequired` e obedece às recusas.

## O que cai junto

| Falha | Alcance |
|---|---|
| Emissão | só o admin; a entrada de quem já tem convite segue |
| Limpeza | nada para de funcionar; o alerta avisa |
| Alarme | a limpeza segue sem vigia na AWS |

## Onde cada requisito é atendido

| Requisito | Desenho |
|---|---|
| NFR2.1 | SD-2 revogar e usar apagam no mesmo comando |
| NFR2.2 | RD-2 limpeza a cada hora |
| NFR2.3 | SD-2 comparação igual à de Invite.statusAt |
| NFR2.4 | SD-3 objeto guardado sem o campo |
| NFR2.5 | SD-4 RequestDigest |
| NFR2.6 | SD-5 nada em log, erro e auditoria |
| NFR2.7 | SD-1 regra no InviteService |
| NFR3.1 | SD-7 estado do diálogo |
| NFR4.1 | SD-6 papel ADMIN conferido duas vezes |
| NFR4.2 | SD-6 contrato do convidado sem o campo |
| NFR4.3 | SD-6 no-store |
| NFR4.4 | SD-1 EmailAddress |
| NFR4.5 | SD-1 corpo da lista de espera não muda |
| NFR7.1 | PD-1 |
| NFR7.2 | PD-2 |
| NFR7.3 | PD-4 |
| NFR7.4 | ED-1 |
| NFR7.5 | RD-2 lotes de 500 |
| NFR7.6 | ED-4 |
| NFR7.7 | ED-2 |
| NFR8.1 | RD-1 |
| NFR8.2 | RD-1 |
| NFR8.3 | RD-2 linha travada é pulada |
| NFR8.4 | RD-2 |
| NFR8.5 | RD-4 |
| NFR8.6 | RD-5 |
| NFR9.1 | SD-7 e o kit do admin de hoje |
| NFR9.2 | kit do admin de hoje, só cores do tema |
| NFR9.3 | TableScroll de hoje |
| NFR10.1 | OD-1 |
| NFR10.2 | OD-1 |
| NFR10.3 | OD-1 |
| NFR10.4 | OD-3 |
| NFR10.5 | OD-2 |
| NFR11.1 | ordem do plano de código |
| NFR11.2 | JaCoCo e Jest de hoje |
| NFR11.3 | casos nos specs de hoje |
| NFR11.4 | dados de teste em example.test |
| NFR11.5 | lista de testes do plano de código |

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e seis menores, todos corrigidos: a declaração do prazo da limpeza, os casos de `409`, os testes do agendador, o segundo corpo `Invite`, a frase sobre a volta, a ordem da recusa com o cadastro desligado e a conversão das falhas do banco.

## Compartilhado

`EmailAddress`, `RequestDigest` e a chave do cadastro vêm da U1. A declaração do prazo e as métricas são lidas pela U3.
