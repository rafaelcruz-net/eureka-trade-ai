# Plano de Bolts — Novo visual do frontend

Base: `delivery-planning-questions.md` (Q1, Q2), `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`, `inception/user-stories/stories.md`, `inception/refined-mockups/mockups.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` e `inception/practices-discovery/team-practices.md`.

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda e é verificado. Aqui cada Bolt é uma Unit, e os Bolts andam um de cada vez (Q1, Q2).

**Construção:** uma Unit por vez, com o ponto de controle de cada Unit ligado e execução em série, que é o padrão já registrado. A verificação de cada ponto de controle é o `bash scripts/verify-checkpoint.sh`. Os commits entram direto em `main`, a pedido do fundador (`team.md`, Way of Working).

## B1 — U1 `u1-web-foundation` (esqueleto que anda)

Um **esqueleto que anda** é uma versão mínima que roda de ponta a ponta, feita primeiro para provar que as peças se conectam.

- **Units:** U1.
- **Esqueleto:** sim. Prova:
  - o tema único;
  - o Tailwind v4;
  - os componentes do shadcn/ui;
  - os diálogos base com o Radix;
  - o caminho do nonce até o Radix (C5 do `contract-summary.md`);
  - a moldura nova;
  - as telas entrar, painel e scanner, ligadas à API e ao banco locais.
- **Pronto quando:**
  - `bash scripts/verify.sh` verde e CI verde no commit;
  - o spec novo da CSP passa: abre um Select, uma dica e um diálogo sem nenhuma violação;
  - o Jest do `apps/web` com pelo menos 80%, e o ESLint recusando `style`;
  - a lista fechada de dependências atualizada com nomes exatos, inclusive o `get-nonce`;
  - a contagem real de specs e casos registrada como linha de base;
  - as capturas de W1 a W3 e dos estados (erro, vazio, `unknown`) aprovadas pelo fundador;
  - a conferência à mão no Firefox, no Safari e no celular feita.
- **Hipótese:** os componentes do Radix funcionam com a CSP estrita, e o visual novo convive com o CSS antigo nas telas ainda não migradas sem quebrar nenhum spec.
- **Demonstração:** entrar com a carteira, ver o painel e o scanner com o visual novo, abrir a dica de cobertura e o diálogo de feedback, e mostrar o spec da CSP verde.

## B2 — U2 `u2-web-paper-screens`

- **Units:** U2.
- **Pronto quando:**
  - `verify.sh` e CI verdes;
  - Jest do `apps/web` com pelo menos 80%;
  - os diálogos de bots com o visual novo, sem passo novo;
  - as capturas de W4 a W14, de um erro, de um vazio e do diálogo de exclusão aberto aprovadas;
  - a conferência à mão feita.
- **Hipótese:** o caminho inteiro do convidado (convite → entrar → painel → criar bot PAPER → detalhe → P&L) fica com cara de produto final sem mudar nenhum comportamento.
- **Demonstração:** fazer o caminho do convidado de ponta a ponta no ambiente local.

## B3 — U3 `u3-web-real-screens`

- **Units:** U3.
- **Pronto quando:**
  - `verify.sh` e CI verdes;
  - nenhum CSS escrito à mão no `apps/web` além do tema e da base do Tailwind;
  - os estados do REAL com o visual novo, e o saque sempre visível;
  - as capturas de W15, W16 e W18 a W20 e dos estados do REAL aprovadas;
  - a conferência à mão feita.
- **Hipótese:** as telas do REAL deixam claro o que é dinheiro real, sem mudar nenhuma regra de saque, kill switch ou formatação em SOL.
- **Demonstração:** percorrer as telas do REAL no validador local e abrir a confirmação de saque.

## B4 — U4 `u4-admin`

- **Units:** U4.
- **Pronto quando:**
  - `verify.sh` e CI verdes;
  - o teste de paridade do tema verde nos dois apps;
  - Jest do `apps/admin` com pelo menos 80%;
  - nenhum CSS escrito à mão no `apps/admin`;
  - o elemento com `data-state` fora do Radix;
  - as capturas de A1 a A17, de um erro, de um vazio e do diálogo de kill switch aprovadas;
  - a conferência à mão feita.
- **Hipótese:** o admin ganha o mesmo visual copiando o tema e os componentes, sem pacote compartilhado e sem divergência.
- **Demonstração:** gerar um convite, criar uma versão do filtro padrão e abrir o kill switch no admin novo.
