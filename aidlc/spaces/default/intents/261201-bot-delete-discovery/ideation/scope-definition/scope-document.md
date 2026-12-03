# Documento de Escopo — Excluir bot e descoberta automática pelo scanner

Base: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md`, `ideation/feasibility/constraint-register.md` e `scope-definition-questions.md`.

## Objetivo

Deixar o convidado criar um bot sem conhecer mint nem regras do scanner, e excluir os bots que não usa mais, antes do envio dos convites do beta (intent-statement; Captura Q4 e Q9).

## Dentro do escopo

**Descoberta automática pelo scanner**
- Criar um bot sem mint e sem regra: a seleção vazia aplica o filtro padrão e o bot descobre tokens pelo scanner a cada ciclo, no máximo 10 por ciclo, deixando de fora token com dado `unknown` (intent-statement; CT-3, CT-5).
- A tela mostra os filtros em uso, e o usuário pode trocá-los pelos próprios filtros (intent-statement).
- Vale para bots PAPER e REAL. No REAL, qualquer token que passe no filtro padrão, nos controles de risco e na lista de bloqueio, sem flag própria (Viabilidade Q1 e Q2).
- O administrador ajusta os valores do filtro padrão, com a mudança auditada (Captura Q8 e Q9).

**Excluir bot**
- O usuário exclui um bot próprio; o bot sai da lista e o histórico fica guardado: ordens, ledger e P&L continuam intactos (intent-statement; CT-1, CT-2).
- Bot REAL só pode ser excluído parado (`STOPPED`) e sem posição aberta (intent-statement; RAID R3).
- O rascunho que nunca operou é apagado de verdade, sem desfazer; os demais bots são só marcados como excluídos (Q2).
- Desfazer a exclusão só logo depois de excluir, com um aviso "Desfazer" por alguns segundos (Q3).
- A exclusão é auditada; o id de um bot de outra conta responde 404 (intent-statement; CT-4).

## Fora do escopo

- Lista de tokens permitidos para o REAL (Viabilidade Q1 escolheu os mesmos tokens do PAPER).
- Flag própria para a descoberta no REAL (Viabilidade Q2).
- Recuperar um bot excluído depois do aviso "Desfazer" (Q3).
- Excluir dados pessoais ao excluir um bot; isso segue no fluxo de privacidade existente (Viabilidade Q3; CR-1).
- Liberar o REAL a convidados: continua pelo rollout do REAL; a primeira leva de convites é só PAPER (CR-2).

## Metas de sucesso

| Meta | Limite | Origem |
|---|---|---|
| Bots criados sem mint nem regra | Pelo menos 50% dos bots criados nos primeiros 30 dias do beta | Q4 |
| Tempo até o primeiro bot | Até 5 minutos a partir do primeiro login, sem ajuda | Q5 |
| Primeira operação de um bot em descoberta | Primeira operação PAPER no mesmo dia da criação | Captura Q3 |

## Ordem

Valor primeiro (Q1): criação sem mint nem regra no PAPER; depois excluir bot; depois as partes do REAL, o ajuste do filtro pelo administrador e o desfazer.

## Mapa de valor

```
Convidado entra -> cria bot sem mint/regra -> bot descobre tokens pelo scanner -> 1a operação PAPER
                                                                    |
                                       lista de bots limpa <- exclui bots que não usa
```

Texto alternativo: o convidado entra, cria um bot sem mint nem regra, o bot descobre tokens pelo scanner e faz a primeira operação PAPER; quando um bot não serve mais, o convidado o exclui e a lista fica limpa.

## Assumptions & Open Questions

- Os valores iniciais do filtro padrão serão escolhidos na etapa de requisitos. [assumption]
- O que o P&L mostra de um bot excluído (no período, por bot) será decidido na etapa de requisitos. [assumption]
- Se uma mudança do filtro padrão pelo administrador vale para os bots já em descoberta ou só para os novos será decidido na etapa de requisitos (RAID R5). [assumption]
