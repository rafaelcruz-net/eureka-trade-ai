# Especificação funcional — U4 `u4-real-web`

Histórias desta Unit (`inception/user-stories/stories.md`): US4.1 e a US1.6, compartilhada com as outras Units (a U4 aplica a régua que a U1 criou) [desc].

Base: `functional-design-questions.md` (Q1 a Q4 com a recomendada, a Q1 confirmada pelo fundador; Q5 a Q14 com A, decisão do fundador em 2026-12-15) [Q1] [Q2] [Q3], `rules.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR1, FR2, FR4.4, FR19; NFR1, NFR2, NFR9 a NFR15), `inception/units-generation/unit-of-work.md` (U4), `inception/domain-design/components.md` (`WebRealScreens`), `inception/contract-design/contract-summary.md` (C3 e C5), `ideation/rough-mockups/wireframes.md` e `user-flow.md` (W15 a W20), as pranchetas `WebReal*` e o código do commit `9d501a0` [scope].

Unit `ui`, sem entidade nova: esta especificação é a fonte dos fluxos de tela e das transições de estado. Não há diagrama de entidades, porque a Unit não cria nem muda entidade, rota, contrato ou regra do REAL. O resumo das regras no fim é derivado de `rules.md`, que é a fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta; as Q4 a Q14 são citadas como "Q4" a "Q14".

## Entrada comum das telas do REAL (BR7.1, BR7.2)

1. O item "Carteira do bot", com o selo "REAL" à direita, só aparece no menu com o REAL ligado no servidor (FR4.4, desvio nº 1). Com o REAL desligado (o padrão), as rotas `/real/*` continuam existindo e mostram "O REAL ainda não está disponível".
2. As telas W15, W19 e W20 rodam dentro do `RealArea`: lê a liberação; `403 REAL_DISABLED` mostra o estado indisponível; sem carteira do bot (`404`) a tela vai para `/real/ativacao`; com a carteira, a tela desenha o conteúdo.
3. A tela W18 roda no `RealArea` com `withdrawal`: não lê a liberação e usa a API sem o bloqueio do novo aceite, para o saque funcionar com o REAL desligado, sem a liberação e sem o novo aceite. Nada nesta Unit muda esses caminhos.
4. A W17 (`/real/carteira`) só redireciona para `/real` e não tem tela.

## Fluxos

### F1 — Visão geral (`/real`, W15, `WebReal`) (US4.1; BR1.1 a BR1.8)

1. A moldura desenha o h1 "Carteira do bot · Visão geral" com o selo "REAL" (sem "◆", Q1).
2. Faixas de estado acima do conteúdo, quando valem: pausa (com o motivo e "O saque continua disponível.") e liberação que não está em vigor. Elas não têm prancheta e ficam como hoje.
3. Cartão "Saldo": "Saldo total" e o total do servidor em 44 px; à direita "Depósito e saque" (pílula primária, foco inicial do Tab no conteúdo) e "Ordens"; abaixo, as quatro partes (Saldo livre, Reservado em ordens, Reserva para taxas, Acima do teto) na Mono; a linha "Saldo conferido em …" abaixo das partes (desvio nº 34).
4. Cartões "Modo" e "Teto de operação" lado a lado: o h2 "Modo", o nome do modo, a descrição e "Trocar modo" (leva a `/real/modo`); o h2 "Teto de operação", o campo "Novo teto em SOL" e "Salvar teto" em linha. Acima do campo, a linha do teto atual com o máximo e, quando vale, "Ajustado pelo administrador"; abaixo, a frase do caminho do valor digitado (desvio nº 35).
5. "Salvar teto": o valor é conferido pelo `money.ts` (vazio, negativo, acima de 10 SOL ou com mais de 9 casas é recusado com o texto de hoje, sem chamada). Valor menor ou igual ao teto: o teto é salvo direto e a tela diz "Teto salvo." e, quando vale, o aviso da exposição. Valor maior: abre a confirmação "Subir o teto"; "Confirmar" pede o desafio `RAISE_CAP`, a assinatura da carteira principal e salva. Recusas e erros, como hoje.
6. Cartão "P&L REAL (com taxas)": o h2 e "Separado do PAPER; os valores nunca são somados." na mesma linha; Realizado, Não realizado e Taxas. O h2 sem selo e a seta ▲ ou ▼ antes do realizado e do não realizado (Q7); abaixo, a lista das posições com "Definir stop e alvo" (desvio nº 36). Um erro do P&L aparece só no cartão, com "Tentar de novo", e o saldo continua.
7. Em 360 px, os cartões empilham, os valores longos quebram dentro do cartão e a página não rola para o lado.

### F2 — Ativação (`/real/ativacao`, W16, `WebRealAtivacao`) (US4.1; BR2.1 a BR2.6)

1. A moldura desenha o h1 "Carteira do bot" com o selo "REAL". Com a carteira do bot já ativa, a tela vai para `/real`, como hoje.
2. Sem liberação em vigor, a tela mostra o estado da liberação; com o REAL desligado, "O REAL ainda não está disponível"; nos dois casos, sem o trilho.
3. Com um passo aberto, o trilho "Etapas da ativação" fica no alto (Q2): o passo atual "N · nome" com `aria-current="step"`, os concluídos só com o nome e "concluído" para leitores de tela, os futuros "N · nome".
4. Passo 1 "Termos do REAL" (sem prancheta): o texto dos termos vigentes, a caixa "Li e aceito os termos do REAL (posso perder todo o valor depositado)", "Marque a caixa para continuar." e "Continuar", desabilitado até a marca. "Continuar" registra o aceite pela rota de hoje e lê a liberação de novo.
5. Passo 2 "Consentimento": a explicação, a nota "Esta assinatura não é a do login e não movimenta fundos.", "Teto inicial em SOL (máximo 10)" com 1 e "Assinar na carteira", que abre a confirmação "Ativar a carteira do bot" com o valor e o efeito. "Confirmar": desafio `ACTIVATE`, assinatura da carteira principal com `signMessage`, ativação com a `Idempotency-Key` do corpo. "Cancelar", ao lado de "Assinar na carteira", leva ao painel sem chamada ao servidor (Q9).
6. Passo 3 "Pronto": o cartão troca o do consentimento; "Endereço da carteira do bot", o endereço inteiro, "Próximo: defina o teto e deposite." e "Ir para Depósito e saque". "Copiar" fica ao lado do endereço (desvio nº 37).

### F3 — Depósito e saque (`/real/deposito-saque`, W18, `WebRealSaque`) (US4.1; BR3.1 a BR3.5)

1. A moldura desenha o h1 "Depósito e saque" com o selo "REAL". Avisos acima dos cartões, quando valem: termos novos pendentes ("…o saque continua disponível"), kill switch ("…o saque continua disponível") ou a faixa de pausa.
2. Cartão "Depositar": "Envie SOL da sua carteira principal para o endereço da carteira do bot:" (Q11), o endereço inteiro da carteira do bot, "Copiar" (foco inicial do Tab no conteúdo) e "O bot opera até o teto; o que passar dele fica disponível só para saque.".
3. Cartão "Sacar": "Sacar para: <endereço abreviado> (sua carteira principal)", o valor livre ("Disponível para saque", ou "… agora" com o saque limitado por divergência, desvio nº 38) e "Reservado em ordens", "Valor do saque em SOL", "Sacar", "Sacar tudo" e "Vender tudo e sacar"; no fim, "O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado." (Q12).
4. "Sacar" confere o valor no `money.ts` (positivo, até o livre, até 9 casas) e abre a confirmação com Valor, Destino e Efeito; "Sacar tudo" e "Vender tudo e sacar" abrem a confirmação própria. "Confirmar" envia como hoje, e o acompanhamento "Saque: <estado>" ou o da venda total aparece abaixo.
5. Em nenhum estado (kill switch, REAL desligado, sem liberação, sem o novo aceite, pausa) o cartão "Sacar" some ou fica desabilitado por causa do estado do REAL.

### F4 — Modo (`/real/modo`, W19, `WebRealModo`) (US4.1; BR4.1 a BR4.5)

1. A moldura desenha o h1 "Modo do REAL" com o selo "REAL"; a faixa de pausa, quando vale.
2. O formulário tem a legend "Como o bot opera com dinheiro real?" e os três cartões de opção com o rádio nativo: Assinada, Automática nas saídas (com "Em breve" e desabilitada quando as saídas estão desligadas, exceto para quem já está nela) e Automática total; o modo atual leva " (atual)" na cor discreta.
3. Com a escolha igual ao atual, "Salvar modo" fica desabilitado com "Escolha um modo diferente do atual.".
4. "Salvar modo" com outra escolha abre o diálogo: "Voltar para Assinada" (efeito "As ordens ainda não enviadas serão canceladas. A troca vale na hora.") ou "Subir de modo" (efeito com o consentimento). O efeito aparece como parágrafo, sem o rótulo "Efeito" (Q4). O foco inicial vai a "Cancelar".
5. "Confirmar": voltar a Assinada vale na hora; subir pede o desafio `RAISE_MODE`, a assinatura e o `PUT` do modo. Depois, "Modo <nome> salvo." e o cartão marcado passa a ser o atual.

### F5 — Ordens (`/real/ordens`, W20, `WebRealOrdens`) (US4.1; BR5.1 a BR5.6)

1. A moldura desenha o h1 "Ordens" com o selo "REAL".
2. A tablist "Ordens" mostra as abas "Ordens" e "Condicionais" no trilho segmentado; as setas trocam a aba, e só o painel escolhido é desenhado.
3. Aba "Ordens": a partir de 768 px, a região "Tabela de ordens REAL" com as oito colunas de hoje, a da data como "Data e hora (seu fuso)" (desvio nº 39), e o selo do estado sem símbolo; abaixo de 768 px, um cartão por ordem. "Carregar mais" lê a página seguinte pelo cursor; vazio, carregando e erro como hoje.
4. Aba "Condicionais" (sem prancheta): a lista das saídas automáticas, com "Cancelar saída", como hoje.
5. O painel "Exportar histórico (CSV)" fica abaixo das abas (desvio nº 40).

## Transições de estado

### Passos da ativação (BR2.2 a BR2.6)

```mermaid
stateDiagram-v2
    [*] --> Carregando
    Carregando --> Indisponivel : 403 REAL_DISABLED
    Carregando --> Liberacao : liberação fora de vigor
    Carregando --> Passo1 : TERMS_REACCEPTANCE_REQUIRED
    Carregando --> Passo2 : liberação ACTIVE e carteira 404
    Carregando --> VisaoGeral : carteira já ativa
    Passo1 --> Carregando : Continuar registra o aceite
    Passo2 --> Passo2 : recusa da carteira ou erro
    Passo2 --> Passo3 : Confirmar ativa a carteira
    Passo3 --> Deposito : Ir para Depósito e saque
    Indisponivel --> [*]
    Liberacao --> [*]
    VisaoGeral --> [*]
    Deposito --> [*]
```

Em texto: a tela só mostra o trilho nos passos 1, 2 e 3. O passo 1 aparece quando falta o aceite dos termos do REAL; aceitos, a liberação é lida de novo. O passo 2 aparece com a liberação em vigor e sem carteira do bot; uma recusa ou um erro mantém o passo 2 com o texto de hoje. A ativação leva ao passo 3, que leva a "Depósito e saque". Com a carteira ativa, a tela vai para a visão geral.

| Passo aberto | Item 1 | Item 2 | Item 3 |
|---|---|---|---|
| 1 | "1 · Termos do REAL", atual | "2 · Consentimento", futuro | "3 · Pronto", futuro |
| 2 | "Termos do REAL", concluído | "2 · Consentimento", atual | "3 · Pronto", futuro |
| 3 | "Termos do REAL", concluído | "Consentimento", concluído | "3 · Pronto", atual |

### Diálogo de dinheiro (BR4.4, BR3.5)

```mermaid
stateDiagram-v2
    [*] --> Fechado
    Fechado --> Aberto : ação com dinheiro ou troca de modo
    Aberto --> Fechado : Cancelar ou Esc (sem envio em curso)
    Aberto --> Enviando : Confirmar
    Enviando --> Fechado : sucesso
    Enviando --> Erro : recusa ou erro do servidor
    Erro --> Enviando : Tentar de novo (mesmo corpo, mesma chave)
    Erro --> Fechado : Cancelar (descarta a chave)
```

Em texto: o diálogo não muda de comportamento; só o diálogo sem valor nem destino (as trocas de modo) mostra o efeito como parágrafo (Q4).

### Estados das telas (BR8.5)

Cada tela mantém os estados de hoje: carregando (status em texto), erro (aviso com o código para o suporte e "Tentar de novo"), vazio, indisponível, pausado e kill switch. O canvas não desenha esses estados, e eles mantêm os textos e os `data-testid` de hoje no visual de `Estilo`, nos dois temas.

## Decisões do fundador (2026-12-15)

| Pergunta | Tela | Decisão | Desvio |
|---|---|---|---|
| Q1 | todas | sem "◆", sem símbolos nos estados, sem a borda lateral (substitui o intent `261210-restyle-v2`) | — |
| Q5 | W15 | a linha "Saldo conferido em …" fica | nº 34 |
| Q6 | W15 | a linha do teto atual e a frase do caminho ficam | nº 35 |
| Q7 | W15 | setas ▲▼ e h2 sem selo (substitui o "sem seta" do intent `261210-restyle-v2`) | — |
| Q8 | W15 | as posições com "Definir stop e alvo" ficam | nº 36 |
| Q9 | W16 | "Cancelar" leva ao painel | — |
| Q10 | W16 | "Copiar" fica no "Pronto" | nº 37 |
| Q11 | W18 | a frase da prancheta no "Depositar" | — |
| Q12 | W18 | os dois rótulos de hoje e a nota da prancheta | nº 38 |
| Q13 | W20 | as oito colunas de hoje | nº 39 |
| Q14 | W20 | a exportação do histórico fica | nº 40 |

## Resumo das regras (derivado de `rules.md`)

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.8 | visão geral no layout de `WebReal`, com os desvios nº 34 a nº 36 e as setas do P&L REAL (Q7) |
| BR2 | BR2.1 a BR2.6 | ativação com o trilho (Q2), "Cancelar" (Q9) e "Copiar" (desvio nº 37) |
| BR3 | BR3.1 a BR3.5 | depósito e saque, com o saque sempre disponível, a frase da prancheta (Q11), a nota e o rótulo de hoje (desvio nº 38) |
| BR4 | BR4.1 a BR4.5 | modo com "Modo do REAL", "Salvar modo" e o diálogo sem "Efeito" (Q4) |
| BR5 | BR5.1 a BR5.6 | ordens com "Ordens", as abas, as oito colunas (desvio nº 39) e a exportação (desvio nº 40) |
| BR6 | BR6.1 a BR6.5 | selo "REAL" sem "◆", estados sem símbolo e cartões sem a borda lateral (Q1), medidas e ordem |
| BR7 | BR7.1 a BR7.6 | REAL desligado por padrão, saque sempre disponível, `money.ts`, modos nunca somados, nada no servidor, regras do código |
| BR8 | BR8.1 a BR8.7 | régua comum, 111 casos, 80%, desvios nº 34 a nº 40 (próximo livre nº 41), ponto de controle e a captura da W16 (Q3) |

## Assumptions & Open Questions

- As Q5 a Q14 foram respondidas pelo fundador com A em 2026-12-15, e ele confirmou a Q1 (A). As Q1 e Q7 substituem decisões do intent `261210-restyle-v2`: as três marcas do REAL (o "◆", os símbolos dos estados e a borda lateral) e o "sem seta" do P&L REAL.
- O "Pronto" com borda tracejada e a anotação "Etapa 3, depois da assinatura" da `WebRealAtivacao`, e o diálogo ao lado do formulário com "Diálogo de confirmação" da `WebRealModo`, foram lidos como anotações da prancheta: a tela mostra um passo de cada vez, e o diálogo continua modal.
- Os valores das pranchetas (6 casas decimais, "Bot9…wXyZ", "TOKEN A") são dado de exemplo (FR1.2); o app continua com as 9 casas do `money.ts`.
