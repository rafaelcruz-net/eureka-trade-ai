# Requisitos não funcionais da U3: perguntas

Fontes: `requirements.md` (FR8 a FR10 e NFR1 a NFR11), `contract-summary.md` (C11, C12), `unit-of-work.md` (U3), `rascunho-politica-v6.md`, `technology-stack.md` e o código da API, do Terraform e dos alertas.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador. A Q1 e a Q2 mexem com texto legal e são mostradas a ele na aprovação do plano de código.

## Q1. [R-05: motivos do admin] Por quanto tempo o motivo de uma correção ou de um desbloqueio fica guardado?

A. Enquanto a conta existir; a exclusão da conta o apaga. É a proposta do rascunho e não pede limpeza nova (Recomendado)
B. 12 meses, como a trilha de auditoria, com uma limpeza nova na U6 e na U7
C. Outro prazo fixo
X. Other (please specify)

[Answer]: A

## Q2. [Texto da v6] O que fazer com o que o sistema já faz e o rascunho não diz?

A. Acrescentar à v6 e à versão para o advogado, com cada acréscimo marcado (Recomendado)
B. Manter só o rascunho e deixar para depois da resposta do advogado
X. Other (please specify)

[Answer]: A

## Q3. [Entrega das chaves] Quando o contêiner da API recebe as duas chaves do CPF?

A. Sempre, com o cadastro ligado ou desligado. Um segredo sem valor aparece na primeira implantação, e não na hora de ligar (Recomendado)
B. Só com o cadastro ligado
X. Other (please specify)

[Answer]: A

## Q4. [Guarda da chave da cifra] Como evitar a perda da chave?

A. Segredo no Secrets Manager com 30 dias para desfazer uma exclusão, mais uma cópia fora da AWS, guardada pelo fundador no gerenciador de senhas dele (Recomendado)
B. Só o Secrets Manager
C. Cópia automática em outra região
X. Other (please specify)

[Answer]: A

## Q5. [Alerta] Onde entra a regra da falha ao ler um CPF?

A. No arquivo `waitlist-alerts.yml`, que a CI já confere e que já tem a regra do e-mail do convite (Recomendado)
B. Num arquivo novo, com um texto pronto para o fundador aplicar no `ci.yml`
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 vira pergunta ao advogado, como o rascunho já fazia; se ele pedir um prazo fixo, a U6 e a U7 constroem a limpeza. A Q3 segue a ordem de publicação dos contratos: segredos, API com o cadastro desligado, v6, chave ligada.
