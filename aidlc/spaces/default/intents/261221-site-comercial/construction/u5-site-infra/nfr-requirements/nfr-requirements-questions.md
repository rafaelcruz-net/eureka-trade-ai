# Perguntas de requisitos não funcionais: U5 `u5-site-infra`

Não há pergunta aberta para o fundador. O que faltava fechar segue a recomendação e fica aqui para ser revisto no plano de código:

- **Registro de acesso do site**: não existe, para não guardar o IP de quem visita (NFR3.1).
- **Credencial**: papel só da publicação do site, no Environment `mainnet` (NFR1.7).
- **CSP**: só muda pelo Terraform, nunca pela publicação (NFR1.3).
- **Custo do site**: até US$ 5 por mês (NFR11.1).
- **Firewall de aplicação**: não entra nesta fase.
- **Pedido de convite**: continua desligado por padrão (NFR5.2).
