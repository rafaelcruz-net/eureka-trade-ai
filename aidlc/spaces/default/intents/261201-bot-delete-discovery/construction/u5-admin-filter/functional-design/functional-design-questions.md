# Functional Design U5 (u5-admin-filter) — Perguntas

Estas perguntas fecham o que o código atual deixa em aberto para a tela do filtro padrão no admin e para as metas do beta:

- **O filtro padrão já existe.** A U1 criou a tabela `default_filter_version` com a versão 1 (risco 69, pesos versão 1) e a leitura da versão vigente. Falta criar versão nova, ler o histórico e a rota do admin.
- **O modo de seleção na criação já é gravado.** A U1 grava `bot_creation_fact` (modo na criação e horário). Essa linha some quando um rascunho que nunca operou é apagado de verdade (a chave estrangeira apaga em cascata).
- **O alerta de 24 horas sem token já existe.** A U1 entregou o alerta `DiscoveryBotStarved` em `infra/observability/discovery-alerts.yml`, e a U2 publicou as contagens de exclusão, desfazer e recusa. A U5 não refaz nenhum dos dois.
- **O primeiro login não é guardado hoje.** Os desafios de login e as sessões são expurgados (as sessões 30 dias depois do fim). A conta do convidado (`app_user`, papel `BETA_USER`) é criada no primeiro login assinado, no resgate do convite.
- **Não existe amostra gravada da CoinGecko** no repositório, e o `.env` local não tem chave da CoinGecko. Na mainnet, o coletor da CoinGecko já roda.

## Q1. [Desenvolvimento] De onde vem o horário do primeiro login da conta, usado na meta "tempo até o primeiro bot"?

A. Do horário de criação da conta do convidado (`app_user.created_at` do usuário `BETA_USER` da conta). A conta nasce no primeiro login assinado, no resgate do convite, então esse horário é o primeiro login e nunca é expurgado. A porta `identity.api.FirstLogin` lê esse campo; não há migração.
B. De uma tabela nova `account_first_login`, gravada no primeiro login de cada conta e preenchida para as contas antigas com a sessão mais antiga que ainda existir. As contas cujas sessões já foram expurgadas ficam sem o dado.
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Como contar os "primeiros 30 dias do beta" e a "primeira ordem PAPER no mesmo dia"?

A. A janela de 30 dias começa na criação da primeira conta de convidado (a primeira pessoa que entrou pelo convite), sem configuração nova; a conta do fundador (ADMIN) e a conta do smoke (só no perfil de teste) não contam. "No mesmo dia" é até 24 horas depois da criação do bot, sem depender de fuso horário; a tela diz isso com essas palavras.
B. A janela começa numa data configurada (`memetrade.administration.beta-start`, em UTC). "No mesmo dia" é o mesmo dia do calendário no fuso de São Paulo.
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O que a consulta das metas mostra ao administrador?

A. Três indicadores com o limite de cada meta e a indicação "atingida" ou "não atingida" por texto (não só por cor): (1) a parcela de bots criados em descoberta na janela de 30 dias, sobre os bots criados na janela; (2) a parcela de convidados que criaram o primeiro bot em até 5 minutos depois do primeiro login; (3) a parcela de bots criados em descoberta que fizeram a primeira ordem PAPER em até 24 horas. Abaixo, uma tabela por convidado: primeiro login, criação do primeiro bot, minutos entre os dois, o modo do primeiro bot e se o primeiro bot em descoberta operou em até 24 horas. Os convidados aparecem pelo identificador curto da conta, nunca pelo endereço da carteira. Bots excluídos (marcados) continuam contando; rascunhos apagados de verdade não contam, e a tela diz isso.
B. Só os três indicadores agregados, sem a tabela por convidado.
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Como funciona a confirmação ao salvar uma versão nova do filtro?

A. A tela compara cada campo com a versão vigente. Se algum campo afrouxa (liquidez, volume, holders ou idade menores, ou risco maior), mesmo que outro aperte, a tela busca no servidor quantos bots PAPER e quantos REAL usam o filtro padrão (sem os excluídos) e mostra uma confirmação com as duas contagens e o aviso de que a mudança vale no próximo ciclo para todos esses bots, inclusive os REAL, sem refazer o aceite do REAL. Ao confirmar, a tela envia as contagens vistas; o servidor recalcula e, se mudaram, responde 409 `AFFECTED_COUNT_CHANGED` com as contagens novas, e a confirmação volta com os números novos. Uma mudança que só aperta salva sem a confirmação, com o mesmo aviso fixo na tela. Salvar os cinco valores iguais aos da versão vigente é recusado com `FILTER_UNCHANGED`, sem versão nova.
B. Toda mudança pede a confirmação com as contagens, afrouxe ou não; salvar valores iguais cria uma versão nova igual à anterior.
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Como provar, antes dos convites, que a fonte real (CoinGecko) alimenta o filtro v1 (amostra gravada)?

A. Na Geração de Código, um comando de gravação (`scripts/record-coingecko-sample.sh`) lê uma vez a listagem da CoinGecko com a chave do `.env` de quem roda e salva a amostra no repositório (`apps/api/src/test/resources/discovery/coingecko-sample.json`, só dados públicos de mercado, sem carteira nem dado pessoal). Um teste comum da CI passa a amostra pelo leitor da CoinGecko e pelo filtro v1 e falha se nenhum token passa, listando a cobertura de cada um dos cinco campos. Como o `.env` local não tem a chave, o fundador roda o comando uma vez antes dos convites; até lá, a pendência fica registrada como as SP do `validation-report.md` e bloqueia os convites, e o teste entra junto com a amostra. Se a amostra mostrar um campo sem cobertura, o fundador decide o ajuste antes dos convites.
B. Sem arquivo gravado: a tela M9 ganha a seção "Cobertura da fonte", que lê a listagem atual do scanner (na mainnet, a CoinGecko), mostra quantos tokens têm cada campo conhecido e quantos passam na versão vigente, e audita a conferência; o fundador confere na janela da mainnet antes dos convites.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
