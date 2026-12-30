# Mapa das histórias por parte

## Sources

- `components.md` e `decisions.md` (etapa `domain-design/`), `requirements.md`, `stories.md`, `mockups.md`, `interaction-spec.md` e `team-practices.md` (fatia do intent).
- Respostas: `units-generation-questions.md`, Q1 a Q5.

## Histórias

Os números das telas são os de `mockups.md`.

| Story | Unit | Directory | Telas | Observação | Reached through |
|---|---|---|---|---|---|
| US1.1 | U2 | u2-invite-email | 16 (emitir), 17 | Emissão, lista e fim do e-mail |  |
| US1.2 | U1 | u1-registration-skeleton | 1, 7 | Abertura do convite |  |
| US2.1 | U1 | u1-registration-skeleton | 1, 2, 3 | Formulário e regras |  |
| US2.2 | U1 | u1-registration-skeleton | 3, 18 | E-mail do convite e limite por IP |  |
| US2.3 | U1 | u1-registration-skeleton | 4 | Idade mínima |  |
| US2.4 | U1; U4 | u1-registration-skeleton; u4-account-standing | 5, 18 | U1 cria tudo junto; U4 confere AC2.4.7, a conta antiga que completa depois |  |
| US2.5 | U1 | u1-registration-skeleton | 1, 6 | Proteção do que foi digitado e CPF repetido |  |
| US3.1 | U4; U5 | u4-account-standing; u5-exits-only-screens | 8, 18 | U4 na API; U5 nas telas |  |
| US3.2 | U4; U5 | u4-account-standing; u5-exits-only-screens | 8, 11, 19, 20, 21, 22 | U4 na trava e nas compras; U5 nas telas de saída |  |
| US3.3 | U4; U5 | u4-account-standing; u5-exits-only-screens | 9 | U4 na marca de recusa e nas compras; U5 na tela |  |
| US4.1 | U6 | u6-registration-care | 12 | Meu cadastro |  |
| US4.2 | U6 | u6-registration-care | 13, 18 | Mudar nome, e-mail e país |  |
| US5.1 | U6; U7 | u6-registration-care; u7-account-block | 14, 15 | U6 faz a lista; U7 acrescenta "bloqueada" e as recusas de AC5.1.4 para bloquear |  |
| US5.2 | U6 | u6-registration-care | 14, 15 | Busca |  |
| US5.3 | U6 | u6-registration-care | 16 (corrigir), 18 | Correção com motivo |  |
| US6.1 | U7 | u7-account-block | 16 (bloquear e desbloquear) | Bloqueio e desbloqueio |  |
| US6.2 | U7 | u7-account-block | 10, 11, 19, 20, 21, 22 | Aplica a situação "bloqueada" sobre o que U4 e U5 fizeram |  |
| US6.3 | U7 | u7-account-block | 10 | Tela da conta bloqueada e bots pausados na volta |  |
| US7.1 | U1; U4; U6; U7 | u1-registration-skeleton; u4-account-standing; u6-registration-care; u7-account-block | nenhuma nova | Cada parte apaga o que passa a guardar; U7 confere AC7.1.2 com a conta bloqueada |  |
| US7.2 | U6 | u6-registration-care | a do pedido, que já existe | Cadastro na cópia |  |
| US8.1 | U3 | u3-publication-readiness | 5, 8 (link da política) | Política v6 e prazos | existing: páginas públicas de Termos de uso e de Política de privacidade do app |
| US8.2 | U1; U3; U4; U7 | u1-registration-skeleton; u3-publication-readiness; u4-account-standing; u7-account-block | nenhuma | U1 faz a chave e a subida; U3 a leva à AWS; U4 ao worker; U7 mantém o bloqueio com ela desligada |  |
| US8.3 | U1; U3; U4; U7 | u1-registration-skeleton; u3-publication-readiness; u4-account-standing; u7-account-block | nenhuma | Métricas em cada parte; alarme na U3; testes de hoje com cadastro na U1 |  |

## Telas

| Tela | Unit que a constrói |
|---|---|
| 1 a 7 | U1 |
| 8, 9, 11, 19 a 22 | U5 |
| 10 | U7 |
| 12 a 15 | U6 |
| 16 | U2 emite; U6 corrige; U7 bloqueia e desbloqueia |
| 17 | U2 |
| 18 | U1 na entrada; U5 para quem já tem conta; U6 na Conta e na correção |

## Histórias que atravessam partes

US2.4, US3.1, US3.2, US3.3, US5.1, US7.1, US8.2 e US8.3. A observação de cada linha diz o que cabe a cada parte.

## Ordem dentro de cada parte

| Unit | Ordem |
|---|---|
| U1 | migração, regras e cifra (testes antes); criação da conta; exclusão; contas de teste; telas; spec |
| U2 | emissão e fim do e-mail (testes antes); telas do admin |
| U3 | decisão do R-05; texto e prazos; Terraform e alarme; runbook |
| U4 | situação e recusa (testes antes); trava de rotas; compras e assinatura; canal ao vivo |
| U5 | completar o cadastro e recusa; modo só saídas; spec |
| U6 | regras de mudança e correção (testes antes); cópia e exclusão; lista e busca; telas |
| U7 | bloqueio, compras e desbloqueio (testes antes); telas |

## Cobertura

As 23 histórias têm pelo menos uma parte, as sete partes têm histórias, e as 22 telas têm quem as construa.
