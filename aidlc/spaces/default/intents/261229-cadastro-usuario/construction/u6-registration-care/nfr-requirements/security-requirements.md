# Requisitos de segurança: U6 `u6-registration-care`

Fontes: `requirements.md` NFR1 a NFR6 e NFR9, `functional-spec.md` F1 a F6, `rules.md`, `contract-summary.md` C3, C4, C6, C8, C12 e C13 e `nfr-requirements-questions.md`.

## Dados e ameaças

Esta é a primeira parte que devolve dados do cadastro. O admin vê, de uma vez, nome, e-mail, país, idade, CPF mascarado e carteira inteira de todas as pessoas.

| Ameaça | Resposta |
|---|---|
| Quem não é admin ler a lista ou corrigir | NFR4.1, NFR4.2 |
| Ver ou mudar o cadastro de outra conta | NFR4.3 |
| CPF inteiro numa resposta, tela ou erro | NFR1.1, NFR1.2 |
| Descobrir se um CPF tem conta | NFR1.3, NFR6.1 |
| Dado pessoal em endereço, log, auditoria, métrica ou registro contra repetição | NFR2.1, NFR2.2, NFR2.3 |
| CPF escrito no motivo, que fica legível | NFR2.4 |
| Dado que sobra depois da exclusão | NFR2.5 |
| Um administrador, ou uma sessão de administrador roubada, ler os dados de todos | NFR4.6 |
| Texto digitado por uma pessoa virar código na tela do admin | NFR4.4 |

## CPF e dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | Um CPF novo é cifrado e marcado pela mesma peça da U1 | teste procura o CPF em todas as colunas do banco |
| NFR1.2 | Nenhuma resposta leva o CPF inteiro, a cifra ou a marca | teste lê o corpo de cada rota, inclusive a cópia dos dados |
| NFR1.3 | A mudança recusada por CPF não diz à pessoa que ele existe em outra conta | teste do texto e do código |
| NFR2.1 | A resposta guardada é vazia, e a marca do corpo usa a chave da U1. A busca exige a chave de repetição e não guarda nada | teste lê a tabela depois de cada rota |
| NFR2.2 | Log, auditoria, métrica, erro e endereço não têm valor do cadastro, motivo nem termo buscado, em sucesso, recusa e falha do banco | teste com a saída observada; `SensitiveValueScanner`; `verify.sh` |
| NFR2.3 | O navegador não guarda nada do cadastro nem da busca | Jest e teste no navegador |
| NFR2.4 | Um motivo com CPF válido é recusado, em todos os formatos de BR3.5 | tabela de casos, antes do código |
| NFR2.5 | A exclusão apaga cadastro, cópias e motivos, também quando repetida e com o cadastro desligado | teste antes do código, lendo todas as tabelas |
| NFR3.1 | As respostas novas saem com `no-store` | teste do cabeçalho |

## Quem pode o quê

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | Lista, leitura e correção só para administrador, conferido na rota, no controlador e no módulo de identidade | teste negativo de cada camada: sem sessão, convidado e papel errado direto na interface |
| NFR4.2 | As rotas do convidado ficam fechadas com a conta pendente ou recusada e sem o aceite vigente | teste que percorre o registro de rotas |
| NFR4.3 | Nenhuma rota do convidado recebe o id de uma conta; as do admin usam o tenant da conta achada | teste negativo e teste com dois tenants |
| NFR4.4 | Nome, e-mail e demais textos aparecem como texto, e caracteres invisíveis ficam visíveis no admin | teste com marcação e com caractere invisível no nome |
| NFR4.5 | Conta de administrador, excluída ou inexistente é `404` igual, sem dizer qual é o caso | teste compara as respostas |
| NFR4.6 | Cada lista, busca e cadastro aberto deixa no log quem consultou, quando e quantas linhas; ao abrir um cadastro, também o id interno da conta. Nunca o termo nem um valor | teste da saída |

## Dinheiro e tentativas

| ID | Requisito | Como se confere |
|---|---|---|
| NFR5.1 | Uma mudança ou correção, aceita ou recusada, nunca muda a situação da conta, os bots nem o saque | teste antes e depois de cada resultado |
| NFR6.1 | 5 envios por hora por conta, somados aos de completar o cadastro | teste com relógio injetável; o sexto é `429` com `Retry-After` |
| NFR6.2 | 10 envios por minuto por endereço de rede, somados às rotas do cadastro; ler não conta | teste das rotas juntas |
| NFR6.3 | Corpo de até 4 KiB no convidado e 8 KiB no admin; acima disso, `400` sem ler o resto | teste |

## Acessibilidade e tela pequena

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | Seção da Conta, tela Usuários e diálogo usados só com o teclado, com rótulo visível, erro ligado ao campo e foco no primeiro erro | Jest e teste no navegador |
| NFR9.2 | Nos dois temas e em 360 px, a página não rola para o lado; no admin, só a tabela rola | teste no navegador |
| NFR9.3 | Carregamento, quantidade de resultados, sucesso e erro são anunciados ao leitor de tela | Jest |
| NFR9.4 | Nenhuma violação da política de segurança do app | teste no navegador |

## Conformidade

- **LGPD**: a pessoa vê, corrige e recebe cópia dos próprios dados. O motivo do admin fica enquanto a conta existe, como a v6 diz.
- **Risco aceito**: um administrador pode descobrir se um CPF tem conta, tentando uma correção. Cada tentativa fica na auditoria [Q2].
- **Risco aceito**: o administrador vê os dados de todas as pessoas. Hoje só existe um, o fundador. O CPF nunca aparece inteiro, e o log diz quem consultou.
- **Risco aceito**: o motivo é texto livre. O CPF é barrado, mas um nome não é; a tela pede para não escrever dados pessoais.

## Pontos da revisão

A revisão deu os requisitos como prontos, com um ponto maior e quatro menores, todos corrigidos: registro de quem consulta os dados, o que o alerta de hoje cobre, a chave da cifra com o cadastro desligado, como medir e a repetição de exclusões depois de uma volta.
