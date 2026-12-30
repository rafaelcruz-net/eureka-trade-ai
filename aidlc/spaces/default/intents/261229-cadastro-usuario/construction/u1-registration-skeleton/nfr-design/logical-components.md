# Componentes lógicos: U1 `u1-registration-skeleton`

Fontes: `security-design.md`, `performance-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `contract-summary.md` C1, C7, C8, C11 e C12 e `functional-spec.md`.

## Inventário

| Componente | Onde | O que faz | Desenho |
|---|---|---|---|
| Entrada da conferência | `identity.web` | caminho, trava, limite, tamanho e log | SD-1, SD-2, OD-2 |
| Controlador da conferência | `identity.web` | lê o corpo e traduz o resultado | SD-1, SD-7 |
| Serviço do cadastro | `identity.domain.registration` | usa as conferências e grava | SD-5, RD-1 |
| Conferências do cadastro (`RegistrationChecks`) | `identity.domain.registration` | campos, idade e e-mail, sem repositório | SD-7 |
| Tentativas do convite | `identity.domain.ratelimit` | conta e recusa antes de gravar a conta | SD-2, SD-5 |
| Regras de campo | `identity.domain.registration` | nome, país, data e CPF, sem depender de web nem banco | SD-3, PD-1 |
| Cifra do CPF | `identity.infra`, pacote próprio | cifra, marca e máscara | SD-3, PD-3 |
| Chaves e conferência da subida | `identity.infra` | lê e valida a configuração | SD-4, RD-5 |
| Marca do corpo | `identity.infra` | pronta e testada; a U4 é a primeira a usar | SD-4 |
| Repositório do cadastro | `identity.infra` | grava, lê e apaga a linha | ED-1, RD-2 |
| `RegistrationErasure` | `identity.api` | apaga o cadastro e o e-mail do convite | SD-9 |
| Linha de log da criação | `identity.web` | recusa numa entrada por convite | OD-2 |
| Limpeza dos pedidos | `privacy` | troca os textos e o contato | SD-9 |
| `EmailAddress` | `shared` | regra única de e-mail, antes em `waitlist` | SD-5 |
| Corpo limitado | `shared.web` | leitura com limite, para duas rotas | SD-1 |
| Métricas do cadastro | `identity.web` | três contadores | OD-1 |
| Validador da auditoria | `audit` | recusa dado do cadastro | SD-6 |
| Formulário do convite | `apps/web`, feature do convite | telas 1 a 7 e 18 | SD-8, RD-3 |
| Semeadores | `identity.infra`, perfil de teste | cadastro da conta do smoke e e-mail dos convites | PD-4 |
| Spec da fatia | `apps/web/e2e/user-registration` | prova o caminho inteiro | SD-6, SD-8 |

## Fronteiras

- O domínio do cadastro não depende de Spring, web nem banco. Uma regra do ArchUnit cobre o pacote.
- `privacy` só conhece `RegistrationErasure`. Nenhum outro módulo lê `user_registration`.
- `waitlist` e `identity` usam `EmailAddress` de `shared`, sem depender um do outro.

## O que cai junto

| Falha | Alcance |
|---|---|
| Conferência | só a entrada de gente nova; login e saque continuam |
| Chaves | a API não sobe; a tarefa anterior continua no ar durante a troca |
| Banco | toda a API, como hoje |

## Recursos compartilhados

| Recurso | Uso novo |
|---|---|
| Conexões do banco (20) | nenhuma a mais por criação; uma curta por conferência |
| Tarefas agendadas | nenhuma; a limpeza das janelas usa a tarefa de hoje |
| Memória da API | menos de 20 MB para os dois limites |

## Requisitos atendidos

| Requisito | Onde está o desenho |
|---|---|
| NFR1.1 | SD-3 AES-256-GCM com valor aleatório por cifra |
| NFR1.2 | SD-3 autenticação com conta e versão da chave |
| NFR1.3 | SD-3 marca HMAC-SHA-256 com chave própria |
| NFR1.4 | SD-3 colunas cifradas e SD-9 busca em todas as colunas |
| NFR1.5 | SD-3 CpfVault é a única a ler os dígitos, por regra do ArchUnit |
| NFR1.6 | SD-4 conferência das chaves na subida |
| NFR1.7 | SD-4 conferência da política vigente |
| NFR1.8 | SD-4 chaves só no processo api |
| NFR2.1 | SD-6 objetos, erros e log sem valores |
| NFR2.2 | SD-6 banco sem valores de parâmetros |
| NFR2.3 | SD-6 erro só com o nome do campo |
| NFR2.4 | SD-6 validador da auditoria |
| NFR2.5 | SD-6 SensitiveValueScanner |
| NFR2.6 | SD-5 criação sem registro de repetição; SD-1 chave só conferida no formato |
| NFR2.7 | SD-7 conferência sem acesso aos cadastros |
| NFR2.8 | SD-9 exclusão na mesma transação e na repetição |
| NFR2.9 | SD-9 cópias de segurança por até 7 dias |
| NFR3.1 | SD-8 formulário só no estado da página |
| NFR3.2 | SD-8 no-store na página e nas respostas |
| NFR3.3 | SD-8 nada no console |
| NFR3.4 | SD-8 CSP sem mudança e nenhum pacote novo |
| NFR4.1 | SD-5 tenant e conta fora do corpo; SD-10 nenhuma rota devolve cadastro |
| NFR4.2 | SD-10 registro de rotas, contrato e listas fechadas |
| NFR4.3 | SD-10 filtro por tenant e conta |
| NFR5.1 | SD-10 saque e leitura sem mudança, com teste de conta sem cadastro |
| NFR6.1 | SD-2 limite da conferência por IP |
| NFR6.2 | SD-2 e SD-5 tentativa contada antes de gravar a conta |
| NFR6.3 | SD-1 caminho normal e corpo limitado |
| NFR6.4 | SD-5 comparação no servidor; SD-7 e-mail fora das respostas |
| NFR6.5 | SD-5 criação repete as conferências |
| NFR6.6 | SD-2 e ED-4 janelas de até 10.000 entradas |
| NFR7.1 | PD-1 orçamento da criação e PD-4 cenário u3 |
| NFR7.2 | PD-2 conferência com uma leitura |
| NFR7.3 | PD-4 cenário u3 sem erro |
| NFR7.4 | PD-3 custo da cifra |
| NFR7.5 | PD-4 relatório com memória e coletor |
| NFR7.6 | PD-5 nenhuma leitura nova nas rotas com sessão |
| NFR7.7 | ED-1 índices da tabela |
| NFR7.8 | ED-2 conexões |
| NFR7.9 | ED-3 disputa só no mesmo CPF |
| NFR8.1 | RD-1 transação única |
| NFR8.2 | RD-2 índice único decide |
| NFR8.3 | RD-3 sem repetição automática |
| NFR8.4 | RD-4 migração só de acréscimo |
| NFR8.5 | RD-5 ligar e desligar |
| NFR8.6 | SD-9 e RD-7 exclusão inteira e repetível |
| NFR8.7 | OD-5 indicador das rotas |
| NFR8.8 | RD-3 espera de 15 s na tela |
| NFR9.1 | SD-8 formulário com os campos do kit e spec por teclado |
| NFR9.2 | SD-8 só cores do tema, com o teste de contraste de hoje |
| NFR9.3 | SD-8 página conferida em 360 px no spec |
| NFR10.1 | OD-1 concluídos depois da confirmação |
| NFR10.2 | OD-1 recusas pelos quatro motivos |
| NFR10.3 | OD-1 falhas ao decifrar |
| NFR10.4 | OD-2 linha de log da conferência e da recusa na criação |
| NFR10.5 | OD-1 métrica de limite com os alvos novos |
| NFR10.6 | OD-3 eventos |
| NFR11.1 | logical-components: domínio puro, com testes antes do código |
| NFR11.2 | logical-components: componentes cobertos por JaCoCo e Jest |
| NFR11.3 | PD-4 e logical-components: spec novo, casos de hoje mantidos |
| NFR11.4 | PD-4 pessoas e CPFs sintéticos |
| NFR11.5 | SD-10 listas fechadas |
