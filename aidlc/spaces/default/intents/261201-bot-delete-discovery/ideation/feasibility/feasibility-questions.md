# Viabilidade e Restrições — Perguntas

O que já está decidido nos arquivos do projeto não é perguntado de novo: stack (Spring Boot, Next.js, PostgreSQL, Maven e pnpm), AWS só na conta `mainnet` com teto de US$ 400 por mês, separação entre REAL e PAPER, ledger append-only, portão de implantação (`ci` e `security` verdes, aprovação do fundador e `load-test` quando a mudança toca o REAL) e a primeira leva de convites só PAPER.

## Q1. [Risco do REAL] Quais tokens a descoberta automática pode escolher para um bot REAL?

Hoje o REAL tem uma lista de **bloqueio** de tokens no admin (`/real/tokens`), e não uma lista de tokens permitidos. O TxSigner confere programas, destinos, saída mínima e teto autorizado, mas não qual token é comprado. Com a descoberta no REAL, um bot com dinheiro real passa a escolher o token sozinho.

A. Qualquer token do scanner que passe no filtro padrão, nos controles de risco e na lista de bloqueio, como no PAPER
B. Os mesmos tokens do PAPER, mas com um filtro padrão mais rígido só para o REAL (por exemplo, liquidez e idade mínimas maiores)
C. Só tokens de uma lista de tokens permitidos para o REAL, mantida pelo administrador (lista nova)
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Operações] Como a descoberta automática no REAL é ligada?

As flags do REAL são variáveis de ambiente versionadas no Terraform, e mudar uma flag é uma implantação separada.

A. Uma flag própria para a descoberta no REAL, desligada por padrão, ligada só depois de um ensaio com a carteira do fundador na mainnet
B. Sem flag própria: a descoberta no REAL vale assim que o REAL estiver ligado
C. Not yet defined
X. Other (please specify)

[Answer]: B

## Q3. [Privacidade] Excluir um bot tem relação com o pedido de exclusão de dados pessoais?

O app já tem o fluxo de dados pessoais (pedido de cópia, anonimização e exclusão da conta).

A. Não: excluir bot só tira o bot da lista; os registros financeiros ficam, e os dados pessoais continuam no fluxo de privacidade que já existe
B. Sim: excluir bot também apaga ou anonimiza dados pessoais ligados ao bot
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Fundador] Existe uma data para os convites que limite este trabalho?

A. Não há data fixa: os convites saem quando isto e as pendências do lançamento estiverem prontos
B. Há uma data fixa (diga qual)
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Descoberta no REAL: qualquer token que passe no filtro padrão, nos controles de risco e na lista de bloqueio, como no PAPER (Q1)
- Ligar a descoberta no REAL: sem flag própria; vale assim que o REAL estiver ligado (Q2)
- Privacidade: excluir bot só tira o bot da lista; dados pessoais seguem no fluxo de privacidade existente (Q3)
- Prazo: sem data fixa; os convites saem quando isto e as pendências do lançamento estiverem prontos (Q4)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
