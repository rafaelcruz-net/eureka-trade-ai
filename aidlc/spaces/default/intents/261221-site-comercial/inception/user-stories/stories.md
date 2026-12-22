# Histórias de usuário do site comercial

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`): FR1 a FR8 e NFR1 a NFR11.
- `business-overview.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`.
- `team-practices.md` (estágio `practices-discovery/`).
- `personas.md` deste estágio: P-01 Visitante, P-02 Fundador e a anti-persona.
- Respostas deste estágio: [Q1] personas, [Q2] divisão por área, [Q3] trava da rota do pedido, [Q4] valores dos pontos R-02 a R-05 da revisão dos requisitos.

## Visão geral

| Área | Histórias | Persona | Prioridade |
|---|---|---|---|
| 1. Página | US1.1 a US1.7 | Visitante | Must |
| 2. Pedido de convite | US2.1 a US2.4 | Visitante, Fundador | Must |
| 3. Guarda do pedido | US3.1 | Visitante | Must |
| 4. Lista de espera | US4.1 a US4.3 | Fundador | Must |
| 5. Contagem de visitas | US5.1, US5.2 | Fundador | Should |
| 6. Política | US6.1, US6.2 | Fundador | Must |
| 7. Infraestrutura | US7.1, US7.2 | Fundador | Should |
| 8. Textos prontos | US8.1 a US8.3 | Fundador | Must (US8.1, US8.3), Should (US8.2) |

Os requisitos não funcionais entram como critérios de aceite das histórias que afetam [Q2]. Os critérios de aceite usam Dado/Quando/Então.

## 1. Página

### US1.1 Entender o produto numa página só

Como Visitante, quero ler numa página só o que o MemeTrade faz, como funciona, a diferença entre o simulado e o real e como meu dinheiro fica protegido, para decidir se peço um convite.

- **Prioridade**: Must · **Requisitos**: FR1.1, FR1.4, FR1.6 · **Depende de**: nenhuma.
- **AC1.1.1** Dado o build do site, quando a página é aberta em 1440 px, então as seções aparecem na ordem do canvas (topo, chamada principal, "Em resumo", funcionalidades, como funciona, simulado e real, segurança, facilidades, perguntas, chamada final, rodapé), com um único h1 e um h2 por seção, menos "Em resumo", que tem nome acessível sem título visível.
- **AC1.1.2** Dada a prévia do app na chamada principal, quando ela é exibida, então ela mostra o rótulo visível "Exemplo ilustrativo".
- **AC1.1.3** Dado o catálogo de textos do site, quando a varredura de termos proibidos roda, então nenhum texto promete lucro ou garantia, e um termo plantado faz o teste falhar.
- **AC1.1.4** Dada a página nos dois temas, quando as capturas são comparadas com as pranchetas, então a tabela do resumo da Unit só lista desvios aprovados pelo Fundador.

### US1.2 Escolher o tema

Como Visitante, quero ver a página no tema claro ou no escuro e que a minha escolha valha na próxima visita, para ler do jeito que me é confortável.

- **Prioridade**: Must · **Requisitos**: FR1.2 · **Depende de**: US1.1.
- **AC1.2.1** Dada a primeira visita, quando a página abre, então ela está no tema claro.
- **AC1.2.2** Dado o tema escuro escolhido no botão "Tema escuro", quando a página é recarregada, então ela pinta já no tema escuro, sem mostrar o claro antes, e sem violação de CSP no navegador.
- **AC1.2.3** Dada uma escolha guardada ausente, inválida ou ilegível (armazenamento bloqueado), quando a página abre, então vale o tema claro, sem erro na tela.
- **AC1.2.4** Dado o script do tema do site, quando o teste de paridade roda, então ele usa a mesma chave (`memetrade.theme`), os mesmos valores e o mesmo texto do app; o site e o app guardam cada um a própria escolha, porque ficam em endereços diferentes [desenho funcional da U1, Q2].

### US1.3 Ler no celular

Como Visitante no celular, quero ler a página inteira sem arrastar para o lado, para entender o produto em qualquer tela.

- **Prioridade**: Must · **Requisitos**: FR1.3, FR1.4 · **Depende de**: US1.1.
- **AC1.3.1** Dada a página em 320 px, 360 px e 768 px, nos dois temas, quando a largura do documento é medida, então ela não passa a largura da janela.
- **AC1.3.2** Dada uma tela abaixo de 1120 px, quando a página abre, então ela está em coluna única [desenho funcional da U4, Q1], e o topo mostra a marca, o botão de tema, "Entrar" e "Pedir convite", sem os links das seções.
- **AC1.3.3** Dada a prévia do app e o bloco "Resultado por modo" numa tela estreita, quando não cabem, então eles empilham ou rolam dentro de uma região própria com nome acessível, e a página continua sem rolar para o lado.

### US1.4 Usar a página pelo teclado ou por leitor de tela

Como Visitante que usa só o teclado ou um leitor de tela, quero chegar a todo o conteúdo e ao formulário, para pedir o convite sem depender do mouse.

- **Prioridade**: Must · **Requisitos**: FR1.4, FR1.7, NFR2 · **Depende de**: US1.1.
- **AC1.4.1** Dada a página aberta, quando o Visitante aperta Tab pela primeira vez, então o foco vai ao link "Pular para o conteúdo", e ativá-lo leva o foco ao conteúdo principal.
- **AC1.4.2** Dada uma pergunta da seção de perguntas, quando o Visitante a ativa pelo teclado ou pelo toque, então ela abre ou fecha no lugar e anuncia se está aberta ou fechada.
- **AC1.4.3** Dada a página nos dois temas, quando o spec de ponta a ponta roda o axe, então não há nenhuma violação de WCAG 2.1 AA.
- **AC1.4.4** Dadas as duas paletas do site, quando o teste de contraste roda, então o texto tem pelo menos 4,5:1 e a borda de campo e o anel de foco pelo menos 3:1, inclusive nas mensagens de sucesso e de erro do formulário.

### US1.5 Ir para o app e para as páginas legais

Como Visitante, quero chegar à entrada do app e aos termos, à política de privacidade e ao aviso de risco a partir da página, para ler as regras antes de pedir.

- **Prioridade**: Must · **Requisitos**: FR1.5 · **Depende de**: US1.1.
- **AC1.5.1** Dado o link "Entrar", quando ele é ativado, então a entrada do app abre.
- **AC1.5.2** Dados os links "Termos de uso", "Política de privacidade" e "Aviso de risco", no rodapé e na frase do formulário, quando um deles é ativado, então abre a página pública correspondente do app.
- **AC1.5.3** Dado o "Pedir convite" do topo ou da chamada final, quando ele é ativado, então a página vai ao formulário (`#convite`) e o foco vai ao campo de e-mail.

### US1.6 Ler a página sem JavaScript

Como Visitante com JavaScript desligado, quero ler todo o conteúdo e saber por que não consigo pedir, para não achar que o site está quebrado.

- **Prioridade**: Must · **Requisitos**: FR1.8 · **Depende de**: US1.1.
- **AC1.6.1** Dado o JavaScript desligado, quando a página abre, então todas as seções aparecem.
- **AC1.6.2** Dado o JavaScript desligado, quando o Visitante chega ao lugar do formulário, então lê "Para pedir o convite, ative o JavaScript no navegador", e nenhum formulário que não funciona aparece.
- **AC1.6.3** Dado o JavaScript desligado, quando a página abre, então ela está no tema claro, sem erro.

### US1.7 Navegar sem ser rastreado

Como Visitante, quero que a página não carregue nada de terceiro nem rode script fora do que foi aprovado, para não ser rastreado e não correr risco de script injetado.

- **Prioridade**: Must · **Requisitos**: NFR1 · **Depende de**: US1.1, US1.2.
- **AC1.7.1** Dada a saída do build, quando a guarda da CSP roda, então ela falha se um script inline não tiver o hash SHA-256 na CSP, se a CSP tiver `'unsafe-inline'`, `'unsafe-eval'` ou outra origem, se houver atributo `style` ou `<style>` sem hash, ou se a página apontar para script, fonte, imagem ou folha de estilo de outra origem.
- **AC1.7.2** Dado o script do tema, quando o build roda, então o texto dele é igual ao aprovado, e a guarda falha se mudar.
- **AC1.7.3** Dada a página servida localmente com a CSP gerada no build, quando o spec de ponta a ponta a abre nos dois temas, então não há violação de CSP no navegador.
- **AC1.7.4** Dada a página aberta, quando as requisições do navegador são listadas, então nenhuma vai a outra origem além do próprio site e da API, e nenhum cookie é gravado.

## 2. Pedido de convite

### US2.1 Pedir convite com o meu e-mail

Como Visitante, quero deixar meu e-mail e receber a confirmação de que o pedido chegou, para entrar na lista do beta sem criar conta.

- **Prioridade**: Must · **Requisitos**: FR2.1, FR2.2, FR2.4, FR2.7, NFR5 · **Depende de**: US1.1, US6.2 (rota ligada).
- **AC2.1.1** Dado um e-mail válido (um `@` só, texto antes e depois dele, domínio com ponto, sem espaço nem caractere de controle, até 254 caracteres depois de tirar os espaços das pontas), quando o Visitante clica em "Pedir convite", então o botão mostra que o envio está em andamento, não aceita um segundo clique, e o formulário dá lugar a "Pedido recebido. Os convites saem aos poucos, sem data marcada.", que recebe o foco e é anunciada [Q4].
- **AC2.1.2** Dado um e-mail sem `@`, com dois `@`, com espaço no meio, com quebra de linha ou com 255 caracteres, quando o Visitante tenta enviar, então nada é enviado, a mensagem aparece junto do campo em texto e o foco vai ao campo; a API recusa os mesmos casos com `400` no formato `ProblemDetail` [Q4].
- **AC2.1.3** Dado ` Pessoa@Exemplo.com `, quando a API guarda o pedido, então guarda `pessoa@exemplo.com` e o instante em UTC, e nada mais (nem IP, nem navegador).
- **AC2.1.4** Dado o pedido vindo da origem do site, quando o navegador faz o preflight de CORS, então a API aceita só essa origem, só o método da rota, os cabeçalhos de que ela precisa (inclusive `Idempotency-Key`) e nenhuma credencial; outra origem é recusada, e nenhuma outra rota passa a aceitar a origem do site.

### US2.2 Pedir de novo sem expor quem já pediu

Como Visitante que já pediu, quero poder pedir de novo sem erro, e que ninguém descubra pelo site se um e-mail já está na lista.

- **Prioridade**: Must · **Requisitos**: FR2.5, FR2.6 · **Depende de**: US2.1.
- **AC2.2.1** Dado um pedido guardado para `pessoa@exemplo.com`, quando chega um pedido de ` Pessoa@Exemplo.com `, então nenhum pedido novo é guardado e a resposta e a mensagem na tela são iguais às do primeiro pedido.
- **AC2.2.2** Dados dois pedidos do mesmo e-mail ao mesmo tempo, quando a API os recebe, então só um pedido é guardado.
- **AC2.2.3** Dado um `POST` sem `Idempotency-Key`, quando a API o recebe, então recusa como as demais escritas; dado o mesmo `POST` repetido com a mesma chave, então nenhum pedido novo é guardado.
- **AC2.2.4** Dado um pedido repetido, quando o total diário de pedidos é atualizado, então ele não conta [Q4].

### US2.3 Saber quando o pedido não chegou

Como Visitante, quero saber em texto quando o pedido não chegou e o que fazer, para tentar de novo mais tarde sem perder o que digitei.

- **Prioridade**: Must · **Requisitos**: FR2.3, NFR4 · **Depende de**: US2.1.
- **AC2.3.1** Dada uma resposta `429 RATE_LIMITED`, quando ela chega, então a mensagem aparece acima do botão, em texto e não só em cor, diz para tentar de novo mais tarde, é anunciada, o e-mail continua no campo e o foco fica no botão.
- **AC2.3.2** Dado um erro 5xx, nenhuma resposta ou tempo esgotado, quando o envio termina, então aparece a mesma mensagem, com o mesmo foco e o e-mail no campo.
- **AC2.3.3** Dada a mensagem de falha na tela, quando o Visitante envia de novo e a API aceita, então a mensagem de falha some e aparece a de pedido recebido.

### US2.4 Proteger a rota pública contra abuso

Como Fundador, quero que as rotas públicas recusem abuso e nunca guardem nem registrem dado de quem chama, para a lista ter só pedidos de verdade e a política continuar verdadeira.

- **Prioridade**: Must · **Requisitos**: NFR3, NFR4, NFR6, NFR8 · **Depende de**: US2.1.
- **AC2.4.1** Dado o relógio injetável, quando o mesmo IP faz a 6.ª chamada ao pedido de convite no mesmo minuto, então recebe `429 RATE_LIMITED` com `Retry-After` no formato `ProblemDetail`, e depois do `Retry-After` é aceito de novo; o mesmo vale para a 61.ª chamada da contagem por IP no mesmo minuto.
- **AC2.4.2** Dados vários envios do mesmo e-mail, novo ou já na lista, quando a API responde, então a sequência de respostas é a mesma nos dois casos, e o e-mail só fica na tabela de pedidos, sem contador nem hash dele em memória ou em disco [desenho funcional da U1, Q3].
- **AC2.4.3** Dado um pedido com um e-mail e um IP conhecidos, quando os logs, as métricas, a auditoria e as respostas de erro das duas rotas são lidos, então nenhum contém o e-mail, o IP ou o corpo do pedido; o log só tem o modelo da rota.
- **AC2.4.4** Dadas as rotas novas, quando os testes de contrato e das listas fechadas rodam, então elas estão no `openapi-guest.yaml`, no `tenancy/route-registry.yml` como `GLOBAL`, e no `RouteRegistryTest`, no `U7ContractsTest` e no `GuestOpenApiContractTest`.
- **AC2.4.5** Dadas recusas por limite acima do valor configurado em uma hora, quando a regra de alerta de `infra/observability/` é avaliada, então ela dispara; o `promtool check rules` valida a regra, e a API expõe as métricas de pedidos aceitos, recusas por motivo, visitas contadas e execuções da limpeza.

## 3. Guarda do pedido

### US3.1 Ter meu e-mail apagado no prazo

Como Visitante, quero que meu e-mail seja apagado em 90 dias ou quando eu receber o convite, o que vier primeiro, para ele não ficar guardado além do que a política promete.

- **Prioridade**: Must · **Requisitos**: FR3.1, FR3.2, FR3.4 · **Depende de**: US2.1.
- **AC3.1.1** Dado um pedido feito há 90 dias menos 1 minuto e outro há 90 dias mais 1 minuto, quando a limpeza roda com o relógio injetável, então só o segundo é apagado, em lotes.
- **AC3.1.2** Dada a limpeza agendada, quando passa um dia, então ela rodou pelo menos uma vez [Q4].
- **AC3.1.3** Dado um pedido, quando o convite dele é emitido, então o pedido é apagado na mesma operação; se a emissão falha, o pedido fica.
- **AC3.1.4** Dado o catálogo de retenção, quando os testes de conformidade rodam (`RetentionConformanceTest`, `RetentionEnforcerDeclarationTest`), então o pedido de convite está com o prazo de 90 dias e a declaração da limpeza.

## 4. Lista de espera

### US4.1 Ver a lista de espera

Como Fundador, quero ver no admin os pedidos de convite com a data e o prazo de cada um, para decidir a quem mandar convite antes de o pedido sair.

- **Prioridade**: Must · **Requisitos**: FR4.1, FR4.2, FR4.3, FR4.7, FR4.9, NFR6, NFR9 · **Depende de**: US2.1.
- **AC4.1.1** Dado o papel ADMIN, quando o Fundador abre "Lista de espera" no menu do admin, então vê a tabela com e-mail, data do pedido e "Apagado em", com o texto "até" a data do pedido mais 90 dias, datas com dia, mês e ano no fuso do navegador, os mais antigos primeiro e paginação; outro papel não vê a tela [Q4].
- **AC4.1.2** Dada a lista carregando, quando a tela abre, então mostra o estado de carregamento; dada uma falha ao carregar, então mostra o erro em texto com "Tentar de novo" [Q4].
- **AC4.1.3** Dada a lista sem pedidos, quando a tela abre, então explica que os pedidos feitos no site aparecem ali.
- **AC4.1.4** Dado um e-mail guardado com marcação ou caracteres de controle, quando a tabela o mostra, então aparece como texto, sem ser interpretado.
- **AC4.1.5** Dada a tela em 360 px, quando é medida, então a tabela rola dentro de uma `TableScroll` com nome acessível e a página não rola para o lado; a captura da tela, nos dois temas, mostra o kit do admin sem mudança de visual.

### US4.2 Emitir o convite a partir do pedido

Como Fundador, quero emitir o convite direto de um pedido, com o e-mail à mão para mandar o link, para converter a lista em convidados sem perder ninguém.

- **Prioridade**: Must · **Requisitos**: FR4.4, FR4.6, FR4.8, FR3.2 · **Depende de**: US4.1.
- **AC4.2.1** Dado um pedido, quando o Fundador clica em "Emitir convite", então abre o diálogo de convite de hoje (tenant ativo e validade de 1 hora a 30 dias, com as mesmas recusas), mostrando o e-mail do pedido com "Copiar e-mail" e o aviso de que o pedido sai da lista quando o convite é emitido [Q4].
- **AC4.2.2** Dado o convite emitido, quando o diálogo mostra o link uma vez com "Copiar link", então o pedido já não está na lista, o convite não guarda o e-mail e a auditoria registra a emissão com o identificador do pedido, nunca o e-mail.
- **AC4.2.3** Dada a emissão em andamento, quando o Fundador clica de novo, então nada acontece; dada uma falha, então a mensagem em texto diz o que houve e o pedido continua na lista.
- **AC4.2.4** Dado um pedido que já saiu (outra aba ou a limpeza), quando o Fundador tenta emitir, então a tela avisa em texto e atualiza a lista.
- **AC4.2.5** Dada a linha que saiu, quando a lista atualiza, então o foco vai para a linha seguinte ou, se a lista ficou vazia, para o título da tela.

### US4.3 Apagar um pedido

Como Fundador, quero apagar um pedido à mão, com confirmação, para atender quem pede para sair da lista.

- **Prioridade**: Must · **Requisitos**: FR3.3, FR4.5, FR4.6, FR4.8 · **Depende de**: US4.1.
- **AC4.3.1** Dado um pedido, quando o Fundador clica em "Apagar" e confirma, então o pedido sai da lista e a auditoria registra o apagamento com o identificador do pedido, nunca o e-mail.
- **AC4.3.2** Dada a confirmação aberta, quando o Fundador cancela, então a lista fica como estava.
- **AC4.3.3** Dada uma falha ao apagar, quando ela acontece, então a mensagem em texto diz o que houve e a linha fica; dado um pedido que já saiu, então a tela avisa e atualiza a lista.
- **AC4.3.4** Dada a linha apagada, quando a lista atualiza, então o foco vai para a linha seguinte ou para o título da tela.

## 5. Contagem de visitas

### US5.1 Contar visitas sem rastrear ninguém

Como Fundador, quero contar as aberturas da página por dia sem cookie e sem IP, para medir o interesse sem contradizer a política.

- **Prioridade**: Should · **Requisitos**: FR5.1, FR5.2, FR5.3 · **Depende de**: US1.1.
- **AC5.1.1** Dada uma abertura da página, quando a chamada da contagem chega, então a visita conta no dia em UTC, e uma recarga conta de novo.
- **AC5.1.2** Dada a chamada da contagem, quando a tabela, a resposta e o log são lidos, então nenhum cookie é gravado e nenhum IP, navegador ou identificador é guardado.
- **AC5.1.3** Dado um cabeçalho de navegador que se declara robô, quando a chamada chega, então a visita não conta e o cabeçalho não é guardado.
- **AC5.1.4** Dada uma falha da contagem, quando ela acontece, então a página e o formulário funcionam igual e o navegador não repete a chamada.
- **AC5.1.5** Dada a trava do pedido de convite desligada, quando a página abre, então a contagem funciona igual [Q3].

### US5.2 Ver quantas visitas viram pedidos

Como Fundador, quero ver visitas, pedidos e conversão de hoje, dos últimos 7 dias e dos últimos 28 dias, para acompanhar o site e definir uma meta depois de 4 semanas.

- **Prioridade**: Should · **Requisitos**: FR5.4, FR5.5 · **Depende de**: US5.1, US4.1.
- **AC5.2.1** Dados totais conhecidos de visitas e pedidos, quando o resumo no topo da "Lista de espera" carrega, então mostra os três períodos, a conversão (pedidos ÷ visitas) e a nota de que o número é indicativo e de que os dias são em UTC.
- **AC5.2.2** Dado um período com zero visitas, quando o resumo mostra a conversão, então aparece "sem dados", nunca erro nem zero.
- **AC5.2.3** Dado um período com mais pedidos que visitas, quando o resumo mostra a conversão, então aparece o valor real (por exemplo, 120%) com a nota de número indicativo [Q4].
- **AC5.2.4** Dados pedidos já apagados, quando o resumo é calculado, então eles continuam no total diário de pedidos, que não guarda e-mail.
- **AC5.2.5** Dado o resumo carregando ou com falha, quando a tela abre, então mostra o estado de carregamento ou o erro em texto com "Tentar de novo", e a tabela da lista funciona igual [Q4].

## 6. Política

### US6.1 Levar ao advogado o texto da política com o pedido de convite

Como Fundador, quero o texto da política com a finalidade "pedido de convite" e a frase da contagem de visitas pronto para o advogado, para publicar o site sem contradizer o que prometo.

- **Prioridade**: Must · **Requisitos**: FR6.1, FR6.2, FR6.3 · **Depende de**: nenhuma.
- **AC6.1.1** Dado o texto revisto, quando o Fundador o lê, então ele diz que o dado é o e-mail, que o uso é só mandar o convite pela caixa de e-mail do Fundador, que a guarda é de 90 dias ou até o pedido virar convite, e que a contagem de visitas é por dia, sem cookie, sem IP e sem identificar a pessoa.
- **AC6.1.2** Dada a aprovação do advogado antes de 2027-01-01, quando o texto entra, então entra na v4, com a linha do pedido no `retention.tsv` dela.
- **AC6.1.3** Dada a aprovação depois de 2027-01-01, quando o texto entra, então vira a v5, com o novo aceite que o app já exige, e a v4 fica com o texto aprovado hoje.
- **AC6.1.4** Dada a frase do formulário, quando o Visitante ativa o link da política, então abre a página da política de privacidade do app.

### US6.2 Ligar o pedido de convite só com a política aprovada

Como Fundador, quero que o pedido de convite só funcione e o site só seja publicado depois de o advogado aprovar a política, para não coletar e-mail com uma finalidade que a política ainda não declara.

- **Prioridade**: Must · **Requisitos**: FR6.4 · **Depende de**: US6.1.
- **AC6.2.1** Dada a configuração padrão da API, quando qualquer cliente chama a rota do pedido de convite, então ela responde como rota inexistente e nada é guardado [Q3].
- **AC6.2.2** Dada a configuração ligada numa implantação própria, quando o Visitante pede convite, então a rota funciona como em US2.1.
- **AC6.2.3** Dada a configuração desligada, quando a contagem de visitas é chamada, então ela funciona normalmente [Q3].
- **AC6.2.4** Dado o fluxo de publicação do site, quando o Fundador vai publicar, então a lista de condições inclui a aprovação do advogado e a configuração ligada na API.

## 7. Infraestrutura

### US7.1 Ter a infraestrutura do site escrita e testada

Como Fundador, quero o Terraform do site escrito e testado, sem aplicar, para publicar quando a política e a API estiverem prontas, dentro do orçamento.

- **Prioridade**: Should · **Requisitos**: FR7.1, FR7.2, NFR11 · **Depende de**: US1.7 (arquivo da CSP).
- **AC7.1.1** Dado o Terraform do site, quando os testes de `infra/terraform/tests/` rodam, então conferem um bucket S3 privado lido só pelo CloudFront, o CloudFront com a política de cabeçalhos que leva a CSP gerada no build, o certificado para o domínio raiz e o `www`, os registros de DNS e o redirecionamento do `www`, na conta `mainnet` em `us-east-1`.
- **AC7.1.2** Dado o Terraform, quando o `terraform validate` e o Checkov rodam à mão, então passam, e o resultado fica no resumo da Unit; nenhum `plan` contra a conta real e nenhum `apply` acontecem.
- **AC7.1.3** Dada a estimativa de custo do desenho da infraestrutura, quando somada ao custo de hoje, então cabe no teto de US$ 400 por mês.

### US7.2 Publicar e voltar o site com segurança

Como Fundador, quero o texto pronto do workflow de publicação, com rollback e smoke, para publicar o site num passo e voltar se algo der errado.

- **Prioridade**: Should · **Requisitos**: FR7.3 · **Depende de**: US7.1.
- **AC7.2.1** Dado o texto pronto, quando o Fundador o lê, então ele envia a saída do build ao S3, invalida o CloudFront e usa credencial AWS por OIDC restrita ao bucket e à invalidação.
- **AC7.2.2** Dada uma publicação, quando ela termina, então está marcada com o SHA do commit, e o rollback publica de novo a saída do SHA anterior e invalida o cache.
- **AC7.2.3** Dado o smoke do site, quando ele roda depois da publicação, então confere que a página abre no domínio raiz com a CSP no cabeçalho, que o `www` redireciona e que o formulário chega à API; a publicação só termina com o smoke verde.

## 8. Textos prontos

### US8.1 Ter o site na CI

Como Fundador, quero os textos prontos do job `site`, do `pnpm audit` do site e da entrada do Dependabot, para aplicá-los antes do ponto de controle do esqueleto e ter o site coberto pelos mesmos portões dos outros apps.

- **Prioridade**: Must · **Requisitos**: FR8.1, NFR10 · **Depende de**: nenhuma.
- **AC8.1.1** Dado o texto do job `site`, quando o Fundador o aplica, então o job instala pelo lockfile, roda lint, formatação, tipos, Jest com o piso de 80% de linhas, o build estático e a guarda da CSP.
- **AC8.1.2** Dados os textos do `security` e do Dependabot, quando aplicados, então o `pnpm audit` do `apps/site` roda e a entrada npm de `/apps/site` tem a espera de 5 dias.
- **AC8.1.3** Dado o `apps/site`, quando o Jest roda, então passam os testes de contraste, de paridade do tema, das fontes e do script do tema com o `apps/web`, o `font-guard`, os termos proibidos e a lista fechada de `dependencies`.
- **AC8.1.4** Dados os testes do pedido único por e-mail, da guarda de 90 dias e do apagamento ao virar convite, quando o histórico do código é lido, então eles vieram antes do código que atendem.
- **AC8.1.5** Dado o fim de cada parte, quando os casos do `verify.sh` são contados, então não há perda em relação à referência medida no commit de partida.

### US8.2 Ter as capturas do site

Como Fundador, quero o texto pronto do workflow manual de capturas do site, para comparar a página com as pranchetas em cada parte.

- **Prioridade**: Should · **Requisitos**: FR8.2 · **Depende de**: US1.1.
- **AC8.2.1** Dado o texto pronto, quando aplicado e disparado à mão, então a suíte própria do `apps/site` fotografa a página nos dois temas, em 1280 px e 360 px, no Chromium, no Firefox e no WebKit.
- **AC8.2.2** Dado um run, quando termina, então o resumo da Unit registra o tempo, as telas e o SHA, e a tabela por prancheta lista captura, prancheta e desvios.

### US8.3 Medir a carga das rotas públicas

Como Fundador, quero um cenário de carga das duas rotas públicas, para publicar a API com essas rotas só com a carga verde no mesmo SHA.

- **Prioridade**: Must · **Requisitos**: FR8.3, NFR7 · **Depende de**: US2.1, US5.1.
- **AC8.3.1** Dado o cenário novo em `scripts/load/`, quando o teste `node:test` dele roda, então passa, e o texto pronto para o `load-test.yml` sai junto.
- **AC8.3.2** Dados 20 usuários simultâneos, quando o cenário roda, então o p95 de cada rota fica em até 1 s, e o relatório registra as pausas do GC e o heap usado, sem portão.

## Dependências

- US1.1 é a base da página; US1.2 a US1.7 dependem dela.
- US2.1 depende de US6.2 para funcionar fora do ambiente local; no ambiente local e na CI a configuração é ligada pelo perfil de teste.
- US3.1, US4.1 e US5.1 dependem do pedido e da contagem existirem; US4.2, US4.3 e US5.2 dependem da lista.
- US7.1 depende do arquivo da CSP gerado no build (US1.7).

## INVEST

- **Independentes**: cada história entrega algo que se vê ou se testa sozinho; as dependências acima são de ordem, não de mistura de escopo.
- **Pequenas**: nenhuma história passa de 5 critérios de aceite; a página foi dividida por tema, celular, teclado, links, sem JavaScript e segurança.
- **Testáveis**: cada critério tem um resultado que se confere num teste de unidade, de integração, de ponta a ponta ou na revisão das capturas.
- **Exceções**: US7.1, US7.2 e US8.1 a US8.3 são histórias do Fundador sobre a operação do produto; o valor delas é publicar e manter o site com os mesmos portões dos outros apps [Q2].

## Assumptions & Open Questions

- [assumption] No ambiente local e na CI, a configuração da trava do pedido de convite fica ligada pelo perfil de teste, para os specs de ponta a ponta exercitarem a rota.
- As questões abertas do `requirements.md` (gerador do site, formato da chamada da contagem, conformidade de retenção com v2 e v3, marcas de robô, valor do alerta) continuam para o desenho.
