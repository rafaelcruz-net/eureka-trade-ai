# Dependências externas — Novo visual do frontend

Base: `bolt-plan.md`, `inception/contract-design/contract-summary.md`, `inception/refined-mockups/design-system-mapping.md` e `aidlc/spaces/default/memory/team.md`.

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda.

O trabalho é quase todo interno. Não há API externa, janela de dados nem outro time envolvido.

| Item | Dono | Prazo | Bolt que bloqueia | Se atrasar |
|---|---|---|---|---|
| Acrescentar o spec novo da CSP ao `scripts/verify.sh` | fundador (as linhas de specs do `verify.sh` são dele) | no ponto de controle da U1 | B1 | o spec roda à mão no ponto de controle até entrar no `verify.sh` |
| Pacotes do npm: Tailwind v4, `@tailwindcss/postcss`, Radix, lucide-react, clsx, tailwind-merge, class-variance-authority, get-nonce | registro do npm; versões exatas no lockfile | na geração de código da U1 | B1 | sem rede, a instalação espera; nada muda nos workflows |
| Regra do Dependabot de 5 dias para versões novas do npm | `team.md` | contínuo | B1 a B4 | usar versões publicadas há mais de 5 dias |
| Fontes Inter e JetBrains Mono por `next/font` | Next.js, no build | na geração de código da U1 | B1 | baixadas no build e servidas pelo próprio app; se o build não tiver rede, usar a fonte do sistema até ter |
| Aparelhos para a conferência à mão (Android e iPhone) | fundador | em cada ponto de controle | B1 a B4 | registrar a conferência como pendente no resumo da Unit |
| CI verde no commit (`ci` e `security`) | GitHub Actions | em cada ponto de controle | B1 a B4 | um 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou |
