# Fluxo do usuário — Novo visual do frontend

Base: `wireframes.md`, `rough-mockups-questions.md`, `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md` ("Fluxo de valor").

Os fluxos são os de hoje: o redesenho não muda rotas nem regras (scope-document, "Fora do escopo"). Este documento mostra por onde a pessoa passa, para o novo visual ser desenhado na ordem em que ela vê as telas.

## 1. Fluxo principal do convidado (PAPER)

```mermaid
flowchart TD
  A[Convite recebido] --> B["/convite/[codigo]: aceita os termos"]
  B --> C["/entrar: conecta a carteira e assina"]
  C --> D["/ (Painel): blocos Simulado e Real separados"]
  D --> E["/scanner: vê tokens com fonte, horário e unknown"]
  D --> F["/bots/new: cria bot PAPER"]
  F --> G["Passo: Descoberta automática ou tokens escolhidos"]
  G --> H["Passo: limites autorizados e ativação"]
  H --> I["/bots/[botId]: acompanha ordens, posições e filtros em uso"]
  I --> J["/pnl: P&L Simulado em US$"]
```

Em texto, a pessoa:

1. abre o convite e aceita os termos;
2. entra com a carteira;
3. cai no painel;
4. olha o scanner ou vai direto criar um bot PAPER;
5. escolhe descoberta automática ou tokens, revê os limites e ativa;
6. acompanha o bot na tela de detalhe e o resultado no P&L.

## 2. Retorno do convidado

```
/entrar --> / (Painel) --+--> /bots/[botId] (pausar, retomar, excluir)
                         +--> /pnl
                         +--> /conta (dados, pedidos de dados, sair)
```

- Se houver termos novos, toda rota leva antes a `/novo-aceite`.
- A carteira do bot e o saque do REAL são exceções: continuam abertos sem o novo aceite, como hoje.

## 3. Fluxo do REAL (fundador agora, convidados depois)

```mermaid
flowchart TD
  A["/real: visão geral com selo REAL"] --> B["/real/ativacao: assina a liberação"]
  B --> C["/real/carteira: endereço e saldo em SOL"]
  C --> D["/real/deposito-saque: depósito e saque com diálogo de confirmação"]
  C --> E["/real/modo: modo e teto autorizado"]
  E --> F["/bots/new: cria bot REAL"]
  F --> G["/real/ordens: ordens e estados"]
```

O saque fica sempre disponível, inclusive com o kill switch acionado.

## 4. Fluxo do fundador no admin

```
/ (Início) --+--> /convites (gerar, revogar)
             +--> /filtro-padrao (nova versão, histórico)
             +--> /metas
             +--> /kill-switch, /real/kill-switch (diálogo de confirmação)
             +--> /pedidos, /feedback
             +--> /real (divergências, tokens, usuários, restauração)
```

## 5. Arquitetura da informação

| Área | `apps/web` | `apps/admin` |
|---|---|---|
| Navegação principal (barra lateral) | Painel, Scanner, Bots PAPER, P&L PAPER, Carteira do bot (REAL, só com o REAL ligado), Conta | Início, Convites, Feedback, Pedidos de dados, Filtro padrão, Metas, Kill switch, REAL |
| Rodapé da barra lateral | Termos, Privacidade | Termos, Privacidade |
| Fora da navegação (só por link) | Entrar, Convite, Novo aceite, criação e detalhe do bot, telas internas do REAL | Detalhe e criação de pedido, telas internas do REAL |
| Topo | selo Simulado, carteira | "Administração", carteira de administrador |

## 6. Ordem de construção pelo fluxo

A ordem segue o backlog (intent-backlog, B1 a B4):

- **B1:** cobre o passo 2 e o início do 3 do fluxo principal (entrar, painel e scanner).
- **B2:** completa o fluxo principal e o retorno.
- **B3:** cobre o fluxo do REAL.
- **B4:** cobre o fluxo do admin.

## Assumptions & Open Questions

None.
