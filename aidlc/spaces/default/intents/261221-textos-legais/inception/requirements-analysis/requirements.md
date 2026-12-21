# Requisitos — textos legais para o lançamento (`261221-textos-legais`)

Escopo `express`, profundidade Minimal, projeto brownfield. Pedido do fundador: "criar os textos de termo de uso e politica de privacidade, dado que não tem nenhum texto real, crie e os textos para eu aprovar antes do lancamentos" [desc].

## Análise da intenção

O fundador quer textos legais que possa aprovar e publicar no lançamento do beta. A leitura do código mostrou que já existe um texto real, a v3 (vigente desde 2026-11-20), mas faltam nele os itens que um texto de lançamento exige, e alguns trechos divergem do que o produto faz. A meta é uma versão nova, a **v4**, que revisa e completa a v3 [Q1], identifica a Cubo Tecnologia como controladora [Q11] e descreve com verdade o PAPER, o REAL e o tratamento de dados pessoais, pronta para o fundador aprovar e publicar.

## Requisitos funcionais

### FR1 — Versão nova v4 do catálogo legal
- **FR1.1** Os textos entram numa pasta nova, `apps/api/src/main/resources/terms/v4/`, com os mesmos arquivos da v3 (`terms.txt`, `terms-summary.txt`, `risk-notice.txt`, `privacy.txt`, `privacy-summary.txt`, `retention.tsv`, `version.properties`). A pasta da v3 não muda: um texto novo é sempre uma pasta nova [código: `version.properties` da v3].
- **FR1.2** A v4 é revisão e complemento da v3: mantém o que está certo, corrige as divergências do FR4 e acrescenta as seções do FR2 e do FR3 [Q1].
- **FR1.3** A v4 já sai publicável, com `legalReviewedBy` registrando o fundador como revisor e `legalReviewedAt` na data da aprovação dele [Q8]. A data de vigência (`effectiveAt`) é uma data futura, 2027-06-01, que o fundador troca pela data real antes do lançamento; até essa data, a v3 continua vigente [Q11].
- **FR1.4** Quando a v4 entrar em vigor, todos os convidados precisam aceitar de novo, como o produto já faz hoje. A exceção continua valendo: a leitura da carteira do bot e o saque seguem disponíveis sem o novo aceite (`team.md`).

### FR2 — Termos de uso: seções novas
- **FR2.1** Identificação da controladora e prestadora do serviço: Cubo Tecnologia, CNPJ 55.534.251/0001-48, Rua dos Macaxas, 130, com o e-mail de contato administrativo@cubotecnologia.com.br [Q11].
- **FR2.2** Idade mínima de 18 anos e capacidade civil plena [Q3].
- **FR2.3** Lei brasileira e foro do domicílio do usuário, como o Código de Defesa do Consumidor prevê [Q3].
- **FR2.4** Limitação de responsabilidade: sem garantia de lucro nem de detecção de fraude, perdas no REAL por conta do usuário, dado de mercado que pode faltar ou atrasar, rede Solana e serviços de terceiros fora do controle da controladora, sem excluir o que a lei não permite excluir.
- **FR2.5** Suspensão e encerramento da conta: quando a controladora pode suspender (uso indevido, risco de segurança, ordem legal, fim do beta), como o usuário encerra a conta e o que acontece com os fundos do REAL. O saque para a carteira principal continua disponível em qualquer caso.
- **FR2.6** Propriedade intelectual do software, da marca e dos textos.
- **FR2.7** Mudanças nos termos: uma versão nova sempre pede novo aceite antes de qualquer outra rota, com a exceção do FR1.4.
- **FR2.8** Contato: o mesmo e-mail do FR2.1.

### FR3 — Política de privacidade: seções novas e completas
- **FR3.1** Controladora: os dados do FR2.1.
- **FR3.2** Encarregado (DPO): "Admin", com o e-mail administrativo@cubotecnologia.com.br [Q11].
- **FR3.3** Direitos do titular, a lista completa da LGPD (art. 18): confirmação, acesso, correção, anonimização, bloqueio ou eliminação, portabilidade, informação sobre compartilhamento, revogação do consentimento e reclamação à ANPD.
- **FR3.4** Portabilidade só no texto: o titular pede pelo tipo "outro" dos pedidos de titular e recebe os dados num arquivo legível por máquina. O código não muda [Q7].
- **FR3.5** Operadores pelo nome, cada um com a finalidade [Q4, Q10]:
  - AWS: hospedagem, na região dos EUA (`us-east-1`), com transferência internacional;
  - CoinGecko: preços de mercado;
  - Jupiter: roteamento das trocas do REAL;
  - Helius e QuickNode: acesso à rede Solana (RPC).
- **FR3.6** Transferência internacional: os dados ficam nos EUA (AWS), com as salvaguardas descritas.
- **FR3.7** A tabela de retenção (`retention.tsv`) continua igual ao `RetentionCatalog` do módulo de privacidade, linha por linha.

### FR4 — Correções das divergências entre a v3 e o produto
- **FR4.1** Armazenamento no navegador: além do cookie `mt_refresh`, a política cita a escolha do tema (`localStorage`, `memetrade.theme`) e o aceite do convite em andamento (`sessionStorage`, `memetrade.invite.acceptance`), com a finalidade e a duração de cada um.
- **FR4.2** A anonimização da conta apaga o feedback da pessoa na hora (migração 0015).
- **FR4.3** A marca nos textos legais é "MemeTrade", igual ao resto do app; "MemeTrade Analytics" sai [Q6].

### FR5 — Faixa fixa das páginas legais
- **FR5.1** A faixa "Ambiente de testes PAPER: todas as operações do beta são simuladas e nenhuma usa dinheiro real" sai das páginas `/termos` e `/privacidade` nos dois apps (`apps/web` e `apps/admin`). Os textos dessa faixa saem dos catálogos [Q5].

### FR6 — Configuração da implantação
- **FR6.1** As variáveis da política na implantação ficam com os valores reais:
  - `MEMETRADE_LEGAL_DPO_EMAIL` = administrativo@cubotecnologia.com.br;
  - `MEMETRADE_LEGAL_STORAGE_LOCATION`: EUA, AWS `us-east-1`;
  - `MEMETRADE_LEGAL_INTERNATIONAL_TRANSFER`: o texto da transferência do FR3.6.

  Esses valores entram no `terraform.tfvars` de exemplo ou na documentação da implantação, nunca num `*.tfvars` versionado com segredo. Sem essas variáveis, a produção volta a servir a v1, que é provisória.

## Requisitos não funcionais

- **NFR1 — Testes legais verdes:** os testes de conteúdo e de ativação do catálogo continuam verdes e ganham os equivalentes da v4:
  - âncoras exigidas pelo `LegalTextContentTest`, as palavras "paper" e "simulad" e os prazos "12 meses", "180 dias", "30 dias" e "24 horas";
  - de 5 a 7 tópicos nos resumos;
  - a lista de termos proibidos (`TermsProhibitedTermsTest`);
  - o `RetentionConformanceTest`.

  Nenhum caso existente é apagado; os testes `TermsV3*` continuam valendo para a v3.
- **NFR2 — Ativação por data:** um teste confere que, com o relógio antes de `effectiveAt`, a v3 continua vigente e, depois dessa data, a v4 passa a valer. O teste usa um relógio injetável.
- **NFR3 — Sem promessas proibidas:** nenhum texto promete lucro nem garantia de detecção de fraude, e nenhum texto pede frase secreta ou chave privada (`project.md`, Forbidden).
- **NFR4 — Legibilidade:** português do Brasil, frases curtas, os títulos das seções como hoje; os resumos são legíveis por quem não é da área.
- **NFR5 — Cobertura:** o piso de 80% de linhas do Jest e do JaCoCo continua valendo nos apps tocados.

## Restrições

- Textos de interface em português do Brasil; código e mensagens de commit em inglês (`team.md`).
- Os textos vêm do catálogo da API; o app não escreve texto legal direto no código (`team.md`, "Textos só no catálogo").
- A mudança da faixa (FR5) é visual e pequena; não muda a CSP nem os specs de ponta a ponta além da faixa.
- Commits direto em `main`, com a CI verde no fim (`team.md`).

## Premissas

- [assumption] Os textos aqui não substituem a revisão de um advogado. O fundador assume a revisão e é registrado como revisor [Q8].
- [assumption] O endereço "Rua dos Macaxas, 130" foi passado sem cidade, UF e CEP; o texto usa o endereço como foi dado e marca a falta como questão aberta.
- [assumption] "Admin" é o nome que o fundador quer mostrar para o encarregado.
- [assumption] A data de vigência 2027-06-01 é provisória, escolhida porque o fundador pediu "uma data futura".

## Fora do escopo

- Tipo novo de pedido "portabilidade" na API e nas telas [Q7].
- Revisão por advogado e a decisão da data real de vigência (são do fundador).
- Mudanças no fluxo de aceite e de novo aceite, além da versão nova.
- Aviso de cookies separado: o site só usa um cookie essencial.

## Questões abertas

- Cidade, UF e CEP do endereço da Cubo Tecnologia, para completar o FR2.1 antes da vigência.
- Data real de vigência da v4.
- Revisão por advogado antes da vigência (recomendação, não requisito).

## Sources

- Initial description: `[desc]` "criar os textos de termo de uso e politica de privacidade, dado que não tem nenhum texto real, crie e os textos para eu aprovar antes do lancamentos".
- Workflow-selected scope: `[scope]` express.
- `[Q1]` a `[Q11]`: `requirements-analysis-questions.md` deste registro.
- Código: base de conhecimento `aidlc/spaces/default/codekb/eureka-trader-ai/` (varredura de 2026-12-20) e `developer-scan.md` da leitura do código.
- `team.md` e `project.md` da memória do espaço.
