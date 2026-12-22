# Declaração da intenção: site comercial público do MemeTrade

## Pedido

Criar o site comercial público do MemeTrade a partir do canvas aprovado em `docs/design/site-comercial/canvas`, nos temas claro e escuro. [desc]

## Problem Statement

Não existe uma página pública que explique o produto e colete pedidos de convite para o beta. [Q1]

## Target Customer

Pessoas que ainda não conhecem o MemeTrade e podem pedir um convite. [Q2]

## Success Metrics

| Métrica | Como se mede | Fonte |
|---------|--------------|-------|
| Pedidos de convite | Número de pedidos de convite recebidos por semana | [Q4] |
| Conversão de visitantes | Taxa de visitantes que pedem convite, medida com uma ferramenta de análise de acesso | [Q4] |

## Initiative Trigger

Preparar a publicação na AWS e a primeira leva de convites do beta, só no modo PAPER e para até 20 pessoas. [Q3]

A primeira leva de convites vai a no máximo 20 pessoas e só para o modo PAPER (simulado); o REAL chega aos convidados depois, pelas etapas do rollout do REAL já afirmadas. [memory:M3]

Nenhum convite sai antes de a fatia de ponta a ponta estar verde na mainnet e de as pendências SP-09, SP-10, SP-16, SP-17 e SP-18 estarem fechadas. [memory:M2]

## Decisões de produto já tomadas

- O pedido de convite fica guardado no próprio MemeTrade (API e banco), e o fundador vê a lista no app de administração. [Q5]
- "Entrar" abre a entrada do app, e os links Termos de uso, Política de privacidade e Aviso de risco abrem as páginas públicas que o app já tem. [Q6]
- Nenhum texto do site promete lucro ou garantia de detecção de fraude. [memory:M1]
- A CSP do `apps/web` não é afrouxada sem uma decisão registrada do fundador. [memory:M4]

## Initial Scope Signal

- Escopo do fluxo de trabalho (workflow-selected): `mvp`. [scope]
- Fronteira do produto confirmada: ficam fora desta primeira versão outros idiomas (por exemplo, inglês) e páginas além da página única do canvas (blog, preços, imprensa). [Q10]
- A ferramenta de análise de acesso não foi excluída e é necessária para medir a conversão de visitantes. [Q10] [Q4]

## Assumptions & Open Questions

None.
