# Requisitos de segurança: U1 `u1-site-skeleton`

Fontes: `requirements.md` NFR1 a NFR6 e NFR10, `functional-spec.md`, `rules.md` BR1 a BR5, `contract-summary.md` C1, C5, C8 e C9, `reviews/review-02.md` do desenho funcional (R-10 a R-16) e o resumo confirmado em `nfr-requirements-questions.md`.

## Dado e ameaças

O único dado pessoal novo é o e-mail do pedido, com o horário. Não há sessão, senha nem dinheiro nesta Unit.

| Ameaça | Resposta |
|---|---|
| Encher a lista ou derrubar a rota | NFR4.1 a NFR4.6 |
| Descobrir quem pediu convite | NFR3.3 |
| Ler e-mails em log, métrica ou erro | NFR3.1, NFR3.2 |
| Guardar o e-mail além do prometido | NFR3.4 a NFR3.7 |
| Rodar código de outra pessoa na página | NFR1.1 a NFR1.6 |
| Usar a rota a partir de outro site | NFR5.1 a NFR5.3 |
| Trocar um pacote do build | NFR10.5, NFR10.6 |

## Página

| ID | Requisito | Como se confere |
|---|---|---|
| NFR1.1 | A CSP só autoriza scripts da própria origem e o script do tema, por hash SHA-256; nunca `'unsafe-inline'`, `'unsafe-eval'` nem origem de terceiro | guarda sobre a saída do build; spec no navegador |
| NFR1.2 | `connect-src` só tem a própria origem e a da API; `form-action`, `object-src`, `base-uri` e `frame-ancestors` são `'none'` | guarda; spec |
| NFR1.3 | A CSP e os hashes saem do build num arquivo único, lido por quem serve a página | teste que muda a saída e vê a guarda falhar |
| NFR1.4 | Nenhum atributo `style`, `<style>` ou recurso de outra origem na saída | guarda |
| NFR1.5 | O texto do script do tema é igual ao aprovado no `apps/web`; nenhum outro script inline existe | paridade; guarda |
| NFR1.6 | A página não grava cookie e só guarda no aparelho a escolha do tema; o e-mail nunca vai para o endereço da página nem para o armazenamento local | spec que lê o endereço, os cookies e o armazenamento depois do envio, também com o script do site bloqueado |

## Dado pessoal

| ID | Requisito | Como se confere |
|---|---|---|
| NFR3.1 | Nenhum log, métrica, auditoria ou erro leva o e-mail, o IP ou o corpo, inclusive na colisão de unicidade e na falha do banco | teste com e-mail e IP conhecidos em cada resultado da rota |
| NFR3.2 | O log do banco continua sem valores de parâmetros, como hoje | configuração existente; busca do e-mail no log do ambiente da fatia |
| NFR3.3 | A mesma sequência de envios recebe as mesmas respostas (status, cabeçalhos e corpo) para um e-mail novo e um já guardado; não há métrica por requisição que separe os dois | teste que compara as duas sequências |
| NFR3.4 | O prazo de guarda aceita de 1 a 90 dias; outro valor impede a partida da API | teste da configuração |
| NFR3.5 | Um pedido que completou o prazo conta como inexistente antes mesmo da limpeza: um novo pedido do mesmo e-mail o substitui, com identificador e data novos, e soma no total do dia; a lista e a busca não o devolvem | testes antes do código, com o relógio no limite exato |
| NFR3.6 | O apagamento é definitivo na tabela; nenhuma cópia do e-mail existe em outra tabela | teste que procura o e-mail em todas as tabelas |
| NFR3.7 | A leitura, a gravação e o apagamento usam o usuário de banco da aplicação, só com as permissões de que a tabela precisa | teste da migração |

## Rota pública

| ID | Requisito | Como se confere |
|---|---|---|
| NFR4.1 | 5 pedidos por minuto por IPv4 ou por bloco /64 de IPv6; a 6.ª recebe `429` com `Retry-After` e é aceita depois dele | relógio injetável |
| NFR4.2 | O IP vem da regra de proxy confiável que a API já usa; um cabeçalho enviado por quem não é proxy confiável não muda a contagem | teste com cabeçalho forjado |
| NFR4.3 | No máximo 10.000 origens contadas ao mesmo tempo | teste do contador |
| NFR4.4 | Só o caminho escrito na forma normal chega à rota; uma grafia alternativa (barra repetida, codificação, `;`) recebe `404` antes de qualquer leitura | teste com cada grafia |
| NFR4.5 | Corpo de até 1 KiB, sem leitura além disso, com ou sem o tamanho declarado | teste com corpo grande e com envio em partes |
| NFR4.6 | Com a trava desligada, que é o padrão, nada é lido, contado nem gravado | teste com a configuração padrão |
| NFR4.7 | O e-mail é conferido e normalizado do mesmo jeito nos dois lados: só o espaço comum (U+0020) é cortado das pontas, e o navegador envia o valor já normalizado | tabela de casos única, lida pelos testes do site e da API |
| NFR5.1 | Só a origem do site é aceita, com `POST`, `Content-Type` e `Idempotency-Key`, sem credenciais | `GuestCorsPolicyTest` e teste da rota |
| NFR5.2 | Nenhuma outra rota aceita a origem do site | teste sobre o registro de rotas |
| NFR5.3 | A origem é um valor exato, `https` fora do ambiente local, sem curinga | teste da configuração |
| NFR6.1 | A rota está no contrato, no registro de rotas como `GLOBAL` e nas listas fechadas | testes de contrato e de rotas |
| NFR6.2 | A migração `0038` só acrescenta e tem `--rollback` | `Migration0038IT` |

## Construção

| ID | Requisito | Como se confere |
|---|---|---|
| NFR2.1 | WCAG 2.1 AA nos dois temas, com as mensagens de erro, falha e recebido na tela | axe no spec; teste de contraste das duas paletas |
| NFR2.2 | Sem rolagem lateral de 320 px a 1440 px | spec |
| NFR2.3 | O aviso de que o formulário não carregou aparece só com HTML e CSS, sem script novo, e é lido por leitor de tela; o botão de tema fica desativado até o script do site carregar | spec com o script bloqueado; axe |
| NFR9.1 | Nenhum arquivo do `apps/web` ou do `apps/admin` muda por causa do site, fora o spec novo da fatia | diferença do commit; testes de paridade |
| NFR10.1 | Os testes do pedido único, da guarda, da limpeza e do pedido vencido vêm antes do código | ordem registrada no resumo da Unit |
| NFR10.2 | Piso de 80% de linhas no `apps/site` e na API | Jest e JaCoCo |
| NFR10.3 | Nenhum caso do `verify.sh` se perde | contagem no commit de partida e no fim |
| NFR10.4 | Contraste, paridade, fontes, termos proibidos e lista fechada de pacotes de produção têm teste no site | Jest |
| NFR10.5 | Versões exatas e lockfile; nenhuma versão com menos de 5 dias; instalação só pelo lockfile | lockfile; texto pronto da CI e do Dependabot |
| NFR10.6 | `pnpm audit` sem achado alto ou crítico | execução local e texto pronto do `security` |

## Conformidade

- **LGPD**: finalidade única (mandar o convite), dado mínimo, prazo de 90 dias e apagamento. A rota fica desligada até a política em vigor citar a finalidade (BR6.7).
- **Risco aceito**: uma medida cuidadosa de tempo ainda pode distinguir um e-mail novo de um repetido (`functional-spec.md`, Suposições).
