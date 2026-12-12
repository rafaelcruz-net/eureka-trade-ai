# Fluxo do usuário — Gráficos do canvas

Base: `ideation/intent-capture/intent-statement.md`, `ideation/scope-definition/scope-document.md` e `intent-backlog.md`, `wireframes.md` e `rough-mockups-questions.md` (Q1 a Q3).

## F1 — Ver a evolução do resultado (B1)

```
Flow: ver a evolução do resultado PAPER
Persona: convidado do beta
Trigger: abre o painel (W2)
Steps:
  1. Painel -> carrega -> o gráfico abre no 1D
  2. Gráfico -> escolhe 7D ou 30D -> o gráfico troca o período na hora
  3. Gráfico -> lê o nome acessível ou a linha -> entende se o resultado subiu ou desceu
Success outcome: vê a linha do P&L PAPER no período escolhido, com "histórico desde <data>" quando o período é maior que o histórico
Error paths:
  - nenhum ponto ainda -> "Ainda não há histórico. O primeiro ponto aparece em até 1 hora." -> volta depois
  - falha da rota -> selo de erro com o texto de hoje -> tenta de novo
  - hora sem preço -> a linha se interrompe no ponto unknown -> nada a fazer
```

## F2 — Escolher um token pela tendência (B2, B3)

```
Flow: escolher um token pela tendência
Persona: convidado do beta
Trigger: abre o scanner (W3)
Steps:
  1. Scanner -> carrega -> a tabela mostra "24h" e "Tendência" em cada linha
  2. Linha -> abre o detalhe -> o painel mostra o preço na janela 1h
  3. Detalhe -> escolhe 4h ou 1D -> o gráfico troca a janela
  4. Detalhe -> Esc -> o foco volta à linha
Success outcome: compara os tokens pela variação de 24h e pela tendência e aprofunda um token no detalhe
Error paths:
  - token sem amostras -> variação unknown e tendência plana -> nada a fazer
  - janela maior que o histórico -> a linha começa no primeiro ponto, com "histórico desde <hora>"
```

## Mapa de navegação

```mermaid
flowchart LR
  P["Painel (W2)"] --> G["Gráfico do P&L PAPER: 1D, 7D, 30D"]
  S["Scanner (W3)"] --> T["Tabela com 24h e Tendência"]
  T --> D["Detalhe do token: 1h, 4h, 1D"]
  D -->|Esc| T
```

<!-- Text fallback: do painel o convidado vê o gráfico do P&L PAPER com os períodos 1D, 7D e 30D. No scanner ele vê a tabela com as colunas 24h e Tendência, abre o detalhe de um token com as janelas 1h, 4h e 1D, e volta à linha com Esc. -->

## Assumptions & Open Questions

None.
