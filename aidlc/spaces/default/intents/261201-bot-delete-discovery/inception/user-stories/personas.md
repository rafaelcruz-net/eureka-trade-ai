# Personas — Excluir bot e descoberta automática

Base: `inception/requirements-analysis/requirements.md`, `ideation/intent-capture/stakeholder-map.md` e `user-stories-questions.md` (Q1).

## P1 — Convidado iniciante (prioridade 1)

- **Papel:** convidado do beta, só no PAPER (simulado). A primeira leva de convites é só PAPER.
- **Objetivo:** criar o primeiro bot em poucos minutos e ver o bot operar no mesmo dia, sem entender mint nem regras do scanner.
- **Dores:** hoje o assistente exige um mint ou uma regra; a lista de bots acumula testes que ele não consegue apagar.
- **Contexto:** entra com a carteira (assinatura de login), usa o app web, às vezes no celular (360 px).

## P2 — Convidado experiente (prioridade 2)

- **Papel:** convidado do beta, só no PAPER, que já conhece o scanner.
- **Objetivo:** partir da descoberta automática e ajustar os próprios filtros; limpar bots antigos sem perder o histórico de P&L.
- **Dores:** não sabe o que o bot está usando para escolher tokens; quer comparar resultados de bots excluídos.
- **Contexto:** acompanha a tela do bot e o P&L com frequência.

## P3 — Fundador (prioridade 1)

- **Papel:** responsável do projeto; usa PAPER e REAL (com a própria carteira e teto baixo na mainnet) e é o revisor único dos gates do REAL.
- **Objetivo:** usar a descoberta automática também no REAL, com os controles de risco, e garantir que excluir nunca mexe no dinheiro.
- **Dores:** risco de um bot REAL comprar o que não devia (R1); posição aberta sem caminho para fechar.
- **Contexto:** testa primeiro no ambiente local e depois na mainnet; é o único on-call.

## P4 — Administrador (prioridade 2)

- **Papel:** papel ADMIN, na entrada administrativa (hoje o próprio fundador).
- **Objetivo:** ajustar o filtro padrão com segurança e acompanhar as metas do beta.
- **Dores:** uma mudança mal feita no filtro afeta todos os bots em descoberta, inclusive os REAL.
- **Contexto:** usa o app admin; toda ação é auditada.

## Relações

- P1 e P2 usam o mesmo app; P2 é P1 depois de algum uso.
- P3 também é P4 nesta fase, mas as histórias separam os papéis porque as permissões são diferentes.
- O REAL só aparece para P3 nesta fase; convidados no REAL chegam só pelo rollout do REAL.

## Assumptions & Open Questions

None.
