# Especificação de Interação — Excluir bot e descoberta automática

Base: `mockups.md` (M1 a M9), `inception/user-stories/stories.md` e `inception/requirements-analysis/requirements.md`.

## C1 — Seletor de seleção de tokens (M1)

- **Propósito:** escolher entre descoberta automática e tokens pelo mint.
- **Partes:** grupo de rádio, painel do filtro padrão, botão "Usar meus filtros".
- **Estados:** carregando, filtro carregado, erro de leitura, valor `unknown`.
- **Comportamento:** a descoberta vem marcada; trocar para mint esconde o painel do filtro e mostra o campo de mint; "Continuar" fica desativado no erro.
- **Acessibilidade:** `fieldset` com `legend` "Como o bot escolhe os tokens?"; setas do teclado trocam a opção; o painel é ligado à opção por `aria-describedby`.

## C2 — Editor de filtros (M2)

- **Propósito:** criar até 5 regras sobre os cinco campos.
- **Estados:** valores do padrão preenchidos, editando, erro por campo.
- **Comportamento:** campo vazio desliga a regra; validação ao sair do campo e ao salvar; "Usar filtro padrão" descarta as regras próprias.
- **Acessibilidade:** rótulo visível por campo; erro em texto abaixo do campo, ligado por `aria-describedby` e anunciado com `aria-live="polite"`.

## C3 — Confirmação do REAL em descoberta (M3)

- **Comportamento:** "Criar bot" desativado até marcar a caixa; o servidor recusa sem o aceite registrado (também na edição pela API).
- **Acessibilidade:** a caixa tem rótulo clicável; o botão desativado tem `aria-describedby` com o motivo.

## C4 — Painel "Seleção" e "Último ciclo" (M4)

- **Estados:** antes do primeiro ciclo, com tokens, zero tokens, erro de leitura, campo `unknown`.
- **Comportamento:** a tabela mostra até 10 tokens com fonte e horário; atualiza ao abrir a tela e pelo canal ao vivo atual do painel, sem recarregar a página.
- **Acessibilidade:** a tabela tem cabeçalhos de coluna e rola dentro de `TableScroll` (`role="region"`, `aria-label` e `tabIndex=0`).

## C5 — Diálogo de exclusão (M5)

- **Variantes:** excluir (marcado), apagar rascunho, não pode excluir.
- **Comportamento:**
  1. "Excluir" abre a variante certa a partir do estado e das posições do bot lidos do servidor.
  2. Confirmar envia o pedido; o botão mostra "Excluindo…" e fica desativado até a resposta.
  3. Sucesso: fecha o diálogo; pela tela do bot, navega para a lista com o aviso "Desfazer"; pela lista, mostra o aviso ali.
  4. Erro 409: mostra "Este bot mudou enquanto você confirmava." e recarrega o estado.
  5. Erro de domínio (ativo, posição aberta): troca para a variante "não pode excluir".
  6. 404 logo depois de um sucesso: trata como "já excluído".
- **Acessibilidade:** `role="dialog"`, `aria-modal="true"`, título ligado por `aria-labelledby`; foco inicial em "Cancelar" (na variante "não pode excluir", em "Fechar"); Esc fecha, exceto durante o envio ("Excluindo…"), quando Esc e o clique fora não fecham; o foco fica preso no diálogo.
- **Foco depois de fechar:** cancelando ou fechando, o foco volta ao botão que abriu o diálogo. Depois de uma exclusão bem-sucedida, esse botão não existe mais: o foco vai para o botão "Desfazer" do aviso (C7), tanto na lista quanto depois da navegação a partir da tela do bot. No rascunho apagado (sem aviso), o foco vai para o título da lista "Bots".

## C6 — Encerrar posições (M6)

- **Comportamento:** confirmação; depois, estado por posição ("Encerrando…", "Encerrada", "Falhou: motivo" com "Tentar de novo"); "Excluir" é habilitado quando não há posição aberta.
- **Acessibilidade:** mudanças de estado anunciadas por `aria-live="polite"`.

## C7 — Aviso "Desfazer" (M7)

- **Comportamento:** aparece por 10 segundos com contagem; pausa enquanto tem foco ou mouse; "Desfazer" envia o pedido e, com sucesso, devolve o bot à lista no mesmo lugar; com o tempo esgotado no servidor, mostra "Não foi possível desfazer: o tempo acabou."
- **Várias exclusões:** uma exclusão nova dentro dos 10 segundos substitui o aviso; só o último bot excluído pode ser desfeito, e o texto diz qual.
- **Acessibilidade:** região `role="status"` com `aria-live="polite"`; o foco vai para "Desfazer" logo depois da exclusão (C5); quando o aviso some, o foco vai para o título da lista "Bots"; a contagem não é anunciada a cada segundo, só no início.

## C10 — Editar seleção (M10)

- **Comportamento:** abre pela tela do bot; disponível em `DRAFT`, `VALIDATED`, `PAUSED` e `STOPPED`; desativada em `ACTIVE` com o motivo escrito. Num bot REAL que passa para o filtro padrão ou fica com a seleção vazia, mostra o aviso e a caixa da C3 antes de salvar; a recusa da API por falta do aceite aparece como mensagem no formulário.
- **Acessibilidade:** mesmo padrão do C1 e do C3; o botão desativado explica o motivo.

## C8 — Linha "Excluído" no P&L (M8)

- **Comportamento:** linha sem link; marca em texto; valores na unidade do modo.
- **Acessibilidade:** a marca faz parte do nome acessível da linha ("Teste 4, excluído").

## C9 — Formulário e confirmação do filtro padrão (M9)

- **Comportamento:** validação dos mínimos por campo; ao salvar, se algum campo afrouxa, abre a confirmação com os campos (atual e novo) e a contagem de bots afetados recalculada pelo servidor; "Salvar mesmo assim" cria a versão nova.
- **Acessibilidade:** a confirmação segue o padrão do C5; foco inicial em "Cancelar".

## Fluxos principais

1. Criar bot em descoberta: M1 → etapas 3 e 4 atuais → M3 (só REAL) → tela do bot M4.
2. Excluir: M4 ou M7 → M5 → M7 com "Desfazer".
3. Bot com posição: M5 ("não pode excluir") → M6 → M4 → M5 → M7.
4. Admin: M9 → confirmação (se afrouxa) → histórico atualizado.

## Assumptions & Open Questions

- O canal ao vivo usado pela tela do bot é o que o painel já usa hoje (fetch em leitura contínua). [assumption]
