## Review

**Verdict:** READY
**Reviewer:** aidlc-product-lead-agent
**Date:** 2026-12-06T17:34:52Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/inception/refined-mockups/mockups.md > seção 2 (moldura, menu da carteira) e design-system-mapping.md > seção 3 (DropdownMenu) | O menu da carteira no topo (DropdownMenu) aparece nos mockups sem dizer quais itens tem, se existe hoje e o que cada item faz. Pode virar função nova (por exemplo, sair), o que FR3.1 e C-11 proíbem. | Listar os itens do menu como existem hoje (ou dizer que hoje é só a identificação da carteira, sem menu) e o comportamento de cada um. | New |
| R-02 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/inception/refined-mockups/interaction-spec.md > Dialog base (ARIA role) e mockups.md > "Diálogos do FR3.3" | FR3.3 exige AlertDialog para excluir bot, saque, ativação, mudança de modo e kill switch. O spec deixa a regra condicional ("alertdialog se hoje já for, senão dialog") e não diz qual diálogo é qual. O desenvolvedor não sabe o que construir e o QA não sabe o que testar. | Fixar, para cada um dos 6 diálogos do FR3.3, se é `alertdialog` ou `dialog` e se Esc e clique fora fecham. Se alguma resposta divergir de FR3.3, registrar a exceção. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/refined-mockups/design-system-mapping.md > seção 3 (Abas, "detalhe do bot, P&L") e mockups.md > W8 | O mapa prevê Tabs no P&L, mas o mockup de W8 mostra dois cartões e uma tabela, sem abas. | Tirar "P&L" da linha de Tabs ou desenhar as abas em W8. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/refined-mockups/mockups.md > seção 1 (W17) e seção 8 | W17 é só um redirecionamento, mas conta entre as 37 telas e não tem captura nem padrão visual. Termos e privacidade do admin (A16, A17) também não têm captura prevista na seção 8 (A1 a A17 cobre, mas sem estado). | Dizer que W17 não tem captura (ou ajustar a contagem) e confirmar quais telas entram nas capturas de B4. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/refined-mockups/accessibility-checklist.md > AX-11 e AX-13 | O alvo de toque de 40 px e o leitor de tela só têm conferência à mão, sem critério de aprovação (quais telas, quem decide que passou). | Indicar a tela de cada parte conferida e registrar o resultado no ponto de controle. | New |
| R-06 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/inception/refined-mockups/mockups.md > W3 e W7 em 360 px | A seção 3 mostra só a moldura estreita. O painel de avaliação do scanner e as abas do detalhe do bot (quatro abas em 360 px) não dizem como se comportam em tela estreita. | Acrescentar uma linha por tela dizendo se as abas rolam, quebram ou viram lista, e onde o painel de avaliação aparece. | New |

### Summary

Os mockups cobrem as 37 telas, os estados, as cores com contraste calculado e a prova de cada regra, e rastreiam bem os requisitos FR1 a FR5. Os dois pontos Major (conteúdo do menu da carteira e tipo exato dos diálogos de confirmação) pedem esclarecimento antes da geração de código, mas têm solução simples e não bloqueiam o início da engenharia.
