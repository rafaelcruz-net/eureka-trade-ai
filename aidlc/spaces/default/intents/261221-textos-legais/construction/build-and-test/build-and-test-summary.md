# Resumo do Build and Test — textos legais v4

- **SHA:** `db06e94`. `ci` 50714612890 verde nos sete jobs; `security` 50714612848 verde, com uma repetição só dos jobs que falharam por 429 do Maven Central.
- **Rastreabilidade:** a verificação passou. Os 24 FR e os 5 NFR têm um alvo existente (`cross-unit-traceability.md`).
- **Status:** pronto para aprovação.

## O que a CI provou

- A v4 está no catálogo, marcada como vigente, com `effectiveAt=2027-06-01`. Até essa data vale a v3, e os convidados de hoje não precisam aceitar de novo.
- Sem os campos de implantação, a v4 não é ativada (`NOT_PUBLISHABLE`).
- O novo aceite continua liberando a leitura da carteira do bot e o saque.
- Os textos da v4 não prometem lucro nem garantia e não pedem frase secreta nem chave privada.
- A tabela de retenção da v4 é igual ao catálogo.
- As páginas `/termos` e `/privacidade` dos dois apps não mostram mais a faixa PAPER (Jest e o spec `legal-documents` no `verify.sh`).

## Pendências com o fundador

1. A data real de vigência (hoje é 2027-06-01).
2. A troca de `memetrade.real.required-terms-version` de `v3` para `v4`, junto com a data real (`apps/api/src/main/resources/application.yml:143`).
3. A revisão dos textos por um advogado.
4. O rótulo "MemeTrade Analytics" em volta das páginas legais (`legalMessages.brand`).
5. Os três campos legais no `mainnet.tfvars` real, a partir do `.example`.
