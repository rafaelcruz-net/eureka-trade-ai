# CI e entrega: U5 `u5-exits-only-screens`

Fontes: `security-design.md`, `performance-design.md`, `logical-components.md`, `components.md`, `functional-spec.md`, `contract-summary.md` C2 e C4 e `infrastructure-design-questions.md`.

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `frontend` | tipos, lint, formatação, Jest com 80% ou build do convidado falham |
| `admin` | a paridade do kit e do tema quebra; o visual do admin não muda |
| `smoke` e `e2e` | o spec novo ou algum de hoje falha |
| `security` | segredo, ou achado alto ou crítico |

O `ci.yml` não muda.

## Texto pronto para o `verify.sh`

O responsável o aplica no mesmo commit [Q2]:

1. gerar um segundo CPF inventado, `SMOKE_PENDING_CPF`, com a ferramenta de hoje e outra semente, e passá-lo ao Playwright;
2. acrescentar `e2e/registration-pending` à lista, depois de `e2e/user-registration`;
3. acrescentar esse CPF, com e sem pontuação, à busca dos logs. O nome e o e-mail do spec já caem na busca de hoje, porque começam por "Pessoa de Teste" e usam o e-mail de teste.

A posição na lista não muda a ordem: o Playwright roda os arquivos em ordem alfabética, e este roda logo depois de `real-v2-exits` e antes de `u1`. Por isso ele entra com a espera de hoje para o limite de 10 logins por minuto e, no fim, deixa uma janela de login livre para os specs seguintes, como o `real-bot-wallet`. Ele usa carteira própria e não muda a conta do smoke. O comentário do `real-v2-exits` que o chama de último spec do REAL é corrigido. O texto passa por `bash -n` antes de ser entregue.

## O que roda à mão antes do commit

- Jest completo do `apps/web`, com cobertura, e o do `apps/admin`.
- Lint, formatação, tipos, build do convidado e a conferência dele.
- `playwright test --list` com a contagem: 137 casos de hoje mais os do spec novo.

As capturas das telas novas usam respostas simuladas da API, como as do REAL já fazem: a situação, a carteira do bot, os bots e as ordens. Assim elas não dependem do estado em que o spec deixa a conta. O run delas continua sendo um só, no fim do intent.

## Fechamento da Unit

1. Código e testes locais prontos.
2. O responsável pede o commit e o push em `main`, com o texto do `verify.sh`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros.
4. O responsável aprova o ponto de controle.

## Publicação e volta

Nada é publicado nesta parte. Na publicação, o app novo sobe com o cadastro desligado e funciona como hoje. A volta é a imagem anterior do `web`, mas só com o cadastro desligado: a versão anterior não tem as telas de só saída.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e dois menores, todos corrigidos: a ordem real do spec e o limite de logins, quais aceites a conta do spec grava, e como as capturas mostram as telas novas.
