# Descoberta de Práticas — Perguntas

As práticas afirmadas no `team.md` continuam valendo como padrão. As perguntas abaixo tratam só do que este trabalho acrescenta ou do que precisa ser corrigido.

## Q1. [Qualidade] Construir primeiro uma fatia fina de ponta a ponta deste trabalho?

Uma fatia fina de ponta a ponta (walking skeleton) é uma versão mínima que atravessa o sistema inteiro, construída primeiro para provar que as peças se conectam antes das demais funcionalidades.

A. Sim: a descoberta automática no PAPER (assistente sem mint nem regra → API → ciclo com o filtro padrão → ordem PAPER → tela do bot com filtros e tokens), num spec novo com prefixo `zz-` acrescentado ao `verify.sh` depois de `zz-paper-real-unico`
B. Sim, mas a fatia é a exclusão de bot
C. Não: sem fatia própria; tudo segue a ordem do backlog
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Qualidade] Escrever os testes antes do código também na seleção da descoberta automática e nas regras de exclusão?

As regras de exclusão: REAL só parado e sem posição aberta, recusa com fechamento pendente, apagamento de verdade só do rascunho. A seleção decide sozinha o que um bot REAL compra.

A. Sim: as duas entram na lista de lógica com testes antes do código
B. Só nas regras de exclusão
C. Não: test-after nas duas
D. Not yet defined
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Acrescentar à lista permanente de testes obrigatórios por risco os testes deste trabalho?

Testes: excluir nunca toca o ledger e o bot excluído continua no P&L do próprio modo; só o rascunho é apagado de verdade; REAL só é excluído parado e sem posição; bot excluído não opera; bot de outra conta responde 404; a descoberta deixa `unknown` de fora e escolhe no máximo 10 tokens por ciclo; a mudança do filtro padrão é auditada e só o administrador a faz.

A. Sim, na lista permanente do `team.md`
B. Só para este trabalho, sem mudar a lista permanente
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q4. [Desenvolvimento] Registrar como regra "NEVER apagar de verdade um bot que já operou"?

O ledger append-only e os gatilhos do banco já impedem isso.

A. Não: as garantias existentes bastam
B. Sim: registrar como regra proibida do projeto
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q5. [Operações] Corrigir o orçamento escrito nas práticas de implantação?

O `team.md` ainda diz US$ 350 por conta; a correção do `project.md` de 2026-12-01 diz US$ 400 por mês na conta `mainnet`, com alertas a 80% e 100%.

A. Sim: trocar para US$ 400 por mês, com alertas a 80% e 100%
B. Não: manter como está
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Fatia fina de ponta a ponta: sim, a descoberta automática no PAPER, num spec novo com prefixo `zz-` no `verify.sh` depois de `zz-paper-real-unico` (Q1)
- Testes antes do código: também na seleção da descoberta automática e nas regras de exclusão (Q2)
- Testes obrigatórios por risco deste trabalho entram na lista permanente do `team.md` (Q3)
- Nenhuma regra proibida nova: as garantias existentes do ledger e do banco bastam (Q4)
- Orçamento nas práticas de implantação passa a US$ 400 por mês na conta `mainnet`, com alertas a 80% e 100% (Q5)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
