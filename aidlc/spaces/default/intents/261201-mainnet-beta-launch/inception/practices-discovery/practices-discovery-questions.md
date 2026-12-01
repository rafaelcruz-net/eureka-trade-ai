# Perguntas do Practices Discovery — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Base: o rascunho do engenheiro de release (`team-practices.md`, `discovered-rules.md` e `evidence.md`, com os pontos D1 a D11 e as marcas PD-1 a PD-11) sobre o `team.md` e o `project.md` atuais.

Decisões já dadas pelo fundador, que não voltam como pergunta: **sem devnet**, só a mainnet, por custo; convites a usuários reais, **primeiro PAPER (simulado) e depois REAL**.

## Q1. [Plataforma] Contas na AWS (PD-1)

Sem a devnet, como ficam as contas da AWS?

A. AWS Organizations, com a conta de gerenciamento e só a conta membro `mainnet`, mantendo o SCP e o orçamento de US$ 350 (recomendado)
B. Uma conta avulsa, sem Organizations
X. Other (please specify)

[Answer]: A

## Q2. [Plataforma] Região (PD-11)

Em que região da AWS a mainnet roda?

A. `us-east-1`, onde o custo foi estimado (recomendado)
B. `sa-east-1` (São Paulo), mais perto dos usuários, com custo maior
X. Other (please specify)

[Answer]: A

## Q3. [Release] O que substitui a devnet como pré-produção (PD-2)

Onde uma versão é testada antes de chegar aos usuários?

A. No ambiente local (Compose com o validador Solana local e o KMS simulado, `verify.sh`), na CI e no `load-test`. Antes dos convites, há ainda uma janela na própria mainnet, com o REAL desligado e sem convidados, para o ensaio de rollback, o smoke, a repetição da carga do C4 e as conferências SP-11, SP-12, SP-18 e VR-1. (recomendado)
B. Só no ambiente local e na CI
C. Num ambiente temporário dentro da conta `mainnet`, criado e destruído a cada rodada (custa mais)
X. Other (please specify)

[Answer]: A

## Q4. [Release] Portão do `deploy.yml` (PD-3)

O que precisa estar verde antes de implantar um commit na mainnet? Esse portão substitui o de hoje, que exige o mesmo SHA já verde na devnet.

A. `ci` e `security` verdes e a sua aprovação
B. O mesmo de A e, quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um `load-test` verde do mesmo SHA (recomendado)
X. Other (please specify)

[Answer]: B

## Q5. [Release] Caminho da primeira implantação (PD-10)

Como acontece a primeira implantação?

A. Você acrescenta o `deploy.yml` ajustado só para a `mainnet`, com o texto pronto que eu entrego, e o `WorkflowsTest` passa a aceitar `id-token: write` antes do primeiro deploy (recomendado)
B. As primeiras implantações são feitas à mão por você, com MFA, e o `deploy.yml` vem depois
X. Other (please specify)

[Answer]: A

## Q6. [Release] Fatia mínima de ponta a ponta (PD-9)

Construir primeiro uma fatia fina de ponta a ponta? Um "esqueleto" é uma versão mínima que atravessa o sistema inteiro, feita primeiro para provar que as peças se ligam. Neste lançamento, qual é a fatia?

A. O primeiro `apply` na mainnet com o REAL desligado, provado por um smoke versionado contra os endereços da mainnet. O `verify.sh` continua valendo para o código. (recomendado)
B. Só o `verify.sh` local
X. Other (please specify)

[Answer]: A

## Q7. [Segurança] Primeiro REAL sem devnet (PD-4)

Sem a devnet, a sua carteira na mainnet passa a ser o primeiro uso do KMS, do RPC e da Jupiter reais, já com SOL de verdade. Como fica essa etapa?

A. Mantém a etapa e acrescenta, só nela, um teto baixo escolhido por você e um ensaio do kill switch e do saque com SOL real antes de qualquer convidado (recomendado)
B. Mantém a etapa como está hoje
X. Other (please specify)

[Answer]: A

## Q8. [Segurança] Ordem para ligar as flags do REAL (PD-5)

Em que ordem se ligam as flags do REAL (quantidade própria da U4, saídas, alarme da razão)?

A. Primeiro no validador local e no `load-test`; depois na mainnet, enquanto o REAL vale só para você (recomendado)
B. Direto na mainnet, com a sua aprovação
X. Other (please specify)

[Answer]: A

## Q9. [Produto] Convites do PAPER (PD-6)

Quantas pessoas entram na primeira leva, só com o PAPER?

A. Até 20, o número já medido na carga (recomendado)
B. Mais de 20, com uma nova medida de capacidade antes
X. Other (please specify)

[Answer]: A

## Q10. [Segurança] O que fecha antes dos convites (PD-7)

O que precisa estar pronto antes de mandar os convites?

A. As pendências marcadas para convidados (SP-09, SP-10, SP-16, SP-17 e SP-18) e o esqueleto verde na mainnet. DAST, varredura de imagens e SBOM continuam candidatos. (recomendado)
B. O mesmo de A, mais varredura de imagens e SBOM
C. O mesmo de A, mais DAST, varredura de imagens e SBOM
X. Other (please specify)

[Answer]: A

## Q11. [Produto] Regra antiga da devnet no `project.md` (PD-8)

A regra de hoje diz "NEVER abrir a devnet aos usuários; os usuários usam só a mainnet, e a devnet fica para os testes do fundador e a pré-produção". Sem a devnet, a segunda metade deixa de valer. O que fazer com ela?

A. Reescrever a regra como "NEVER abrir a devnet aos usuários; os usuários usam só a mainnet". As regras novas entram pela promoção. (recomendado)
B. Manter as duas
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Contas e região:** AWS Organizations com a conta de gerenciamento e só a conta membro `mainnet`, com SCP e orçamento de US$ 350, em `us-east-1` [Q1] [Q2].
- **Pré-produção:** ambiente local, CI e `load-test`. Antes dos convites, uma janela na mainnet com o REAL desligado e sem convidados, para o ensaio de rollback, o smoke, a repetição da carga do C4 e as conferências SP-11, SP-12, SP-18 e VR-1 [Q3].
- **Portão do deploy:** `ci` e `security` verdes e a sua aprovação; quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um `load-test` verde do mesmo SHA [Q4].
- **Primeira implantação:** você acrescenta o `deploy.yml` só para a `mainnet`, com o texto pronto, e o `WorkflowsTest` aceita `id-token: write` antes do primeiro deploy [Q5].
- **Fatia de ponta a ponta:** o primeiro `apply` na mainnet com o REAL desligado, provado por um smoke versionado contra os endereços da mainnet; o `verify.sh` continua para o código [Q6].
- **Primeiro REAL:** sua carteira na mainnet com teto baixo escolhido por você, e ensaio do kill switch e do saque com SOL real antes de qualquer convidado [Q7].
- **Flags do REAL:** primeiro no validador local e no `load-test`, depois na mainnet enquanto o REAL vale só para você [Q8].
- **Convites:** primeira leva de até 20 pessoas, só com PAPER [Q9]. Antes dela, fecham SP-09, SP-10, SP-16, SP-17 e SP-18 e o esqueleto verde na mainnet; DAST, varredura de imagens e SBOM continuam candidatos [Q10].
- **Regra da devnet:** reescrita como "NEVER abrir a devnet aos usuários; os usuários usam só a mainnet" [Q11].

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
