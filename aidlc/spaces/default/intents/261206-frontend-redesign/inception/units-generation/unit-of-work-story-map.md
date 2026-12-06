# Mapa das histórias por Unit — Novo visual do frontend

Base: `inception/user-stories/stories.md`, `unit-of-work.md` e `inception/refined-mockups/mockups.md` (inventário das 37 telas).

## Histórias

| Story | Unit ID | Directory |
|---|---|---|
| US1.1 | U1; U4 | u1-web-foundation; u4-admin |
| US1.2 | U1 | u1-web-foundation |
| US1.3 | U1 | u1-web-foundation |
| US1.4 | U1 | u1-web-foundation |
| US1.5 | U1 | u1-web-foundation |
| US2.1 | U2 | u2-web-paper-screens |
| US2.2 | U2 | u2-web-paper-screens |
| US2.3 | U2 | u2-web-paper-screens |
| US3.1 | U3 | u3-web-real-screens |
| US3.2 | U3 | u3-web-real-screens |
| US4.1 | U4 | u4-admin |
| US4.2 | U4 | u4-admin |
| US4.3 | U4 | u4-admin |
| US4.4 | U4 | u4-admin |
| US5.1 | U1; U2; U3; U4 | u1-web-foundation; u2-web-paper-screens; u3-web-real-screens; u4-admin |
| US5.2 | U1; U2; U3; U4 | u1-web-foundation; u2-web-paper-screens; u3-web-real-screens; u4-admin |

## Histórias que atravessam Units

- **US1.1 (tema):** a U1 cria o arquivo de tema e o teste de paridade no web; a U4 copia o arquivo e o teste no admin.
- **US5.1 (qualidade comum) e US5.2 (aprovação visual):** valem no fim de cada Unit.

## Ordem dentro de cada Unit

- **U1:**
  1. PostCSS, Tailwind e tema;
  2. componentes base e diálogos base;
  3. caminho do nonce;
  4. moldura;
  5. entrar, painel e scanner;
  6. spec da CSP;
  7. lista de dependências e ESLint.
- **U2:**
  1. bots (lista, criação, detalhe);
  2. P&L;
  3. conta;
  4. convite;
  5. novo aceite;
  6. termos e privacidade.
- **U3:**
  1. visão geral;
  2. ativação;
  3. depósito e saque;
  4. modo;
  5. ordens;
  6. estados do REAL;
  7. remoção do CSS antigo do web.
- **U4:**
  1. tema, componentes e diálogo base;
  2. moldura;
  3. A1 a A17;
  4. lista de dependências e ESLint;
  5. remoção do CSS antigo do admin.

## Conferência

- **Histórias:** as 16 histórias têm pelo menos uma Unit.
- **Units:** as 4 Units têm histórias.
- **Telas:** as 37 telas do inventário estão distribuídas assim:
  - W1 a W3 na U1;
  - W4 a W14 na U2;
  - W15 a W20 na U3;
  - A1 a A17 na U4.
