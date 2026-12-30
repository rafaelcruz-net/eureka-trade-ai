# Desenho de confiabilidade: U1 `u1-registration-skeleton`

Fontes: `reliability-requirements.md`, `functional-spec.md` F3 a F7, `contract-summary.md` C8 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## RD-1. Tudo ou nada

A transação é a do login. `RegistrationService.create` e `eraseRegistration` exigem uma transação aberta e falham sem ela. Um teste provoca a falha em cada gravação, uma por vez, e confere zero linhas novas, convite aberto e e-mail no convite.

## RD-2. Mesmo CPF ao mesmo tempo

O índice único decide. A segunda gravação espera a primeira terminar: se ela gravou, a segunda recebe zero linhas; se desfez, a segunda grava. A espera segue o tempo máximo de hoje. O teste usa duas linhas de execução com largada junta, 20 vezes, e um caso em que a primeira é desfeita.

## RD-3. Resposta perdida

Não há repetição automática no navegador nem na API. A mensagem de login vale uma vez, e o convite usado para a segunda tentativa. A tela limita a espera a 15 s, mantém os dados e mostra o texto de F5.

## RD-4. Migração `0040`

- Cria `user_registration` e acrescenta `invite.email`, que aceita vazio. Nenhuma coluna sai nem muda de tipo.
- O usuário da aplicação recebe ler, inserir, atualizar e apagar na tabela nova.
- `--rollback` desfaz só o acréscimo e serve ao ambiente de desenvolvimento. Em produção a volta é só da imagem.
- O teste de compatibilidade cria convite e conta com os comandos da versão anterior.

## RD-5. Ligar e desligar

A chave é lida na subida. Desligada, `CpfVault` não é criado, e nenhuma rota nova responde. A exclusão funciona igual, porque apagar não precisa das chaves. O teste sobe a API três vezes sobre o mesmo banco: ligada, desligada e ligada, e lê a máscara no fim.

## RD-6. Falhas

| Falha | Efeito |
|---|---|
| Banco fora | `503`; a tela mantém os dados |
| Chave errada na subida | a API não sobe |
| CPF que não decifra | erro claro e métrica; a pessoa continua entrando, porque o login não lê o CPF |
| Falha ao apagar o cadastro | a exclusão inteira é desfeita; o admin repete |

A prontidão da API não depende do cadastro. Não há circuit breaker, porque nada externo é chamado.

## RD-7. Volta e cópia

Primeiro desligar a chave, depois voltar a imagem. O banco e as chaves ficam. Uma exclusão feita pela imagem anterior deixa o cadastro; repetir a exclusão com a imagem nova o apaga (SD-9). Uma restauração segue o mesmo caminho: repetir as exclusões posteriores à cópia. O runbook é da U3.
