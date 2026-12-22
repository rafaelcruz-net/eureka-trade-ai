/**
 * The addresses inside the page of the form of the request for an invite (BR4.8). U4 (R-01): `convite` is the block with
 * the form and the sentence without JavaScript (src/sections/Hero.tsx), so it exists in the page only once.
 */
export const INVITE_ID = 'convite';
export const INVITE_FIELD_ID = 'seu-e-mail';
export const INVITE_RECEIVED_ID = 'pedido-recebido';

/** "Pedir convite": the focus goes to the field or, after the request, to the received message. */
export function focusInvite(): void {
  const target =
    document.getElementById(INVITE_RECEIVED_ID) ?? document.getElementById(INVITE_FIELD_ID);
  target?.focus();
}
