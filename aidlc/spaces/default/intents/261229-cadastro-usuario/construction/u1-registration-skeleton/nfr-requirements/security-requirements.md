# Requisitos de segurança: U1 `u1-registration-skeleton`

Fontes: `requirements.md` NFR1 a NFR6, NFR8 e NFR11, `functional-spec.md`, `rules.md`, `contract-summary.md` C1, C8, C11, C12 e C13 e `nfr-requirements-questions.md`.

## Dados e ameaças

Dados pessoais novos: nome, e-mail, país, data de nascimento e CPF. O CPF é o mais sensível. Nenhum dinheiro se move nesta Unit.

| Ameaça | Resposta |
|---|---|
| Vazamento do banco revelar CPFs | NFR1.1 a NFR1.5 |
| Valor no banco trocado ou adulterado | NFR1.2 |
| Descobrir quem tem conta testando CPFs | NFR2.7, NFR6.2 |
| Usar um link de convite repassado | NFR6.4 |
| Pular o formulário e chamar a criação direto | NFR6.5 |
| CPF em log, auditoria, erro ou navegador | NFR2.1 a NFR2.6, NFR3.1 a NFR3.3 |
| Dado que sobra depois da exclusão | NFR2.8 |
| Subir a API sem chave ou antes da política | NFR1.6, NFR1.7 |

## CPF

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | O CPF é cifrado com AES-256-GCM: chave de 32 bytes, valor aleatório de 12 bytes do gerador seguro a cada cifra e marca de autenticação de 128 bits | mesmo CPF cifrado duas vezes dá valores diferentes |
| NFR1.2 | A autenticação inclui a conta e a versão da chave; valor adulterado, de outra conta, de chave errada ou de versão desconhecida falha | um teste para cada caso |
| NFR1.3 | A marca é HMAC-SHA-256 dos 11 dígitos, com chave própria de pelo menos 32 bytes | teste com e sem pontuação; teste de chaves diferentes |
| NFR1.4 | Nenhuma coluna de nenhuma tabela tem o CPF legível, com ou sem pontuação | teste e spec que leem todas as colunas de texto, JSON e binárias |
| NFR1.5 | Só a peça da cifra lê os dígitos; ela devolve apenas o texto mascarado | regra de arquitetura |
| NFR1.6 | A API não sobe com chave ausente, curta, malformada ou repetida, segundo BR5.2; a mensagem diz o nome da variável, nunca o valor | teste de cada caso, com o cadastro ligado e desligado |
| NFR1.7 | Fora do perfil de teste, a API não sobe com o cadastro ligado e política anterior à v6 | teste com a v5 e com uma v6 de teste |
| NFR1.8 | As três chaves chegam só ao processo da API; o worker, o banco, os apps e o repositório não as têm | teste das composições; Gitleaks |

## Dados pessoais fora do cadastro

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | Nenhum log, métrica, auditoria ou erro leva CPF, nome, e-mail ou data de nascimento, em nenhum resultado das duas rotas, inclusive colisão no banco e corpo malformado | teste com valores conhecidos em cada resultado |
| NFR2.2 | O log do banco continua sem valores de parâmetros | busca dos valores de teste nos logs pelo `verify.sh` |
| NFR2.3 | O erro de campo diz o nome do campo e como corrigir, nunca o valor | teste de contrato |
| NFR2.4 | O validador da auditoria segue BR3.5, sem recusar um valor em lamports de 11 dígitos | testes antes do código, com um valor de lamports que tem dígitos de CPF válidos |
| NFR2.5 | O `SensitiveValueScanner` acha CPF com e sem pontuação, e-mail e os valores do cadastro de teste | teste do próprio verificador |
| NFR2.6 | Nenhum registro de repetição nasce nas duas rotas | teste que conta as linhas |
| NFR2.7 | A conferência responde igual para um CPF livre e um já usado, em status, cabeçalhos e corpo, e não consulta cadastros | teste que compara as respostas e conta as consultas |
| NFR2.8 | Depois da exclusão, nenhuma tabela tem nome, e-mail, data de nascimento, CPF ou marca da pessoa, nem texto livre dos pedidos dela; o contato de um pedido por e-mail sai segundo BR5.4 | teste antes do código que lê todas as tabelas; teste da exclusão repetida |
| NFR2.9 | A cópia de segurança do banco guarda o que foi excluído por até 7 dias, como hoje | texto da v6, na U3 |

## Navegador

| ID | Requisito | Como se confere |
|---|---|---|
| NFR3.1 | Nada do formulário em `localStorage`, `sessionStorage`, cookie, cache ou endereço, antes e depois de cada passo | Jest e spec |
| NFR3.2 | A página do convite e as respostas das duas rotas saem com `no-store` | teste do cabeçalho |
| NFR3.3 | Nenhuma mensagem de console leva valor do formulário | teste com o console observado |
| NFR3.4 | A CSP não muda e a tela nova não a viola; nenhum pacote novo de produção | spec; teste da lista fechada |

## Acesso

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | Nenhuma rota desta Unit devolve um cadastro. O tenant e a conta vêm do convite, nunca do corpo | teste do contrato e da criação |
| NFR4.2 | A rota nova está no registro de rotas como pública, com teste negativo, e nas listas fechadas | `RouteRegistryTest`, `U7ContractsTest`, testes de contrato |
| NFR4.3 | A leitura da conta e a exclusão alcançam só a conta pedida | teste com duas contas |
| NFR5.1 | Saque e leitura da carteira do bot respondem como hoje com o cadastro ligado, para conta com e sem cadastro | specs e testes de hoje; teste próprio da API com uma conta sem cadastro |
| NFR6.1 | A conferência aceita 10 chamadas por minuto por IP; a seguinte recebe `429` com `Retry-After`, e o IP segue a regra de proxy confiável de hoje. O padrão é 10; só o perfil de carga e o ambiente de teste o elevam, porque neles todas as pessoas saem da mesma máquina | relógio injetável; cabeçalho forjado; teste que confere o padrão 10 sem configuração |
| NFR6.2 | A criação aceita 5 tentativas por hora por convite que chegam ao CPF; a seguinte é recusada sem consultar o CPF, mesmo depois de tentativas desfeitas | relógio injetável; teste com CPF repetido |
| NFR6.3 | O corpo da conferência tem até 4 KiB, sem leitura além disso, com ou sem o tamanho declarado; só o caminho na forma normal chega à rota | teste com corpo grande, em partes, e com grafias alternativas |
| NFR6.4 | O e-mail do convite é comparado no servidor, nas duas rotas, e nunca aparece em resposta | teste das respostas |
| NFR6.5 | A criação repete todas as conferências; cada recusa mantém o convite aberto e não deixa linha nova além do evento | um teste para cada recusa de F3 |

## Conformidade

- **LGPD**: cada dado tem uma finalidade dita na tela. O CPF é pedido só a quem mora no Brasil. O prazo é a vida da conta. O cadastro fica desligado até a política v6 valer.
- **Risco aceito**: quem obtiver a chave da marca e uma cópia do banco consegue testar todos os CPFs. Por isso a chave fica separada e fora do banco (ADR-002).
- **Risco aceito**: depois de assinar, quem tem um convite descobre se um CPF tem conta, em até 5 tentativas por hora. Só recebe convite quem o fundador escolhe.
- **Risco aceito**: quem tem um link repassado pode tentar adivinhar o e-mail do convite, até 10 vezes por minuto por IP. Um limite por convite deixaria um estranho bloquear a pessoa convidada. Adivinhar o e-mail não mostra nenhum outro dado.
