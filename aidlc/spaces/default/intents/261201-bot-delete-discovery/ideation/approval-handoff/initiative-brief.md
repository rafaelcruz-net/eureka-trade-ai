# Resumo da Iniciativa — Excluir bot e descoberta automática pelo scanner

Base: `intent-capture/intent-statement.md`, `intent-capture/stakeholder-map.md`, `feasibility/feasibility-assessment.md`, `feasibility/constraint-register.md`, `scope-definition/scope-document.md`, `scope-definition/intent-backlog.md` e `rough-mockups/wireframes.md`.

## Intenção e problema

Criar um bot hoje exige conhecer um mint ou montar uma regra do scanner, e isso trava quem está começando; além disso, não há como excluir um bot. A iniciativa deixa o convidado criar um bot em descoberta automática e excluir os bots que não usa mais, antes do envio dos convites do beta.

## Validação de mercado

Não se aplica: é uma mudança interna de um produto existente, sem posicionamento novo nem decisão de comprar ou construir.

## Viabilidade e riscos

- Viável no monólito modular atual, sem serviço novo nem mudança na AWS. A seleção por filtros do scanner já existe; muda a seleção vazia com filtro padrão.
- Excluir é uma marcação, sem tocar no ledger, o que permite o desfazer; o rascunho que nunca operou é apagado de verdade.
- Maior risco (R1): bot REAL escolhendo tokens sozinho, sem lista de permitidos e sem flag própria. **Aceito pelo fundador** com as mitigações do rollout do REAL, filtro padrão, lista de bloqueio, kill switch e teto; revisão do R1 depois do ensaio com a carteira do fundador.

## Limite do escopo

Dentro: descoberta automática no PAPER e no REAL; filtro padrão ajustável pelo administrador; excluir bot (com desfazer por alguns segundos; REAL só parado e sem posição aberta); apagar o rascunho que nunca operou.
Fora: lista de tokens permitidos no REAL; flag própria; recuperar depois do aviso "Desfazer"; apagar dados pessoais; liberar o REAL a convidados.

Metas: pelo menos 50% dos bots novos sem mint nem regra nos primeiros 30 dias do beta; primeiro bot em até 5 minutos; primeira operação PAPER no mesmo dia.

## Telas

Seis esboços (`rough-mockups/wireframes.md`): etapa 2 do assistente com "Descoberta automática" por padrão, tela do bot com filtros e tokens do último ciclo, lista com "Excluir", diálogos de confirmação, aviso "Desfazer" e tela nova do filtro padrão no admin.

## Time

O fundador, sozinho, com o apoio da IA; as aprovações deste fluxo e os portões da CI fazem a revisão.

## Pendências levadas à Análise de Requisitos

Valores do filtro padrão; o que o P&L mostra de um bot excluído; excluir um bot PAPER ativo ou com posição aberta; definição de "rascunho que nunca operou"; tempo do aviso "Desfazer" e acessibilidade dele; aviso de que o bot REAL opera sozinho; se a mudança do filtro pelo administrador vale para bots existentes; token com `unknown` em campo fora do filtro; os 5 campos do filtro alinhados entre as telas; destino depois de excluir pela tela do bot.

## Recomendação

**Seguir (go)** para a Inception, com as pendências acima resolvidas na Análise de Requisitos.

## Assumptions & Open Questions

- As pendências listadas acima são decididas na Análise de Requisitos. [assumption]
