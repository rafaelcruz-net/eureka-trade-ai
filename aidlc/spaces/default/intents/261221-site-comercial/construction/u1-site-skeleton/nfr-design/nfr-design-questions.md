# Desenho não funcional: U1 `u1-site-skeleton`: perguntas

Base: os seis documentos de `nfr-requirements/` e a revisão deles (`READY`, com seis ajustes pedidos), `functional-design/` e `contract-summary.md`.

Não há pergunta aberta para o fundador. O desenho usa os padrões que o projeto já tem, e os seis ajustes da revisão se resolvem com as escolhas abaixo, que vão para confirmação.

## Consolidated Summary Confirmation

- **Teste de ponta a ponta do site**: fica em `apps/web/e2e/site-waitlist`, porque é de lá que o `verify.sh` roda todos os testes no navegador. O `apps/web` ganha o pacote de acessibilidade `@axe-core/playwright` só para teste; nada muda no app que o convidado usa. A linha nova do `verify.sh` é aplicada pelo responsável.
- **Entrada da rota**: um único filtro novo, logo depois do CORS, confere a grafia do caminho, a trava, o limite por IP e o tamanho do corpo, nessa ordem, antes de qualquer outra leitura.
- **Tarefas agendadas**: duas novas na API, a limpeza de hora em hora e a leitura do total do dia a cada 5 minutos. O mínimo de linhas de execução da API sobe de 23 para 25, inclusive no valor que o Terraform já define. Nenhum recurso novo na AWS e nenhum `apply`.
- **Quarto alerta**: 5 ou mais falhas técnicas da rota em 1 hora, com gravidade média. A queda da API inteira continua com os alarmes de hoje.
- **Carga**: 20 pessoas, um envio a cada 2 segundos cada uma, por 5 minutos, com 1 em cada 5 envios repetindo um e-mail; a trava ligada e o limite por IP aumentado só nesse ambiente. A tabela começa com 100.000 pedidos.
- **Cópias de segurança**: um e-mail apagado aos 90 dias ainda pode ficar nas cópias do banco até elas vencerem. O texto da política (U2) precisa dizer isso, e o advogado aprova.
- **Sem peça nova de infraestrutura**: sem cache, fila, serviço externo nem repetição automática.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
