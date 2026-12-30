# Como as telas do cadastro funcionam

Fontes: `mockups.md`, `stories.md`, `requirements.md` e `team-practices.md`. O número entre parênteses é o da prancheta. Em todas as peças, o contraste de texto é de pelo menos 4,5:1.

## Formulário do cadastro

| Field | Value |
|---|---|
| Component | `RegistrationForm` |
| Description | Pede os dados na entrada (1) e de quem já tem conta (8) |
| Category | input |

### States

| State | Description | Trigger |
|---|---|---|
| default | Campos vazios, país Brasil já escolhido | abrir a tela |
| fora do Brasil | Campo CPF some; o valor dele é descartado | escolher outro país |
| loading | Botão desativado: "Conferindo os seus dados…" | enviar |
| error de campo | Resumo "Confira N campos." e o texto em cada campo | recusa do navegador ou do servidor |
| menor de 18 | A tela 4 toma o lugar do formulário | recusa por idade, só na entrada |
| limite | "Muitas tentativas. Tente de novo em N s." | resposta `429` |
| error técnico | Aviso com "Tentar de novo"; os dados ficam | servidor sem resposta |
| recusado | Tela 9 | idade ou CPF repetido em quem já tem conta |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| mode | `invite` ou `existing` | yes | — | Muda a ajuda do e-mail, o botão e a frase sobre a assinatura |
| values | object | yes | vazio | Fica só no estado da página |
| onSubmit | function | yes | — | Pede a conferência ao servidor |

### Campos e textos de erro

| Campo | Ajuda | Erro |
|---|---|---|
| Nome completo | Para saber quem usa a conta. | Escreva o seu nome completo. |
| E-mail (entrada) | Use o mesmo e-mail que recebeu o convite. | E-mail inválido. Confira o endereço. / Use o e-mail que recebeu o convite. |
| E-mail (quem já tem conta) | Para falarmos com você sobre a conta. | E-mail inválido. Confira o endereço. |
| País onde mora | Define se o CPF é necessário. | Escolha o país. |
| Data de nascimento | O MemeTrade é só para maiores de 18 anos. | Esta data não existe. Confira o dia e o mês. |
| CPF | Para cada pessoa ter uma conta só. Fica cifrado. | CPF inválido. Confira os números. |

O erro nunca repete o valor digitado. A conferência no navegador roda ao sair do campo; quem decide é o servidor, ao enviar. A data e o CPF aceitam só números e com pontuação; nenhuma máscara move o cursor da pessoa.

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Um campo por linha |
| tablet (768–1024px) | Data e CPF lado a lado |
| desktop (>1024px) | Igual, com o cartão de 560 px no centro |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `form` nativo; resumo dos erros com `role="alert"` |
| Keyboard interaction | Tab na ordem da tela; Enter envia |
| Label / aria-label | Rótulo visível; ajuda e erro em `aria-describedby`; `aria-invalid` no erro |
| Screen reader | Anuncia o resumo e depois o campo que recebe o foco |
| Focus management | No erro, vai ao primeiro campo errado; ao mudar de passo, vai ao título |

## Aceites e carteira

| Field | Value |
|---|---|
| Component | Passo 2 de `InviteScreen` (5, 6) |
| Description | Os aceites e a conexão de hoje, depois do cadastro |
| Category | input |

### States

| State | Description | Trigger |
|---|---|---|
| default | Botões das carteiras desativados até os dois aceites | chegar ao passo 2 |
| sem carteira | Links de instalação e o aviso de que recarregar apaga o cadastro | nenhuma carteira no navegador |
| signing | "Confirme a assinatura na sua carteira…" | conectar |
| rejected | "Você recusou a assinatura na carteira." Os dados ficam | recusa na carteira |
| carteira já vinculada | "Esta carteira já tem conta. Entre pela entrada normal. Se você acabou de tentar criar a conta, ela pode já ter sido criada." Os dados ficam até a pessoa sair | a carteira tem conta |
| convite deixou de valer | Tela 7, com o motivo de hoje (vencido, revogado ou usado). Os dados são descartados | convite mudou entre os passos |
| documentos mudaram | Mostra a versão nova e desmarca os aceites. Os dados ficam | versão nova dos termos |
| limite | "Muitas tentativas. Tente de novo em N s." Os dados ficam | resposta `429` |
| error técnico | "Não foi possível confirmar a criação da conta. Tente de novo ou entre pela entrada normal." Os dados ficam; tentar de novo não cria duas contas | servidor sem resposta |
| não concluído | "Não foi possível concluir o cadastro com estes dados. Fale com o suporte." | CPF de outra conta |
| campo recusado | Volta ao passo 1 com o erro no campo | o servidor recusa na criação da conta |
| success | Painel no modo simulado | conta criada |

"Voltar ao cadastro" mantém o que foi digitado. O texto de hoje que diz que os aceites continuam marcados depois de recarregar ganha a frase sobre o cadastro.

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | Caixas e botões nativos; avisos com `role="status"` ou `role="alert"` |
| Keyboard interaction | Espaço marca; Enter ou Espaço conecta |
| Focus management | Título ao chegar; aviso ao ser recusado |

## Lista de saídas

| Field | Value |
|---|---|
| Component | `ExitActions` (8, 9, 10) |
| Description | O que a pessoa ainda pode fazer com o cadastro pendente, recusado ou a conta bloqueada |
| Category | navigation |

### States

| State | Description | Trigger |
|---|---|---|
| com carteira do bot | Sacar, vender tudo, bots e pedidos; assinar venda e cancelar saída quando há uma | carteira lida |
| sem carteira do bot | "Você não tem saldo no REAL", sem link; bots e pedidos | a leitura responde que não há carteira |
| loading | "Pedidos" e "Abrir bots" já aparecem; o resto quando a carteira responde | abrir a tela |
| error | "Sacar", bots e pedidos continuam; aviso com "Tentar de novo" | falha ao ler a carteira |
| error de ordens | "Ver ordens e saídas automáticas" abre a tela 21, no lugar dos dois itens; aviso com "Tentar de novo" | falha ao ler ordens ou saídas automáticas |

Nenhuma ação de dinheiro roda daqui. "Sacar" e "Vender tudo" abrem a tela 20; "Ver a venda" abre o diálogo de assinatura de hoje; "Ver saídas" abre a tela 21 na aba Condicionais; "Abrir bots" abre a 11; "Fazer um pedido" abre a 22.

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `ul` com links |
| Label / aria-label | O nome do link inclui a ação e o assunto, por exemplo "Abrir bots" |
| Keyboard interaction | Tab e Enter; a lista vem depois do cartão principal |

## Faixa e telas com só saídas

| Field | Value |
|---|---|
| Component | `ExitOnlyNotice` (11, 19, 20, 21) |
| Description | Diz por que só há saídas nas telas de bots, saque e ordens |
| Category | feedback |

| State | Texto |
|---|---|
| pendente | Cadastro pendente: só saídas |
| recusado | Cadastro recusado: só saídas |
| bloqueada | Conta bloqueada: só saídas |

As recusas, as confirmações e os avisos de cada ação são os de hoje. O topo mantém a carteira e "Sair" e perde "Feedback"; o diálogo de encerrar posições não oferece "Excluir bot" ao concluir.

| Tela | O que fica | O que sai | O que a tela precisa ler |
|---|---|---|---|
| Bots (11) | Nome, modo e estado | Criar bot, seleção, saldo e P&L | Lista dos próprios bots |
| Bot (19) | Estado, posições (token e quantidade), número de ordens no simulado, "Encerrar" e, no REAL encerrado, "Encerrar posições" | Pausar, retomar, limites, seleção, excluir, P&L, filtros e último ciclo | O bot, as posições dele, as ordens do bot simulado e o andamento do encerramento |
| Saque (20) | Saldo, sacar, sacar tudo, vender tudo e sacar | Depósito e o link para o modo | Carteira do bot, saques e posições que sobraram da venda |
| Ordens (21) | Ordens, Condicionais, "Cancelar saída" e o aviso de venda para assinar | Exportação fiscal, "Definir stop e alvo" e propostas de compra | Ordens, saídas automáticas, proposta de assinatura e carteira do bot |
| Conta (22) | Pedidos sobre os dados e links dos documentos | "Seu cadastro" e "Seus dados" | Pedidos da própria pessoa |

Hoje a tela de Ordens lê primeiro a liberação do REAL, e a Conta lê primeiro os dados da conta. No modo só saídas elas não dependem dessas leituras. As posições vêm hoje das rotas de P&L; o desenho da API decide entre liberar essa leitura ou criar uma só com token e quantidade. As leituras da última coluna fazem parte de "ver os próprios bots, posições e ordens" (FR4.8) e entram na lista liberada; nenhuma rota de compra entra.

Com o REAL desligado ou o kill switch, a tela 20 continua sacando, e uma venda recusada mostra o texto que o REAL já usa. Se a carteira do bot não existir, as telas 20 e 21 voltam para 8, 9 ou 10, nunca para a ativação.

Se o estado da conta mudar com a tela aberta, a próxima ação é recusada e a pessoa vai para a tela 8, 9 ou 10.

## Seu cadastro, na Conta

| Field | Value |
|---|---|
| Component | `RegistrationSection` (12, 13) |
| Description | Mostra o cadastro e deixa mudar nome, e-mail e país |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| default | Cinco dados, CPF mascarado; "sem CPF (mora fora)" quando não há | abrir a Conta |
| editing | Formulário no lugar da lista | Editar |
| CPF pedido | Campo CPF aparece | mudar para Brasil sem CPF gravado |
| success | "Cadastro atualizado." | salvar |
| conflito | Dados atuais e aviso para salvar de novo | mudou em outro lugar |
| falha ao salvar | "Não foi possível salvar. Nada mudou. Tente de novo."; o digitado fica | servidor sem resposta |
| cadastro desligado | A seção não aparece; a Conta fica como hoje | chave desligada |
| não concluído | Mensagem neutra do CPF | CPF de outra conta |
| loading e error | Os textos de hoje da Conta | carregar |

Uma conta sem cadastro, com o cadastro ligado, não chega a esta tela: vê a 8. Contas que só entram pelo admin não usam o app.

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `section` com título; `dl` para os dados |
| Focus management | Editar leva ao primeiro campo; salvar ou cancelar volta ao botão Editar |

## Lista de usuários do admin

| Field | Value |
|---|---|
| Component | `UsersPage` (14, 15) |
| Description | Lista, busca e filtro das contas |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| default | Mais novas primeiro, em páginas | abrir |
| loading, empty, sem resultado, error | Uma mensagem para cada (15) | carregar ou buscar |

A busca roda no botão ou com Enter, nunca a cada letra. O termo vai no corpo do pedido e não fica no endereço da página. Trocar a busca ou o filtro volta à primeira página. A carteira só é achada pelo endereço inteiro.

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | A tabela rola dentro da própria região; a página não |
| tablet e desktop | Tabela inteira, com menu lateral a partir de 1280 px |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `table` com cabeçalhos; região com nome e foco pelo teclado |
| Label / aria-label | "Corrigir" e "Bloquear" levam o nome da pessoa ou, sem cadastro, o começo e o fim da carteira |
| Screen reader | O número de resultados é anunciado depois da busca |

## Diálogos do admin

| Field | Value |
|---|---|
| Component | `BlockDialog`, `UnblockDialog`, `CorrectRegistrationDialog` e o diálogo de emitir convite (16) |
| Description | Confirmam a ação com o motivo ou o e-mail obrigatório |
| Category | input |

### States

| State | Description | Trigger |
|---|---|---|
| default | Motivo ou e-mail vazio | abrir |
| error | Texto no campo, por exemplo "Escreva o motivo." | enviar sem o obrigatório ou com dado inválido |
| loading | Botão desativado | enviar |
| falha ao salvar | "Não foi possível salvar. Nada mudou. Tente de novo."; o diálogo e o digitado ficam | servidor sem resposta |
| conflito | Em "Corrigir", mostra os dados atuais e pede para conferir | a pessoa ou outra aba mudou o cadastro |
| success | Fecha, e a linha mostra a situação nova | resposta do servidor |

O diálogo de emitir da lista de espera mostra o e-mail só para leitura.

Em "Corrigir", o CPF atual aparece só mascarado e o campo começa vazio; em branco, nada muda. Uma conta de administrador não mostra "Bloquear".

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `dialog` com nome acessível; `alertdialog` para bloquear |
| Keyboard interaction | O foco fica no diálogo; Esc cancela |
| Focus management | Abre no primeiro campo; ao fechar, volta ao botão que abriu |
