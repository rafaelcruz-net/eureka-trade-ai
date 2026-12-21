# Perguntas do Design Funcional da U4 (u4-real)

Contexto: as pranchetas WebReal, WebRealAtivacao, WebRealSaque, WebRealModo e WebRealOrdens foram comparadas com as telas de hoje (`apps/web/src/features/real/screens` e `components`, rotas em `apps/web/src/app/real`). A moldura (menu, topo, h1 e selo REAL) e as larguras (1180 px e 880 px na ativação) já seguem as pranchetas. As diferenças de visual que valem para todas as telas são estas:

- botões e links-pílula usam o botão do kit compartilhado, e a prancheta pede o do canvas (`canvasButtonVariants`: principal 700/15 px, secundário com `border-btn-border`);
- os cartões Modo, Teto, P&L e Pronto têm 28 px de espaçamento interno, e a prancheta pede 24;
- os rótulos dos blocos internos têm 13 ou 14 px, e a prancheta pede 12;
- os campos de valor usam o campo do kit compartilhado, e a prancheta pede o campo do canvas;
- o diálogo de confirmação usa raio 16 e `shadow-lg`, e a prancheta pede raio 24, padding 28 e `--shadow-dialog`;
- as abas das ordens usam `bg-card` com borda, e a prancheta pede `bg-segment-active` sem borda.

Todas essas diferenças são corrigidas com os arquivos só do web (`components/ui/canvas/*` e `canvas-dialog.tsx`), sem mudar o kit compartilhado com o admin. A Unit não muda a API nem o TxSigner. Pela regra "A prancheta vale", os desvios nº 34 a nº 40 do intent `261213-canvas-fidelity` deixaram de valer e são decididos de novo aqui. As respostas seguem a recomendação, como pede o fundador. Os pontos que tocam dinheiro (Q1, Q6 e Q9) ficam visíveis no resumo para ele confirmar.

## Q1. [Dinheiro] Quantas casas decimais têm os valores em SOL?

As pranchetas mostram 6 casas ("2,450000 SOL"). O app mostra 9 (lamports), e os specs leem 9 ("0,030000000 SOL", "0,000000001 SOL").

A. Ficam as 9 casas (desvio registrado). Com 6 casas, o app teria de arredondar ou truncar dinheiro, o que a regra do REAL proíbe, e um saque de 0,000000001 SOL sumiria da tela (Recomendado)
B. 6 casas, como a prancheta, com uma regra nova de apresentação em `money.ts`
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Visão geral (WebReal): o que fica do que a prancheta não desenha?

A prancheta não tem a linha "Saldo conferido em …" (ex-desvio nº 34), nem a linha "Teto: X (máximo Y)" com "Ajustado pelo administrador" (nº 35), nem a lista de posições com "Definir stop e alvo" no P&L REAL (nº 36). A nota do teto é fixa e tem as duas frases. Hoje o app mostra uma das frases, conforme o valor digitado.

A. Ficam a linha "Saldo conferido em …" (prova de frescor do saldo, lida pelo `real-ui`), a linha do teto atual e a lista de posições com "Definir stop e alvo" (único caminho até a saída automática, lido pelo `real-v2-exits`), cada uma como desvio. A nota do teto segue a prancheta: as duas frases fixas abaixo do formulário, cada frase no seu elemento, para os testes continuarem achando cada uma. O aviso "Com o teto abaixo da exposição…" continua depois de salvar (Recomendado)
B. Segue a prancheta ao pé da letra: as três partes saem, e os casos de teste delas são apagados
X. Other (please specify)

[Answer]: A

## Q3. [Produto] Ativação (WebRealAtivacao): como fica o cartão "Pronto"?

A prancheta desenha o "Pronto" tracejado como prévia abaixo do consentimento, com o sobretítulo "Etapa 3, depois da assinatura" (uma anotação do canvas). Nele, o endereço aparece abreviado e sem "Copiar". Hoje o "Pronto" aparece só depois da ativação, em cartão sólido, com o endereço inteiro e "Copiar" (ex-desvio nº 37).

A. O "Pronto" continua aparecendo só depois da ativação, com a borda tracejada `border-btn-border`, raio 20 e padding 24 da prancheta, sem o sobretítulo. O endereço fica inteiro e com "Copiar", porque é por onde entra dinheiro e o spec `real-bot-wallet` lê o endereço inteiro (desvio registrado) (Recomendado)
B. A prévia tracejada aparece durante o consentimento, como na prancheta. Ela mostraria um endereço que ainda não existe
X. Other (please specify)

[Answer]: A

## Q4. [Produto] Ativação: o passo 1 (Termos do REAL) não tem prancheta. Como fica?

A. Mesmo visual do consentimento: cartão de 28 px, caixa de rolagem dos termos no bloco `bg-muted`, caixa de seleção nativa e "Continuar" com o botão do canvas, sem mudar a ordem do Tab. O aviso "Esta assinatura não é a do login e não movimenta fundos." passa para o `CanvasNotice`, com o ícone de escudo simples da prancheta (Recomendado)
B. O passo 1 fica como está
X. Other (please specify)

[Answer]: A

## Q5. [Produto] Depósito e saque (WebRealSaque): como ficam o endereço do depósito e o rótulo do valor livre?

A prancheta mostra o endereço do depósito abreviado e sempre "Disponível para saque agora". Hoje o endereço fica inteiro (lido pelo spec), e o "agora" aparece só com a pausa por divergência ou restauração (ex-desvio nº 38, conferido pelo teste Jest).

A. O endereço do depósito fica inteiro, com "Copiar", no bloco da prancheta (raio 12). Os dois rótulos ficam ("Disponível para saque" e "… agora" com a pausa por divergência), como desvio. Os blocos do saque passam a duas colunas fixas, com padding 12 e rótulo 12 px. O campo estica na largura do cartão (Recomendado)
B. Segue a prancheta: endereço abreviado e sempre "agora"
X. Other (please specify)

[Answer]: A

## Q6. [Dinheiro] Saque: o que garante que ele continua disponível nos mesmos casos de hoje?

Hoje a tela de saque lê só a carteira do bot, sem a liberação, pela API que não redireciona ao novo aceite. O cartão "Sacar" é sempre desenhado, e os três botões nunca ficam desabilitados por kill switch, pausa, REAL desligado, liberação ou termos pendentes. O destino é sempre a carteira principal que vem do servidor.

A. A troca só mexe em classes e componentes de apresentação. Não muda `withdrawal`, `useQuietApi`, a ausência de `disabled` nem o destino, e nenhuma condição nova envolve o cartão "Sacar". "Sacar" usa a variante `primary` do botão do canvas (cor principal, DV-02), nunca a `money`. "Sacar tudo" e "Vender tudo e sacar" usam a `secondary`. Os testes de hoje continuam e ganham um caso que confere "Sacar" na cor principal com o kill switch acionado (Recomendado)
B. Other rule
X. Other (please specify)

[Answer]: A

## Q7. [Produto] Modo (WebRealModo): o que fica do que a prancheta não desenha?

A prancheta mostra "Salvar modo" sempre habilitado e não mostra a opção "Em breve" (as saídas ainda não ligadas). O `OptionCard` do kit põe a descrição dentro do rótulo do rádio. Com isso, o nome acessível que os specs leem (`getByLabel('Assinada', { exact: true })`) mudaria.

A. Ficam o botão desabilitado com "Escolha um modo diferente do atual." quando nada mudou e a opção "Em breve" (rádio desabilitado, cartão com opacidade 60%), como desvio e estado. Os cartões usam a constante `optionCardClasses` do kit (`bg-option-selected` e borda principal no escolhido, gap 14, rádio de 18 px), com a estrutura de hoje: o rótulo só com o nome e a descrição por `aria-describedby`. Os rádios continuam nativos (Recomendado)
B. Usa o componente `OptionCard` e muda os specs e os testes que leem o nome do rádio
X. Other (please specify)

[Answer]: A

## Q8. [Produto] Diálogos de confirmação: `dialog` ou `alertdialog`?

A prancheta desenha `role="dialog"`. Os specs e os testes leem `alertdialog` nos diálogos de teto, ativação, saque e modo. Os pares "Valor / Destino / Efeito" dos diálogos de dinheiro não estão na prancheta (só o de modo está).

A. Fica o `alertdialog`, com o visual do canvas (raio 24, padding 28, `--shadow-dialog`, `bg-card`, título 20 px 700, texto `text-text-secondary`, botões à direita com gap 10), pelas classes de `canvas-dialog.tsx` aplicadas ao mesmo primitivo, com o `<style>` com nonce de hoje. Ficam os pares "Valor / Destino / Efeito" (dado de dinheiro), como desvio (Recomendado)
B. Troca por `dialog` e muda os specs
X. Other (please specify)

[Answer]: A

## Q9. [Dinheiro] Ordens (WebRealOrdens): quais colunas e qual token?

A prancheta tem cinco colunas: Data e hora, Lado, Token (pelo símbolo), Valor (em SOL) e Estado. Hoje são oito, com Token antes de Lado (ex-desvio nº 39): Data e hora (seu fuso), Token, Lado, Quantidade, Saída, Taxa, Estado e Transação. A ordem REAL não traz o símbolo do token, e a Unit não muda a API. A coluna Transação é lida pelo `real-ui`.

A. Ficam as oito colunas no visual da prancheta (cabeçalho em caixa alta 12 px, linhas finas), com Lado antes de Token, como na prancheta. O token continua pelo mint abreviado 4+4 (sem símbolo na API, DV-04). A data mantém o formato de hoje, com ano e segundos (ordens antigas, conferência com o explorador). Tudo isso fica como desvio, e o teste Jest muda só a ordem das colunas (Recomendado)
B. Cinco colunas, com "Valor" em SOL derivado no app (compra = entrada, venda = saída) e as demais só nos cartões abaixo de 768 px
X. Other (please specify)

[Answer]: A

## Q10. [Produto] Ordens: o que fica do que a prancheta não desenha?

Hoje a tela de ordens tem o painel "Exportar histórico (CSV)" (ex-desvio nº 40, a única saída fiscal do REAL, lida pelo `real-v1-exports`), o "Carregar mais" (paginação) e os cartões abaixo de 768 px (lidos pelo `u3-real-csp`).

A. Os três ficam, no visual do canvas (cartão, botão secundário e selos), como desvio (exportação) e estados (paginação e cartões) (Recomendado)
B. A exportação sai da tela
X. Other (please specify)

[Answer]: A

## Q11. [Produto] Aba "Condicionais": como "segue a mesma tabela"?

A aba não tem prancheta. Hoje o cabeçalho dela não é em caixa alta, e o estado aparece em texto simples.

A. A aba usa o mesmo cartão (raio 20, padding 8×12), o cabeçalho em caixa alta 12 px, as linhas finas e o estado no selo do kit: `OPEN`, `PENDING_SIGNATURE` e `CANCELLING` em atenção; `FILLED` em sucesso; `FAILED` em erro; `CANCELLED` e `EXPIRED` no neutro. Ficam as colunas, o botão "Cancelar saída", os testids e os textos ("Aberta", "Cancelada") que os specs leem (Recomendado)
B. Fica como está, com o estado em texto
X. Other (please specify)

[Answer]: A

## Q12. [Produto] Avisos acima dos cartões (pausa, kill switch, termos novos pendentes, liberação não vigente): como ficam?

Nenhuma prancheta desenha esses avisos. Eles são estados das telas.

A. Ficam, no visual de aviso do canvas (`CanvasNotice` com a variante de atenção). O "⛔" em texto do kill switch vira o ícone do `lucide-react` com `aria-hidden`, sempre ao lado do texto. O teste de classes muda junto (Recomendado)
B. Ficam como estão
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1 (dinheiro): os valores em SOL continuam com 9 casas, não 6 como na prancheta (desvio), para não arredondar dinheiro nem esconder lamports.
- Q2: na visão geral ficam "Saldo conferido em …", a linha do teto atual com "Ajustado pelo administrador" e as posições com "Definir stop e alvo" (desvios). A nota do teto segue a prancheta, com as duas frases fixas.
- Q3: o "Pronto" da ativação aparece só depois da ativação, tracejado como na prancheta, com o endereço inteiro e "Copiar" (desvio).
- Q4: o passo dos Termos do REAL ganha o visual do consentimento. O aviso da assinatura usa o `CanvasNotice` com o escudo simples.
- Q5: no depósito e saque, o endereço do depósito fica inteiro e os dois rótulos ("Disponível para saque" e "… agora") ficam (desvios). Os blocos passam a duas colunas, e o campo ocupa a largura do cartão.
- Q6 (dinheiro): o saque continua disponível nos mesmos casos de hoje e só para a carteira principal. Só a apresentação muda. "Sacar" fica na cor principal (DV-02), e um teste confere isso com o kill switch acionado.
- Q7: no modo, ficam o botão desabilitado quando nada mudou e a opção "Em breve" (desvio e estado). Os cartões usam o visual do cartão de opção do canvas, com a estrutura acessível de hoje e rádios nativos.
- Q8: os diálogos continuam `alertdialog`, com o visual do diálogo do canvas, e ficam os pares Valor, Destino e Efeito (desvio).
- Q9 (dinheiro): as ordens mantêm as oito colunas no visual da prancheta, com Lado antes de Token, o mint abreviado no lugar do símbolo e a data de hoje (desvios). A API não muda.
- Q10: ficam a exportação CSV, o "Carregar mais" e os cartões abaixo de 768 px, no visual do canvas.
- Q11: a aba "Condicionais" segue a mesma tabela, com o estado em selo (atenção, sucesso, erro e neutro).
- Q12: os avisos de pausa, kill switch, termos e liberação ficam, no aviso do canvas, com ícone no lugar do "⛔".

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
