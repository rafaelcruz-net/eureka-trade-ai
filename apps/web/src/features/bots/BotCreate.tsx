'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { useApi } from '@/lib/api/ApiProvider';
import { ApiError } from '@/lib/api/client';
import type {
  BotMarket,
  RealEligibility,
  SelectionKind,
  StrategyTemplate,
} from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import {
  fieldErrorText,
  fieldsetClasses,
  legendClasses,
  mutedText,
  noticeClasses,
} from '@/components/screen-classes';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { canvasInputClasses, canvasLabelClasses } from '@/components/ui/canvas/field';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { cn } from '@/lib/utils';
import { BotsShell } from '@/features/bots/BotsShell';
import { isUnauthenticated } from '@/features/bots/errors';
import { botMessages } from '@/features/bots/messages';
import { modeStepMessages } from '@/features/bots/mode-messages';
import { ModeStep, reasonText, type EligibilityLoad } from '@/features/bots/ModeStep';
import { RealConfirmDialog, type RealCreateOutcome } from '@/features/bots/RealConfirmDialog';
import { kindCardClasses, SelectionKindField } from '@/features/bots/SelectionKindField';
import { WizardStepList } from '@/features/bots/WizardStepList';

const text = botMessages.create_;

function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/**
 * 261213-canvas-fidelity U2 (C6; BR4.5, NFR15.4): the origin kept when the session is missing or expired - `/bots/new`
 * plus only `chain` and `mint` of the address, encoded by URLSearchParams, so "Criar bot PAPER com este token" comes back
 * to the same token after the entry (founder decision Q7: `/bots/new` is a guest route). The values stay untrusted data:
 * they are only passed on to the wizard, and the API validates the mint.
 */
export function botCreateOrigin(search: Pick<URLSearchParams, 'get'> | null): string {
  const kept = new URLSearchParams();
  for (const name of ['chain', 'mint'] as const) {
    const value = search?.get(name);
    if (value) {
      kept.set(name, value);
    }
  }
  const query = kept.toString();
  return query ? `/bots/new?${query}` : '/bots/new';
}

/**
 * F1 step 1 (BR1.1): the person chooses the template strategy and the name; the draft is created on the server and
 * the wizard opens on it. A token coming from the scanner travels in the address to step 1.
 *
 * <p>261121-paper-real-unico U1 (US1.1 to US1.3; BR1.1, BR1.5, BR1.7, BR2.3, BR2.7, BR2.8): step 1 of 5 is now "Modo e
 * nome". "Simulado" is chosen by default; the REAL eligibility is read once when the screen opens. A PAPER draft is
 * created at once; a REAL bot goes through the confirmation, and the eligibility is checked again by the server in
 * the command. A domain refusal (409) closes the dialog, reads the eligibility again, goes back to "Simulado" and says
 * why, with the focus on the message; name and strategy stay filled.
 */
export function BotCreate({ timeZone }: { timeZone?: string } = {}) {
  const zone = timeZone ?? browserTimeZone();
  const search = useSearchParams();
  const status = useRequireSession(botCreateOrigin(search));
  const api = useApi();
  const router = useRouter();
  const { expire } = useSession();
  const [templates, setTemplates] = useState<StrategyTemplate[]>([]);
  const [templateId, setTemplateId] = useState('MOMENTUM_VOLUME');
  const [name, setName] = useState('');
  const [market, setMarket] = useState<BotMarket>('PAPER');
  // 261213-canvas-fidelity U3 (BR2.5): "Escolher tokens" with a mint in the address, else "Descoberta automática"; kept
  // only in the state of the screen, so leaving or reloading without "Criar rascunho" creates nothing.
  const [kind, setKind] = useState<SelectionKind>(() =>
    search?.get('mint') ? 'TOKENS' : 'DISCOVERY',
  );
  const [eligibility, setEligibility] = useState<EligibilityLoad>({ kind: 'loading' });
  const [confirming, setConfirming] = useState(false);
  const [refusal, setRefusal] = useState<{ message: string; code: string } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const submitButton = useRef<HTMLButtonElement>(null);
  const refusalMessage = useRef<HTMLDivElement>(null);

  const readEligibility = useCallback(async (): Promise<RealEligibility | null> => {
    setEligibility({ kind: 'loading' });
    try {
      const read = await api.getRealEligibility();
      setEligibility({ kind: 'ready', eligibility: read });
      return read;
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return null;
      }
      const code =
        failure instanceof ApiError ? (failure.correlationId ?? failure.code) : 'NETWORK';
      setEligibility({ kind: 'error', code });
      return null;
    }
  }, [api, expire]);

  useEffect(() => {
    if (status !== 'authenticated') {
      return;
    }
    api
      .listStrategyTemplates()
      .then(setTemplates)
      .catch((failure: unknown) => (isUnauthenticated(failure) ? expire() : setError(text.error)));
    void readEligibility();
  }, [api, expire, status, readEligibility]);

  useEffect(() => {
    if (refusal) {
      refusalMessage.current?.focus();
    }
  }, [refusal]);

  // 261213-canvas-fidelity U3 (BR2.3): the first focus of step 1 is the radio "Simulado", never the h1. The effect of
  // this screen runs after the one of the frame (BotsShell, a child), so it takes the focus from the h1 on opening.
  useEffect(() => {
    document.getElementById('mode-PAPER')?.focus();
  }, []);

  function validName(): string | null {
    const trimmed = name.trim();
    if (trimmed.length === 0 || trimmed.length > 60) {
      setError(text.nameRequired);
      return null;
    }
    return trimmed;
  }

  /**
   * 261213-canvas-fidelity U3 (BR2.6, NFR15.1): the wizard opens with the kind chosen here in the address, next to the
   * `chain` and `mint` of today; nothing goes to the storage of the browser.
   */
  function openWizard(botId: string) {
    const query = new URLSearchParams(search?.toString() ?? '');
    query.set('kind', kind);
    router.push(`/bots/new/${botId}?${query.toString()}`);
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    const trimmed = validName();
    if (trimmed === null) {
      return;
    }
    setError(null);
    setRefusal(null);
    if (market === 'REAL') {
      setConfirming(true);
      return;
    }
    setSending(true);
    try {
      const created = await api.createBot({ templateId, name: trimmed, market: 'PAPER' });
      openWizard(created.botId);
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setError(text.error);
      setSending(false);
    }
  }

  async function createReal(idempotencyKey: string) {
    const created = await api.createBot(
      { templateId, name: name.trim(), market: 'REAL' },
      idempotencyKey,
    );
    setConfirming(false);
    openWizard(created.botId);
    return created;
  }

  async function refused(outcome: Extract<RealCreateOutcome, { kind: 'refused' }>) {
    setConfirming(false);
    setMarket('PAPER');
    const read = await readEligibility();
    const reason = read && !read.available ? reasonText(read, zone) : '';
    setRefusal({ message: `${modeStepMessages.refused} ${reason}`.trim(), code: outcome.code });
  }

  const templateName =
    templates.find((template) => template.templateId === templateId)?.name ?? templateId;

  return (
    // 261206-frontend-redesign U2 (W5; BR2.2, BR2.11): step 1 in a Card; the radios stay native and the errors stay next
    // to their field. 261213-canvas-fidelity U3 (BR2.1 to BR2.4; WebBotNovo): the list "Etapas" above the card, the h2
    // of the progress ("Etapa 1 de 5: Estratégia") only for screen readers, and the form in the order of the canvas.
    <BotsShell title={text.title} testId="bot-create">
      <WizardStepList
        steps={market === 'REAL' ? botMessages.wizard.realSteps : botMessages.wizard.paperSteps}
        current={1}
        label={botMessages.wizard.stepListLabel}
      />
      {/* 261216-web-canvas-fidelity U3 (BR3.11; Q2, D3-2; WebBotNovo): the card of the board, at most 880 px, 28 px of
          padding and 24 px between the parts: the mode, the strategy, "Como o bot escolhe os tokens", the name with its
          help, then "Voltar" and "Criar rascunho" at the end. */}
      <CanvasCard
        as="section"
        aria-labelledby="bot-create-step"
        className="max-w-form gap-6 md:p-7"
      >
        <h2 id="bot-create-step" tabIndex={-1} className="sr-only" data-testid="bot-create-step">
          {modeStepMessages.stepIndicator}
        </h2>
        <form onSubmit={submit} data-testid="bot-create-form" className="grid gap-6">
          <ModeStep
            value={market}
            onChange={(next) => {
              setMarket(next);
              setRefusal(null);
            }}
            eligibility={eligibility}
            onRetry={() => void readEligibility()}
            timeZone={zone}
          />
          {refusal && (
            <div
              ref={refusalMessage}
              tabIndex={-1}
              role="alert"
              className={noticeClasses('destructive')}
              data-testid="bot-create-refused"
            >
              <p>{refusal.message}</p>
              <p className={mutedText}>{modeStepMessages.supportCode(refusal.code)}</p>
            </div>
          )}
          <fieldset className={fieldsetClasses}>
            <legend className={legendClasses}>{text.strategy}</legend>
            {templates.map((template) => (
              // 261210-restyle-v2 U2 (W5; BR2.1): each strategy in an option card of WebBotNovo, the radio still native.
              // 261216-web-canvas-fidelity U3 (BR3.11; D3-2): the option card of the canvas.
              <div key={template.templateId} className={kindCardClasses}>
                <input
                  type="radio"
                  id={`bot-create-${template.templateId}`}
                  name="template"
                  value={template.templateId}
                  checked={templateId === template.templateId}
                  data-testid={`bot-create-${template.templateId}`}
                  className={cn(nativeControlClasses.radio, 'mt-1 accent-primary')}
                  onChange={() => setTemplateId(template.templateId)}
                />
                <label
                  htmlFor={`bot-create-${template.templateId}`}
                  className="cursor-pointer font-bold"
                >
                  {template.name}
                </label>
                <p>{template.description}</p>
              </div>
            ))}
          </fieldset>
          <SelectionKindField value={kind} onChange={setKind} idPrefix="bot-create" />
          <div className="grid min-w-0 gap-1.5">
            <label htmlFor="bot-create-name" className={canvasLabelClasses}>
              {text.name}
            </label>
            <input
              id="bot-create-name"
              value={name}
              maxLength={60}
              className={canvasInputClasses}
              aria-invalid={error === text.nameRequired ? true : undefined}
              aria-describedby={`bot-create-name-help${error ? ' bot-create-error' : ''}`}
              data-testid="bot-create-name"
              onChange={(event) => setName(event.target.value)}
            />
            <p id="bot-create-name-help" className="my-0 text-support text-muted-foreground">
              {text.nameHelp}
            </p>
            {error && (
              <p
                id="bot-create-error"
                role="alert"
                className={fieldErrorText}
                data-testid="bot-create-error"
              >
                {error}
              </p>
            )}
          </div>
          <div className="flex flex-wrap justify-end gap-3">
            <Link
              href="/bots"
              data-testid="bot-create-back"
              className={canvasButtonVariants({ variant: 'secondary' })}
            >
              {botMessages.wizard.back}
            </Link>
            <button
              ref={submitButton}
              type="submit"
              disabled={sending}
              data-testid="bot-create-submit"
              className={canvasButtonVariants({ variant: 'primary' })}
            >
              {sending
                ? text.creating
                : market === 'REAL'
                  ? modeStepMessages.continueReal
                  : modeStepMessages.createPaper}
            </button>
          </div>
        </form>
      </CanvasCard>
      {confirming && (
        <RealConfirmDialog
          draft={{ name: name.trim(), templateName }}
          onConfirm={createReal}
          onRefused={(outcome) => void refused(outcome)}
          onClose={() => setConfirming(false)}
          returnFocusTo={submitButton.current}
        />
      )}
    </BotsShell>
  );
}
