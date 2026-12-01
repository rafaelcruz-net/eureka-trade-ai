## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-01T18:57:57Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/requirements-analysis/requirements.md > FR3.3 e NFR3 | O `validation-report.md` (seção 11) marca SP-03, SP-04 e SP-06 como bloqueio "antes da mainnet". Os requisitos os empurram para "condição para ligar o REAL" (Q1), mas FR4.4 implanta TxSigner e KMS reais na mainnet. A lista de NFR3 omite os três, e nada registra que a mudança de classificação foi uma decisão consciente, nem qual risco fica aceito enquanto o TxSigner roda na mainnet sem mTLS, sem MAC da âncora e sem `ProductionChecks` da política da chave. | Registrar em FR3.3 ou NFR3 a reclassificação explícita das três pendências, de "mainnet" para "ligar o REAL". Incluir o risco residual com o REAL desligado e a decisão do fundador. Dizer onde a condição será verificada antes da fase 3. | New |
| R-02 | Major | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/requirements-analysis/requirements.md > FR5.1, FR7, NFR4 | A fatia de ponta a ponta usa a fonte de mercado real (CoinGecko), mas nenhum requisito trata dela na mainnet: chave e plano da API, cota para 20 pessoas, onde o segredo fica, comportamento com limite de taxa ou queda (`unknown`, nunca zero). SP-10 (DNS Firewall) ainda pode bloquear o domínio se a lista de permissão estiver errada. A janela e o smoke não conferem a fonte real. | Acrescentar um requisito de provisionamento e de verificação da fonte de mercado real. Ele cobre a chave no segredo, a cota medida contra 20 usuários e um critério de aceite no smoke, por exemplo scanner com fonte, horário e frescor reais e `unknown` em caso de falha. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/requirements-analysis/requirements.md > NFR7 | "Incidente P1" não está definido, e a entrega "fases 1 e 2" inclui 14 dias de observação sem dizer quem mede nem onde o resultado fica registrado. | Definir P1 (por exemplo perda de dado, vazamento entre contas, indisponibilidade acima de X minutos) e dizer onde o fundador registra o resultado dos 14 dias. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/requirements-analysis/requirements.md > FR7.2 | O limite de 20 convidados é só processo: nada impede que o fundador emita mais códigos. Não há requisito sobre validade, revogação ou contagem de códigos usados, nem sobre o canal de suporte e de feedback dos convidados. | Dizer se o teto é só disciplina do fundador ou se há um limite técnico. Acrescentar validade e revogação dos códigos e o canal de feedback, ou declarar esses itens fora do escopo com o motivo. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/requirements-analysis/requirements.md > NFR3 e NFR2 | "Fechadas ou com decisão registrada" não é pass/fail por pendência. SP-19, SP-21 e SP-05 não aparecem, nem como fora do escopo. A resposta de SP-09 (IP ou OIDC) ficou em aberto. | Dar um critério de fechamento verificável a cada SP (comando H-nn ou teste). Listar SP-19 e SP-21 como "não bloqueiam". Marcar a decisão de SP-09 como pré-requisito do desenho. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261201-mainnet-beta-launch/inception/requirements-analysis/requirements.md > FR2.1, FR6.1 e Seção 7 item 1 | Há dependências que podem travar o início: o domínio ainda não foi registrado, e a existência da conta AWS e do Organizations está em aberto. O encarregado de dados é um e-mail pessoal do Gmail, que vai para um texto público. | Registrar o domínio e a conta como pré-condições da fase 1. Confirmar com o fundador que o Gmail pessoal vai mesmo para o texto legal. | New |

### Summary

Os requisitos são implementáveis, rastreiam ao pedido e às decisões Q1 a Q7, e têm escopo e fases bem limitados. Antes de aprovar, o fundador deve pesar dois pontos. Um é a reclassificação silenciosa de SP-03, SP-04 e SP-06 com o TxSigner e o KMS já implantados. O outro é a fonte de mercado real sem requisito de provisionamento nem de cota.
