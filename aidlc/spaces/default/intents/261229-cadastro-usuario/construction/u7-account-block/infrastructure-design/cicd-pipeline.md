# CI e entrega: U7 `u7-account-block`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md` RD-4 e RD-5, `observability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md`, `contract-summary.md` C6 e C9 e `infrastructure-design-questions.md`.

O `.github/` não muda. O `verify.sh` ganha poucas linhas, que são do fundador; esta parte entrega o texto pronto [Q1].

## Texto pronto para o `verify.sh`

- A pasta `e2e/registration-block`, na lista de specs. O Playwright agrupa os specs pelas opções de gravação: este usa as mesmas de `registration-care`, sem gravar nada, e roda no grupo dele, logo antes.
- O spec cria a própria conta direto no banco de teste, com um bot PAPER, e entra por carteira. **Não ativa carteira do bot**, porque esse grupo roda antes dos specs do REAL. Não usa convite nem a conta do smoke. O saque de uma conta bloqueada é provado nos testes da API.
- São dois logins, um em cada app, com as ajudas de espera que já existem. No fim, o spec espera a janela do limite ficar livre para o seguinte, como `registration-care` faz.
- `SMOKE_BLOCK_REASON`, um marcador nos motivos do bloqueio e do desbloqueio, passado ao Playwright e incluído na busca que lê os logs dos serviços e do PostgreSQL. O spec não precisa de CPF novo.

As linhas entram no mesmo commit do código.

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `backend` | teste, cobertura, formatação ou fronteira falha |
| `frontend` | tipos, lint, Jest ou o build do convidado falham; o código do admin não pode entrar nele |
| `admin` | tipos, lint, Jest ou `check:api` falham |
| `contract` | o contrato gerado diverge |
| `smoke` e `e2e` | algum spec falha, de hoje ou da pasta nova |
| `security` | segredo, ou achado alto ou crítico |

## O que roda à mão antes do commit

- Os testes de lista fechada: rotas, contratos, retenção, migrações, termos proibidos, paridade entre os apps e fronteiras.
- A suíte da API em duas ordens, porque agora toda compra e toda rota fechada leem a conta no banco também com o cadastro desligado.
- `playwright test --list` sobre as pastas do `verify.sh`, para contar os casos contra a referência do intent.

## O que roda no fim do intent

Os cenários de carga `u3`, `charts` e `real`, no SHA final, disparados pelo responsável. O `charts` e o `real` confirmam que a leitura a mais não deixou o produto lento (NFR7.6).

## Fechamento da Unit

1. Código e testes locais prontos.
2. O responsável acrescenta as linhas do `verify.sh`, ou pede que sejam aplicadas, e pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros.
4. O responsável aprova o ponto de controle.

## Publicação e volta

Nada é publicado nesta parte. A migração `0043` roda antes da imagem e serve às duas versões. API e worker sobem juntos, e ninguém é bloqueado durante a troca. Para voltar:

1. desligar o cadastro não tira o bloqueio e continua sendo o primeiro passo para problema do cadastro;
2. antes de voltar a imagem, listar as contas bloqueadas com a consulta que o runbook ganha, que só lê e devolve o id interno; se for preciso segurar as compras delas, acionar os dois kill switches, o do PAPER e o do REAL. Eles param a compra de todos e mantêm o saque;
3. ao subir de novo a versão nova, os bloqueios voltam a valer; repetir as exclusões que a consulta do runbook apontar (NFR8.10).

A política v6 só entra em vigor com a U6 e esta parte no ar.

## Pontos da revisão

A revisão deu o desenho como pronto, com dois pontos maiores e três menores, todos corrigidos: o grupo em que o spec roda e a carteira do bot, a espera do limite de logins, os trechos do runbook que ficariam errados, a consulta das contas bloqueadas com os dois kill switches e a busca do marcador nos logs do banco.
