# Decisões de arquitetura

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`), `stories.md` (estágio `user-stories/`), `architecture.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`, `team-practices.md` (estágio `practices-discovery/`).
- Respostas: `domain-design-questions.md` Q1 a Q4; `user-stories-questions.md` Q3 e Q4.
- Catálogo em `components.md` deste estágio.

## ADR-001: Dois módulos novos, lista de espera e contagem de visitas

- **Status**: Aceita, 2026-12-21.
- **Context**: o pedido de convite guarda e-mail, com prazo de 90 dias, trava até a política e regras de pedido único; a contagem de visitas não guarda dado pessoal e não depende da trava (`stories.md` US5.1, US6.2). A API é um monólito modular com fronteiras conferidas por ArchUnit.
- **Decision**: criar os módulos `waitlist` (componente Waitlist) e `sitevisits` (componente SiteVisits), cada um com a própria tabela, rota pública, regra ArchUnit e entrada no registro de rotas [Q1].
- **Consequences**: o módulo com dado pessoal fica pequeno e fácil de auditar; a contagem pode mudar sem tocar no pedido. Em contrapartida, são duas regras ArchUnit, duas entradas de CORS e duas rotas nas listas fechadas.
- **Alternatives Rejected**: um módulo só do site, com pedidos e visitas: misturaria dado pessoal com dado anônimo e faria a trava alcançar a contagem.

## ADR-002: A lista de espera coordena a emissão do convite

- **Status**: Aceita, 2026-12-21.
- **Context**: emitir o convite e apagar o pedido têm de acontecer juntos (FR3.2, AC3.1.3). Os convites são do `identity`, que hoje não conhece a lista de espera.
- **Decision**: a Waitlist abre a transação, chama a emissão de convite pela interface pública do `identity` dentro dela e apaga o pedido; uma falha desfaz as duas coisas. A emissão do `identity` passa a aceitar participar da transação de quem chama, com as mesmas regras de hoje [Q2].
- **Consequences**: a dependência vai num só sentido (Waitlist → Identity), e o pedido nunca sobrevive ao convite. A emissão do `identity` precisa ser segura para rodar dentro de outra transação (auditoria pela saída, sem efeito fora do banco).
- **Alternatives Rejected**: o `identity` chamando uma porta da lista de espera, o que criaria dependência do núcleo para um módulo de site; e um evento "convite emitido", que deixaria o pedido viver depois do convite por um intervalo, contra a política.

## ADR-003: A contagem de visitas é um POST com Idempotency-Key

- **Status**: Aceita, 2026-12-21.
- **Context**: o `IdempotencyKeyFilter` exige `Idempotency-Key` em todo `POST` sob `/api/v1/`; a contagem não pode gravar cookie nem IP (C-10).
- **Decision**: o site manda um `POST` com a chave gerada no navegador; o CORS da rota libera o cabeçalho; nenhuma isenção nova no filtro [Q3].
- **Consequences**: o filtro continua sem exceção. A chave é exigida e não é guardada, então uma chamada repetida contaria de novo; o site nunca repete [corrigido no desenho funcional da U6, Q1]. Cada visita custa um preflight de CORS a mais; o `sendBeacon` fica fora.
- **Alternatives Rejected**: `sendBeacon` sem a chave, com isenção registrada no filtro, que abriria a primeira exceção ao mecanismo comum; e um `GET` com efeito, que caches e pré-carregamentos poderiam disparar.

## ADR-004: Linhas do catálogo de retenção valem a partir de uma versão dos textos

- **Status**: Aceita, 2026-12-21.
- **Context**: o `RetentionConformanceTest` exige que o `retention.tsv` de cada versão não legacy seja igual ao `RetentionCatalog`; as pastas v2 e v3 não mudam, e a linha do pedido de convite entra na v4 ou na v5 (FR6.2).
- **Decision**: cada linha do catálogo ganha a versão a partir da qual vale; o teste compara cada versão só com as linhas que valem para ela [Q4].
- **Consequences**: as versões antigas continuam conferidas e imutáveis, e uma linha nova entra sem reescrever o passado. O catálogo ganha um campo e o teste fica um pouco mais complexo.
- **Alternatives Rejected**: conferir só a vigente e a próxima, perdendo a conferência das versões antigas; e mudar o `retention.tsv` de v2 e v3, contra a regra de que texto publicado não muda.

## ADR-005: Trava da rota do pedido de convite por configuração

- **Status**: Aceita, 2026-12-21.
- **Context**: a API com a rota nova pode chegar à mainnet antes de a política vigente ter a finalidade "pedido de convite", e qualquer cliente HTTP chama a rota direto (R-01 da revisão dos requisitos).
- **Decision**: uma configuração da API, desligada por padrão, liga a rota; desligada, a rota responde como inexistente e nada é guardado. Ligá-la é uma implantação própria, depois da aprovação do advogado. O perfil de teste a liga [`user-stories-questions.md` Q3].
- **Consequences**: o e-mail só é coletado com a finalidade declarada; a contagem de visitas fica fora da trava. É mais uma configuração a ligar na publicação, que entra na lista de condições.
- **Alternatives Rejected**: travar também a contagem (sem dado pessoal, não precisa); e nenhuma trava, dependendo só da ordem das publicações.

## ADR-006: Sem limite por e-mail no pedido de convite

- **Status**: Aceita, 2026-12-22. Substitui a decisão de 2026-12-21, que contava 3 tentativas por hora por e-mail, em memória e com hash.
- **Context**: a revisão do desenho funcional da U1 mostrou que o limite por e-mail revela quem pediu na última hora: o envio de quem testa é recusado mais cedo quando o dono do e-mail já enviou. Isso contradiz FR2.5.
- **Decision**: a rota tem só o limite por IP (5 por minuto) e o pedido único por e-mail [`functional-design-questions.md` da U1, Q3].
- **Consequences**: nem o hash do e-mail fica na memória, e a resposta é a mesma para qualquer e-mail. Quem troca de IP pode repetir o mesmo e-mail, sem criar outro pedido; um alerta avisa sobre volume fora do normal.
- **Alternatives Rejected**: responder "recebido" sem gravar acima do limite, que guarda o hash sem proteger mais; e manter a recusa visível, que revela quem pediu.

## ADR-007: Site estático em app próprio, com a CSP gerada no build

- **Status**: Aceita, 2026-12-21.
- **Context**: o site é estático no S3 e no CloudFront, sem servidor e sem nonce; a CSP precisa ser a mesma no servidor local da fatia e no CloudFront (C-03, `team.md#Code Style`).
- **Decision**: o site é o app `apps/site` (CommercialSite) e o cálculo da CSP é um componente próprio do build (SiteSecurityPolicy), que escreve um único arquivo lido pelo servidor local e pelo Terraform.
- **Consequences**: a CSP nunca diverge entre os ambientes e é testada sobre a saída real. O gerador do site é escolhido no desenho dos requisitos não funcionais, pelo critério de R-01, sem mudar este desenho.
- **Alternatives Rejected**: servir o site pelo `apps/web` com nonce, que exigiria servidor e misturaria o site com o app; e escrever a CSP à mão no Terraform, que divergiria dos hashes gerados.

## ADR-008: O resumo de conversão fica na administração

- **Status**: Aceita, 2026-12-21.
- **Context**: o resumo junta visitas (SiteVisits) e pedidos (Waitlist) (FR5.4); fazer um módulo ler o outro criaria dependência entre eles.
- **Decision**: o módulo `administration` monta o resumo lendo os dois pelas interfaces públicas.
- **Consequences**: Waitlist e SiteVisits continuam independentes; a administração ganha uma leitura nova, só para o ADMIN.
- **Alternatives Rejected**: o resumo na lista de espera, lendo a contagem, o que ligaria o módulo com dado pessoal ao de medição.
