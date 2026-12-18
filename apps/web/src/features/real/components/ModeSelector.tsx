'use client';

import { MODES, type Mode } from '@/features/real/api';
import {
  realOptionCardClasses,
  realOptionGroupClasses,
  realOptionRadioClasses,
} from '@/features/real/components/real-classes';
import { realMessages as text } from '@/features/real/messages';

/**
 * 261113-trading-real-bot U6 (BR4.1; interaction-spec.md ModeSelector; U6-NFR6.1): three radio options in a fieldset
 * with a legend; the arrows move between them natively. U7 (BR8.1, BR9.3): "Automática nas saídas" is enabled when the
 * server says the exits are on (`exitsEnabled` of `/real/release`); off, it stays disabled with "Em breve", except for
 * the person already in that mode, who stays in it.
 */
export const AVAILABLE_MODES: readonly Mode[] = ['SIGNED', 'AUTO_FULL'];

export function availableModes(exitsEnabled: boolean): readonly Mode[] {
  return exitsEnabled ? MODES : AVAILABLE_MODES;
}

export function ModeSelector({
  current,
  value,
  onChange,
  disabled = false,
  exitsEnabled = false,
}: {
  current: Mode;
  value: Mode;
  onChange: (mode: Mode) => void;
  disabled?: boolean;
  exitsEnabled?: boolean;
}) {
  const available = availableModes(exitsEnabled);
  return (
    // 261206-frontend-redesign U3 (BR3.8): the native radios (the specs and the Jest tests drive them) with the classes of
    // the theme, inside a fieldset with its visible legend.
    //
    // 261210-restyle-v2 U3 (W19 WebRealModo; BR2.4): each mode is an option card of the REAL around its native radio:
    // the label keeps only the name and "(atual)" (the specs find the radio by that label), the description stays
    // linked by aria-describedby, and the card of the checked radio takes the border and the surface of the accent.
    //
    // 261216-web-canvas-fidelity U4 (BR4.8; NFR3.4; D4-8): the classes of the option card of the canvas over the same
    // structure (the label only with the name, description by aria-describedby), the radio of 18 px, the legend 20 px 700
    // and "Em breve" in the card at 60% when the exits are off.
    <fieldset
      data-testid="real-mode-selector"
      disabled={disabled}
      className={realOptionGroupClasses}
    >
      <legend className="mb-3 p-0 text-xl leading-7 font-bold">{text.mode.title}</legend>
      {MODES.map((mode) => {
        const option = text.mode.options[mode] as { name: string; description: string };
        const soon = !available.includes(mode) && mode !== current;
        const id = `real-mode-${mode.toLowerCase()}`;
        return (
          <p key={mode} className={realOptionCardClasses} data-testid={`real-mode-card-${mode}`}>
            <input
              id={id}
              type="radio"
              name="real-mode"
              value={mode}
              checked={value === mode}
              disabled={soon}
              className={realOptionRadioClasses}
              aria-describedby={`${id}-description`}
              onChange={() => onChange(mode)}
              data-testid={`real-mode-option-${mode}`}
            />{' '}
            {/* 261213-canvas-fidelity U4 (BR4.2): " (atual)" in its own span of weight 400 in the muted color, inside
                the same label, so the accessible name stays "<name> (atual)". */}
            <label htmlFor={id} className="m-0 cursor-pointer font-bold">
              {option.name}
              {mode === current && (
                <span className="font-normal text-muted-foreground">{` ${text.mode.current}`}</span>
              )}
            </label>{' '}
            <span id={`${id}-description`} className="col-start-2 text-sm text-text-secondary">
              {soon ? text.mode.soon : option.description}
            </span>
          </p>
        );
      })}
    </fieldset>
  );
}
