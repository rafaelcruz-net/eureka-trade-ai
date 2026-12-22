# Avaliação: histórias de usuário

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`), `business-overview.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`, e `team-practices.md` (estágio `practices-discovery/`).

## Decisão

**Executar.**

## Motivo

O trabalho é quase todo voltado a pessoas: uma página pública que um visitante lê e usa para pedir convite, e uma tela nova do admin em que o fundador trata a lista de espera. São duas personas com objetivos diferentes, e há regras de negócio que só ficam claras por cenários: o pedido único por e-mail, a mesma resposta para quem já pediu, o apagamento em 90 dias ou quando o pedido vira convite, e a conversão de visitas em pedidos [`requirements.md` FR2 a FR5].

## Fatores considerados

- **Tipo de trabalho**: funcionalidade nova em quatro partes (site estático, API, admin, texto da política), mais a infraestrutura e os textos prontos dos workflows [`requirements.md`].
- **Parte voltada ao usuário**: a página inteira, o formulário e os estados dele, e a tela "Lista de espera" com as ações e os estados.
- **Sinais de complexidade**: dado pessoal com prazo de guarda, concorrência no pedido único, acessibilidade WCAG 2.1 AA, e dependência jurídica da publicação [`team-practices.md`].
- **Código existente**: o admin já tem o diálogo de convite e o padrão das telas, que as histórias reaproveitam [`component-inventory.md`; `business-overview.md`].

## Onde as histórias ajudam mais

- Fixar os critérios de aceite do formulário (sucesso, pedido repetido, limite, falha da API, sem JavaScript, foco e anúncio), que viram os specs de ponta a ponta.
- Fixar o caminho do fundador do pedido ao convite, sem perder o e-mail no meio.
- Separar o que é Must do que é Should, para o plano de entrega montar a fatia do esqueleto.
