# Requisitos não funcionais da U7: perguntas

Fontes: `functional-spec.md`, `rules.md` e a revisão deles, `requirements.md` (NFR1 a NFR11), `contract-summary.md` (C4, C6, C9 a C13), `technology-stack.md` e o código da API e dos dois apps.

As respostas são as opções recomendadas, aplicadas pela instrução permanente do fundador.

## Q1. [Leitura a mais] Com o cadastro desligado, toda requisição fechada ganha uma leitura da situação. O que se aceita?

A. Uma leitura por chave, sem guardar em memória, com os limites de tempo de hoje. Guardar em memória atrasaria o bloqueio (Recomendado)
B. Guardar a situação em memória por alguns segundos
X. Other (please specify)

[Answer]: A

## Q2. [Limite do admin] Bloquear e desbloquear têm limite de tentativas?

A. Não. Só o administrador usa, repetir não muda nada, e cada mudança fica na auditoria (Recomendado)
B. Sim
X. Other (please specify)

[Answer]: A

## Q3. [Alerta] Esta parte precisa de um alerta novo?

A. Não. O alerta de situação ilegível, da U4, passa a valer também com o cadastro desligado (Recomendado)
B. Um alerta a cada bloqueio
X. Other (please specify)

[Answer]: A

## Q4. [Carga] Precisa de um cenário de carga novo?

A. Não. `charts` e `real` rodam no commit final e medem a leitura a mais (Recomendado)
B. Sim
X. Other (please specify)

[Answer]: A

## Q5. [Volta da imagem] A versão anterior não conhece o bloqueio. O que fazer numa volta?

A. Aceitar e avisar no runbook: antes de voltar, listar as contas bloqueadas; se for preciso segurar as compras, acionar o kill switch, que mantém o saque (Recomendado)
B. Não permitir a volta enquanto houver conta bloqueada
X. Other (please specify)

[Answer]: A

## Análise das respostas

Sem contradição. A Q1 segue o FR7.2, que pede efeito na próxima ação. A Q3 usa o que a U4 criou. A Q5 não prende uma volta de emergência, e o kill switch para as compras de todos até a versão nova voltar.
