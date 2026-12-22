# Alocação

Um Bolt é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda. A formação de time ficou fora deste escopo: há um só desenvolvedor de IA e o fundador, que decide e aprova.

| Bolt | Quem constrói | Quem aprova | O que o fundador faz à mão |
|---|---|---|---|
| B1 esqueleto | aidlc-developer-agent (IA) | Fundador | Aplica os textos prontos do job `site`, do `security`, do Dependabot e do workflow de capturas do site; acrescenta o spec ao `verify.sh`; dispara as capturas |
| B2 textos legais | aidlc-developer-agent (IA) | Fundador, com o advogado | Envia o rascunho ao advogado e traz a resposta |
| B3 lista de espera no admin | aidlc-developer-agent (IA) | Fundador | Aplica no `captures.yml` a entrada `screens`, pendente do intent anterior; dispara as capturas |
| B4 página completa | aidlc-developer-agent (IA) | Fundador | Dispara as capturas do site e compara com as pranchetas |
| B5 infraestrutura | aidlc-developer-agent (IA) | Fundador | Lê o resultado dos testes; guarda o texto da publicação para a primeira publicação |
| B6 contagem e conversão | aidlc-developer-agent (IA) | Fundador | Aplica o cenário de carga no `load-test.yml`; acrescenta ao `verify.sh` o spec que houver; dispara as capturas |

Os Bolts andam em fila, então não há trabalho a coordenar entre times. Os commits são pedidos pelo fundador.
