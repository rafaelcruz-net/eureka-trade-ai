# Site comercial do MemeTrade

Página estática, gerada no build com Vite e React. Não tem servidor próprio na nuvem, login nem cookie. O único dado que ela envia é o e-mail do pedido de convite.

## Como rodar

Use o Node do `.nvmrc` e o pnpm fixado no `package.json`. Rode da raiz do repositório.

```bash
pnpm --dir apps/site install --frozen-lockfile
SITE_API_ORIGIN=http://localhost:8080 SITE_APP_ORIGIN=http://localhost:3000 pnpm --dir apps/site build
pnpm --dir apps/site start
```

A página abre em `http://localhost:3002`. Use `localhost`, e não `127.0.0.1`, porque a API só aceita essa origem. Para enviar um pedido de verdade, a API precisa estar no ar, com a rota ligada.

O Docker Compose da raiz também sobe o site, no serviço `site`, na mesma porta.

| Valor do build    | O que é                                                                                                                                                                    |
| ----------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `SITE_API_ORIGIN` | origem da API; entra no formulário e na CSP                                                                                                                                |
| `SITE_APP_ORIGIN` | origem do app; entra no link "Entrar", no link "Política de privacidade" do formulário e nos links "Termos de uso", "Política de privacidade" e "Aviso de risco" do rodapé |
| `BUILD_SHA`       | commit do build; pode ficar vazio                                                                                                                                          |

Os três são públicos e ficam na página. Se um endereço mudar, gere o site de novo.

## Conferências

```bash
pnpm --dir apps/site lint
pnpm --dir apps/site format:check
pnpm --dir apps/site typecheck
pnpm --dir apps/site exec jest --coverage
```

O spec de ponta a ponta fica em `apps/web/e2e/site-waitlist`.

## CSP e peso

- O build calcula o hash SHA-256 de cada script dentro da página e grava a política em `out/csp.json`. O servidor local lê esse arquivo, e o CloudFront vai ler o mesmo.
- O build falha se houver `'unsafe-inline'`, `'unsafe-eval'`, atributo `style`, script sem hash ou arquivo de outra origem.
- O build também falha acima do peso: 100.000 bytes de script e 20.000 de estilo, os dois comprimidos, e 122.880 de fontes.
- O script do tema é igual ao do `apps/web`. Um teste compara os dois.

## Arquivos copiados do `apps/web`

O tema, as fontes, o ícone, o `cn()` e a lógica do tema são cópias. Os testes de paridade falham se divergirem. O que é só do site fica em `src/app/site-theme.css`.

## Capturas

```bash
pnpm --dir apps/site exec playwright install chromium firefox webkit
pnpm --dir apps/site captures
```

Gere o site antes. A porta 3002 precisa estar livre. As fotos ficam em `apps/site/test-results/captures`: quatro estados, dois temas, 1280 px e 360 px, em três navegadores. Para um navegador só, acrescente `--project=chromium`. A API não precisa estar no ar.

## Carga

O cenário `waitlist` fica em `scripts/load/waitlist.mjs` e roda à mão, pelo workflow `load-test`. A API com a rota do pedido só é publicada com um run verde desse cenário no mesmo commit.

## Condições para publicar o site

- Versão 5 da política de privacidade (`v5`) em vigor no app. O advogado a aprovou em 2026-12-22, e ela passa a valer na primeira implantação da API a partir dessa data. É ela que traz a finalidade "pedido de convite", a guarda de 90 dias e os até 30 dias a mais nas cópias de segurança. Os passos estão em `docs/api/u1-legal-documents.md`, na seção "Pôr a v5 em vigor".
- API com a rota nova já na mainnet.
- `ci` e `security` verdes no commit, capturas aprovadas e aprovação do fundador.

## Condições para publicar a API nova

Aplique antes o valor 25 de `SCHEDULER_POOL_SIZE`, em `infra/terraform/main.tf`. A API confere esse mínimo ao iniciar e não sobe com o valor antigo, 23.

## Condições para ligar o pedido de convite

A rota vem desligada: responde 404 enquanto `MEMETRADE_WAITLIST_ENABLED` não for `true`. Na mainnet, ligue numa implantação própria, sem mudança de código, e só depois de todas estas condições:

| Condição                                                                                       | Por quê                                                                 |
| ---------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------- |
| `SITE_ORIGIN` com o domínio do site em `https`                                                 | sem ela, a API não sobe com a rota ligada                               |
| `TRUSTED_PROXIES` com as sub-redes do balanceador                                              | vazia, todos os visitantes dividem um só limite de 5 pedidos por minuto |
| Alarmes de `infra/observability/waitlist-alerts.yml` criados no CloudWatch                     | hoje eles só existem como regras do Prometheus                          |
| Cabeçalhos de segurança e a CSP de `out/csp.json` no CloudFront                                | é a mesma proteção do ambiente local                                    |
| Versão 5 da política já em vigor, aprovada pelo advogado, com a finalidade "pedido de convite" | regra do projeto                                                        |

Para desligar, retire a variável e implante de novo. A limpeza de 90 dias continua rodando com a rota desligada.
