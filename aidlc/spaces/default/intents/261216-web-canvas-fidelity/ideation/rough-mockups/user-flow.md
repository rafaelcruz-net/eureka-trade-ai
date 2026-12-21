# Fluxo do usuário

Entradas: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `ideation/scope-definition/intent-backlog.md`. O intent não muda o fluxo nem as rotas do app (C-01); o fluxo abaixo mostra por onde o convidado passa e qual prancheta cada passo segue, para a comparação lado a lado.

## Caminho principal

```
+-------------------+     +-------------------+     +-------------------+
| /convite          | --> | /convite/[codigo] | --> | /entrar           |
| WebConvite (W10)  |     | WebConvite (W11)  |     | Entrar (W01)      |
+-------------------+     +-------------------+     +---------+---------+
                                                              |
                                                              v
+-------------------+     +-------------------+     +-------------------+
| /bots/new         | <-- | /scanner          | <-- | /  (Painel)       |
| WebBotNovo (W05)  |     | Scanner (W03)     |     | Main (W02)        |
+---------+---------+     +-------------------+     +-------------------+
          |
          v
+-------------------+     +-------------------+     +-------------------+
| /bots/[botId]     | --> | /bots             | --> | /pnl              |
| WebBot (W07)      |     | WebBots (W04)     |     | WebPnl (W08)      |
+-------------------+     +-------------------+     +-------------------+
```

Texto: o convidado abre o convite, aceita os termos e conecta a carteira, entra, vê o painel, abre o scanner, cria um bot PAPER a partir de um token, acompanha o bot, a lista de bots e o P&L.

## Caminhos de apoio

| Caminho | Telas e pranchetas |
|---|---|
| Conta e dados | `/conta` (WebConta W09) → `/termos` e `/privacidade` (WebTermos W13 e W14) |
| Novo aceite | Qualquer rota → `/novo-aceite` (WebNovoAceite W12) quando há versão nova dos termos |
| REAL (só o fundador nesta fase) | `/real` (WebReal W15) → `/real/ativacao` (W16 e W17) → `/real/deposito-saque` (W18) → `/real/modo` (W19) → `/real/ordens` (W20) |

## Arquitetura da informação

- Moldura (WebNav e WebTop) em todas as telas com login: Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot e Conta.
- Telas sem menu: entrada, convite, novo aceite, termos e privacidade.

## Assumptions & Open Questions

None.
