# Desenho de confiabilidade: U6 `u6-visits-conversion`

Fontes: `reliability-requirements.md`, `security-design.md`, `performance-design.md`, `functional-spec.md` F1 a F3, `contract-summary.md` C2 e C4 e `nfr-design-questions.md`.

## RD-1. A contagem não alcança a página

A ativação do formulário e a contagem são independentes: cada uma roda mesmo que a outra falhe, e um erro da ativação continua aparecendo como hoje. A chamada termina em 10 s, sem nova tentativa, e todo resultado é ignorado. O navegador pode anotar por conta própria uma recusa no console; o site não escreve nada.

## RD-2. Falha na API

| Situação | Resposta | Efeito |
|---|---|---|
| Banco fora ou linha presa por mais de 2 s | `503` | a visita se perde |
| As 5 vagas ocupadas por mais de 2 s | `503` | a visita se perde, sem usar conexão |
| Um dos totais do resumo ilegível | `503` | o bloco mostra o erro; a lista continua |

O resumo traduz em `503` tanto a falha de uma consulta quanto a de abrir a transação; sem isso, o banco fora do ar viraria `500`. A API não repete nenhuma dessas operações.

## RD-3. Ordem de publicação e volta

1. Migração `0039`, que só acrescenta.
2. API, com as duas rotas.
3. Admin e site, em qualquer ordem.

Se o site sai antes da API, a API antiga recusa a verificação prévia do navegador e a chamada nem sai. O console do navegador mostra o erro de CORS e nada muda para quem visita. O spec simula essa recusa. Se o admin sai antes, só o bloco do resumo mostra erro. Para voltar, voltam as imagens e a versão anterior do site; a tabela fica. Um teste roda a versão anterior das migrações e a nova sobre o mesmo banco.

Não há trava para desligar a contagem. Em abuso, as visitas já ficam contidas por SD-2 e SD-5, e voltar a versão do site para de mandá-las.

## RD-4. Cópia

A tabela entra na cópia do banco de hoje. Depois de restaurar, os dias perdidos ficam com total menor, e a conversão desses dias não é confiável. O runbook do site registra isso.
