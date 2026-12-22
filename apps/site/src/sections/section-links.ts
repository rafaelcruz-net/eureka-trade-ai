import { messages } from '@/lib/i18n/messages';

/** 261221-site-comercial U4 (F2): the four sections with an address, linked from the header and from the footer. */
export const FEATURES_ID = 'funcionalidades';
export const HOW_ID = 'como-funciona';
export const SECURITY_ID = 'seguranca';
export const QUESTIONS_ID = 'perguntas';

/** `name` ends the data-testid of the link: `site-nav-features` in the header, `site-footer-features` in the footer. */
export const SECTION_LINKS = [
  { id: FEATURES_ID, name: 'features', text: messages.links.features },
  { id: HOW_ID, name: 'how', text: messages.links.how },
  { id: SECURITY_ID, name: 'security', text: messages.links.security },
  { id: QUESTIONS_ID, name: 'questions', text: messages.links.questions },
] as const;
