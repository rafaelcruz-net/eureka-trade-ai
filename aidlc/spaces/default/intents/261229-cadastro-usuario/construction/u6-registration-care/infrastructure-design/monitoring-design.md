# Monitoramento: U6 `u6-registration-care`

Fontes: `observability-design.md`, `reliability-design.md` RD-5, `security-design.md` SD-4 e SD-8, `performance-design.md`, `scalability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` F3 e F4 e `contract-summary.md` C11.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `memetrade_registration_cpf_decrypt_failures_total` | API, já existe | qualquer aumento | um CPF guardado não pode ser lido |

As contagens de cadastros e de contas não mudam com esta parte.

## Alerts

Nenhum novo. O alarme de CPF ilegível agora pode disparar ao abrir a lista de usuários, a Conta ou uma cópia. O runbook `cadastro-publicacao.md` ganha esse caso, nesta ordem:

1. Contar as contas nas linhas de aviso, que trazem o id interno e a versão da chave.
2. **Muitas contas**: a chave da cifra está errada. Não corrigir ninguém pela tela, porque isso gravaria mais CPFs com a chave errada. Voltar a chave certa e reiniciar a API.
3. **Uma conta, com a chave conferida**: o valor foi danificado. Pedir o CPF à pessoa e regravá-lo pela correção, com o motivo. O mesmo número é aceito e cifrado de novo.
4. Desligar o cadastro não para este alarme, porque a cópia dos dados continua lendo o CPF para mascarar.

## SLIs / SLOs

Nenhum novo. As rotas entram no indicador de disponibilidade de hoje, que quase nunca reage a uma falha só da tela do admin; é um risco aceito.

## Logs & Tracing

Uma linha por chamada, com o modelo da rota, o resultado e a duração. Nas do admin, também quem consultou, quantas linhas e o id interno da conta aberta ou corrigida. O identificador de correlação segue como hoje. Nenhum dado pessoal, motivo ou termo.
