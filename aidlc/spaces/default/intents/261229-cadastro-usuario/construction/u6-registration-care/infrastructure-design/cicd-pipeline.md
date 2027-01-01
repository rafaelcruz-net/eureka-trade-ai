# CI e entrega: U6 `u6-registration-care`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md` RD-4 e RD-5, `observability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md`, `contract-summary.md` C3 e C6 e `infrastructure-design-questions.md`.

O `.github/` não muda. O `verify.sh` ganha poucas linhas, que são do fundador; esta parte entrega o texto pronto [Q1].

## Texto pronto para o `verify.sh`

- A pasta `e2e/registration-care`, na lista de specs. O Playwright segue a ordem dos caminhos, e não a da lista: ela roda logo antes de `registration-pending`. O spec cria as próprias contas direto no banco de teste, como `registration-pending`, e entra por carteira. Não usa convite nem a conta do smoke, e espera o limite de logins com a ajuda que já existe.
- Um CPF de teste próprio, gerado como os dois de hoje, e a busca nos logs por ele, pelo e-mail mudado, por um marcador no motivo e por um marcador no termo buscado.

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
- `playwright test --list` sobre as pastas do `verify.sh`, para contar os casos contra a referência do intent.

## O que roda no fim do intent

Os cenários de carga `u3`, `charts` e `real`, no SHA final, disparados pelo responsável. O `charts` e o `real` confirmam que o resto do produto não ficou mais lento (NFR7.6).

## Fechamento da Unit

1. Código e testes locais prontos.
2. O responsável acrescenta as linhas do `verify.sh`, ou pede que ela seja aplicada, e pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros.
4. O responsável aprova o ponto de controle.

## Publicação e volta

Nada é publicado nesta parte. A migração `0042` roda antes da imagem e serve às duas versões. Para voltar:

1. desligar o cadastro, na API e no worker juntos; a tela Usuários continua, sem os dados;
2. só se não bastar, voltar a imagem, sem mexer no banco;
3. ao subir de novo a versão nova, rodar a consulta que esta parte acrescenta ao `cadastro-publicacao.md` e repetir as exclusões feitas nesse período (NFR8.11).

A política v6 só entra em vigor com esta parte e a U7 no ar.

## Pontos da revisão

A revisão deu o desenho como pronto, com dois pontos maiores e quatro menores, todos corrigidos: o que fazer com um CPF ilegível, os valores procurados nos logs, a ordem e as contas do spec, a consulta da volta e a carga do fim do intent.
