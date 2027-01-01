# Desenho de segurança: U7 `u7-account-block`

Fontes: `security-requirements.md`, `reliability-requirements.md`, `tech-stack-decisions.md`, `functional-spec.md` F1 a F6, `contract-summary.md` C2, C4, C6, C9, C10, C12 e C13 e `nfr-design-questions.md`.

## SD-1. As duas rotas

- `POST /api/v1/admin/users/{userId}/block` e `/unblock`, em `administration.web`, com o corpo `{reason}` e lista fechada de campos.
- O papel é conferido em três lugares, como na U6: na regra das rotas do admin, em `AdminAccess`, que audita a recusa, e em `AccountBlocks`, antes de qualquer leitura.
- `AdminUsersEntryFilter` passa a atender as duas: limite de 8 KiB e uma linha de log. O `404` de cadastro desligado continua só para ver e corrigir o cadastro.
- As rotas entram no `route-registry.yml` como globais do admin, com o teste negativo, e no `openapi-admin.yaml`.
- O tenant vem da conta achada pelo id, por uma busca própria de `AccountBlocks` que acha também administradores; a da correção só acha convidados. Inexistente e excluída dão a mesma resposta; no desbloqueio, a de administrador também.

## SD-2. Quem faz o quê

| Peça | Módulo | Faz |
|---|---|---|
| `ChangeAccountBlock` | `administration` | guia a transação, confere o motivo, guarda o do desbloqueio e a resposta [Q1] |
| `AccountBlocks` | `identity.api` | confere quem pede, trava a conta, grava ou apaga o bloqueio e grava o evento |
| `AccountBotRelease` | `bots.api` | pausa os bots da conta na transação recebida |

- Cada operação de `AccountBlocks` devolve um resultado fechado: mudou, já estava assim, não existe e, só ao bloquear, conta de administrador. "Mudou" traz o tenant, que a pausa dos bots e o motivo usam.
- A marca do corpo inclui o id da conta. Ela vem de `RequestDigest`, que existe nos dois estados do cadastro, por uma operação de `AccountBlocks`; a da correção continua só com ele ligado.

## SD-3. Situação

- `AccountFacts` ganha `blocked`, e `StandingRule` o confere logo depois do uso e do papel, antes do cadastro. Continua sendo a única cópia da regra.
- **Ligado**: a consulta de hoje ganha uma junção, pela chave, com `account_block`. **Desligado**: uma consulta própria lê só a conta e o bloqueio [Q2]; quem não está bloqueado é ativo. A leitura feita depois da trava exclusiva segue a mesma separação. Uma conta fora de uso não tem situação, nos dois estados.
- A consulta diz só se há bloqueio; nunca traz o motivo.
- A lista de usuários usa o mesmo dado para a linha e para o filtro. O teste da U6, que cruza regra e filtro em todas as combinações, ganha o bloqueio, nos dois estados do cadastro.

## SD-4. Trava de rotas

- `AccountStandingRoutes` ganha o terceiro tipo de acesso [Q3], só para `POST /api/v1/registration`. Nele a trava lê a situação e recusa só a bloqueada. Sem resposta sobre a situação, é `503`, como nas fechadas.
- As demais rotas abertas não perguntam nada. Saque, carteira e saídas não dependem dessa leitura.
- `AccountStandingProblems` ganha `ACCOUNT_BLOCKED`, `403`, sem o motivo. A trava vem antes do limite por pessoa, do corpo e da chave de repetição.
- `RegistrationCompletion` e `RegistrationChange` conferem o bloqueio de novo, com a conta travada. A correção do admin não confere.
- O teste que percorre o registro de rotas roda com a conta bloqueada, com o cadastro ligado e desligado.

## SD-5. Motivo

- O do bloqueio fica em `account_block`; o do desbloqueio, em `admin_action_reason`, pela peça da U6.
- `ActionReasonText` confere os dois, com a mesma regra. O texto padrão dos tipos que levam o motivo não o mostra.
- Nenhuma leitura traz o motivo de volta: não há operação para isso.
- Os comandos novos devolvem a falha do banco só com o código dela. Um teste provoca a falha em cada um e lê a saída.

## SD-6. Exclusão

`RegistrationErasure` passa a apagar também o bloqueio. Ela já roda na transação da exclusão, na repetição e com o cadastro desligado. O teste lê todas as tabelas depois.

## SD-7. Telas

- A página da pessoa entra na lista das páginas privadas, com `no-store`. Ela mostra só a situação, o suporte e as saídas da U5.
- `ACCOUNT_BLOCKED` entra na lista das recusas que fazem o app ler a situação de novo.
- No admin, os dois diálogos usam o kit como está. O motivo digitado some ao fechar e não vai para endereço, armazenamento nem log do navegador.
- Os textos ficam nos catálogos, dentro da varredura de termos proibidos. Os tipos dos apps são gerados do contrato.

## Pontos da revisão

A revisão deu o desenho como pronto, com dois pontos maiores e quatro menores. Foram corrigidos: a assinatura já em andamento, quem responde `LOCK_TIMEOUT`, a busca da conta de administrador, a leitura com o cadastro desligado e a tabela das travas. Os requisitos NFR10 e NFR11 não vão na tabela de rastreio desta etapa, como nas outras partes; quem os atende está em `logical-components.md`.
