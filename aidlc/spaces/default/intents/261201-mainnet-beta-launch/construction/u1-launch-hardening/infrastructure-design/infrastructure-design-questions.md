# Perguntas do Infrastructure Design — `u1-launch-hardening`

Conversa: português (Brasil). Fontes: `nfr-design/` desta Unit; `inception/domain-design/components.md`; `inception/requirements-analysis/requirements.md` (FR1 a FR7, NFR1 a NFR8); levantamento do `infra/terraform/` de 2026-12-01 (pontos de devnet em `org/main.tf`, testes e tfvars; sem Route 53 nem ACM; SP-09, SP-10, SP-15, SP-16 e SP-18 ausentes; SP-11, SP-13 e SP-14 parciais; `TRUSTED_PROXIES = ""`; `rds.force_ssl` já ligado; CoinGecko em `${name}/coingecko-api-key`, `MARKET_SOURCES = "coingecko"`); custo estimado da mainnet de US$ 312 a 321 por mês (`261113.../environment-inventory.md`); texto pronto do `deploy.yml` (`261113.../cd-config.md` 4.4) com partes de devnet; `WorkflowsTest` recusa qualquer `write`.

## Q1. [Segurança] Como restringir o admin (SP-09)

A. Login do Amazon Cognito na frente do host `admin.` (`authenticate-cognito` no balanceador, um usuário só, o seu, com MFA obrigatório), mais WAF com regras gerenciadas da AWS e limite de taxa nos três hosts. Funciona de qualquer rede; custo de cerca de US$ 10 por mês do WAF, Cognito grátis nesse volume (recomendado)
B. Lista de IPs seus (`source_ip`) no host `admin.`, mais WAF; trava se o seu IP de casa mudar
X. Other (please specify)

[Answer]: A

## Q2. [Plataforma] Orçamento

Com o que falta (WAF, DNS Firewall, GuardDuty Runtime, zona do Route 53, alarmes novos), a estimativa vai a cerca de US$ 335 a 350 por mês, encostada no teto de US$ 350.

A. Subir o teto para US$ 400 por mês, com alertas a 80% e 100% (recomendado)
B. Manter US$ 350 e cortar três dos sete endpoints de interface da VPC (o tráfego deles passa pelo NAT), economizando cerca de US$ 22
C. Manter US$ 350 sem cortes e aceitar o risco de passar
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Chave da CoinGecko (fonte de mercado real)

O worker coleta preços com `MARKET_SOURCES = "coingecko"`. O plano grátis (Demo) tem 30 chamadas por minuto e 10 mil por mês; o pago mais barato custa cerca de US$ 129 por mês.

A. Começar com o plano Demo e ajustar o intervalo de coleta à cota (lotes de tokens por chamada), medido na janela sem convidados; falha da fonte aparece como `unknown`, nunca zero; o pago fica para quando a cota não bastar (recomendado)
B. Plano pago desde o início (fora do orçamento atual)
X. Other (please specify)

[Answer]: A

## Q4. [Segurança] `Dockerfile` do `db-bootstrap`

Para o bootstrap do banco também usar TLS verificado, `infra/postgres/bootstrap/Dockerfile` precisa receber o pacote de CAs do RDS (um terceiro `Dockerfile`).

A. Autorizo mexer nesse `Dockerfile` também (recomendado)
B. Não autorizo: o bootstrap usa `PGSSLMODE=require` (cifrado, sem provar o servidor), registrado como exceção
X. Other (please specify)

[Answer]: A

## Q5. [Plataforma] Domínio e certificado

A. O Terraform cria a zona hospedada de `eurekatrader.app` no Route 53, o certificado do ACM validado por DNS para `app.`, `api.` e `admin.` e os registros apontando para o balanceador; você só registra o domínio na conta (recomendado)
B. Zona e certificado feitos à mão, como o desenho atual supõe
X. Other (please specify)

[Answer]: A

## Q6. [Release] `deploy.yml` e `WorkflowsTest`

A. Eu entrego o texto pronto do `deploy.yml` só com o Environment `mainnet` (sem o input de ambiente nem a checagem de run na devnet; portão FR4.2 com `load-test` quando a mudança toca o REAL, o TxSigner ou leitura pesada) e ajusto o `WorkflowsTest` para aceitar `id-token: write` só no job `deploy` do `deploy.yml`; você aplica o `deploy.yml` (recomendado)
B. O `deploy.yml` e o teste ficam para depois da primeira implantação manual
X. Other (please specify)

[Answer]: A

## Q7. [Plataforma] Conta única e o resto das pendências

A. Sai tudo que supõe devnet (variável `devnet_account_id`, anexação da SCP, `devnet.tfvars.example`, testes com `devnet`, comentários); os testes passam a simular `us-east-1`. Entram SP-07 (`TRUSTED_PROXIES` das subredes), SP-10 (DNS Firewall com RPC, Jupiter, CoinGecko e `api.github.com`), SP-11 (GuardDuty Runtime e alarmes de root e de console sem MFA), SP-13, SP-14, SP-15 (Vault Lock), SP-16 (política dos segredos e alarme do token aos 80 dias), SP-17 (variáveis de TLS em todas as tarefas que conectam ao banco) e SP-18 (raiz somente leitura no web e no admin). Tudo é IaC implementado no Environment Provisioning (recomendado)
B. Deixar SP-13 a SP-16 para depois dos convites
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Admin (SP-09):** login do Cognito com MFA, só o seu usuário, na frente de `admin.`, mais WAF com regras gerenciadas e limite de taxa nos três hosts [Q1].
- **Orçamento:** teto de US$ 400 por mês na conta `mainnet`, alertas a 80% e 100% [Q2].
- **CoinGecko:** plano Demo, intervalo de coleta ajustado à cota e medido na janela; falha vira `unknown`; pago só se não bastar [Q3].
- **Bootstrap:** você autorizou o terceiro `Dockerfile`; o `db-bootstrap` também usa TLS verificado [Q4].
- **Domínio:** o Terraform cria a zona de `eurekatrader.app`, o certificado do ACM e os registros; você registra o domínio [Q5].
- **Deploy:** texto pronto do `deploy.yml` só com `mainnet` e o portão da FR4.2; eu ajusto o `WorkflowsTest` para aceitar `id-token: write` só no job `deploy`; você aplica o workflow [Q6].
- **Conta única e pendências:** sai tudo que supõe devnet; entram SP-07, SP-10, SP-11, SP-13 a SP-18 (exceto SP-12, já pronto); implementação no Environment Provisioning [Q7].

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
