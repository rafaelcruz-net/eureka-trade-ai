# Requisitos de segurança: U5 `u5-exits-only-screens`

Fontes: `requirements.md` NFR2 a NFR6, NFR8 e NFR9, `functional-spec.md`, `frontend-components.md`, `contract-summary.md` C2 e C4, `technology-stack.md` e `nfr-requirements-questions.md`.

## Dados e ameaças

O nome, o e-mail, o país, a data de nascimento e o CPF passam pela memória da página, do toque no campo até o envio. As telas de saída mostram saldo, posições e ordens da própria pessoa. A autorização é toda da API; esconder uma tela não protege nada, só evita um erro.

| Ameaça | Resposta |
|---|---|
| Dado do cadastro sobrar no navegador | NFR3.1, NFR3.2, NFR3.3 |
| Dado do cadastro ir para log, erro ou endereço | NFR2.1 |
| Uma tela descobrir ou dizer que o CPF existe em outra conta | NFR4.1 |
| Dados de uma conta aparecerem para outra no mesmo navegador | NFR4.2 |
| A tela prender o dinheiro de alguém | NFR5.1 a NFR5.6 |
| Reenvio automático gastar as tentativas da pessoa | NFR6.1 |
| Script ou estilo de fora | NFR9.6 |

## Dados pessoais

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | Nenhum valor do cadastro vai para o console, o endereço da página ou um texto de erro | teste da tela; o texto pronto do `verify.sh` gera a pessoa inventada do spec novo e a inclui na busca dos logs |
| NFR3.1 | Nada do formulário em `localStorage`, `sessionStorage`, cookie ou cache | teste da tela e spec de ponta a ponta |
| NFR3.2 | Sucesso, recusa, saída da página e fim da sessão apagam o digitado da memória da tela | teste de cada caso |
| NFR3.3 | `/cadastro` sai com `no-store` | teste do `middleware` |

## Quem vê o quê

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | A tela 9 tem só dois textos: o da idade e o neutro | teste dos dois motivos e de um motivo desconhecido, que usa o neutro |
| NFR4.2 | Sair ou perder a sessão esquece a situação, a carteira e a venda encontrada | teste com duas contas seguidas |
| NFR4.3 | Nenhuma tela do modo só saídas chama rota fechada | teste compara as chamadas de cada tela com a lista liberada da API |
| NFR4.4 | Toda página do app diz o que faz no modo só saídas | teste percorre as páginas do app |

## Dinheiro sempre disponível

| ID | Requisito | Como se confere |
|---|---|---|
| NFR5.1 | De qualquer tela do modo só saídas, o saque está a no máximo dois toques | teste do menu e da lista |
| NFR5.2 | O saque abre e funciona com o REAL desligado, com o kill switch, sem liberação e com a situação pendente, recusada, bloqueada, sem resposta e com o aceite pendente | teste de cada situação, com a API simulada; a parte da API já está provada na U4 |
| NFR5.3 | Falha ao ler a carteira, as posições ou as ordens nunca aparece como "não há" | teste de cada falha |
| NFR5.4 | Uma compra à espera nunca esconde uma venda para assinar | teste com compras mais novas que a venda |
| NFR5.5 | Nenhuma sequência de respostas deixa a pessoa indo e voltando entre telas | teste antes do código, com cada par de situação e recusa |
| NFR5.6 | Encerrar o bot, encerrar posições de um bot REAL parado, vender tudo e sacar, assinar uma venda e cancelar uma saída automática funcionam nas telas novas | teste de cada ação, com sucesso e com recusa da API; o spec cobre encerrar o bot e sacar |

## Tentativas

| ID | Requisito | Como se confere |
|---|---|---|
| NFR6.1 | O envio do cadastro não se repete sozinho, e dois toques fazem um envio só | teste conta as chamadas |
| NFR6.2 | Com `429`, a tela mostra os segundos e mantém o digitado | teste com e sem o tempo na resposta |

## Atualização segura

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.1 | Com o cadastro desligado, ou com uma API que ainda não conhece a situação, o app funciona como hoje | teste com `ACTIVE` e com `404` |

## Teclado, leitura e tela pequena

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | Todo o caminho de `/cadastro` e das telas de saída funciona só com o teclado | testes das telas; spec para o formulário e o saque |
| NFR9.2 | Rótulo visível, erro ligado ao campo e foco no primeiro erro | teste do formulário |
| NFR9.3 | Trocar da tela 8 para a 9 leva o foco ao título, e os avisos são anunciados | teste das telas |
| NFR9.4 | Contraste de 4,5:1 nos dois temas, só com as cores do tema | teste de contraste de hoje |
| NFR9.5 | Em 360 px nenhuma das telas novas rola para o lado | spec em `/cadastro` e nas telas de saída |
| NFR9.6 | Nenhuma violação da CSP de hoje, que não muda | spec |

## Pontos da revisão

A revisão deu os requisitos como prontos, com quatro pontos menores, todos corrigidos: as ações de saída ganharam o NFR5.6 e o saque, os casos do REAL parado (NFR5.2); a leitura da situação e a procura de vendas ganharam tempo limite e não se repetem sozinhas (NFR7.2, NFR7.4); a busca nos logs inclui a pessoa do spec novo (NFR2.1); e o isolamento do spec é provado de outro jeito (NFR11.5).
