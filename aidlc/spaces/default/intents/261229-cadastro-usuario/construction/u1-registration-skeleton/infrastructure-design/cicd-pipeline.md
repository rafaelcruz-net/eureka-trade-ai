# CI e entrega: U1 `u1-registration-skeleton`

Fontes: `security-design.md` SD-2, SD-4 e SD-6, `performance-design.md` PD-4, `scalability-design.md`, `reliability-design.md` RD-4 a RD-7, `observability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` F6, `contract-summary.md` C1 e C11 e `infrastructure-design-questions.md`.

O AI-DLC não altera `.github/` nem o `verify.sh`. Ele entrega os textos prontos em `code-generation/textos-prontos/`, e o responsável os aplica no commit da Unit. Sem eles, a CI fica vermelha.

## Textos prontos

| Destino | Mudança |
|---|---|
| `.github/workflows/ci.yml` | três valores de exemplo no passo "Compose config" do job `backend` |
| `scripts/verify.sh` | gerar as três chaves fora do bloco que só roda sem `.env`, e protegê-las no Git Bash; gerar o convite do spec novo e o CPF de teste; exportar nome e e-mail de teste; rodar `e2e/user-registration`; procurar os valores e o código do convite novo nos logs dos serviços, e os valores também no log do `postgres` |

`scripts/load-test.sh` e `scripts/perf-audit.sh` geram as mesmas chaves e mudam junto com o código. O `captures.yml` e o `security.yml` não mudam.

A suíte de capturas roda uma cópia do `verify.sh`, então recebe as chaves sem mudança própria. As telas novas entram nela no fim do intent, num run só.

## O que barra o commit

| Etapa | Barra quando |
|---|---|
| `backend` | teste, cobertura, formatação, ArchUnit ou composição falha |
| `frontend` | teste, tipos ou lint do `apps/web`, ou o teste dos cenários de carga, falha |
| `contract` | o contrato gerado ou os tipos do `apps/web` divergem |
| `smoke` e `e2e` | a API não sobe com as chaves, um spec falha ou um valor do cadastro aparece no log |
| `security` | segredo no repositório, ou achado alto ou crítico |

## Fechamento da Unit

1. Código, testes locais e textos prontos entregues.
2. O responsável aplica os textos e pede o commit e o push em `main`.
3. O `ci` do commit fica verde, com a árvore sem mudança fora dos registros. Essa é a prova; o `verify.sh` não roda na máquina local.
4. O responsável aprova o ponto de controle.

Um erro 429 do Maven Central se resolve repetindo só o job que falhou.

## Carga

O cenário `u3` muda nesta Unit e roda à mão antes da publicação. Ele não fecha a parte. A publicação pede `u3`, `charts` e `real` verdes no mesmo SHA.

## Publicação e volta

Nada é publicado nesta Unit. A ordem futura: segredos, API e apps com o cadastro desligado, política v6 em vigor e, por último, ligar o cadastro numa implantação só dele. A volta desliga o cadastro primeiro. A imagem anterior ignora a tabela e a coluna novas.

## Segredos

Três segredos novos, gerados por run e nunca impressos. Nenhum segredo de produção entra na CI. O Gitleaks de hoje cobre o repositório.
