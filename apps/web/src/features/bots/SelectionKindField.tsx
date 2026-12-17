'use client';

import type { SelectionKind } from '@/lib/api/guest-api';
import { fieldsetClasses, legendClasses } from '@/components/screen-classes';
import { optionCardClasses } from '@/components/ui/canvas/option-card';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.11; Q2; WebBotNovo): the option card of the canvas around the native radio, its
 * label (15 px 700) and its description (14 px, support color) in the second column.
 */
export const kindCardClasses = cn(
  optionCardClasses,
  'grid grid-cols-[auto_minmax(0,1fr)] items-start gap-x-3.5 gap-y-0.5 [&>p]:col-start-2 [&>p]:my-0 [&>p]:text-sm [&>p]:text-text-secondary',
);
import { botMessages } from '@/features/bots/messages';
import { SELECTION_KINDS } from '@/features/bots/selection-kind';

const text = botMessages.discovery;

/**
 * 261213-canvas-fidelity U3 (BR2.4, BR2.5, BR2.7; W5, W6, WebBotNovo): the group "Como o bot escolhe os tokens", three
 * native radios in option cards in the order of the canvas (Descoberta automática, Escolher tokens, Meus filtros), each
 * with the name and the description of the catalogue. The ids and test ids are `<idPrefix>-kind-<kind>` (the
 * `wizard-kind-*` of before stay). Used by the creation (step 1) and by the selection of the wizard and of the edit
 * dialog; no state, no text of its own, no style.
 */
export function SelectionKindField({
  value,
  onChange,
  idPrefix,
  discoveryAvailable = true,
}: {
  value: SelectionKind;
  onChange: (kind: SelectionKind) => void;
  idPrefix: string;
  /** BR1.3 of 261201-bot-delete-discovery: the option stays visible, disabled, with the reason. */
  discoveryAvailable?: boolean;
}) {
  return (
    <fieldset className={fieldsetClasses} data-testid={`${idPrefix}-kind`}>
      <legend className={legendClasses}>{text.kindLegend}</legend>
      {SELECTION_KINDS.map((kind) => {
        const id = `${idPrefix}-kind-${kind}`;
        const unavailable = kind === 'DISCOVERY' && !discoveryAvailable;
        return (
          <div key={kind} className={kindCardClasses}>
            <input
              className={cn(nativeControlClasses.radio, 'mt-1 accent-primary')}
              type="radio"
              id={id}
              name={`${idPrefix}-kind`}
              value={kind}
              checked={value === kind}
              disabled={unavailable}
              aria-describedby={`${id}-help`}
              data-testid={id}
              onChange={() => onChange(kind)}
            />{' '}
            <label htmlFor={id} className="cursor-pointer font-bold">
              {text.kinds[kind]}
            </label>
            <p id={`${id}-help`}>{unavailable ? text.realUnavailable : text.kindHelp[kind]}</p>
          </div>
        );
      })}
    </fieldset>
  );
}
