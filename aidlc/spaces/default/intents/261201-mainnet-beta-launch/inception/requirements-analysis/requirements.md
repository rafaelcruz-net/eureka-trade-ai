# Requisitos — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Estágio: Requirements Analysis. Decisões: `requirements-analysis-questions.md`, Q1 a Q7, com o resumo confirmado. Data: 2026-12-01. Profundidade: Standard. Tipo: implantação e lançamento (brownfield), com duas correções de código.

## Sources

- Initial description: "Lançar a plataforma: levar o MemeTrade aos usuários reais na mainnet (beta), com o que falta para isso" [desc]
- Workflow-selected scope: `infra`, recomposto com `domain-design`, `units-generation`, `code-generation` e `build-and-test` para SP-07 e SP-17 [scope] [Q1]
- `inception/practices-discovery/team-practices.md` e `discovered-rules.md`: só a conta `mainnet`, pré-produção local + CI + `load-test` + janela na mainnet, portão do deploy, primeiro REAL com teto baixo, convites até 20 só PAPER.
- CodeKB: `business-overview.md`, `architecture.md` e `code-structure.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`.
- `261113-trading-real-bot/operation/environment-provisioning/validation-report.md`, seção 11 (pendências SP-03 a SP-21); `infra/terraform/` (raízes `org` e principal, variáveis `region`, `api_domain`, `web_domain`, `admin_domain`); `apps/admin/src/features/invites/`.
- `261121-paper-real-unico/operation/feedback-optimization/feedback-loop.md` (F1 a F8).

## 1. Análise do pedido

O fundador quer o produto nas mãos de usuários reais: a plataforma rodando na mainnet da AWS e os primeiros convidados usando o PAPER (simulado). O REAL vem depois, primeiro só na carteira dele. O motor do pedido é custo: nenhuma devnet na AWS. O produto já existe e passou pelos portões de qualidade dos intents anteriores; falta o ambiente, a implantação, duas correções de segurança no código e o que a publicação legal e os convites exigem.

- **Clareza:** alta no objetivo; os detalhes vieram das respostas Q1 a Q7 e do Practices Discovery.
- **Abrangência:** sistema inteiro (contas, rede, banco, KMS, TxSigner, API, web, admin, observabilidade, CI/CD).
- **Complexidade:** padrão para a IaC, que já existe e foi validada offline; alta pelo risco de ser o primeiro ambiente com usuários.

## 2. Requisitos funcionais

### FR1. Conta e ambiente

- **FR1.1** AWS Organizations com a conta de gerenciamento e uma única conta membro `mainnet`, com o SCP da raiz `org` aplicado só a ela; nenhuma conta, estado ou Environment `devnet`.
- **FR1.2** Região `us-east-1` para todos os recursos regionais.
- **FR1.3** O Terraform deixa de exigir a devnet: `org/main.tf` (alvos do SCP e `devnet_account_id`), testes offline (`scp.tftest.hcl`, `offline_plan.tftest.hcl`), exemplos de `tfvars` e textos que citam "SHA verde na devnet".
- **FR1.4** `terraform apply` da raiz `org` e da raiz principal na conta `mainnet`, feito pelo fundador com MFA, a partir de um commit de `main` com `ci` e `security` verdes.

### FR2. Domínio e endereços

- **FR2.1** O domínio `eurekatrader.app`, registrado pelo fundador no Route 53 da conta `mainnet` [Q2].
- **FR2.2** Endereços `app.eurekatrader.app` (web), `api.eurekatrader.app` (API) e `admin.eurekatrader.app` (admin), com certificados do ACM e HTTPS obrigatório (exigência do `.app`).
- **FR2.3** O nome do produto nas telas não muda neste intent [Q2].

### FR3. Correções de código antes da implantação

- **FR3.1** SP-07: `ClientIpResolver` aceita faixas CIDR em `TRUSTED_PROXIES`, e o Terraform passa as duas subredes públicas do balanceador. Assim o limite de login e os demais limites por IP contam o IP real do cliente, e nunca o do balanceador [Q1].
- **FR3.2** SP-17: a API, o worker e o TxSigner conectam ao RDS com `sslmode=verify-full` e o pacote de CAs do RDS na imagem [Q1].
- **FR3.3** SP-03, SP-04 e SP-06 ficam fora deste intent e viram condição registrada para ligar o REAL na carteira do fundador [Q1].

### FR4. Implantação

- **FR4.1** Texto pronto do `.github/workflows/deploy.yml` só com o Environment `mainnet` (OIDC, sem chave longa, aprovação do fundador como revisor obrigatório), que o fundador aplica; o `WorkflowsTest` passa a aceitar `id-token: write` só nesse arquivo [team.md].
- **FR4.2** Portão: `ci` e `security` verdes e a aprovação do fundador; quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, também um `load-test` verde do mesmo SHA [team.md].
- **FR4.3** O passo do fundador com MFA continua: imagem e migração do TxSigner, troca de revisão e prontidão, antes de cada implantação.
- **FR4.4** Implanta-se tudo o que a IaC descreve, inclusive TxSigner e KMS, com `memetrade.real.enabled` e `txsigner.real.enabled` desligados [Q4].

### FR5. Fatia de ponta a ponta e janela sem convidados

- **FR5.1** Um smoke versionado contra `app.`, `api.` e `admin.eurekatrader.app` prova o primeiro `apply`: login, scanner, criação de bot PAPER, operação PAPER, P&L e página de privacidade.
- **FR5.2** Janela na mainnet, com o REAL desligado e sem convidados: ensaio de rollback, smoke, repetição da carga do C4 contra o ambiente e as conferências SP-11, SP-12, SP-18 e VR-1.

### FR6. Publicação legal

- **FR6.1** Campos de implantação dos documentos legais [Q3]:
  - armazenamento: "Amazon Web Services, região us-east-1 (Virgínia do Norte, EUA)";
  - transferência internacional: "Sim, para os EUA, com base em cláusulas contratuais da AWS (art. 33 da LGPD)";
  - encarregado de dados: `rafaelcruz.net81@gmail.com`.
- **FR6.2** `MEMETRADE_LEGAL_REQUIRE_PUBLISHABLE=true` na mainnet; os textos finais passam pela revisão do fundador antes de publicar [Q3].

### FR7. Convites do beta PAPER

- **FR7.1** O fundador emite os códigos na tela de convites do admin e envia cada um por um canal próprio; não há envio automático [Q6].
- **FR7.2** Primeira leva de no máximo 20 pessoas, só com o PAPER [team.md].
- **FR7.3** Os convites só saem com a fatia de ponta a ponta verde na mainnet e as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas [team.md].

## 3. Requisitos não funcionais

- **NFR1. Custo:** até US$ 350 por mês na conta `mainnet`, com alertas do AWS Budgets a 80% e a 100% para o fundador; a estimativa por serviço vem antes do `apply` [Q7].
- **NFR2. Segurança antes dos convites:** SP-09 (admin restrito por IP ou OIDC, WAF), SP-10 (DNS Firewall), SP-16 (política dos segredos e idade do token), SP-17 e SP-18 (raiz somente leitura no web e no admin) fechadas; DAST, varredura de imagens e SBOM continuam candidatos.
- **NFR3. Segurança antes da mainnet:** SP-07, SP-11 (resto), SP-12 (verificado no ambiente), SP-13, SP-14, SP-15 e SP-20 fechadas ou com decisão do fundador registrada.
- **NFR4. Desempenho:** os SLOs do P&L (p95 de até 1 s em C4, C5 e C6; blocos REAL entregues em 99,5%) valem também na repetição contra o ambiente; a capacidade medida é de 20 pessoas.
- **NFR5. Observabilidade:** os 62 alarmes ativos do 261113 e os 3 do 261121 publicam no tópico do fundador; nenhum alarme dispara em operação normal durante a janela sem convidados.
- **NFR6. Disponibilidade e rollback:** atualização rolling com circuit breaker, rollback testado na janela, migrações expand-contract; o saque continua disponível em qualquer rollback.
- **NFR7. Critério da fase 2:** 14 dias com convidados no PAPER sem incidente P1 e com os SLOs do P&L dentro [Q5].
- **NFR8. Isolamento:** REAL desligado para todos durante as fases 1 e 2; nenhum convidado recebe liberação do REAL [team.md, Forbidden].

## 4. Restrições

- Só o fundador altera `.github/workflows/`; os workflows chegam como texto pronto.
- Nenhum segredo no repositório; estado e planos do Terraform e `*.tfvars` fora do git.
- Contas, credenciais, MFA, registro do domínio e compra são do fundador; nenhum passo move fundos reais ou liga o REAL sem a aprovação explícita dele.
- Pontos de controle e implantações só com commit de CI verde.
- Os modos PAPER e REAL nunca são somados.

## 5. Premissas

1. [assumption] `eurekatrader.app` está livre (a consulta RDAP não achou registro e o DNS respondeu "domínio inexistente" em 2026-12-01); a compra confirma.
2. [assumption] O Route 53 registra `.app`; se não registrar, o domínio é comprado fora e o DNS é delegado à zona do Route 53.
3. [assumption] A estimativa de custo do 261113 (cerca de US$ 350 por conta, com duas contas) cabe numa conta só com folga; o desenho de infraestrutura confirma.
4. [assumption] O texto pronto do `deploy.yml` (`cd-config.md` 4.4 do 261113) serve de base, trocando o portão da devnet pelo da FR4.2.

## 6. Fora do escopo

- Ligar o REAL (fases 3 e 4), SP-03, SP-04 e SP-06, e a decisão F7 da U4.
- Devnet na AWS e bot na rede devnet da Solana (alternativa recusada no Practices Discovery).
- Envio automático de convites, troca do nome do produto, capacidade acima de 20 pessoas.
- PRs do Dependabot com versão principal nova (Postgres 19, Temurin 25, Next 16).

## 7. Perguntas em aberto

1. A conta AWS e o Organizations já existem, ou o fundador cria do zero? (Environment Provisioning)
2. Os IPs do fundador para restringir o admin (SP-09), ou OIDC? (Infrastructure Design)
3. Qual teto do primeiro REAL na carteira do fundador? (fica para o trabalho da fase 3)
