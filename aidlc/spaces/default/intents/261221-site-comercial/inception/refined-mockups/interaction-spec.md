# Especificação de interação

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `mockups.md` deste estágio; canvas `docs/design/site-comercial/canvas/Main.dc.html`; `wireframes.md` e `user-flow.md` (estágio `rough-mockups/`); `stories.md` (estágio `user-stories/`); `requirements.md` (estágio `requirements-analysis/`); `team-practices.md` (estágio `practices-discovery/`).
- Respostas: `refined-mockups-questions.md` Q1 a Q4.

## Regras gerais

- Nenhum componente usa o atributo `style` nem `<style>` sem hash; valores calculados viram classe ou atributo `data-*` (`team.md#Code Style`, NFR1).
- O site tem só dois scripts próprios: o do tema, inline com hash na CSP e o mesmo texto do `apps/web`, e o do site (formulário, acordeão, contagem), servido como arquivo da mesma origem [Q2]. Nenhum script de terceiro.
- Todo texto, inclusive `aria-label`, vem do catálogo do site.
- Alvos de toque com pelo menos 44 px; foco visível com o anel do tema.
- Pontos de quebra: até 479 px, 480 a 639 px, 640 a 1023 px, 1024 a 1439 px e 1440 px ou mais.

## ThemeToggle (botão "Tema escuro")

| Field | Value |
|---|---|
| Component | ThemeToggle |
| Description | Troca o tema e guarda a escolha no aparelho |
| Category | input |

### States

| State | Description | Trigger |
|---|---|---|
| default | Tema claro, `aria-pressed="false"` | primeira visita ou escolha clara |
| pressed | Tema escuro, `aria-pressed="true"` | clique ou Enter/Espaço |
| focus | Anel de foco do tema | Tab |
| hidden | Não aparece | JavaScript desligado |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| label | string | yes | "Tema escuro" | Texto e nome acessível, do catálogo |
| iconOnly | boolean | no | false | Só o ícone abaixo de 480 px |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Só o ícone abaixo de 480 px; texto de 480 a 767 px |
| tablet (768–1024px) | Ícone e texto |
| desktop (>1024px) | Ícone e texto, como no canvas |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `button` com `aria-pressed` |
| Keyboard interaction | Tab para focar; Enter ou Espaço alterna |
| Label / aria-label | Texto visível "Tema escuro"; com só o ícone, `aria-label="Tema escuro"` |
| Contrast ratio | WCAG AA (4,5:1 texto, 3:1 borda e foco) |
| Screen reader | "Tema escuro, botão de alternância, pressionado / não pressionado" |
| Focus management | O foco fica no botão depois da troca |

### Usage Example

```
<ThemeToggle label={messages.theme.dark} />
```

## SkipLink ("Pular para o conteúdo")

| Field | Value |
|---|---|
| Component | SkipLink |
| Description | Primeiro item focável; leva ao conteúdo principal |
| Category | navigation |

### States

| State | Description | Trigger |
|---|---|---|
| default | Fora da tela, sem ocupar espaço | carregamento |
| focus | Visível no canto superior esquerdo | primeiro Tab |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| target | string | yes | `#conteudo` | Id do `main` |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Igual |
| tablet (768–1024px) | Igual |
| desktop (>1024px) | Igual |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | link |
| Keyboard interaction | Enter ativa |
| Label / aria-label | Texto visível "Pular para o conteúdo" |
| Contrast ratio | WCAG AA |
| Screen reader | Lido como link |
| Focus management | Ativado, o foco vai ao `main` (`tabindex="-1"`) |

### Usage Example

```
<SkipLink target="#conteudo" />
```

## InviteForm (formulário de pedido de convite)

| Field | Value |
|---|---|
| Component | InviteForm |
| Description | Recebe o e-mail e manda o pedido de convite à API |
| Category | input |

### States

| State | Description | Trigger |
|---|---|---|
| default | Campo vazio, botão "Pedir convite"; aparece desde o começo, desativado, até o script do site carregar | carregamento com JavaScript |
| focus | Anel de foco no campo ou no botão | Tab ou "Pedir convite" do topo |
| error | Mensagem junto do campo, `aria-invalid="true"` | e-mail fora da regra |
| loading | Campo só leitura, botão "Enviando…" desativado | envio em andamento |
| success | Formulário dá lugar a "Pedido recebido. Os convites saem aos poucos, sem data marcada." | `2xx` da API, pedido novo ou repetido |
| failure | Mensagem acima do botão, e-mail mantido | `429`, `5xx`, sem resposta ou tempo esgotado (10 s) |
| hidden | Não aparece; frase "Para pedir o convite, ative o JavaScript no navegador." | JavaScript desligado |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| endpoint | string | yes | — | URL da rota pública da API, definida no build |
| timeoutMs | number | no | 10000 | Tempo máximo do envio |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Campo e botão empilhados abaixo de 480 px, botão na largura toda |
| tablet (768–1024px) | Lado a lado |
| desktop (>1024px) | Lado a lado, como no canvas |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `form` com nome acessível "Pedir convite" (`id="convite"`) |
| Keyboard interaction | Enter no campo envia; Tab vai ao botão e ao link da política |
| Label / aria-label | Rótulo visível "Seu e-mail"; `type="email"`, `autocomplete="email"`, `inputmode="email"` |
| Contrast ratio | WCAG AA, inclusive nas mensagens de sucesso e erro |
| Screen reader | Erro de campo: `aria-describedby` no campo e anúncio; falha e sucesso: região `role="status"` (`aria-live="polite"`) |
| Focus management | Erro de campo: foco no campo. Falha: foco no botão. Sucesso: foco na mensagem (`tabindex="-1"`) |

### Interaction

1. O visitante envia. O navegador tira os espaços das pontas e confere a regra: um `@` só, texto antes e depois, domínio com ponto, sem espaço nem caractere de controle, até 254 caracteres. Fora da regra, estado `error`, nada é enviado.
2. Dentro da regra, o navegador gera uma `Idempotency-Key` (UUID) para este envio e manda o `POST` com o e-mail; estado `loading`.
3. `2xx`: estado `success`. `429`, `5xx`, erro de rede ou 10 s sem resposta: estado `failure`; um novo envio gera uma nova chave.
4. Um segundo clique durante `loading` é ignorado.

### Usage Example

```
<InviteForm endpoint={config.inviteEndpoint} />
```

## FaqAccordion (perguntas frequentes)

| Field | Value |
|---|---|
| Component | FaqAccordion |
| Description | Seis perguntas; uma aberta por vez, como no canvas [Q2] |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| default | A primeira pergunta aberta, as demais fechadas | carregamento com JavaScript |
| expanded | Resposta visível, sinal "−", `aria-expanded="true"` | ativar uma pergunta fechada |
| collapsed | Resposta escondida, sinal "+", `aria-expanded="false"` | ativar a aberta ou abrir outra |
| focus | Anel de foco no botão da pergunta | Tab |
| static | Todas as respostas abertas, sem botões | JavaScript desligado |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| items | lista de {pergunta, resposta} | yes | 6 itens do canvas | Textos do catálogo |
| initiallyOpen | number | no | 0 | Índice aberto no início |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Largura toda; o botão quebra linha |
| tablet (768–1024px) | Igual |
| desktop (>1024px) | Como no canvas |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `h3` com `button` dentro; `aria-controls` aponta para a resposta |
| Keyboard interaction | Tab entre as perguntas; Enter ou Espaço abre e fecha |
| Label / aria-label | O texto da pergunta é o nome do botão; o sinal "+"/"−" tem `aria-hidden` |
| Contrast ratio | WCAG AA |
| Screen reader | "Pergunta, botão, expandido / recolhido" |
| Focus management | O foco fica no botão ativado |

### Interaction

- Sem JavaScript, o HTML gerado traz todas as respostas visíveis e as perguntas como títulos; o script do site, ao carregar, transforma os títulos em botões, fecha todas menos a primeira e marca `aria-expanded`. As respostas escondidas usam o atributo `hidden`, nunca `style`.

### Usage Example

```
<FaqAccordion items={messages.faq} initiallyOpen={0} />
```

## AppPreview (prévia do app e "Resultado por modo")

| Field | Value |
|---|---|
| Component | AppPreview |
| Description | Ilustração com dados fictícios; anunciada como imagem [Q3] |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| default | Rótulo "Exemplo ilustrativo" e a tabela fictícia | carregamento |
| scroll | A tabela rola dentro da região quando não cabe | largura estreita |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| label | string | yes | "Prévia do app, exemplo ilustrativo" | Nome acessível |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Abaixo do formulário, largura toda; rola na própria região se não couber |
| tablet (768–1024px) | Abaixo do formulário, largura toda |
| desktop (>1024px) | Ao lado do texto, como no canvas |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `role="img"` com `aria-label`; o conteúdo interno com `aria-hidden="true"` |
| Keyboard interaction | Sem foco; em tela estreita, a região de rolagem recebe foco (`tabindex="0"`) |
| Label / aria-label | "Prévia do app, exemplo ilustrativo" e "Resultado por modo, valores ilustrativos" |
| Contrast ratio | WCAG AA no texto visível, inclusive nos selos PAPER e REAL |
| Screen reader | Anuncia só o nome; nenhum número fictício é lido |
| Focus management | — |

### Usage Example

```
<AppPreview label={messages.preview.label} />
```

## WaitlistSummary (resumo de visitas no admin)

| Field | Value |
|---|---|
| Component | WaitlistSummary |
| Description | Tabela de visitas, pedidos e conversão por período [Q4] |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| loading | Linhas de esqueleto | carregamento |
| default | Três linhas: Hoje, Últimos 7 dias, Últimos 28 dias | dados carregados |
| empty | Conversão "sem dados" no período com zero visitas | zero visitas |
| error | "Não foi possível carregar o resumo." e "Tentar de novo" | falha da leitura |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| periods | lista de {período, visitas, pedidos} | yes | — | Vinda da API do admin |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Dentro de uma `TableScroll` "Resumo do site" |
| tablet (768–1024px) | Tabela inteira |
| desktop (>1024px) | Tabela inteira |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `table` com `caption` "Resumo do site", `columnheader` e `rowheader` |
| Keyboard interaction | Sem foco, salvo a região de rolagem em tela estreita |
| Label / aria-label | Nota visível "Números indicativos. Dias contados em UTC." |
| Contrast ratio | Como o kit do admin |
| Screen reader | Lê a tabela; o erro é anunciado (`role="status"`) |
| Focus management | "Tentar de novo" mantém o foco no bloco |

### Usage Example

```
<WaitlistSummary periods={summary.periods} />
```

## WaitlistTable e diálogos (admin)

| Field | Value |
|---|---|
| Component | WaitlistTable, IssueInviteDialog, DeleteRequestDialog |
| Description | Lista dos pedidos com "Emitir convite" e "Apagar" |
| Category | display |

### States

| State | Description | Trigger |
|---|---|---|
| loading | Linhas de esqueleto | carregamento |
| default | Pedidos, mais antigos primeiro, paginados | dados carregados |
| empty | "Nenhum pedido na lista de espera. Os pedidos feitos no site aparecem aqui." | lista vazia |
| error | "Não foi possível carregar a lista." e "Tentar de novo" | falha da leitura |
| busy | Botão do diálogo "Emitindo…" ou "Apagando…", desativado | ação em andamento |
| action-error | Erro em texto no diálogo; o pedido fica | falha da ação |
| gone | Diálogo fecha; "Este pedido já não está na lista." e a lista atualiza | `404` da ação |

### Props / Inputs

| Prop | Type | Required | Default | Description |
|---|---|---|---|---|
| page | number | no | 1 | Página atual |

### Responsive Behaviour

| Breakpoint | Behaviour |
|---|---|
| mobile (<768px) | Dentro de uma `TableScroll` "Pedidos de convite" |
| tablet (768–1024px) | Tabela inteira |
| desktop (>1024px) | Tabela inteira |

### Accessibility

| Requirement | Implementation |
|---|---|
| ARIA role | `table`; diálogos com nome acessível e foco preso |
| Keyboard interaction | Tab entre os botões; Esc fecha o diálogo sem ação |
| Label / aria-label | "Emitir convite para ana@exemplo.com", "Apagar o pedido de ana@exemplo.com" |
| Contrast ratio | Como o kit do admin |
| Screen reader | Avisos de sucesso, falha e pedido que saiu numa região `role="status"` |
| Focus management | Abre: foco no primeiro controle. Fecha sem ação: volta ao botão que abriu. Linha saiu: foco na linha seguinte ou no h1 |

### Interaction

- Emitir: o diálogo mostra o e-mail com "Copiar e-mail" e o aviso; o fundador escolhe a conta e a validade; "Emitir convite" emite e apaga o pedido juntos; o diálogo passa a "Convite emitido", com o link uma vez, "Copiar link" e de novo o e-mail com "Copiar e-mail". Fechar atualiza a lista.
- Apagar: confirmação; "Apagar pedido" apaga; "Cancelar" ou Esc fecham sem mudar nada.

### Usage Example

```
<WaitlistTable page={1} />
```
