# Especificação da infraestrutura: U5 `u5-exits-only-screens`

Fontes: `security-design.md`, `performance-design.md`, `logical-components.md`, `components.md`, `functional-spec.md`, `contract-summary.md` C2 e C4 e `infrastructure-design-questions.md`.

## Deployment

| Facet | Choice | Rationale |
|---|---|---|
| Computação | o contêiner `web` de hoje | nenhum serviço novo |
| Rede | nada novo | as chamadas vão à API de hoje, na mesma origem que a CSP já aceita |
| Armazenamento | nenhum | a situação fica na memória da página |
| Ambientes | local, CI e carga | nada é publicado |
| IaC | nenhuma mudança | nenhum recurso, variável ou segredo novo |

## Infrastructure Services

| Service | Role | Configuration | Notes |
|---|---|---|---|
| API de hoje | situação, cadastro e saídas | como a U4 deixou | a procura de vendas soma até 10 leituras por segundo com 20 pessoas |
| Validador Solana local | saldo do spec novo | como hoje | só no teste |

## Shared Infrastructure

| Shared Resource | Owner Unit | Consumer Units | Access Boundary |
|---|---|---|---|
| Modo só saídas | U5 | U7 | a U7 acrescenta a situação bloqueada e a tela 10 |
| Formulário do cadastro | U1 | U5, U6 | um componente com modos |
| Ambiente do `verify.sh` | responsável do projeto | todas | mudança só por texto pronto |

## Conta do spec novo

O spec insere uma conta com o aceite da versão vigente do catálogo de teste e o da versão que o REAL exige, cadastro inventado e a liberação do REAL na rede local, como os specs de hoje já fazem com contas próprias. Pelo app, ele ativa a carteira do bot, deposita e liga um bot do simulado. Depois apaga a linha do cadastro, e a conta fica pendente [Q1]. Nada disso entra no código de produção.

Esta parte só tem telas; por isso não existem `scalability-design.md`, `reliability-design.md` nem `observability-design.md`.

## Segurança da mudança

Nenhuma permissão, porta, rede, segredo ou cifra muda. O risco é de ordem: ligar o cadastro sem estas telas no ar prende quem já tem conta. O runbook já proíbe isso.
