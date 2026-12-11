# Especificação funcional — U3 `u3-real-screens`

Base: `rules.md` desta Unit, `functional-design-questions.md` (Q1 a Q3), `inception/user-stories/stories.md` (US3.1), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` (WebRealScreens), `inception/contract-design/contract-summary.md`, `inception/refined-mockups/mockups.md` (seções 3 e 5), as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens` e o código de hoje (`features/real`, `app/real`).

A U3 passa ao visual do canvas as telas do REAL do convidado, nos dois temas. Ela não muda rota, contrato, texto, regra do REAL nem condição de saque.

## Entidades da Unit

A U3 não cria entidade nem dado. Ela só lê o que as telas de hoje já recebem da API, pelos tipos de `features/real/api.ts`:

| Dado | Onde aparece | Formatação |
|---|---|---|
| Carteira do bot (saldo total, livre, reservado, reserva para taxas, acima do teto, teto, endereço) | W15, W16, W18 | `money.ts`, em SOL; endereço abreviado de hoje |
| Modo do REAL (Assinada, Automática nas saídas, Automática total) | W15, W19 | textos de `realMessages` |
| Ordem REAL (data e hora, lado, token, valor, estado, valor reservado) | W20 | `money.ts`; estado pelo `OrderStateBadge` |
| Condicional (stop, alvo) | W20, aba Condicionais | como hoje |
| P&L REAL (realizado, não realizado, taxas, posições) | W15 | `money.ts`; não realizado sem preço é `unknown`, nunca zero |

## Telas da Unit

| Tela | Rota | Prancheta | O que muda |
|---|---|---|---|
| W15 Visão geral | `/real` | `WebReal` | cartão do saldo com as quatro partes em grade, cartões do modo, do teto e do P&L REAL; valores na JetBrains Mono; P&L com a cor de alta e baixa |
| W16 Ativação | `/real/ativacao` | `WebRealAtivacao` | cada etapa num cartão; "Passo N de 3" de hoje; botões do kit |
| W17 Carteira | `/real/carteira` | nenhuma | sem mudança: só redireciona para `/real` |
| W18 Depósito e saque | `/real/deposito-saque` | `WebRealSaque` | cartões Depositar e Sacar; endereço e valores na JetBrains Mono; aviso do saque sempre disponível |
| W19 Modo | `/real/modo` | `WebRealModo` | cada modo num cartão de opção com rádio nativo; diálogo de confirmação no kit |
| W20 Ordens | `/real/ordens` | `WebRealOrdens` | abas em trilho segmentado; tabela e cartões com o selo do estado na variante de BR1.1 |

Todas levam o h1 de hoje com o `RealBadge` ao lado. O botão "Tema escuro" vem da moldura da U1 e não muda.

## Selo do estado da ordem (W20)

| Estado | Texto de hoje | Variante |
|---|---|---|
| `PROPOSED` | Proposta | `warning` |
| `QUOTED` | Cotada | `warning` |
| `SIGNED` | Assinada | `warning` |
| `SENT` | Enviada | `warning` |
| `CONFIRMED` | Confirmada | `success` |
| `FAILED` | Falhou | `error` |
| `AMBIGUOUS` | Em conferência (com o valor reservado) | `warning` |
| `CANCELLED` | Cancelada | `neutral` |
| fora do mapa | o código cru, como hoje | `neutral` |

O símbolo de hoje continua antes do texto, escondido do leitor de tela, porque testes Jest leem o texto com ele (BR1.2).

## Fluxos

### F1 — Abrir a área do REAL (W15)

1. A pessoa abre `/real`.
2. Sem carteira do bot, a tela de hoje leva à ativação (W16), sem mudança.
3. Com carteira, a visão geral mostra o saldo, o modo, o teto e o P&L REAL nos cartões do canvas.
4. O P&L REAL fica no próprio cartão, separado do PAPER e sem soma.

### F2 — Ativar a carteira do bot (W16)

1. A etapa 1 (Termos do REAL), a 2 (Consentimento, com a assinatura na carteira) e a 3 (Pronto, com o endereço) aparecem cada uma num cartão.
2. O texto "Passo N de 3" e o h2 de cada etapa são os de hoje.
3. A assinatura de consentimento, o teto inicial e os erros seguem o fluxo de hoje.

### F3 — Depositar e sacar (W18)

1. O cartão Depositar mostra o endereço da carteira do bot com o botão Copiar.
2. O cartão Sacar mostra o destino (a carteira principal), o disponível, o reservado, o campo do valor e os botões Sacar, Sacar tudo e Vender tudo e sacar.
3. Com o kill switch acionado, o REAL desligado ou sem liberação, o cartão Sacar continua com os botões habilitados (BR4.1).

### F4 — Trocar o modo (W19)

1. Os três modos aparecem como cartões de opção, com o rádio nativo; o atual traz "(atual)".
2. Salvar abre a confirmação de hoje no diálogo do kit; a regra de cancelar ordens não enviadas fica como hoje.

### F5 — Ver as ordens (W20)

1. As abas Ordens e Condicionais ficam num trilho segmentado, com os papéis de hoje.
2. Em 1280 px as ordens ficam na tabela; abaixo do ponto de quebra de hoje, em cartões.
3. Cada ordem leva o selo do estado pela tabela acima.

## Transições de tela

```mermaid
flowchart LR
  W17["W17 /real/carteira"] -->|redireciona| W15["W15 /real"]
  W15 -->|sem carteira| W16["W16 /real/ativacao"]
  W16 -->|Ir para Depósito e saque| W18["W18 /real/deposito-saque"]
  W15 --> W18
  W15 -->|Trocar modo| W19["W19 /real/modo"]
  W15 --> W20["W20 /real/ordens"]
```

Em texto: W17 redireciona para W15. Sem carteira, W15 leva a W16, que termina indo para W18. De W15 a pessoa vai a W18, W19 e W20. Todas as transições são as de hoje.

## Resumo das regras

| Regra | Assunto |
|---|---|
| BR1.1 a BR1.4 | selos: variante por estado da ordem, símbolo e texto mantidos, RealBadge, saída dos sinônimos |
| BR2.1 a BR2.5 | telas pela prancheta: cartões, borda do REAL, ativação, modo, ordens |
| BR3.1, BR3.2 | valores só pelo `money.ts`, sem soma; cor de alta e baixa sem seta |
| BR4.1, BR4.2 | saque sempre disponível; sem `localStorage` |
| BR5.1 a BR5.3 | specs sem mudança; 360 px sem rolagem lateral; W17 só redireciona |
| BR6.1 | capturas da parte B3 e lista do fundador |

## Fora desta Unit

- A seta e o sinal do painel (W2), em `features/pnl`: vão para a lista do fundador junto com a seta do REAL (Q2).
- O trilho com os nomes das etapas da ativação (Q3).
- O selo do admin e os sinônimos dele: U4.
- As telas do REAL no admin (`AdminReal*`): U4.
- Os gráficos: U5.

## Histórias

US3.1 (AC3.1.1 a AC3.1.5).

## Assumptions & Open Questions

None.
