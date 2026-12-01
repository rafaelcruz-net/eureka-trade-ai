# Perguntas da Requirements Analysis — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Pedido: "Lançar a plataforma: levar o MemeTrade aos usuários reais na mainnet (beta), com o que falta para isso". Já decidido no Practices Discovery: só a conta `mainnet` em `us-east-1`, sem devnet; primeira leva de até 20 convidados só com PAPER; REAL depois, primeiro na carteira do fundador com teto baixo.

Fontes: `inception/practices-discovery/` (`team-practices.md`, `evidence.md`); `261113-trading-real-bot/operation/environment-provisioning/validation-report.md`, seção 11 (pendências SP); `infra/terraform/` (variáveis `region`, `api_domain`, `web_domain`, `admin_domain`); `apps/admin/src/features/invites/` (emissão de convites); código de `apps/api` (`ClientIpResolver` ainda sem faixas CIDR, nenhum `sslmode=verify-full`, nenhuma conferência de `TXSIGNER_KMS_KEY_POLICY`).

## Q1. [Produto] Código de aplicação que ainda bloqueia a mainnet

O plano `infra` não tem geração de código. Cinco pendências da validação de 2026-11-20 são código: SP-07 (IP real do cliente atrás do balanceador; sem ele, o limite de login vira negação para todos) e SP-17 (`verify-full` no TLS do banco) valem já para o PAPER; SP-03 (MAC da âncora ligado à rede), SP-04 (`ProductionChecks` da política da chave) e SP-06 (mTLS entre API e TxSigner, ou ADR de dispensa) só importam quando o REAL for ligado. O que fazer?

A. Acrescentar a este trabalho os estágios de desenho e geração de código só para SP-07 e SP-17, antes da implantação; SP-03, SP-04 e SP-06 ficam como condição para ligar o REAL na sua carteira, num trabalho próprio (recomendado)
B. Fazer as cinco agora, antes da implantação
C. Fazer SP-07 e SP-17 num trabalho separado, antes de seguir com este
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Domínio

A API, o app e o admin precisam de endereços (`api_domain`, `web_domain`, `admin_domain`, no mesmo domínio registrável). Você já tem um domínio?

A. Sim, já tenho um domínio (informe qual em X)
B. Registrar um domínio novo no Route 53 da conta `mainnet` (cerca de US$ 15 por ano; informe o nome desejado em X)
X. Other (please specify)

[Answer]: X — eurekatrader.app (registrar no Route 53 da conta `mainnet`; endereços `app.`, `api.` e `admin.eurekatrader.app`; o nome do produto nas telas não muda)

## Q3. [Compliance] Campos legais da publicação

Em produção, a API recusa publicar os documentos legais com campos "a definir" (`MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE`). Com `us-east-1`, o que vai nos campos?

A. Local de armazenamento: "Amazon Web Services, região us-east-1 (Virgínia do Norte, EUA)". Transferência internacional: "Sim, para os EUA, com base em cláusulas contratuais da AWS (art. 33 da LGPD)". E-mail do encarregado: você informa em X. O texto final passa pela sua revisão antes de publicar (recomendado)
B. Outros textos (informe em X)
X. Other (please specify)

[Answer]: A — e-mail do encarregado: rafaelcruz.net81@gmail.com

## Q4. [Plataforma] TxSigner e KMS na fase só PAPER

Com o REAL desligado na primeira fase, o que se implanta?

A. Tudo o que a IaC já descreve, inclusive TxSigner e KMS, com as flags do REAL desligadas; a fase REAL só liga as flags depois (menos mudança na IaC; custo de uma tarefa a mais) (recomendado)
B. Só API, web, admin e banco; TxSigner e KMS entram na fase REAL (mais barato, mas muda a IaC e a ordem de implantação)
X. Other (please specify)

[Answer]: A

## Q5. [Operações] Fases e critério de sucesso

Como o lançamento avança, e quando uma fase está pronta?

A. Fase 1: contas, `apply`, esqueleto verde e janela na mainnet sem convidados. Fase 2: até 20 convidados no PAPER, com 14 dias de observação sem incidente P1 e com os SLOs do P&L dentro. Fase 3: REAL na sua carteira com teto baixo e ensaio, por pelo menos 7 dias sem divergência. Fase 4: REAL para convidados, com quarentena de 24 h e sua aprovação. Este trabalho entrega as Fases 1 e 2 e deixa a 3 e a 4 prontas para começar (recomendado)
B. Este trabalho vai até a Fase 4
X. Other (please specify)

[Answer]: A

## Q6. [Produto] Como os convites chegam às pessoas

A. Você emite os códigos na tela de convites do admin e envia cada um por um canal seu (e-mail, WhatsApp), sem envio automático (recomendado: já existe e não pede código novo)
B. Envio automático por e-mail (Amazon SES), com código novo
X. Other (please specify)

[Answer]: A

## Q7. [Plataforma] Custo mensal

A. Orçamento de US$ 350 por mês na conta `mainnet`, com alerta a 80% e a 100% para você; o desenho de infraestrutura traz a estimativa por serviço antes do `apply` (recomendado)
B. Outro teto (informe em X)
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Código antes da implantação:** este trabalho ganha desenho e geração de código só para SP-07 (IP real do cliente atrás do balanceador) e SP-17 (`sslmode=verify-full` com o banco). SP-03, SP-04 e SP-06 viram condição para ligar o REAL na sua carteira, num trabalho próprio [Q1].
- **Domínio:** `eurekatrader.app`, registrado por você no Route 53 da conta `mainnet`, com `app.`, `api.` e `admin.eurekatrader.app`. O nome do produto nas telas continua o atual [Q2].
- **Campos legais:** armazenamento "Amazon Web Services, região us-east-1 (Virgínia do Norte, EUA)"; transferência internacional "Sim, para os EUA, com base em cláusulas contratuais da AWS (art. 33 da LGPD)"; encarregado `rafaelcruz.net81@gmail.com`. Os textos finais passam por você antes de publicar [Q3].
- **O que se implanta:** tudo o que a IaC descreve, inclusive TxSigner e KMS, com as flags do REAL desligadas [Q4].
- **Fases:** 1) contas, `apply`, esqueleto verde e janela sem convidados; 2) até 20 convidados no PAPER, com 14 dias sem incidente P1 e os SLOs do P&L dentro. Este trabalho entrega as fases 1 e 2; as fases do REAL (sua carteira com teto baixo; depois convidados) ficam prontas para começar [Q5].
- **Convites:** você emite os códigos no admin e envia cada um por um canal seu, sem envio automático [Q6].
- **Custo:** US$ 350 por mês na conta `mainnet`, com alerta a 80% e a 100%; a estimativa por serviço vem antes do `apply` [Q7].

Does this all look correct before I generate the requirements artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
