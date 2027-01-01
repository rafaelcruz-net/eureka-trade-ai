# Requisitos de segurança: U7 `u7-account-block`

Fontes: `requirements.md` NFR1 a NFR6 e NFR9, `functional-spec.md` F1 a F6, `rules.md`, `contract-summary.md` C2, C4, C6, C9, C12 e C13 e `nfr-requirements-questions.md`.

## Dados e ameaças

O bloqueio decide quem opera. O dado novo é o motivo, texto livre que pode falar da pessoa.

| Ameaça | Resposta |
|---|---|
| Quem não é admin bloquear ou desbloquear | NFR4.1 |
| Uma pessoa bloqueada continuar operando por uma sessão aberta ou por uma rota esquecida | NFR4.2, NFR4.3 |
| O admin se trancar para fora, ou um admin trancar outro | NFR4.4 |
| O bloqueio prender o dinheiro de alguém | NFR5.1, NFR5.2, em `reliability-requirements.md` |
| O motivo aparecer para a pessoa, em log ou na auditoria | NFR2.1, NFR2.2 |
| O motivo sobrar depois da exclusão | NFR2.4 |
| Alguém provocar um bloqueio pelo navegador do admin | NFR4.5 |

## Dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | Nenhuma resposta ao convidado leva o motivo, quem bloqueou ou quando; nem a cópia dos dados | teste lê cada resposta com a conta bloqueada |
| NFR2.2 | Log, auditoria, métrica, erro e registro contra repetição não têm o motivo, em sucesso, recusa e falha do banco | teste com a saída observada; `SensitiveValueScanner`; `verify.sh` |
| NFR2.3 | Um motivo com CPF válido é recusado, nos formatos que a U6 já recusa | a mesma tabela de casos |
| NFR2.4 | A exclusão apaga o bloqueio e os motivos, também quando repetida e com o cadastro desligado | teste antes do código, lendo todas as tabelas |
| NFR2.5 | Os textos da v6 sobre o bloqueio são iguais ao que o sistema guarda e apaga | testes de retenção de hoje |
| NFR3.1 | As respostas novas e a página da conta bloqueada saem com `no-store`, e o motivo digitado não fica no navegador do admin | teste do cabeçalho e Jest |

## Quem pode o quê

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | Bloquear e desbloquear só para administrador, conferido na rota, no controlador e no módulo de identidade | teste negativo de cada camada |
| NFR4.2 | Toda rota do convidado fora da lista do FR7.4 é `403 ACCOUNT_BLOCKED`; uma rota nova nasce fechada | teste que percorre o registro de rotas, com o cadastro ligado e desligado |
| NFR4.3 | O bloqueio vale na requisição seguinte, com o mesmo token, e fecha o painel ao vivo | teste com a sessão aberta |
| NFR4.4 | Uma conta de administrador nunca é bloqueada, nem a própria | teste das duas, com a resposta e com a tabela sem linha nova |
| NFR4.5 | As duas rotas exigem o token de acesso e a chave de repetição, como as demais escritas do admin | teste negativo |
| NFR4.6 | O tenant vem da conta achada, nunca do corpo | teste com dois tenants |
| NFR4.7 | Inexistente e excluída são `404` igual | teste compara as respostas |

## Tamanho e tentativas

| ID | Requisito | Como se confere |
|---|---|---|
| NFR6.1 | Corpo de até 8 KiB; acima disso, `400` sem ler o resto | teste |
| NFR6.2 | Uma recusa `ACCOUNT_BLOCKED` não gasta o limite por pessoa nem a chave de repetição | teste |

Não há limite de tentativas para o admin [Q2].

## Acessibilidade e tela pequena

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | Diálogos e página da pessoa usados só com o teclado, com rótulo visível, erro ligado ao campo e foco que volta ao botão | Jest e teste no navegador |
| NFR9.2 | Nos dois temas e em 360 px, a página não rola para o lado; no admin, só a tabela rola | teste no navegador |
| NFR9.3 | Sucesso, erro e mudança de tela são anunciados ao leitor de tela | Jest |
| NFR9.4 | Nenhuma violação da política de segurança do app | teste no navegador |

## Conformidade

- **LGPD**: a v6 já diz que o bloqueio e o motivo são guardados, até quando e por quê.
- **Risco aceito**: o motivo é texto livre. O CPF é barrado, mas um nome não é; a tela pede para não escrever dados pessoais.
- **Risco aceito**: uma pessoa bloqueada pode pedir a exclusão e voltar com um convite novo (FR8.2). O convite depende do admin.
