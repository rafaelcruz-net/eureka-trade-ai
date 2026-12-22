# Personas do site comercial

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `requirements.md` (estágio `requirements-analysis/`), `business-overview.md` e `component-inventory.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`, `team-practices.md` (estágio `practices-discovery/`).
- [Q1] Duas personas e uma anti-persona.

## P-01. Visitante

- **Quem é**: uma pessoa que chega à página por um link, uma indicação ou uma busca. Opera ou pensa em operar memecoins na Solana e ainda não conhece o MemeTrade. Pode estar no celular ou no computador, no tema claro ou no escuro, e pode usar só o teclado ou um leitor de tela [`requirements.md` FR1, NFR2].
- **Objetivos**: entender em poucos minutos o que o produto faz, a diferença entre o simulado e o real e o que acontece com o dinheiro dela; pedir um convite sem criar conta [`business-overview.md`].
- **Dores**: desconfiança de promessas de lucro e de sites que rastreiam; medo de dar a chave da carteira; formulários que falham sem dizer por quê.
- **Contexto**: o produto está em beta fechado, só por convite. Pedir o convite não garante um convite nem uma data (C-16) [`requirements.md` FR2.2].
- **O que espera do site**: textos claros em português, nenhuma promessa de lucro, nenhum rastreio, e uma resposta clara depois de pedir.

## P-02. Fundador

- **Quem é**: o responsável único pelo produto. Administra o MemeTrade pelo admin, decide quem recebe convite, cuida da publicação na AWS e fala com o advogado [`team-practices.md`].
- **Objetivos**: ver quem pediu convite, emitir convites aos poucos sem perder o e-mail de ninguém, apagar pedidos no prazo prometido, saber quantas visitas viram pedidos, e publicar o site só quando a política estiver aprovada.
- **Dores**: trabalha sozinho, então cada passo manual precisa ser curto e não pode deixar dado pessoal esquecido; não quer mudar o visual do admin nem do app por causa do site [`requirements.md` NFR9].
- **Contexto**: o convite de hoje exige escolher um tenant ativo e uma validade, mostra o link uma vez e não guarda e-mail [`component-inventory.md`; `requirements.md` FR4.4].

## Anti-persona. Quem abusa da rota pública

- **Quem é**: um script ou uma pessoa que chama a rota do pedido de convite ou a da contagem direto, sem passar pela página, para encher a lista, descobrir quem já pediu ou inflar as visitas.
- **Como aparece**: só nos critérios de aceite, nunca como dono de uma história [Q1]. As histórias garantem que ele recebe `429`, não descobre quem já pediu, não grava dado de ninguém e não passa pela trava da rota [`requirements.md` NFR4, FR2.5; Q3].

## Relação e prioridade

1. **Visitante**: dono das histórias da página e do pedido de convite; a página existe para ele.
2. **Fundador**: dono das histórias da lista de espera, da contagem, da política, da infraestrutura e dos textos prontos; recebe o que o Visitante pede.

O Visitante pede, e o Fundador transforma o pedido em convite. Nenhum dos dois vê o dado do outro além do e-mail que o Visitante deu.
