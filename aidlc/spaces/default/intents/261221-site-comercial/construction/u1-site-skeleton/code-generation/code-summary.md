# Resumo do código: U1 `u1-site-skeleton`

## O que foi construído

A página mínima do site (`apps/site`) e o pedido de convite de ponta a ponta. O visitante digita o e-mail, a API guarda um pedido por e-mail e apaga cada pedido 90 dias depois. A rota nasce desligada: só o ambiente de teste a liga.

Commit de partida: `cbb6f9906137a471295258ad4455a58832247c8c`. Nada foi commitado.

## Arquivos

São 180 arquivos da aplicação, listados em `source-manifest.json`.

| Parte | O que mudou |
|---|---|
| `apps/api` | módulo novo `waitlist`, migração `0038`, CORS, isenção de login só para o `POST` da rota, retenção, contrato, métricas |
| `apps/site` | app novo: página, formulário, tema, build com a CSP, servidor de arquivos, imagem Docker, capturas |
| `apps/web` | spec `e2e/site-waitlist`, `@axe-core/playwright` e os tipos gerados do contrato; nenhuma tela |
| `infra` e raiz | serviço `site`, alertas, valor 25 em `SCHEDULER_POOL_SIZE`, variáveis novas no `.env.example` |
| `scripts/load` e `scripts/load-test.sh` | cenário `waitlist` |

`apps/admin`, `apps/txsigner`, `.github`, `verify.sh` e `verify-checkpoint.sh` não mudaram.

## Decisões de implementação

- **Um só comando grava o pedido.** Dois envios ao mesmo tempo nunca viram erro do banco. Um pedido vencido é substituído, mesmo antes da limpeza.
- **Um filtro faz as conferências antes do login**, nesta ordem: caminho, trava, limite por IP e tamanho do corpo.
- **A CSP sai do build** em `csp.json`. O build para se a saída desrespeitar a política.
- **Só o botão de tema e o formulário usam React no navegador.** O resto é HTML pronto.
- **A linha de retenção do pedido fica marcada como "próxima versão".** Ela não aparece na política atual até a U2.
- **A trava vale só para a rota do pedido** (AC6.2.3). A contagem de visitas é da U6, que prova que ela funciona com a trava desligada.

## Testes antes do código

Nos três casos, a falha inicial foi de compilação, porque o código ainda não existia.

| Step | Regra | Falha | Depois do código |
|---|---|---|---|
| 4 | pedido único, vencido e total do dia | `cannot find symbol` em `WaitlistStoreIT` e `WaitlistServiceTest` | 12 testes, 0 falhas |
| 6 | limpeza de 90 dias | `cannot find symbol` em `WaitlistPurgeIT`; `package WaitlistPurgeJob does not exist` | 10 testes, 0 falhas |
| 8 | lista, busca e apagamento | `package com.memetrade.waitlist.api does not exist` | 33 testes do módulo, 0 falhas |

## Resultados

| Verificação | Resultado |
|---|---|
| API, suíte completa | 5.336 testes, **2 falhas**, corrigidas (veja abaixo) |
| API, cobertura de linhas | 92,92%; módulo `waitlist`, 95,73% |
| Site, Jest | 306 testes, 0 falhas; 91,51% das linhas |
| Site, lint, tipos, formatação e build | sem erro |
| Site, comandos do job `site` num contêiner Linux limpo | os 6 passaram (veja abaixo) |
| Textos prontos aplicados numa cópia (Step 25) | `WorkflowsTest`: 16 de 16; `bash -n` do `verify.sh`: sem erro; `ComposeFilesTest`: 1 erro, só porque faltava o `README.md` na cópia |
| Site, peso comprimido | scripts 72.219 de 100.000 bytes; estilos 4.905 de 20.000; fontes 113.420 de 122.880 |
| Site, `pnpm audit` | nenhum achado alto; 5 médios |
| App, Jest | 2.101 passaram, **1 falhou** (veja abaixo); 94,9% das linhas |
| App, lint, tipos, formatação e `check:api` | sem erro |
| App, `pnpm audit` | **1 achado alto**, que já existia (veja abaixo) |
| Lógica da carga | 174 testes, 0 falhas |
| Alertas | 4 regras válidas, 9 casos passaram |
| Spec no Chromium | 8 de 9 casos; o outro precisa da API |
| Capturas no Chromium | 16 de 16, em 12 s, sem rolagem lateral |
| Casos do `verify.sh` | 112 antes e 112 depois; 121 com a pasta nova |

**O job `site` num contêiner limpo.** A revisão achou que o job falharia na CI: um teste do site importava um arquivo do `apps/web` que precisa dos pacotes do app. O teste agora lê esse arquivo como texto. Depois disso, os seis comandos do job passaram num contêiner Linux com Node 24.24.0, sem nenhum `node_modules` vindo da máquina: instalação, lint, formatação, tipos, Jest com cobertura e build. A CI ainda não rodou.

**O aviso de e-mail inválido.** A revisão achou que o leitor de tela não lia o erro de quem envia com Enter. A mensagem agora entra numa região `role="status"` que já está na página, a mesma da falha do envio. Um segundo envio inválido põe a mensagem de novo na região. O visual não mudou. Dois testes novos conferem isso na página; nenhum leitor de tela de verdade foi usado.

**As duas falhas da API.** `AdminGuestRoutesIT` e `TermsReacceptanceRoutesIT` têm listas fechadas de rotas públicas, e a rota nova não estava nelas. Ela entrou nas duas listas, e os dois testes passaram. A suíte completa não foi repetida depois disso; o `ci` do commit faz essa prova.

**A falha do app.** `chart-geometry.test.ts` mede tempo: deu 16,46 ms para um limite de 16 ms. O arquivo não é desta Unit e passou 3 de 3 vezes sozinho. Pode falhar de novo numa máquina carregada.

**O achado alto do app.** Vem do pacote `parse5` 7.3.0, usado só nos testes do `apps/web`, e já estava no commit de partida. Ele deixa o workflow `security` vermelho. O `apps/admin` não foi conferido.

## Testes escritos e não executados

- **Spec, caso do pedido real e repetido**: rodou e falhou aqui, porque não há API no ambiente local. O `ci` prova.
- **Capturas no Firefox e no WebKit**: os navegadores não estão instalados aqui. O workflow de capturas prova.
- **Cenário de carga `waitlist`**: rodou depois, em 2026-12-25, no `95a1da2` (run 51728146051), e foi aprovado: p95 de 57 ms, nenhum erro e 364 MB de memória.
- **`verify.sh`**: não roda nesta máquina. O `ci` prova.

## Comparação com a prancheta

Capturas locais, só no Chromium, da página mínima. A comparação que vale é a do run 51728149320 do `site-captures`, no `95a1da2`: 48 capturas em 1 min 42 s, sem desvio novo. A tabela está em `build-and-test/test-results.md`.

| Prancheta | Captura | Desvios |
|---|---|---|
| `Main` (claro), topo e chamada principal | página clara, 1280 e 360 px, quatro estados | D2, D3, D4, D5, D6 e D8 de `mockups.md`; borda do campo mais escura, porque a do tema dava 2,988:1 e o mínimo é 3:1; ícones do `lucide-react` |
| `SiteEscuro` (escuro), topo e chamada principal | página escura, 1280 e 360 px, quatro estados | os mesmos; cores de sucesso do tema do app (#86EFAC sobre #123323), e não as da prancheta (#3DD68C sobre #12261D) |

Nas telas estreitas, o topo quebra em duas linhas. As outras seções, os links delas, a prévia e o rodapé são da U4.

## Desvios do plano e do desenho

- A descrição do `403` no contrato usa outras palavras, porque um teste de contrato proíbe "REAL" ali.
- Os 1.200 pedidos a vencer se espalham pelos 5 minutos seguintes à semeadura. Alguns podem vencer antes do primeiro envio.
- O alerta de limpeza parada conta 3 horas de ausência da métrica com a API no ar.
- Em `interaction-spec.md`, o estado "sem JavaScript" do formulário passou de `disabled` para `hidden`.
- O `apps/web` muda em `package.json`, no lockfile e nos tipos gerados, além do spec. O plano previa essas exceções a NFR9.1.
- Três pacotes de lint fora da lista prevista: `typescript-eslint`, `eslint-plugin-react` e os plugins que o `apps/web` já usa. As regras contra estilo inline precisam deles.

## Pacotes novos

Os de produção do site (`react`, `react-dom`, `clsx`, `tailwind-merge` e `lucide-react`) têm as versões do `apps/web`. Os da tabela são só de desenvolvimento, com pelo menos 5 dias de publicados.

| Pacote | Versão | Publicado em |
|---|---|---|
| `vite` | 8.4.4 | 2026-12-15 |
| `@vitejs/plugin-react` | 6.3.1 | 2026-12-02 |
| `@swc/core` | 1.16.31 | 2026-12-15 |
| `@swc/jest` | 0.2.39 | 2025-07-09 |
| `typescript-eslint` | 8.72.1 | 2026-10-26 |
| `eslint-plugin-react` | 7.37.5 | 2025-04-03 |
| `@axe-core/playwright` (no `apps/web`) | 4.14.1 | 2026-11-24 |

`eslint-plugin-react-hooks` 5.2.0 e `eslint-plugin-jsx-a11y` 6.10.2 são as versões que o `apps/web` já usa.

## O que depende do Fundador

1. Aplicar os textos de `textos-prontos/` junto com o commit: `ci.yml`, `security.yml`, `dependabot.yml`, `verify.sh` e `site-captures.yml`. O de `load-test.yml` pode esperar até antes da publicação.
2. Decidir sobre o achado alto do `apps/web`.
3. Disparar o `site-captures` e aprovar os desvios da prancheta.
4. Antes de publicar a API nova, aplicar o valor 25 de `SCHEDULER_POOL_SIZE`: com 23, ela não parte.
5. Antes de ligar a rota, cumprir as condições de `apps/site/README.md`.
