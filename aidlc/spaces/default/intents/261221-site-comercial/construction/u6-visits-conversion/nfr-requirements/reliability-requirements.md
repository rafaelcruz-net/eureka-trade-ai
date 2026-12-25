# Requisitos de confiabilidade: U6 `u6-visits-conversion`

Fontes: `requirements.md` NFR8, `functional-spec.md` F1 a F3, `rules.md` BR1.1, BR3.2, BR4.2 e BR4.6 e `contract-summary.md` C2 e C4.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR8.1 | Disponibilidade da rota | 99,5% das chamadas que chegam à API sem 5xx em 30 dias corridos | consulta manual à métrica de resultados: falhas sobre o total. A API inteira fora do ar aparece no alarme de disponibilidade que já existe, não nesta métrica |
| NFR8.2 | Contagem fora do ar | a página e o formulário funcionam igual; uma chamada por abertura, sem repetição, encerrada em 10 s | spec com a contagem bloqueada, recusada e presa |
| NFR8.3 | Falha de um lado do resumo | o resumo falha inteiro e nunca mostra zero no lugar; a lista continua funcionando | testes da API e da tela |
| NFR8.4 | Voltar atrás | a imagem anterior da API funciona com a migração `0039` aplicada; o site atual funciona com uma API sem a rota | teste da migração; spec com a verificação prévia do navegador recusada |

## Cópia e recuperação

A tabela entra na cópia de segurança do banco de hoje. Uma restauração perde as visitas contadas depois da cópia, o que só muda um número indicativo.
