# Resumo do código: U3 `u3-admin-waitlist`

O admin tem a tela "Lista de espera", em `/lista-de-espera`: o fundador vê os pedidos de convite, emite o convite de um pedido e apaga um pedido. Commit de partida: `bd5568b`. Nada foi commitado.

## O que foi feito

- **API** (`waitlist`): `WaitlistAdministration` emite e apaga, cada ação numa só transação com a chave de repetição e a auditoria. `AdminWaitlistController` tem as três rotas de C3. Contrato, lista de rotas, um código de erro, duas ações de auditoria e duas operações de repetição novos.
- **Admin**: `features/waitlist` com a lista e os dois diálogos, item de menu depois de "Convites" e textos no catálogo. O cliente HTTP aceita, por chamada, outra espera e nenhuma repetição automática; só a emissão usa isso.
- **Ponta a ponta e capturas**: um caso novo em `site-waitlist`, a tela na medida de 360 px e a captura `A18-lista-de-espera`.
- **v5 dos textos**: um teste que liga a versão exigida pelo REAL à versão marcada, um teste da posição dos trechos novos, e os passos de ativação com a lista de testes que mudam.

## Decisões

- `WaitlistAdministrationConfig` fica separada de `WaitlistConfig`, porque a segunda também sobe em testes sem o Identity.
- Um resultado incerto (sem resposta, 500, 502, 503, 504 ou chave ainda em andamento) mantém a chave e o conteúdo. Se o conflito vem depois dele, a tela avisa que o link se perdeu.
- O caso de ponta a ponta deixa um pedido na lista, para a captura, e um convite pendente cujo link nunca é aberto.

## Testes

| Verificação | Resultado |
|---|---|
| Suíte completa da API (`verify`) | 3.186 de unidade e 2.200 de integração, sem falha |
| Cobertura de linhas da API | 92,92%, com piso de 80% |
| Admin, Jest completo | 881 passaram |
| Cobertura de linhas do admin | 93,44%, com piso de 80% |
| Tipos do contrato, lint e tipos do admin e do web | sem pendência |
| Casos do `verify.sh` | 121 antes, 123 depois, sem perda |

São 69 testes novos: 29 na API, 38 no Jest e 2 de ponta a ponta.

**Falhas antes do código**, como pede o Testing Contract: os 14 testes de `WaitlistAdministrationIT` falharam no Step 2 (5 falhas e 9 erros, `not implemented yet`) e passaram depois do Step 3.

**Testes antigos ajustados**, sem apagar caso:

| Arquivo | Ajuste |
|---|---|
| `RouteRegistryTest` | duas listas fechadas ganham as rotas novas |
| `AdminOpenApiSlice` | o controller novo no contrato gerado |
| `layout.test.tsx`, `route-titles.test.tsx` | o item de menu e a rota novos |
| `test-support.tsx` | as três chamadas simuladas |
| `site-waitlist.spec.ts`, `admin-width.spec.ts`, `captures.spec.ts` | cabeçalhos com os casos novos |

**Não executado aqui**: os specs de ponta a ponta, que rodam na CI, inclusive a medida de 360 px e a CSP no navegador. A captura e a comparação com o desenho ficam para o fim do intent.

## Correções nos comandos de teste

O `unit-test-instructions.md` aprovado tem um comando a corrigir e uma ressalva:

- `corepack pnpm --dir apps/…` a partir da raiz usa a versão errada do pnpm e para antes dos testes. O comando certo entra na pasta: `(cd apps/admin && corepack pnpm exec jest …)` e `(cd apps/web && corepack pnpm exec …)`.
- O `LogScanIT` lê dados deixados por outras classes e falha quando roda totalmente sozinho. No comando registrado, junto com as outras classes, ele passa (162 testes em 20 classes, sem falha), e na suíte completa também.

## Ressalvas

- A validade de exatamente 1 hora é recusada, porque o servidor exige pelo menos 1 hora a partir do momento em que recebe o pedido. Já é assim em "Convites", e a tela mostra a recusa em português.
- Um campo desconhecido no corpo tem o nome repetido na resposta de erro, como em toda a API. A tela nunca põe o e-mail em nome de campo.
- `chart-geometry.test.ts`, do `apps/web`, mede tempo e falhou uma vez com a máquina ocupada; sozinho passou. Não foi alterado.
- O `format:check` do admin falha nesta máquina por um arquivo local ignorado pelo git. O código está formatado.

## O que falta fora desta Unit

- O resumo de visitas no topo da tela (U6).
- Pôr a v5 em vigor. O advogado aprovou, e o fundador escolheu a data de 2026-12-22, depois que este código ficou pronto. A mudança vai num commit próprio.
