# Resumo do código: U2 `u2-legal-texts`

A versão 5 dos textos legais está pronta e em preparação: não aparece no app, não pode ser aceita e não muda a v3 nem a v4. A tabela de prazos do app agora segue a versão em vigor. Commit de partida: `2fda3ed`. Nada foi commitado.

## O que foi feito

- **Textos** (`apps/api/src/main/resources/terms/v5/`): os trechos de `texto-para-o-advogado.md` na política, uma frase no resumo e a linha 23 na tabela. Os termos, o resumo deles e o aviso de risco são cópias da v4. Sem revisão registrada, com a data provisória 2027-06-01.
- **Retenção**: a linha do pedido de convite vale a partir da v5.
- **Tabela da página**: a Identity informa a versão em vigor, e a Privacy devolve as linhas dela (`itemsOf(versão)`).
- **Documentos**: `apps/site/README.md` pede a v5 em vigor nas duas listas de condições; `docs/api/u1-legal-documents.md` traz os passos para pô-la em vigor e o rollback.

## Decisões

- O provedor da caixa de e-mail do fundador ficou no fim da lista de operadores, porque o desenho não fixava a posição.
- A fonte padrão da Identity recusa uma versão fora do histórico, em vez de devolver uma tabela vazia. Em produção vale a fonte da Privacy.
- O log da partida mostra as 23 linhas do catálogo inteiro, e não as da versão em vigor.
- `SinceTermsVersion.nextVersion()` continua no código, sem linha que o use hoje. Ele serve para o próximo dado que esperar um texto novo.

## Testes

| Verificação | Resultado |
|---|---|
| Testes da Unit | 167 passaram |
| Suíte completa da API (`verify`) | 3.183 de unidade e 2.174 de integração, sem falha nem teste ignorado |
| Cobertura de linhas da API | 93,0%, com piso de 80% |
| Formatação (Spotless) | sem pendência |

São 21 testes novos. A suíte completa levou 36 min 42 s.

**Falhas antes do código**, como pede o Testing Contract:

- Step 2: 2 falhas em `RetentionCatalogTest` (`Expecting empty but was: ["WAITLIST_REQUEST"]`), e os testes da fonte e da página não compilavam sem `itemsOf`.
- Step 4: 10 falhas e 6 erros em 33 testes (`the real catalog has no v5`). O caso "a v5 em preparação não pode ser aceita" já passava, porque uma versão inexistente também é recusada; ele protege contra a ativação por engano.

**Testes antigos ajustados**, porque a regra mudou. Nenhum caso foi apagado.

| Arquivo | Ajuste |
|---|---|
| `RetentionCatalogTest` | v2 a v4 com 22 linhas, v5 com 23, nenhuma esperando a próxima versão |
| `RetentionTableSourceTest` (Privacy) | a fonte recebe a versão; a lista é igual a cada chamada, e não mais o mesmo objeto |
| `RetentionTableSourceTest` (Identity) | a fonte recebe a versão; versão fora do histórico é recusada |
| `LegalDocumentsControllerViewTest` | a página pede só a tabela da versão em vigor |
| `TermsV3ReacceptanceTest` | só a assinatura da fonte simulada |
| `RetentionConformanceTest` | v4 com 22 linhas e v5 com 23, comparadas linha por linha |

**Não executado aqui**: `scripts/verify.sh`, que roda na CI depois do push. A prova do ponto de controle é o `ci` verde do commit.

## Desvios do plano

- `docs/api/u1-legal-documents.md` ganhou também a linha da v4, que faltava, e a conferência dos avisos de log.
- O README do site passou de "cerca de 120 dias" para "até 30 dias a mais nas cópias de segurança", como no texto da v5.

## O que falta fora desta Unit

- A confirmação do advogado e a data de vigência. Se ele mudar uma frase, mudam a v5 e os testes dela.
- Pôr a v5 em vigor, ligar o pedido de convite e publicar o site.
