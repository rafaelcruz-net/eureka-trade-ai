# Desenho de desempenho — U3 `u3-web-real-screens`

Base: `construction/u3-web-real-screens/nfr-requirements/performance-requirements.md` (NFR1.1, NFR6.4, NFR7.5, NFR8.4, NFR9.12 a NFR9.15) e `construction/u3-web-real-screens/functional-design/`.

## 1. Tamanho do JavaScript por rota

- **Antes:** o `next build` do estágio `build` do `apps/web/Dockerfile` (`docker build --target build`), no último commit verde antes da U3. A medida é tirada no primeiro passo da geração de código, antes da primeira mudança em `apps/web`. Se o Docker local não aguentar, vale o `pnpm build` local ou o build da imagem no job `smoke` da CI, e o resumo anota de onde veio cada número. A tabela cobre `/real`, `/real/ativacao`, `/real/deposito-saque`, `/real/modo`, `/real/ordens`, `/`, `/scanner`, `/bots` e `/conta` (NFR9.12).
- **Depois:** o mesmo build no commit final, com explicação de toda rota que subir mais de 20% (NFR9.13).
- **CSS:** com a saída do `legacy.css`, o CSS gerado tende a diminuir. O resumo registra o tamanho do arquivo CSS antes e depois (NFR9.15).

## 2. Movimento

As telas do REAL não criam animação própria. Os diálogos usam as da U1, de até 200 ms, e o teste das durações da U2 continua guardando as classes `duration-` (NFR7.5).

## 3. Largura

- **Tabelas:** ficam no `TableScroll`.
- **Ordens:** a tabela usa `hidden md:block` e os cartões `md:hidden`, no corte de 767 px de hoje.
- **Formulários:** usam grade de uma coluna `minmax(0, 1fr)`.
- **Regras por elemento:** o destino de cada uma segue o inventário da seção F3 do `functional-spec.md`. O `main { padding: 16px }` abaixo de 768 px sai de propósito, porque a `main` das telas logadas vem do `AppShell` (`px-4 py-6 md:px-6`) e a das páginas legais do `LegalPageView`, que já têm o espaço em 360 px. O mesmo vale para a regra de `main` em 1440 px.
- **Prova:** o spec novo mede W15 a W20 e as quatro telas tocadas pela camada base (NFR6.4); o `real-ui` continua medindo 320 px.

## 4. Specs de hoje e navegadores

- **Specs de hoje:** o `verify.sh` roda todos sem mudança (NFR1.1).
- **Navegadores:** Chrome e Edge passam pelos specs no Chromium. Firefox, Safari, Chrome do Android e Safari do iPhone passam pela conferência à mão no ponto de controle, registrada no resumo da Unit (NFR8.4).
