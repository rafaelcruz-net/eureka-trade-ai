# Especificação funcional — U5 `u5-admin`

Histórias desta Unit (`inception/user-stories/stories.md`): US5.1, US5.2, US5.3, US5.4 e a US1.6, compartilhada com as outras Units (a U5 aplica a régua que a U1 criou) [desc].

Base: `functional-design-questions.md` (Q1, Q2 e Q4 a Q7 com a recomendada; Q3 B, Q8 C, Q9 B, Q10 A, Q11 A e Q12 A, decisão do fundador em 2026-12-15) [Q1] [Q2] [Q3], `rules.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR1, FR2, FR20 a FR23; NFR1, NFR2, NFR9 a NFR15), `inception/units-generation/unit-of-work.md` (U5), `inception/domain-design/components.md` (`AdminShell`, `AdminScreens`), `inception/contract-design/contract-summary.md` (C4 e C5), `ideation/rough-mockups/wireframes.md` (telas do `apps/admin`), as 20 pranchetas `Admin*` e o código do commit `c5ec61a` [scope].

Unit `ui`, sem entidade nova: esta especificação é a fonte dos fluxos de tela e das transições de estado. Não há diagrama de entidades, porque a Unit não cria nem muda entidade, rota, contrato ou regra do admin. O resumo das regras no fim é derivado de `rules.md`, que é a fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta; as Q4 a Q12 são citadas como "Q4" a "Q12".

## Entrada comum das telas (BR1.1 a BR1.7)

1. Uma rota protegida passa pelo `AdminSessionGate` da U1: carregando a sessão, "Carregando…"; sem sessão, a entrada (F1); com 403, "Acesso restrito"; com sessão, a tela dentro da moldura.
2. A moldura desenha o menu (`AdminNav`), o topo (`AdminTop`) com o único h1 e, logo abaixo da linha do h1, a nota fixa ligada ao h1 por `aria-describedby` (desvio nº 17); o "Administração" fica só no menu (Q1). Com o kill switch acionado, o aviso fica acima do conteúdo. O rodapé legal fecha a página (desvio nº 18).
3. As telas do REAL passam o selo "REAL" (sem "◆") para dentro do h1 e desenham as abas "Áreas do REAL" no alto do conteúdo.
4. Termos e privacidade não passam pelo portão: são públicos (F11).

## Fluxos

### F1 — Entrada (`/` sem sessão, `AdminEntrar`) (US5.1; BR2.1 a BR2.4)

1. O cabeçalho mostra a marca e "Tema escuro"; o cartão mostra o selo "Administração", o h1 "Entrada do administrador", a frase de abertura "Conecte a carteira de administrador e assine uma mensagem para entrar." e o aviso com o escudo "Nunca pedimos frase secreta nem chave privada.", como a prancheta (Q3, B).
2. "Conectar Phantom" e "Conectar Solflare" ficam sempre na lista, nessa ordem (Q2). O primeiro foco do conteúdo é "Conectar Phantom".
3. Clique numa carteira encontrada: a espera "Confirme a assinatura na sua carteira…", o desafio, a assinatura e a sessão, como hoje; a recusa mostra o motivo de hoje; 403 leva a "Acesso restrito".
4. Clique numa carteira não encontrada: nenhuma chamada; o aviso "Nenhuma carteira Phantom ou Solflare foi encontrada neste navegador." aparece, ligado ao botão.

### F2 — Estado do sistema (`/`, A01, `AdminEstado`) (US5.2; BR3.1 a BR3.5)

1. A moldura desenha o h1 "Estado do sistema"; o conteúdo começa com "Atualizado às <hora>" e "Atualizar".
2. Quatro cartões: Convidados ativos, Kill switch (selo LIGADO ou DESLIGADO), Ordens recusadas hoje (desde 00:00 UTC) e Eventos de auditoria aguardando gravação.
3. Três grupos: Convites e Bots por estado, com uma linha de rótulo e número por contagem; Fontes de dados, com o nome, a linha da coleta e o selo do estado.
4. Uma parte que não respondeu mostra "desconhecido" e o motivo em segunda linha; nunca zero. Cada parte leva `data-state="known|unknown"` num elemento HTML comum.
5. "Atualizar" lê de novo; um erro mostra o aviso de hoje; o carregando, o erro e o desconhecido são três estados distintos.

### F3 — Convites (`/convites`, A02) (US5.2; BR4.1, BR4.2)

1. h1 "Convites"; "+ Emitir convite" no alto à direita; a tabela "Tabela de convites" com Estado (selo), Final do código, Validade, Emitido em (data e hora, Q4) e Ações ("Revogar" só no pendente).
2. "+ Emitir convite" abre o diálogo modal: Tenant, Validade (horas) e "Emitir"; o código aparece uma vez só, com o link e "Copiar link". "Revogar" pede a confirmação e a linha passa a REVOGADO.

### F4 — Feedback (`/feedback`, A03) (US5.2; BR5.1)

1. h1 "Feedback dos convidados"; um cartão por comentário, mais novo primeiro: "Tela <tela>", "Tenant: <nome>", "em <data e hora>" e o comentário como texto puro.
2. "Carregar mais" lê a página seguinte pelo cursor; vazio e erro como hoje.

### F5 — Filtro padrão (`/filtro-padrao`, A04) (US5.2; BR6.1 a BR6.4)

1. h1 "Filtro padrão da descoberta automática". Pela Q8 (C), não há cartão da versão vigente nem aviso fixo acima do formulário: a versão vigente aparece no cabeçalho do formulário, nos campos e no histórico.
2. O formulário tem "Nova versão" e "Versão vigente: N" no cabeçalho, os cinco campos com o operador entre parênteses, a ajuda do piso ou do teto e "Salvar nova versão".
3. "Salvar nova versão": valores inválidos mostram o erro do campo, sem chamada; uma versão que só aperta é salva e a mensagem diz "Versão N criada…"; uma versão que afrouxa abre o diálogo com a contagem dos bots PAPER e REAL afetados e o aviso do próximo ciclo (que alcança os bots que operam com SOL) e só salva com "Confirmar e salvar"; conflito e indisponível como hoje. A criação é auditada pelo servidor e só o papel ADMIN a faz.
4. O histórico lista as versões, a mais nova primeiro, com o selo "vigente" na versão em vigor e "<campo>: antes → depois".

### F6 — Metas do beta (`/metas`, A05) (US5.2; BR7.1, BR7.2)

1. h1 "Metas do beta"; a janela; os três cartões com o nome (h2), a razão, a parcela com a meta e o selo do resultado; a nota; a seção "Convidados" com a tabela.
2. Sem convidados, a janela diz que começa no primeiro login, e a tabela dá lugar a "Nenhum convidado na janela.".

### F7 — Kill switch (`/kill-switch`, A06) (US5.2; BR8.1, BR8.2)

1. h1 "Kill switch"; o selo "Estado: DESLIGADO" ou "Estado: ACIONADO", a última mudança, o motivo e o botão.
2. O botão abre o diálogo modal com o número de bots que serão pausados (ou a frase do desligamento), o motivo de 1 a 500 caracteres e "Confirmar acionamento" ou "Confirmar desligamento". O aviso no alto de todas as telas aparece ou some com o estado.

### F8 — Pedidos LGPD (`/pedidos`, `/pedidos/novo`, `/pedidos/[id]`; A07 a A09) (US5.2; BR9.1 a BR9.6)

1. Lista: "Situação" (filtro nativo) e "Registrar pedido recebido por e-mail"; a tabela com a coluna "Ações" visível (Q5) e "Abrir" em cada linha.
2. Registro: "← Voltar para os pedidos", o formulário e "Registrar"; o identificador da conta continua opcional, sem a ajuda de hoje (Q9, B).
3. Detalhe: "← Voltar para os pedidos"; os selos da situação, do prazo e da identidade confirmada; Conta ligada, Recebido em, Prazo; "Texto do pedido"; "Resposta"; "Concluir" e "Recusar". Os demais controles de LGPD de hoje vêm depois, com os textos e o comportamento de hoje (Q9, B; desvio nº 41). As transições, a verificação, o resumo de Acesso e a anonimização continuam as de hoje.
4. "Anonimizar conta" abre o diálogo modal da prancheta, com a frase curta "A anonimização não pode ser desfeita." (complemento da Q9, desvio nº 41) e "O que fica, sem ligação com a carteira", sem o resto da abertura e sem "O que sai" (Q9, B); "Anonimizar" só habilita com ANONIMIZAR digitado exatamente.

### F9 — REAL: Usuários e Detalhe (`/real`, `/real/usuarios/[id]`; A10, A11) (US5.3; BR10.1 a BR10.4, BR10.9)

1. Usuários: as abas com "Usuários" atual; a tabela com Usuário, Modo, Teto, Saldo REAL, Liberação ("Vigente" no lugar de "Ativa"), Divergência ("Aberta" ou "—", Q11, A) e "Detalhe".
2. Detalhe: as abas com "Usuários" atual; "Dados do usuário" com a lista e "Ações" (Liberar, Baixar teto, Desligar REAL); depois "Ordens recentes", com o lado e o estado em português (Q7). A data de efeito da liberação fica depois do selo "Vigente" (Q12, A; desvio nº 42).
3. Cada ação abre o diálogo de hoje com o motivo; "Liberar" escolhe a rede e entra em quarentena de 24 horas; "Baixar teto" só aceita um teto menor; as recusas do servidor têm o texto de hoje.

### F10 — REAL: Tokens, Kill switch REAL, Divergências, Restauração (A12 a A15) (US5.3; BR10.5 a BR10.9)

1. Tokens bloqueados: as abas e "+ Bloquear token" na mesma linha; a tabela; abaixo, "Nenhuma carteira do bot compra um token bloqueado a partir do registro.". Bloquear pede o mint e o motivo; desbloquear pede a confirmação.
2. Kill switch REAL: a frase da separação; o cartão do estado; o cartão "O que muda". Pela Q10 (A), o motivo é digitado na tela, no cartão "O que muda", e o botão abre a confirmação com o efeito e o motivo como texto.
3. Divergências: a tabela na ordem da prancheta; "Compensar" na aberta, com o lançamento compensatório de hoje.
4. Restauração: a explicação, a frase do efeito e "Confirmar restauração", que abre a confirmação com o motivo; a recusa por carteira sem conferência limpa mostra o aviso.

### F11 — Termos públicos (`/termos`, `/privacidade`; A16, A17) (US5.4; BR11.1 a BR11.3)

1. Sem sessão e sem moldura: o cabeçalho com "MemeTrade Admin", "Tema escuro" e "Entrar".
2. A navegação "Documentos" com "Termos de uso" e "Política de privacidade", a página atual com `aria-current="page"` (Q6).
3. O documento de hoje: h1, "Versão N · vigente desde <data>" e o texto da API inteiro; o rodapé legal no fim.

## Transições de estado

### Botões das carteiras na entrada (BR2.2)

```mermaid
stateDiagram-v2
    [*] --> Pronto
    Pronto --> SemCarteira : clique numa carteira não encontrada
    SemCarteira --> Pronto : clique numa carteira encontrada
    Pronto --> Assinando : clique numa carteira encontrada
    Assinando --> Sessao : assinatura aceita
    Assinando --> Recusado : 401, 429, cancelado ou rede
    Assinando --> Restrito : 403
    Recusado --> Assinando : novo clique
    Sessao --> [*]
    Restrito --> [*]
```

Em texto: os dois botões ficam sempre à vista. Uma carteira não encontrada só mostra o aviso, sem chamada. Uma encontrada assina; a assinatura aceita abre a sessão, uma recusa mostra o motivo e permite tentar de novo, e o 403 leva a "Acesso restrito". Sem nenhuma carteira, o aviso já aparece ao abrir.

### Parte do Estado do sistema (BR3.4, BR3.5)

```mermaid
stateDiagram-v2
    [*] --> Carregando
    Carregando --> Erro : falha da leitura
    Carregando --> Conhecida : status OK com valor
    Carregando --> Desconhecida : status UNKNOWN
    Erro --> Carregando : Atualizar
    Conhecida --> Carregando : Atualizar
    Desconhecida --> Carregando : Atualizar
```

Em texto: cada parte é conhecida (`data-state="known"`, o valor) ou desconhecida (`data-state="unknown"`, "desconhecido" e o motivo). O erro da leitura inteira é um aviso à parte. Nenhum estado mostra zero no lugar de um valor que faltou.

### Kill switch REAL (Q10, A) (BR10.6)

```mermaid
stateDiagram-v2
    [*] --> Desligado
    Desligado --> MotivoInvalido : Ligar com motivo vazio ou longo
    MotivoInvalido --> Desligado : motivo corrigido
    Desligado --> Confirmando : Ligar com motivo de 1 a 500
    Confirmando --> Desligado : Cancelar ou Esc
    Confirmando --> Ligado : Confirmar e resposta do servidor
    Confirmando --> Confirmando : recusa ou erro (mesma chave)
    Ligado --> Confirmando2 : Desligar com motivo de 1 a 500
    Confirmando2 --> Ligado : Cancelar ou Esc
    Confirmando2 --> Desligado : Confirmar e resposta do servidor
```

Em texto: o motivo é digitado na tela e é estado da tela; a confirmação o recebe por propriedade, valida de novo e envia exatamente o motivo aparado. Depois de uma troca com sucesso o campo é limpo; depois de Cancelar, Esc ou erro ele mantém o texto. Os demais diálogos das ações do REAL continuam com o campo do motivo dentro do diálogo; o botão recusa um motivo vazio ou acima de 500 caracteres sem abrir nada e, com um motivo válido, abre a mesma confirmação de hoje, que envia pela mesma rota com a mesma `Idempotency-Key` numa nova tentativa. Em qualquer opção, o kill switch ligado bloqueia só as ordens novas do REAL; o saque continua liberado.

### Estados das telas (BR12.5)

Cada tela mantém os estados de hoje: carregando (status em texto), erro (aviso com "Tentar de novo" e, no REAL, o código para o suporte), vazio, não encontrado e os diálogos. O canvas não desenha esses estados, e eles mantêm os textos e os `data-testid` de hoje no visual de `Estilo`, nos dois temas.

## Decisões do fundador (2026-12-15)

| Pergunta | Tela | Decisão | Desvio |
|---|---|---|---|
| Q3 | Entrada | B: os textos da prancheta; saem as duas advertências | — |
| Q8 | Filtro padrão | C: seguir a prancheta; saem o cartão da versão vigente e o aviso fixo | — |
| Q9 | Pedido e registro | B: ficam os controles de LGPD; saem a abertura e "O que sai" do diálogo e a ajuda do identificador; complemento: fica a frase curta "A anonimização não pode ser desfeita." | nº 41 (ampliado) |
| Q10 | Kill switch REAL | A: o motivo na tela, com a confirmação de hoje | — |
| Q11 | REAL · Usuários | A: "Aberta" ou "—" na coluna Divergência | — |
| Q12 | REAL · Detalhe do usuário | A: a data de efeito da liberação fica | nº 42 |

O próximo desvio livre é o nº 43.

## Resumo das regras (derivado de `rules.md`)

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.7 | moldura: topo sem "Administração" (Q1), selo REAL sem "◆", abas "Áreas do REAL", nota ligada ao h1 (desvio nº 17), rodapé (desvio nº 18), menu e larguras, estados |
| BR2 | BR2.1 a BR2.4 | entrada: layout de `AdminEntrar`, os dois botões sempre (Q2), textos da prancheta (Q3, B), estados |
| BR3 | BR3.1 a BR3.5 | Estado do sistema: hora e "Atualizar", quatro cartões, três grupos, "desconhecido" em duas linhas, `data-state` fora do Radix |
| BR4 | BR4.1, BR4.2 | Convites: seção, região, datas (Q4) e diálogo |
| BR5 | BR5.1 | Feedback em cartões |
| BR6 | BR6.1 a BR6.4 | Filtro padrão: formulário e histórico, sem o cartão e o aviso fixo (Q8, C), auditoria e papel ADMIN |
| BR7 | BR7.1, BR7.2 | Metas: cartões com h2, nota e convidados |
| BR8 | BR8.1, BR8.2 | Kill switch geral: selo com "Estado:" e diálogo |
| BR9 | BR9.1 a BR9.6 | Pedidos LGPD: lista com "Ações" (Q5), registro, detalhe, controles sem prancheta (Q9, B, desvio nº 41), anonimização, atendimento sem mudança |
| BR10 | BR10.1 a BR10.9 | REAL: "Vigente", coluna Divergência (Q11, A), detalhe com a data da liberação (Q12, A, desvio nº 42) e as ordens em português (Q7), tokens, kill switch REAL com o motivo na tela (Q10, A), divergências, restauração, invariantes |
| BR11 | BR11.1 a BR11.3 | termos públicos: cabeçalho "MemeTrade Admin" (desvio nº 15), abas (Q6), documento sem mudança |
| BR12 | BR12.1 a BR12.10 | régua comum: ajustes de teste, 111 casos e 80%, CSP e catálogo, desvios nº 41 e nº 42 (próximo livre nº 43), estados, teclado e 360 px, ponto de controle, nada no servidor, controles nativos, paridade do kit |

## Assumptions & Open Questions

- A comparação de 2026-12-13 não cobriu o `apps/admin`; as diferenças desta especificação saem da leitura de cada prancheta contra o código do `c5ec61a`, e a comparação lado a lado do fim do intent é a prova.
- As datas sem hora e o "até" das pranchetas, as 6 casas decimais dos saldos e os endereços de exemplo ("Adm1…9zQ", "Bot9…wXyZ", "Mint7…Qp2R") são dado de exemplo (FR1.2, Q4).
