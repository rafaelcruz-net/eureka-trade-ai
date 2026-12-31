# Decisões de tecnologia: U5 `u5-exits-only-screens`

Fontes: `technology-stack.md`, `requirements.md` NFR7, NFR9 e NFR11, `functional-spec.md`, `frontend-components.md`, `contract-summary.md` C2 e C4 e `nfr-requirements-questions.md`.

## TS-1. A situação fica na sessão do app

- **Contexto**: todas as telas precisam da mesma resposta, e ela só vale enquanto a sessão existe.
- **Decisão**: a sessão de hoje guarda a situação na memória e oferece a releitura.
- **Consequências**: uma espera curta ao abrir o app; sair esquece tudo.
- **Alternativas rejeitadas**: cada tela ler a situação, que repete chamadas e pode discordar; guardar no navegador, que deixaria uma resposta velha; decidir no servidor do Next.js, que não tem o token de acesso.

## TS-2. Procura periódica de vendas, e não o canal ao vivo

- **Contexto**: a API fecha o canal ao vivo para quem não está ativo.
- **Decisão**: uma leitura a cada 2 segundos, só no modo só saídas.
- **Consequências**: até 2 segundos a menos dos 8 para assinar; nada muda na API.
- **Alternativas rejeitadas**: abrir o canal só para vendas, que muda a trava da U4; aviso só ao trocar de tela, que perde quase todas as vendas.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Pacotes | nenhum novo | a lista fechada de dependências não muda |
| Visual | kit do canvas de hoje | pranchetas aprovadas |
| Tipos | gerados do contrato, já prontos na U4 | regra do time |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | O teste vem antes do código na escolha do modo, na tabela de endereços, no tratamento da recusa e na lista de chamadas; nas telas, depois | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas no `apps/web` | Jest |
| NFR11.3 | Os 137 casos do `verify.sh` continuam, mais os do spec novo | contagem com `playwright test --list` |
| NFR11.4 | Só pessoas inventadas, em `example.test`, com o CPF do ajudante de teste | revisão |
| NFR11.5 | O spec novo cria e usa só a própria conta | o spec cria carteira e conta novas a cada execução, e um caso dele confere que a conta do smoke continua com cadastro |
| NFR11.6 | As telas novas entram na suíte de capturas, sem rodar agora | teste da lista de capturas |

NFR1 e NFR10 são da API e já estão prontos na U4 e na U1; esta parte não cifra, não conta e não avisa nada.

Esta parte só tem telas e por isso não tem `rules.md`: as regras R1 a R8 estão em `functional-spec.md`.
