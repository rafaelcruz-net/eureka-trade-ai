# Regras — U4 `u4-admin`

Base:
- `inception/user-stories/stories.md` (US4.1, US4.2, US4.3);
- `inception/requirements-analysis/requirements.md` (FR1 a FR6, FR8 a FR10, NFR1 a NFR3, NFR5 a NFR13);
- `inception/domain-design/components.md` (ThemeTokens, ThemeRuntime, UiKit, AdminShell, AdminScreens);
- `inception/contract-design/contract-summary.md` (C1, C2 e C3, com as linhas `admin_*`);
- `inception/refined-mockups/mockups.md` (seções 1, 2, 3, 5 e 6);
- as pranchetas `Admin*` e `Estilo.dc.html`;
- `functional-design-questions.md` (Q1 a Q4);
- as regras da U1 sobre o sentido das variantes do selo e a da U2 sobre o estado em andamento.

A U4 não tem entidade de domínio nem dado novo. As regras são de tema e de apresentação. Nenhuma delas cria rota, contrato, texto lido por spec ou regra de negócio. As entidades Palette, ThemePreference e BadgeVariant são da U1 (contratos C1 a C3); o admin recebe cópias iguais delas.

```yaml
rules:
  - id: BR1.1
    statement: O theme.css do admin é a cópia do web com a cor grafite, e essa é a única diferença entre os dois arquivos.
    category: constraint
    applies_to: apps/admin/src/app/theme.css e o theme.test.ts dos dois apps
    trigger: o arquivo de tema do admin muda
    logic: IF o arquivo do admin é comparado com o do web THEN só as linhas admin_* do contrato C1 diferem (--primary e --ring em #0B0D12 no claro e #F2F3F5 no escuro; --muted em #24262C no escuro); o teste de paridade lista essas linhas pelo nome e falha em qualquer outra diferença
    violation: o teste de paridade de um dos apps falha
    source: AC4.1.2, FR1.4, NFR2, NFR13
  - id: BR1.2
    statement: O grafite e as cores que mudam com ele passam no contraste nas duas paletas.
    category: validation
    applies_to: o teste de contraste do admin (lib/theme/contrast.ts e theme.test.ts)
    trigger: o teste de contraste roda
    logic: IF o par é de texto THEN 4,5:1; IF é anel de foco ou borda de controle THEN 3:1; vale para o texto sobre a primária grafite, o anel de foco grafite, o item ativo do menu sobre --muted e os pares das seis variantes do selo, nas duas paletas; uma cor reprovada é ajustada só no theme.css e vai ao fundador
    violation: o teste de contraste do admin falha
    source: AC4.1.2, NFR1
  - id: BR1.3
    statement: O ThemeRuntime do admin é a cópia do web, sem mudança.
    category: constraint
    applies_to: apps/admin/src/lib/theme (theme.ts, useTheme.ts, ThemeScript.tsx) e o botão "Tema escuro"
    trigger: o runtime do tema entra no admin
    logic: IF o arquivo existe nos dois apps THEN o texto é igual; a chave memetrade.theme, os valores light e dark e o claro como padrão vêm do contrato C2; um teste compara cada arquivo com o do web
    violation: o teste de paridade do runtime falha
    source: AC4.1.1, FR2, FR3, NFR13
  - id: BR1.4
    statement: O layout do admin lê o nonce e põe o script do tema no head antes da primeira pintura.
    category: policy
    applies_to: apps/admin/src/app/layout.tsx
    trigger: uma página do admin é pedida
    logic: IF a página é desenhada THEN o layout lê o x-nonce que o middleware já repassa e põe o ThemeScript com esse nonce no head; o script é o único uso de dangerouslySetInnerHTML do admin, com a exceção da react/no-danger só para esse arquivo e um teste de guarda que confere o texto aprovado
    violation: o teste de guarda ou o teste do layout falha
    source: AC4.1.3, FR3.1, FR3.3, FR3.4, NFR11
  - id: BR1.5
    statement: Qualquer falha ao ler a escolha guardada deixa o tema claro, sem erro na tela.
    category: validation
    applies_to: ThemeScript e readTheme do admin
    trigger: a página carrega
    logic: IF o armazenamento está bloqueado, ou o valor está ausente, inválido ou ilegível THEN vale o claro e nada aparece na tela
    violation: um teste Jest do script do tema falha
    source: AC4.1.1, FR1.1, FR3.2
  - id: BR1.6
    statement: A CSP do admin não fica mais frouxa do que hoje.
    category: constraint
    applies_to: apps/admin/src/middleware.ts
    trigger: a U4 é construída
    logic: IF a CSP do admin é comparada com a de hoje THEN não ganha fonte nova nem palavra-chave nova; o script do tema usa o nonce que o script-src já aceita; o 'unsafe-inline' que o style-src já tem continua e vai para a lista de pendências do fundador
    violation: o teste do middleware do admin acusa diretiva nova
    source: AC4.1.4, NFR3
  - id: BR2.1
    statement: O selo do admin é a cópia do selo de seis variantes do web, e as variantes antigas saem.
    category: constraint
    applies_to: apps/admin/src/components/ui/badge.tsx e badge-alert.test.tsx do admin
    trigger: o kit do admin é trocado
    logic: IF o selo do admin é comparado com o do web THEN o texto é igual (paper, real, success, warning, error, neutral; tamanho default e highlight); simulated, real antigo, unknown e state saem; o badge-alert.test.tsx do admin passa a conferir as seis variantes, com o mesmo comportamento conferido hoje, e o ajuste entra no resumo da Unit
    violation: o teste do selo ou o de paridade do kit falha
    source: AC4.1.1, FR5, NFR13 [contrato C3]
  - id: BR2.2
    statement: O kit do admin é igual ao do web, inclusive a sobreposição dos diálogos na cor do tema.
    category: constraint
    applies_to: apps/admin/src/components/ui
    trigger: o kit do admin é trocado
    logic: IF um componente do kit existe nos dois apps THEN o código é igual; a sobreposição usa a variável --overlay do tema no lugar de bg-black/60; nenhum componente usa style=, gera <style> sem nonce, tem texto próprio ou formata valor; cada componente que uma tela usa tem testes
    violation: o teste de paridade do kit, o de cor fora do tema ou a cobertura de 80% falha
    source: AC4.2.4, FR1.3, FR6, NFR6, NFR10, NFR13
  - id: BR2.3
    statement: Nenhuma folha de estilo escrita à mão fica no admin além do tema e da entrada do Tailwind.
    category: policy
    applies_to: apps/admin/src/app/globals.css e components/screen-classes.ts
    trigger: o fim da migração do admin
    logic: IF um estilo de tela é necessário THEN ele vem de classes do Tailwind ou do kit; o globals.css continua só com a entrada do Tailwind, o theme.css e o @layer base; nenhuma classe usa cor solta (por exemplo bg-[#...]); as constantes de screen-classes.ts usam só as cores do tema
    violation: styles.test.ts ou a guarda de cor solta falha
    source: FR1.3, NFR10
  - id: BR3.1
    statement: Cada estado de um convite usa uma variante fixa do selo.
    category: calculation
    applies_to: a coluna de estado da lista de convites (A2)
    trigger: a linha do convite é desenhada
    logic: IF PENDING THEN warning; IF USED THEN success; IF EXPIRED ou REVOKED THEN neutral; IF fora do mapa THEN neutral, com o texto cru
    violation: o teste Jest do mapa de variantes do admin falha
    source: AC4.2.1, FR5 [Q1; U1 Q2; U2 Q1]
  - id: BR3.2
    statement: Cada estado de um pedido LGPD e de um prazo usa uma variante fixa do selo.
    category: calculation
    applies_to: a lista de pedidos (A7), o detalhe do pedido (A9) e o DeadlineAlert
    trigger: o estado ou o prazo do pedido é desenhado
    logic: IF RECEIVED THEN neutral; IF AWAITING_VERIFICATION ou IN_PROGRESS THEN warning; IF DONE THEN success; IF REFUSED THEN error; IF o prazo venceu THEN error; IF o prazo vence em N dias THEN warning; IF fora do mapa THEN neutral
    violation: o teste Jest do mapa de variantes do admin falha
    source: AC4.2.1, FR5 [Q1]
  - id: BR3.3
    statement: O estado do kill switch, no PAPER, no REAL e no estado do sistema, usa o selo de destaque.
    category: calculation
    applies_to: A1 (estado do sistema), A6 (kill switch), A13 (kill switch REAL)
    trigger: o estado do kill switch é desenhado
    logic: IF desligado THEN success no tamanho highlight; IF acionado (PAPER) ou ligado (REAL e estado do sistema) THEN error no tamanho highlight; o texto e o símbolo de hoje ficam; no REAL, o estado e o efeito continuam no mesmo elemento admin-real-kill-switch-state
    violation: o teste Jest do kill switch ou o spec real-ui falha
    source: AC4.2.1, AC4.3.1, FR5 [Q1; mockups.md, seção 3]
  - id: BR3.4
    statement: Cada estado da liberação do REAL de um usuário usa uma variante fixa do selo.
    category: calculation
    applies_to: A10 (usuários do REAL) e A11 (detalhe do usuário)
    trigger: a liberação é desenhada
    logic: IF ACTIVE THEN success; IF QUARANTINE THEN warning; IF NONE (sem liberação) THEN neutral; IF BLOCKED ou REVOKED THEN error; IF fora do mapa THEN neutral; o texto de hoje fica ("Ativa", não o "Vigente" da prancheta)
    violation: o teste Jest do mapa de variantes ou real-admin.test.tsx falha
    source: AC4.3.1, FR5 [Q1, Q3]
  - id: BR3.5
    statement: Cada estado de uma divergência usa uma variante fixa do selo.
    category: calculation
    applies_to: A12 (divergências)
    trigger: a linha da divergência é desenhada
    logic: IF OPEN THEN error; IF COMPENSATED THEN neutral; IF RESOLVED THEN success; IF fora do mapa THEN neutral; o botão continua "Compensar"
    violation: o teste Jest do mapa de variantes falha
    source: AC4.3.1, FR5 [Q1, Q3]
  - id: BR3.6
    statement: Cada estado de uma fonte de dados usa uma variante fixa do selo.
    category: calculation
    applies_to: as fontes de dados do estado do sistema (A1)
    trigger: a fonte é desenhada
    logic: IF OK THEN success; IF DEGRADED ou PENDING THEN warning; IF FAILED THEN error; IF fora do mapa THEN neutral; o texto de hoje fica
    violation: o teste Jest do mapa de variantes ou SystemStatusPage.test.tsx falha
    source: AC4.2.1, FR5 [Q1]
  - id: BR3.7
    statement: Cada resultado de uma meta do beta usa uma variante fixa do selo.
    category: calculation
    applies_to: A5 (metas)
    trigger: a meta é desenhada
    logic: IF MET THEN success; IF NOT_MET THEN error; IF NO_DATA ou NO_THRESHOLD THEN neutral; IF fora do mapa THEN neutral
    violation: o teste Jest do mapa de variantes falha
    source: AC4.2.1, FR5 [Q1]
  - id: BR3.8
    statement: Um estado que o mapa da Q1 não cobre continua como texto, e o dado ausente continua unknown.
    category: policy
    applies_to: a verificação do pedido (VerificationPanel), a ordem REAL no detalhe do usuário e os valores unknown do estado do sistema
    trigger: um desses valores é desenhado
    logic: IF o estado não está no mapa da Q1 THEN fica o texto de hoje, sem selo novo, e o caso vai para a lista do fundador; IF o valor é unknown THEN continua o texto de hoje, com o motivo no mesmo trecho, na cor --unknown, nunca zero
    violation: AdminDataRequests.test.tsx, real-admin.test.tsx ou SystemStatusPage.test.tsx falha
    source: AC4.2.3, FR5, NFR5 [Q1, Q3]
  - id: BR3.9
    statement: Todo selo mantém o texto, o símbolo e o data-testid de hoje.
    category: constraint
    applies_to: os selos de BR3.1 a BR3.7, o RealLabel e o aviso do kill switch
    trigger: qualquer troca de marcação de um estado
    logic: IF um estado vira selo THEN o texto vem do catálogo de mensagens de hoje, o símbolo que um teste lê ("◆ REAL", "🛑", "⊘", "✅", "⛔") fica num span aria-hidden e o data-testid é o de hoje; o caso do símbolo vai para a lista do fundador
    violation: um teste Jest ou um spec que lê o texto falha
    source: AC4.2.4, AC4.3.3, FR5.2, FR5.3, NFR5
  - id: BR4.1
    statement: O h1 fica em cada tela, e o topo do admin mantém o que os testes leem.
    category: constraint
    applies_to: AdminLayout (topo) e as telas A1 a A15
    trigger: uma tela com a moldura é desenhada
    logic: IF a tela tem a moldura THEN o h1 de hoje continua na tela, com o aria-labelledby e o foco de hoje; o topo ganha o visual de AdminTop e o botão "Tema escuro", e mantém "Administração", admin-no-personal-data, o botão de menu e o painel abaixo de 1280 px, o KillSwitchBanner e o rodapé; a diferença da prancheta vai para a lista do fundador
    violation: AdminFrame.test.tsx, layout.test.tsx ou um spec do admin falha
    source: AC4.1.1, AC4.2.4, FR2.1, FR9, NFR5 [Q2]
  - id: BR4.2
    statement: O menu do admin segue AdminNav, com o item ativo em cinza e a marca grafite.
    category: policy
    applies_to: AdminNav
    trigger: o menu é desenhado
    logic: IF o item é o ativo THEN fundo --muted e texto --foreground em negrito; os ícones lucide-react são aria-hidden e não têm texto; o texto de admin-app-name, o textContent dos links, o aria-current e a ordem dos itens não mudam
    violation: layout.test.tsx ou AdminFrame.test.tsx falha
    source: AC4.1.1, FR6, NFR5
  - id: BR4.3
    statement: As abas do REAL seguem AdminRealTabs sem mudar nome, papel nem data-testid.
    category: policy
    applies_to: RealSection (navegação do REAL de A10 a A15)
    trigger: uma tela do REAL é desenhada
    logic: IF a tela é do REAL THEN os links ficam em trilho de pílulas com o item atual em destaque; o aria-label "REAL", os rótulos, a ordem, o aria-current e os data-testid admin-real-nav-* ficam como hoje
    violation: real-admin.test.tsx ou o spec real-ui falha
    source: AC4.3.1, FR6, NFR5 [Q3]
  - id: BR4.4
    statement: As telas sem a moldura levam o cabeçalho da entrada com a marca e o botão "Tema escuro".
    category: policy
    applies_to: a entrada, o acesso restrito (403), A16 e A17
    trigger: uma tela sem a moldura é desenhada
    logic: IF a tela não tem a moldura THEN um cabeçalho com a marca "MemeTrade Admin" e o botão "Tema escuro" fica acima do cartão central (entrada e 403) ou do documento (A16 e A17); o h1 de hoje fica no cartão; em A16 e A17 o menu da moldura continua ausente (admin-navigation com contagem 0)
    violation: AdminFrame.test.tsx, o teste da entrada ou o spec u4 falha
    source: AC4.1.1, AC4.2.2, AC4.3.2, FR2.1, FR10 [Q4]
  - id: BR5.1
    statement: Cada tela do admin segue a prancheta dela nos dois temas, sem mudar texto.
    category: policy
    applies_to: a entrada e A1 a A17
    trigger: a tela é aberta
    logic: IF a tela tem prancheta THEN cartões, campos, botões, tabelas e títulos do kit nos dois temas, a JetBrains Mono nos números e endereços; IF a prancheta muda texto THEN fica o texto de hoje; IF a prancheta muda estrutura que nenhum teste nem spec lê THEN segue a prancheta, sem tirar data-testid, papel ou rótulo; IF a mudança é lida por algum teste THEN fica a estrutura de hoje; o que não entra vai para a lista do fundador
    violation: a captura da parte B4 diverge da prancheta sem caso na lista, ou um teste ou spec falha
    source: AC4.2.1, AC4.3.1, FR8, FR9 [Q3]
  - id: BR5.2
    statement: As telas e os estados sem prancheta usam o guia de estilo.
    category: policy
    applies_to: o acesso restrito, A17 e os estados carregando, vazio, erro, não encontrado e unknown
    trigger: o estado ou a tela aparece
    logic: IF não há prancheta THEN o guia de estilo nos dois temas, com o texto, o h1 e os data-testid de hoje; A17 usa o leiaute de A16; o erro leva o selo error com o texto de hoje
    violation: a captura da parte B4 mostra um estado fora do guia de estilo
    source: AC4.2.2, AC4.3.2, FR10
  - id: BR5.3
    statement: O elemento data-state do estado do sistema continua próprio, com a estrutura que o teste lê.
    category: constraint
    applies_to: SystemStatusPage (A1)
    trigger: o estado do sistema é desenhado
    logic: IF um card de número é desenhado THEN o elemento com data-state="known|unknown" continua uma div própria, sem componente do Radix; o dl/dt/dd, a ordem dos cards e o texto do unknown com o motivo entre parênteses ficam como hoje; o card ganha a superfície e o raio do kit
    violation: SystemStatusPage.test.tsx ou o spec u8 falha
    source: AC4.2.3, NFR5 [Q3]
  - id: BR5.4
    statement: Nenhuma tela do admin rola para o lado em 360 px.
    category: validation
    applies_to: a entrada e A1 a A17, nos dois temas
    trigger: a tela é aberta em 360 px
    logic: IF a largura é 360 px THEN a página não rola para o lado; uma tabela larga rola dentro do TableScroll; o menu vira painel
    violation: o spec u4-admin-width ou a captura em 360 px falha
    source: AC4.2.4, AC4.3.3, NFR7
  - id: BR6.1
    statement: A parte B4 termina com o run do captures nos dois temas e a lista do fundador.
    category: policy
    applies_to: o fim da U4
    trigger: o código da U4 está pronto
    logic: IF a U4 termina THEN o workflow captures roda nos dois temas e a lista do fundador reúne os símbolos mantidos, as diferenças de topo e de estrutura da Q2 e da Q3, os estados mantidos como texto e o 'unsafe-inline' do style-src
    violation: a parte B4 fecha sem o run do captures ou sem a lista
    source: NFR12, US1.7
```

## Resumo das regras

| Grupo | Regras | Assunto |
|---|---|---|
| BR1 | BR1.1 a BR1.6 | tema com o grafite, contraste, runtime copiado, script com o nonce, falha que vira claro, CSP |
| BR2 | BR2.1 a BR2.3 | selo de seis variantes, kit igual ao do web, sem CSS à mão |
| BR3 | BR3.1 a BR3.9 | variante de cada estado (Q1), estados que ficam como texto, texto e símbolo de hoje |
| BR4 | BR4.1 a BR4.4 | topo com o h1 nas telas (Q2), menu, abas do REAL, cabeçalho das telas sem moldura (Q4) |
| BR5 | BR5.1 a BR5.4 | telas pela prancheta sem mudar texto (Q3), guia de estilo, data-state próprio, 360 px |
| BR6 | BR6.1 | prova visual e lista do fundador |

## Assumptions & Open Questions

None.
