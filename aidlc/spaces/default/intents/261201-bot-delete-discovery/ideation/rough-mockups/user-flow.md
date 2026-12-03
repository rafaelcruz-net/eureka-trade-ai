# Fluxos do Usuário — Excluir bot e descoberta automática pelo scanner

Base: `wireframes.md`, `ideation/scope-definition/scope-document.md` e `ideation/intent-capture/intent-statement.md`.

## F1 — Criar um bot em descoberta automática (convidado)

Gatilho: o convidado quer criar o primeiro bot, sem conhecer mint nem regras.

1. `/bots` -> "+ Novo" -> etapa 1 (modo e nome; Simulado por padrão) -> "Criar rascunho".
2. Etapa 2 (T1) -> "Descoberta automática" já marcada, com os filtros em uso -> "Continuar".
3. Etapas 3 e 4 (limites) -> "Continuar".
4. Etapa 5 -> "Iniciar bot PAPER" -> tela do bot (T2) em "Ativo", com o selo e "Ainda procurando tokens".
5. Próximo ciclo -> T2 mostra os tokens escolhidos, com fonte e horário.

Resultado: bot ativo sem mint nem regra, dentro da meta de até 5 minutos desde o primeiro login (scope-document).

Erros:
- Filtro padrão não carrega -> mensagem e "Tentar de novo"; "Continuar" desativado.
- Nenhum token passa nos filtros -> T2 diz "Nenhum token passou nos filtros neste ciclo" -> o usuário pode trocar pelos próprios filtros.

## F2 — Usar os próprios filtros

1. Na etapa 2 (T1) -> "Usar meus filtros" -> os campos aparecem com os valores padrão -> o usuário edita -> "Continuar".
2. Valor inválido -> mensagem abaixo do campo; nada do que foi digitado se perde.

## F3 — Excluir um bot

```
[Lista ou tela do bot] --Excluir--> [Confirmação]
      |                                  |
      |                         Cancelar | Excluir
      v                                  v
  (nada muda)              [Bot some da lista] --> [Aviso Desfazer]
                                                    |
                                          Desfazer  |  tempo acaba
                                                    v
                                     [Bot volta]   [Exclusão fica]
```

Texto alternativo: na lista ou na tela do bot, o usuário escolhe Excluir e confirma; o bot some da lista e o aviso "Desfazer" aparece; se ele clicar em "Desfazer", o bot volta; se o tempo acabar, a exclusão fica.

Erros:
- Bot REAL não parado ou com posição aberta -> "Excluir" desativado com o motivo; se a situação mudar entre abrir e confirmar, o servidor recusa e a mensagem explica.
- Bot de outra conta (por id) -> 404, nenhum dado.

## F4 — Apagar um rascunho que nunca operou

1. Lista ou tela do rascunho -> "Excluir" -> diálogo "Apagar o rascunho? Esta ação não pode ser desfeita." -> "Apagar".
2. O rascunho some de vez; não há aviso "Desfazer".

## F5 — Administrador ajusta o filtro padrão

1. Admin -> "Filtro padrão" (T6) -> edita os campos -> "Salvar".
2. A mudança entra no histórico e na auditoria.
3. Erro de validação -> mensagem abaixo do campo; nada é salvo.

## Assumptions & Open Questions

- Se a mudança do filtro padrão vale para os bots já em descoberta ou só para os novos será decidido na etapa de requisitos. [assumption]
