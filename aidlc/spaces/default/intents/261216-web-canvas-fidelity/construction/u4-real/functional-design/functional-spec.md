# Especificação funcional da U4 (u4-real)

Entradas:
- `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md`;
- `inception/user-stories/stories.md` (US4.1 a US4.6);
- `inception/requirements-analysis/requirements.md` (FR7, FR8, FR10);
- `inception/domain-design/components.md` (WebReal e CapturesSuite);
- `inception/contract-design/contract-summary.md` (nenhum contrato novo);
- as pranchetas WebReal, WebRealAtivacao, WebRealSaque, WebRealModo e WebRealOrdens;
- `rules.md`, `frontend-components.md` e `functional-design-questions.md` desta pasta.

As pranchetas do REAL só existem no tema claro. As cores do escuro vêm da paleta escura do tema (premissa A-02). A estrutura, os tamanhos e os espaçamentos são iguais nos dois temas. A moldura (WebNav com "Carteira do bot" ativa, WebTop com o h1 e o selo REAL) e as larguras (1180 px; 880 px na ativação) já seguem as pranchetas e não mudam.

A U4 não muda a API, o TxSigner, o banco nem o contrato (BR4.14). Todo dado que as telas mostram já vem de `GET /api/v1/real/bot-wallet`, `GET /api/v1/real/release`, `GET /api/v1/real/pnl`, `GET /api/v1/real/orders`, das rotas de saque e das condicionais. O único elemento sem dado é o símbolo do token nas ordens, e ele fica como desvio (D4-9).

## Fluxos

### F1 Visão geral (US4.1; BR4.5, BR4.3)

1. A pessoa abre `/real` (ou `/real/carteira`, que redireciona para `/real`). A `RealArea` lê a liberação e a carteira como hoje. Sem carteira, vai para `/real/ativacao`. Com o REAL desligado, mostra "O REAL ainda não está disponível".
2. Acima dos cartões, os avisos de estado (pausa, liberação não vigente) aparecem no aviso do canvas (BR4.12).
3. Cartão "Saldo" (28 px): "Saldo total" e o total em 44/700, com "Depósito e saque" (primary) e "Ordens" (secondary) à direita. Abaixo, quatro blocos `bg-muted` (Saldo livre, Reservado em ordens, Reserva para taxas, Acima do teto), com rótulo de 12 px e valor em Mono com 9 casas. Depois vem a linha "Saldo conferido em …" (D4-2).
4. Grade de dois cartões de 24 px:
   - "Modo": o nome do modo em 22/700, a descrição e "Trocar modo" (secondary, 40 px);
   - "Teto de operação": a linha "Teto: X (máximo Y)" com "Ajustado pelo administrador" quando houver (D4-3), o campo do canvas "Novo teto em SOL" com "Salvar teto" (primary) alinhado pela base, e a nota fixa com as duas frases, cada uma num elemento.
5. Salvar o teto segue como hoje. Abaixar faz o PATCH direto e mostra o aviso "Com o teto abaixo da exposição…" quando vale. Subir abre a confirmação (BR4.9) e pede a assinatura do desafio `RAISE_CAP`. A validação continua: vazio, inválido, zero, negativo, mais de 9 casas e acima de 10 SOL.
6. Cartão "P&L REAL (com taxas)" (24 px): h2 com "Separado do PAPER; os valores nunca são somados." à direita e três blocos (Realizado, Não realizado, Taxas) com seta e cor de ganho ou perda. Valor sem preço aparece como "sem preço", nunca zero. Abaixo ficam as posições com "Definir stop e alvo" (D4-4).

### F2 Ativação (US4.2; BR4.6)

1. A pessoa abre `/real/ativacao` sem carteira do bot. Com carteira, vai para `/real`.
2. O trilho "Etapas da ativação" mostra as três pílulas, com `aria-current="step"` na atual.
3. Passo 1, "Termos do REAL" (sem prancheta): cartão de 28 px, termos numa caixa de rolagem `bg-muted`, a caixa nativa "Li e aceito os termos do REAL (posso perder todo o valor depositado)" e "Continuar" (primary, 48 px). O Tab vai da caixa a "Continuar".
4. Passo 2, "Consentimento": cartão de 28 px, h2 22/700, a frase da prancheta, o `CanvasNotice` com o escudo simples e "Esta assinatura não é a do login e não movimenta fundos.", o campo "Teto inicial em SOL (máximo 10)" e "Assinar na carteira" (primary, 48 px, padding 24) com "Cancelar" (secondary, 48 px). O Tab vai do campo a "Assinar".
5. "Assinar na carteira" abre a confirmação (BR4.9). Em seguida pede a assinatura do desafio `ACTIVATE` e chama a ativação com a mesma chave de idempotência em cada nova tentativa.
6. Passo 3, "Pronto": cartão tracejado (`border-dashed border-btn-border`, raio 20, padding 24) com h2 "Pronto" 20/700, "Endereço da carteira do bot", o endereço inteiro com "Copiar" (D4-5), "Próximo: defina o teto e deposite." e "Ir para Depósito e saque" (primary). O "Pronto" só aparece depois da ativação.

### F3 Depósito e saque (US4.3; BR4.1, BR4.2, BR4.7)

1. A pessoa abre `/real/deposito-saque`. A `RealArea` com `withdrawal` lê só a carteira do bot, pela API que não redireciona ao novo aceite. A liberação não é lida antes. Nenhum estado do REAL impede a tela (BR4.1).
2. Acima dos cartões aparecem, quando valem, os avisos do kill switch, da pausa e de termos novos pendentes (BR4.12). Esses avisos nunca escondem nem desabilitam o saque.
3. Cartão "Depositar" (28 px): a frase da prancheta, o endereço inteiro (D4-6) com "Copiar" (secondary) e a nota do teto.
4. Cartão "Sacar" (28 px):
   - "Sacar para: <principal 4+4> (sua carteira principal)";
   - os blocos "Disponível para saque" (ou "… agora" na pausa por divergência ou restauração, D4-7) e "Reservado em ordens", em duas colunas;
   - o campo "Valor do saque em SOL", na largura do cartão;
   - os botões "Sacar" (primary, cor principal, DV-02), "Sacar tudo" e "Vender tudo e sacar" (secondary);
   - a nota "O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado."
5. "Sacar" valida só o valor e abre a confirmação com Valor, Destino e Efeito (BR4.9). Ao confirmar, manda o pedido sem destino. O acompanhamento ("Saque: <estado>"), o tempo esgotado, a venda total e os erros seguem como hoje.

### F4 Modo (US4.4; BR4.8, BR4.9)

1. A pessoa abre `/real/modo`. O formulário (28 px) tem a legenda "Como o bot opera com dinheiro real?" e três cartões de opção sobre rádios nativos, com a atual marcada "(atual)".
2. "Automática nas saídas" fica desabilitada com "Em breve" quando as saídas não estão ligadas (D4-8).
3. "Salvar modo" fica desabilitado, com "Escolha um modo diferente do atual.", enquanto nada mudou (D4-8).
4. Subir de modo abre "Subir de modo" e pede a assinatura do desafio `RAISE_MODE`. Voltar para Assinada abre "Voltar para Assinada" ("As ordens ainda não enviadas serão canceladas. A troca vale na hora."), sem assinatura. O consentimento vencido pede nova confirmação, novo desafio e nova chave.
5. O sucesso mostra "Modo X salvo.".

### F5 Ordens e condicionais (US4.5; BR4.10, BR4.11)

1. A pessoa abre `/real/ordens`. As abas "Ordens" e "Condicionais" (`role="tab"`) ficam no trilho segmentado, e as setas trocam a aba.
2. Aba "Ordens": uma leitura ao abrir. Em 768 px ou mais aparece a tabela, com as oito colunas na ordem Data e hora (seu fuso), Lado, Token, Quantidade, Saída, Taxa, Estado e Transação (D4-9). Abaixo de 768 px aparecem os cartões. O estado vai no selo. "Carregar mais" traz a página seguinte, e o erro dela mantém a primeira.
3. Aba "Condicionais": lida só ao abrir a aba, com a mesma tabela e o estado no selo (BR4.11). "Cancelar saída" abre a confirmação, e o cancelamento demorado mostra o aviso de hoje.
4. Abaixo das abas, o painel "Exportar histórico (CSV)" fica no visual do canvas (D4-10).

### F6 Fechamento do intent (US4.6; BR4.15, BR4.16)

1. Com a CI verde no commit final da U4, roda o run completo do `captures`: todas as telas do app e o `apps/admin`, nos dois temas, em 1280 px e 360 px, nos três motores. O run cobre também as telas das partes B2, B3 e B4, adiadas para o fim (D4-11).
2. O resumo da Unit registra o tempo do run, as telas, o SHA e uma tabela por tela (captura, prancheta e desvios), pela lista de conferência da FR10.4, nos dois temas. A tabela vai ao fundador para aprovação.
3. Os casos do `verify.sh` são contados contra a referência medida no commit de partida da B1. Os casos apagados por decisão do fundador nas U2 (Q3 e Q6) e U3 (Q12) aparecem listados à parte (D4-12). A U4 não apaga caso.
4. A lista final de pendências do intent também vai ao fundador: os achados menores das revisões das U1 a U3 e o run do cenário de carga no SHA final.

## Estados das telas

| Tela | Estados |
|---|---|
| `/real` | carregando, erro da liberação ou da carteira com "Tentar de novo", REAL indisponível, sem carteira (vai para a ativação), liberação não vigente, REAL pausado, saldo ausente ("sem dado"), teto com erro ou ajustado pelo admin, P&L carregando, P&L com erro, sem posições, valor "sem preço" |
| `/real/ativacao` | carregando, REAL indisponível, erro, liberação não vigente, termos exigidos, termos carregando ou com erro, "Continuar" bloqueado com o motivo, teto inválido, sem carteira compatível, carteira recusou, erro da ativação, carteira já ativa, pronto |
| `/real/deposito-saque` | kill switch, pausa (oito motivos), termos novos pendentes, divergência ou restauração ("agora"), cópia feita ou falha, confirmação, acompanhamento, tempo esgotado, venda total em andamento, concluída ou parcial, erro do saque |
| `/real/modo` | carregando, erro, pausa, "Em breve", nada mudou, subir com assinatura, voltar sem assinatura, sem carteira compatível, carteira recusou, consentimento vencido, erro, salvo |
| `/real/ordens` | carregando, vazio ("Nenhuma ordem real ainda"), erro, página seguinte carregando ou com erro, cartões abaixo de 768 px, condicionais carregando, vazias, com erro ou com cancelamento demorado, exportação (datas, período, gerando, concluída, limite por hora) |

## Diagrama

```mermaid
flowchart LR
  Visao[apps/web /real] -->|GET bot-wallet, release, pnl| API[apps/api, sem mudança]
  Ativ[apps/web /real/ativacao] -->|release, challenges, activation, legal-documents| API
  Saque[apps/web /real/deposito-saque] -->|GET bot-wallet e withdrawals, sem a liberação| API
  Modo[apps/web /real/modo] -->|PUT mode, challenges| API
  Ordens[apps/web /real/ordens] -->|GET orders, conditionals, exports| API
  Kit[components/ui/canvas] --> Visao
  Kit --> Ativ
  Kit --> Saque
  Kit --> Modo
  Kit --> Ordens
  Captures[e2e-captures, run completo] -->|fotografa| Visao
  Captures -->|fotografa| Admin[apps/admin]
```

Texto: as cinco telas do REAL leem as mesmas rotas de hoje, sem mudança na API. O visual vem do kit só do web (`components/ui/canvas`). A tela de saque lê só a carteira, sem a liberação. O run completo do `captures` fotografa as telas do app e do admin no fim do intent.

## Resumo das regras

Derivado de `rules.md`:
- dinheiro e saque: saque disponível nos mesmos casos e só para a principal, "Sacar" na cor principal, 9 casas por `money.ts` (BR4.1 a BR4.3);
- telas do REAL: visão geral, ativação, depósito e saque, modo, ordens e condicionais (BR4.5 a BR4.8, BR4.10 e BR4.11);
- comuns: botões do canvas sem mudar o kit compartilhado, diálogos `alertdialog` no visual do canvas, avisos e estados (BR4.4, BR4.9, BR4.12 e BR4.13);
- fronteira e testes: sem API, TxSigner nem admin, e nenhum caso apagado (BR4.14 e BR4.15);
- fechamento: run completo e comparação final (BR4.16).

## Desvios e exceções desta Unit

| # | Desvio ou exceção | Motivo |
|---|---|---|
| D4-1 | Valores em SOL com 9 casas, não 6 | não arredondar dinheiro nem esconder lamports (Q1) |
| D4-2 | "Saldo conferido em …" na visão geral | frescor do saldo; lido pelo `real-ui` (Q2) |
| D4-3 | Linha "Teto: X (máximo Y)" com "Ajustado pelo administrador" | mostra o teto atual e a mudança do admin (Q2) |
| D4-4 | Posições com "Definir stop e alvo" no P&L REAL | único caminho até a saída automática (Q2) |
| D4-5 | "Pronto" só depois da ativação, com o endereço inteiro e "Copiar", sem o sobretítulo | endereço por onde entra dinheiro; lido pelo `real-bot-wallet` (Q3) |
| D4-6 | Endereço do depósito inteiro | lido pelo `real-bot-wallet` (Q5) |
| D4-7 | Rótulos "Disponível para saque" e "… agora" | o "agora" avisa a limitação por divergência (Q5) |
| D4-8 | "Salvar modo" desabilitado quando nada mudou; opção "Em breve" | evita confirmação inútil; saídas ainda não ligadas (Q7) |
| D4-9 | Oito colunas nas ordens, token pelo mint abreviado, data com ano e segundos | coluna Transação lida pelo `real-ui`; quantidade e taxa são dado de dinheiro; sem símbolo na API (DV-04); ordens antigas (Q9) |
| D4-10 | Exportação CSV, "Carregar mais" e cartões abaixo de 768 px | única saída fiscal; paginação; lidos pelos specs (Q10) |
| D4-11 | Run da parte B4 junto com o run completo do fim do intent | decisão do fundador em 2026-12-17, como nas U2 e U3; a mudança da regra ALWAYS do `project.md` vai ao ritual de aprendizado do fim do intent |
| D4-12 | Contagem final de casos com os casos apagados nas U2 e U3 listados à parte | AC4.6.2 pede "nenhum perdido", mas o fundador decidiu apagar os casos das funções que saíram (U2 Q3 e Q6; U3 Q12); a U4 não apaga caso |
| D4-13 | Diálogos `alertdialog` com os pares Valor, Destino e Efeito | lidos pelos specs; dado de dinheiro (Q8) |
| D4-14 | "Sacar" na cor principal | segue a prancheta da tela, diferente da "Ação de dinheiro" do guia Estilo (DV-02) |

## Antes do push

Rodar os testes de lista fechada que a mudança alcança:
- a paridade entre `apps/web` e `apps/admin` (`parity.test.ts`, com qualquer arquivo novo só do web na lista fechada) e o `theme.test.ts`;
- `real-lint.test.ts` e `real-look.test.tsx` (as classes que mudam com o canvas);
- `prohibited-terms.test.ts`, com os textos novos no catálogo `features/real/messages.ts`;
- o ESLint das pastas do REAL (sem `style`, sem `BigInt` fora de `money.ts`);
- `playwright test --list`, para contar os casos contra a referência.
