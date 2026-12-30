# Desenho dos requisitos não funcionais da U3: perguntas

Fontes: `security-requirements.md`, `tech-stack-decisions.md`, `contract-summary.md` C11 e C12, `rascunho-politica-v6.md` e o código de hoje.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Volta longa] Como apagar, na AWS, os e-mails de convites encerrados enquanto a API antiga está no ar?

A. Passos opcionais no `bootstrap.sh`, que o fundador liga ao rodar a tarefa de preparo do banco. Não abrem acesso novo ao banco e são testados como o resto do script (Recomendado)
B. Um comando SQL no runbook, para rodar por um acesso direto ao banco, que hoje não existe
X. Other (please specify)

[Answer]: A

## Q2. [Texto da v6] Quais acréscimos ao rascunho entram?

A. Dois, sobre o que o rascunho deixou de fora: a base legal proposta de cada dado e o que acontece depois de um cadastro recusado (Recomendado)
B. Nenhum
X. Other (please specify)

[Answer]: A

## Q3. [Ordem de publicação] Quem garante que o cadastro só liga com a v6 valendo?

A. A própria API, que não sobe fora dessa ordem, como a U1 já faz, mais o runbook (Recomendado)
B. Só o runbook
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 muda só o script de preparo do banco; o Dockerfile fica como está.
