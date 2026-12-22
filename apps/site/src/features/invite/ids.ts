/** The addresses inside the page of the form of the request for an invite (BR4.8). */
export const INVITE_ID = 'convite';
export const INVITE_FIELD_ID = 'seu-e-mail';
export const INVITE_RECEIVED_ID = 'pedido-recebido';

/** "Pedir convite" of the header: the focus goes to the field or, after the request, to the received message. */
export function focusInvite(): void {
  const target =
    document.getElementById(INVITE_RECEIVED_ID) ?? document.getElementById(INVITE_FIELD_ID);
  target?.focus();
}
