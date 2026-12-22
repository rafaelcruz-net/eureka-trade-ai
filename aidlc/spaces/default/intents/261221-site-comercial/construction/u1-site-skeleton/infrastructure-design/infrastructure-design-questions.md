# Desenho da infraestrutura: U1 `u1-site-skeleton`: perguntas

Base: os documentos de `nfr-design/` e a revisão deles (`READY`, com três ajustes menores), `contract-summary.md`, `components.md`, os workflows e as composições de hoje.

Não há pergunta aberta para o fundador. A infraestrutura da AWS é da U5; aqui entram só o ambiente local, a CI e a carga.

## Consolidated Summary Confirmation

- **Local**: um serviço novo `site` no `docker-compose.yml`, em `http://localhost:3002`, com imagem própria e 128 MB de memória.
- **AWS**: nada criado. No Terraform muda só o número de linhas de execução das tarefas da API, de 23 para 25.
- **Textos prontos que o responsável aplica**, no mesmo commit da Unit:
  1. `ci.yml`: o job `site` e o arquivo novo de alertas na lista conferida;
  2. `security.yml`: a auditoria de pacotes do site;
  3. `dependabot.yml`: os pacotes do site, com espera de 5 dias, e a imagem dele;
  4. `verify.sh`: esperar o site, passar o endereço dele e rodar o teste novo;
  5. `site-captures.yml`: as capturas do site, manual, nos três navegadores e nos dois temas;
  6. `load-test.yml`: o cenário `waitlist`.
- **Fechamento da U1**: `ci` verde no commit e o run das capturas do site aprovado pelo fundador. A carga fica para antes da publicação da API.
- **Condições para ligar o pedido de convite na AWS**, registradas para a U5: origem do site, endereço real do visitante atrás do balanceador e alarmes.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
