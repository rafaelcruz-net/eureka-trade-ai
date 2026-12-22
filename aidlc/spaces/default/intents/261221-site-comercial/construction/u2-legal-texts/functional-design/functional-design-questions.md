# Desenho funcional da U2: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md` (US6.1), `requirements.md` (FR6.1 a FR6.4), `components.md`, `contract-summary.md` (C9), `bolt-plan.md` (B2), `rascunho-politica-pedido-de-convite.md`.
- `security-design.md` da U1 (cópias de segurança) e desenho funcional da U1, Q3 (sem limite por e-mail).
- Código: `terms/v4`, `LegalActivation`, `RetentionCatalog`, `RetentionConformanceTest`.

## Contexto

A v4 dos textos foi aprovada pelo advogado em 2026-12-21, sem o pedido de convite, e entra em vigor em 2027-01-01. O rascunho dos trechos novos saiu no planejamento da entrega e ainda está marcado como não aprovado.

O rascunho tem dois pontos que não batem com o que a U1 construiu:

- ele diz que o site limita os pedidos por e-mail e usa um código derivado do e-mail na memória; esse limite saiu (U1, Q3), e só o limite por IP existe;
- ele não diz que um e-mail apagado ainda pode ficar nas cópias de segurança do banco: 7 dias na recuperação pontual e 30 dias na cópia diária, ou seja, até cerca de 120 dias depois do pedido.

## Q1. [Advogado] Em que pé está o rascunho do pedido de convite com o advogado?

A. Ainda não foi enviado: a U2 entrega o texto corrigido, e o fundador envia esse
B. Foi enviado e ainda não houve resposta: a U2 entrega a correção dos dois pontos para o fundador mandar
C. O advogado aprovou o rascunho como está: os dois pontos corrigidos ainda precisam do aceite dele
D. O advogado respondeu com mudanças
X. Other (please specify)

[Answer]: C

## Q2. [Versão] Se a aprovação não chegar enquanto a U2 é construída, como ela entra no código?

A. Como uma v5 em preparação: o texto fica pronto no repositório, marcado como não revisado, e o app continua mostrando a v3 e depois a v4; quando o advogado aprovar, basta uma mudança pequena para valer. A v4 aprovada não é tocada, mesmo que a resposta chegue antes de 2027-01-01, e o novo aceite fica só para quem já usa o app, hoje o fundador (Recomendado)
B. Esperar o advogado: a U2 fica parada sem código e o trabalho segue pela U3, lista de espera no admin; se a resposta chegar antes de 2027-01-01, o texto entra na v4
C. Mudar a v4 agora, sem a aprovação, e corrigir depois se o advogado pedir
X. Other (please specify)

[Answer]: A

## Q3. [IP nos registros de acesso] O texto aprovado diz que o IP não é gravado em disco e que quem visita não é identificado. O balanceador da AWS já grava, para segurança, o IP, o horário e o endereço chamado de toda chamada à API, por 90 dias, e isso vai incluir o pedido de convite e a contagem de visitas. O que fazer?

A. Dizer a verdade na política: a contagem e a lista de pedidos não guardam o IP, mas os registros de acesso do servidor guardam, por até 90 dias, só para segurança; o advogado confirma a frase junto com as outras duas correções (Recomendado)
B. Desligar os registros de acesso do balanceador: a frase de hoje fica mais perto da verdade, mas se perde a prova usada para investigar abuso ou invasão, e os registros de rede continuam com o IP
C. Manter a frase aprovada como está, sabendo que ela não corresponde ao que o sistema faz
X. Other (please specify)

[Answer]: A
