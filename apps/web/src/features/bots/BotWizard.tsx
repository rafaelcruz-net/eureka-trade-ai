'use client';

import { useParams, useRouter, useSearchParams } from 'next/navigation';
import { useCallback, useEffect, useRef, useState } from 'react';
import {
  actionsClasses,
  definitionListClasses,
  fieldClasses,
  fieldErrorText,
  fieldsetClasses,
  legendClasses,
  mutedText,
  noticeClasses,
  subTitleClasses,
} from '@/components/screen-classes';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Skeleton } from '@/components/ui/skeleton';
import { cn } from '@/lib/utils';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  BotDetail,
  BotTokenSelection,
  StrategyParameter,
  StrategyTemplate,
} from '@/lib/api/guest-api';
import { formatDecimal } from '@/lib/format/format';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { BotsShell } from '@/features/bots/BotsShell';
import { Term } from '@/features/bots/Dialog';
import { commandErrorText, fieldErrorsOf, isUnauthenticated } from '@/features/bots/errors';
import { fromForm, LimitFields, toForm, type LimitsForm } from '@/features/bots/LimitFields';
import { botMessages } from '@/features/bots/messages';
import { modeStepMessages, realLimitsMessages } from '@/features/bots/mode-messages';
import { RealBotLimitsStep, type LimitsLoad } from '@/features/bots/RealBotLimitsStep';
import { SimulatedBadge } from '@/components/SimulatedBadge';
import { RealBadge } from '@/features/real/components/RealBadge';
import { ApiError } from '@/lib/api/client';
import {
  defaultLimits,
  validateBalance,
  validateLimits,
  validateParameters,
  validateSelection,
  type FieldErrors,
} from '@/features/bots/validation';
import {
  blockedReason,
  kindOf,
  NEW_SELECTION,
  SelectionStep,
  selectionReady,
  type KindedSelection,
} from '@/features/bots/SelectionStep';
import { parseSelectionKind } from '@/features/bots/selection-kind';
import { useDefaultFilter } from '@/features/bots/useDefaultFilter';
import { WizardStepList } from '@/features/bots/WizardStepList';
import {
  acceptanceReasonId,
  isAcceptanceRequired,
  RealDiscoveryAcceptance,
  realDiscoveryAsked,
} from '@/features/bots/RealDiscoveryAcceptance';

const text = botMessages.wizard;
/** 261206-frontend-redesign U2 (W6): the content of one step inside its Card. */
const STEP_CLASSES = 'grid min-w-0 gap-4';
const GLOSSARY: Record<string, string> = {
  takeProfitPct: botMessages.glossary.takeProfit,
  stopLossPct: botMessages.glossary.stopLoss,
};
/** The address parameters the wizard reads once, on its first load, and takes out after step 1 is saved (BR2.6). */
const ENTRY_PARAMETERS = ['kind', 'chain', 'mint'] as const;

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; bot: BotDetail; template: StrategyTemplate };

/**
 * The screen number (2 to 5; step 1 is the creation) a draft reopens at (BR2.11, BR3.1): a VALIDATED bot at the last
 * step, any other one at min(max(draftStep, 1), 3) + 1.
 */
export function reopenStep(bot: Pick<BotDetail, 'state' | 'draftStep'>): number {
  return bot.state === 'VALIDATED' ? 5 : Math.min(Math.max(bot.draftStep, 1), 3) + 1;
}

/** The first field of a step, or the element that step marks with data-step-focus (the h3 of the review). */
function focusFirstField(root: HTMLElement | null) {
  if (!root) {
    return;
  }
  const target =
    root.querySelector<HTMLElement>('[data-step-focus]') ??
    root.querySelector<HTMLElement>('input:checked:not([disabled])') ??
    root.querySelector<HTMLElement>(
      'input:not([disabled]), select:not([disabled]), textarea:not([disabled]), button:not([disabled]), a[href]',
    );
  target?.focus();
}

/**
 * S4, the wizard (F1; US4.1 to US4.3; BR1.1 to BR1.7, BR6.4): each accepted step is saved on the server and the draft
 * reopens at the last saved step on another computer; "Voltar" sends nothing and keeps the data; the selection without
 * a token nor a rule cannot continue and says why; the limits default to the proportions of the balance until edited;
 * the start shows "Iniciando bot PAPER" and accepts no second click. Keyboard only, visible focus.
 *
 * 261213-canvas-fidelity U3 (BR2.1 to BR2.11, BR3.1; WebBotNovo): the list "Etapas" and the h2 of the progress only
 * for screen readers. A PAPER bot goes through "Seleção de tokens" (saves server step 1), "Saldo virtual" (checked on
 * the screen, never saved alone), "Limites" (saves server steps 2 and then 3) and "Revisão" (with the start). A REAL
 * bot keeps the pages of before: "Seleção de tokens", "Limites REAL da conta", "Revisão" with the acceptance and
 * "Início". `kind`, `chain` and `mint` of the address are read once per bot and taken out after step 1 is saved, so
 * the address change never reads the draft again.
 */
export function BotWizard() {
  const params = useParams<{ botId: string }>();
  const botId = params.botId;
  const status = useRequireSession(`/bots/new/${botId}`);
  const api = useApi();
  const router = useRouter();
  const search = useSearchParams();
  const { expire } = useSession();
  // BR2.6, NFR13.3: the entry query of THIS bot, kept apart from the live address.
  const entryQuery = useRef<{ botId: string; query: URLSearchParams } | null>(null);
  if (entryQuery.current === null || entryQuery.current.botId !== botId) {
    entryQuery.current = { botId, query: new URLSearchParams(search?.toString() ?? '') };
  }
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [step, setStep] = useState(2);
  const [parameters, setParameters] = useState<Record<string, string>>({});
  const [selection, setSelection] = useState<KindedSelection>(NEW_SELECTION);
  const [balance, setBalance] = useState('1000.000000');
  const [limits, setLimits] = useState<LimitsForm>(toForm(defaultLimits('1000.000000')));
  const [touched, setTouched] = useState<Set<string>>(new Set());
  const [errors, setErrors] = useState<FieldErrors>({});
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [accountLimits, setAccountLimits] = useState<LimitsLoad>({ kind: 'loading' });
  // 261201-bot-delete-discovery U3 (BR3.1, BR3.3): the acceptance of a REAL bot in discovery, never checked when the
  // confirmation opens; going back, or changing the kind of the selection, unchecks it.
  const [accepted, setAccepted] = useState(false);
  useEffect(() => {
    setAccepted(false);
  }, [step, selection.kind]);

  /** 261121-paper-real-unico U1 (BR1.8, BR3.4): the REAL limits of the account, read when the step opens. */
  const fetchAccountLimits = useCallback(async () => {
    setAccountLimits({ kind: 'loading' });
    try {
      setAccountLimits({ kind: 'ready', limits: await api.getRealAccountLimits() });
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setAccountLimits({
        kind: 'error',
        code: failure instanceof ApiError ? (failure.correlationId ?? failure.code) : 'NETWORK',
      });
    }
  }, [api, expire]);

  const fetchDraft = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      const [bot, templates] = await Promise.all([api.getBot(botId), api.listStrategyTemplates()]);
      const template = templates.find((candidate) => candidate.templateId === bot.templateId);
      if (!template) {
        setLoad({ kind: 'error' });
        return;
      }
      setParameters({ ...bot.parameters });
      const query = entryQuery.current?.query ?? new URLSearchParams();
      const scanned = scannerToken(query);
      const tokens = bot.tokenSelection.tokens ?? [];
      const rules = bot.tokenSelection.rules ?? [];
      // 261201-bot-delete-discovery U1 (BR1.1, BR1.3, BR4.4): a new draft starts in DISCOVERY; a token from the
      // scanner starts with chosen tokens. U3 (BR1.7): a REAL draft keeps the discovery too.
      // 261213-canvas-fidelity U3 (BR2.6): the kind chosen in step 1 counts only while the stored selection is empty;
      // out of the closed list it is ignored and the rule of before applies.
      const stored = kindOf(bot.tokenSelection);
      const requested = parseSelectionKind(query.get('kind'));
      const storedEmpty = tokens.length === 0 && rules.length === 0;
      const kind = storedEmpty && requested !== null ? requested : scanned ? 'TOKENS' : stored;
      const addsScanned =
        kind === 'TOKENS' && scanned !== null && !tokens.some((t) => t.mint === scanned.mint);
      setSelection({
        kind,
        tokens: addsScanned && scanned ? [...tokens, scanned] : tokens,
        rules: kind === 'TOKENS' && stored !== 'TOKENS' ? [] : rules,
      });
      if (addsScanned) {
        setNotice(text.fromScanner);
      }
      if (bot.virtualBalance) {
        setBalance(bot.virtualBalance);
      }
      if (bot.limits) {
        setLimits(toForm(bot.limits));
        setTouched(new Set(Object.keys(bot.limits)));
      }
      setStep(reopenStep(bot));
      setLoad({ kind: 'ready', bot, template });
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, botId, expire]);

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchDraft();
    }
  }, [status, fetchDraft]);

  // 261213-canvas-fidelity U3 (BR2.3, NFR10.5): a change of step (forward or back) puts the focus on the first field
  // of the new step (on the review, its h3); the first step shown keeps the first focus on the h1 (BotsShell).
  const stepBody = useRef<HTMLDivElement>(null);
  const shownStep = useRef<number | null>(null);
  const loaded = load.kind === 'ready';
  useEffect(() => {
    if (!loaded) {
      return;
    }
    if (shownStep.current !== null && shownStep.current !== step) {
      focusFirstField(stepBody.current);
    }
    shownStep.current = step;
  }, [loaded, step]);

  const realBot = load.kind === 'ready' && load.bot.market === 'REAL';
  const filter = useDefaultFilter(
    load.kind === 'ready' && step === 2 && selection.kind === 'DISCOVERY',
  );
  useEffect(() => {
    if (realBot && step === 3) {
      void fetchAccountLimits();
    }
  }, [realBot, step, fetchAccountLimits]);

  function changeBalance(value: string) {
    setBalance(value);
    if (Object.keys(validateBalance(value)).length === 0) {
      const proportional = toForm(defaultLimits(value));
      setLimits((current) => {
        const next = { ...current };
        for (const field of Object.keys(proportional) as (keyof LimitsForm)[]) {
          if (!touched.has(field)) {
            next[field] = proportional[field];
          }
        }
        return next;
      });
    }
  }

  /** Saves one step of the server; true when it was saved, false with the errors on the screen. */
  async function persist(body: Parameters<typeof api.saveBotDraft>[1]): Promise<boolean> {
    setBusy(true);
    setErrors({});
    setNotice(null);
    try {
      await api.saveBotDraft(botId, body);
      return true;
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return false;
      }
      const fields = fieldErrorsOf(failure);
      setErrors(fields);
      if (isAcceptanceRequired(failure)) {
        // U3 (BR3.1, BR3.2): the API asks the acceptance again; the box is unchecked and the reason written.
        setAccepted(false);
        setNotice(botMessages.discovery.realAcceptRefused);
      } else if (Object.keys(fields).length === 0) {
        setNotice(text.saveError);
      }
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function save(
    nextStep: number,
    body: Parameters<typeof api.saveBotDraft>[1],
    local: FieldErrors,
  ): Promise<boolean> {
    if (Object.keys(local).length > 0) {
      setErrors(local);
      return false;
    }
    if (await persist(body)) {
      setStep(nextStep);
      return true;
    }
    return false;
  }

  /**
   * BR2.6: server step 1; once saved, `kind`, `chain` and `mint` leave the address (no new history entry, no new read),
   * so a reload opens the stored kind.
   */
  async function saveSelection(template: StrategyTemplate) {
    const saved = await save(
      3,
      { step: 1, parameters, tokenSelection: selection as BotTokenSelection },
      { ...validateParameters(template.parameters, parameters), ...validateSelection(selection) },
    );
    const entry = entryQuery.current?.query;
    if (saved && entry && ENTRY_PARAMETERS.some((name) => entry.has(name))) {
      router.replace(`/bots/new/${botId}`, { scroll: false });
    }
  }

  /** BR2.8: the balance is checked on the screen only; nothing is saved. */
  function checkBalance() {
    const local = validateBalance(balance);
    if (Object.keys(local).length > 0) {
      setErrors(local);
      return;
    }
    setErrors({});
    setStep(4);
  }

  /**
   * BR2.9: server step 2 (balance and limits) and, only when it worked, server step 3 (VALIDATED); a failure of step 3
   * keeps step 4 open with the message of today, and the same button repeats both.
   */
  async function saveLimitsAndValidate() {
    const local = { ...validateBalance(balance), ...prefixed(validateLimits(fromForm(limits))) };
    if (Object.keys(local).length > 0) {
      setErrors(local);
      if (local.virtualBalance) {
        setStep(3);
      }
      return;
    }
    if (!(await persist({ step: 2, virtualBalance: balance, limits: fromForm(limits) }))) {
      return;
    }
    if (await persist({ step: 3 })) {
      setStep(5);
    }
  }

  async function start() {
    setBusy(true);
    setNotice(null);
    try {
      await api.runBotCommand(botId, 'start');
      router.push(`/bots/${botId}`);
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      const sentence = commandErrorText(failure);
      setNotice(
        sentence === botMessages.detail.commandError ? text.startError : startText(sentence),
      );
      setBusy(false);
    }
  }

  if (load.kind !== 'ready') {
    return (
      <BotsShell title={text.title} testId="wizard">
        {load.kind === 'loading' ? (
          <div className="grid max-w-3xl gap-2">
            <p role="status" className="my-0 text-sm" data-testid="wizard-loading">
              {text.loading}
            </p>
            <Skeleton className="h-40 w-full" />
          </div>
        ) : (
          <div role="alert" className={noticeClasses('destructive')} data-testid="wizard-error">
            <p>{text.loadError}</p>
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary' })}
              data-testid="wizard-retry"
              onClick={() => void fetchDraft()}
            >
              {botMessages.retry}
            </button>
          </div>
        )}
      </BotsShell>
    );
  }

  const { template } = load;
  const ready = selectionReady(selection, filter.load);
  const reason = blockedReason(selection, filter.load);
  const asksAcceptance = realDiscoveryAsked(load.bot.market, selection.kind);
  const steps = realBot ? text.realSteps : text.paperSteps;
  const startButton = (
    <button
      type="button"
      className={canvasButtonVariants({ variant: 'primary' })}
      disabled={busy}
      data-testid="wizard-start"
      data-step-focus={realBot ? true : undefined}
      onClick={() => void start()}
    >
      {busy ? (realBot ? text.startingReal : text.starting) : realBot ? text.startReal : text.start}
    </button>
  );
  const review = (
    <>
      <h3 className={subTitleClasses} tabIndex={-1} data-step-focus>
        {text.review}
      </h3>
      <dl className={definitionListClasses}>
        <dt>{botMessages.create_.strategy}</dt>
        <dd>{template.name}</dd>
        {template.parameters.map((spec) => (
          <ReviewLine
            key={spec.key}
            label={`${spec.label} (${spec.unit})`}
            value={parameters[spec.key] ?? ''}
          />
        ))}
        {realBot ? (
          <ReviewLine label={realLimitsMessages.title} value={realLimitsMessages.intro} />
        ) : (
          <>
            <ReviewLine label={`${text.balance} (USDC)`} value={balance} />
            {(Object.keys(limits) as (keyof LimitsForm)[]).map((field) => (
              <ReviewLine
                key={field}
                label={`${(botMessages.limitFields[field] as { label: string }).label}`}
                value={limits[field]}
              />
            ))}
          </>
        )}
      </dl>
      <p className="my-0 text-sm" data-testid="wizard-hypotheses">
        {text.hypotheses}
      </p>
    </>
  );
  return (
    <BotsShell
      title={text.title}
      testId="wizard"
      tag={
        realBot ? (
          <RealBadge testId="wizard-mode-badge" />
        ) : (
          <SimulatedBadge testId="wizard-mode-badge" />
        )
      }
    >
      <p className={mutedText} data-testid="wizard-mode">
        {modeStepMessages.modeLine(realBot ? 'REAL' : 'SIMULADO')}
      </p>
      <WizardStepList steps={steps} current={step} label={text.stepListLabel} />
      {notice && (
        <p role="alert" className={noticeClasses('warning')} data-testid="wizard-notice">
          {notice}
        </p>
      )}
      {/* 261213-canvas-fidelity U3 (BR2.2): the step in a Card whose h2 is the progress, only for screen readers. */}
      {/* 261216-web-canvas-fidelity U3 (BR3.11; Q2, D3-2; WebBotNovo): the steps 2 to 5 in the card of the board, at most
          880 px, with the buttons of the canvas; the fields and the rules of each step do not change. */}
      <CanvasCard as="section" aria-labelledby="wizard-step" className="max-w-form gap-6 md:p-7">
        <h2 id="wizard-step" tabIndex={-1} className="sr-only" data-testid="wizard-step">
          {text.stepIndicator(step, steps[step - 1] as string)}
        </h2>
        <div ref={stepBody} className="contents">
          {step === 2 && (
            <section className={STEP_CLASSES} data-testid="wizard-step-1">
              <SelectionStep
                selection={selection}
                errors={errors}
                filter={filter.load}
                onRetryFilter={filter.retry}
                onChange={setSelection}
                idPrefix="wizard"
              />
              <h3 className={subTitleClasses}>{template.name}</h3>
              <p className={mutedText}>{template.description}</p>
              <fieldset className={fieldsetClasses}>
                <legend className={legendClasses}>{text.parameters}</legend>
                {template.parameters.map((spec) => (
                  <ParameterField
                    key={spec.key}
                    spec={spec}
                    value={parameters[spec.key] ?? ''}
                    error={errors[`parameters.${spec.key}`]}
                    onChange={(value) => setParameters({ ...parameters, [spec.key]: value })}
                  />
                ))}
              </fieldset>
              {reason && (
                <p className={mutedText} data-testid="wizard-next-reason">
                  {reason}
                </p>
              )}
              {/* BR2.7: no "Voltar" here; going back to step 1 would create another draft. */}
              <button
                type="button"
                className={cn(canvasButtonVariants({ variant: 'primary' }), 'justify-self-start')}
                disabled={busy || !ready}
                data-testid="wizard-next-1"
                onClick={() => void saveSelection(template)}
              >
                {busy ? text.saving : text.next}
              </button>
            </section>
          )}
          {step === 3 && realBot && (
            <RealBotLimitsStep
              load={accountLimits}
              busy={busy}
              onRetry={() => void fetchAccountLimits()}
              onBack={() => setStep(2)}
              onContinue={() => void save(4, { step: 2 }, {})}
            />
          )}
          {step === 3 && !realBot && (
            <section className={STEP_CLASSES} data-testid="wizard-step-2">
              <div className={cn(fieldClasses, 'max-w-md')}>
                <Label htmlFor="wizard-balance">{text.balance} (USDC)</Label>
                <Input
                  id="wizard-balance"
                  inputMode="decimal"
                  value={balance}
                  aria-invalid={errors.virtualBalance ? true : undefined}
                  aria-describedby={`wizard-balance-help${errors.virtualBalance ? ' wizard-balance-error' : ''}`}
                  data-testid="wizard-balance"
                  onChange={(event) => changeBalance(event.target.value)}
                />
                <p id="wizard-balance-help" className={mutedText}>
                  {text.balanceHelp('10.000')}
                </p>
                {errors.virtualBalance && (
                  <p
                    id="wizard-balance-error"
                    className={fieldErrorText}
                    data-testid="wizard-balance-error"
                  >
                    {errors.virtualBalance}
                  </p>
                )}
              </div>
              <div className={actionsClasses}>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'secondary' })}
                  data-testid="wizard-back-2"
                  onClick={() => setStep(2)}
                >
                  {text.back}
                </button>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'primary' })}
                  disabled={busy}
                  data-testid="wizard-next-2"
                  onClick={checkBalance}
                >
                  {text.next}
                </button>
              </div>
            </section>
          )}
          {step === 4 && !realBot && (
            <section className={STEP_CLASSES} data-testid="wizard-step-limits">
              <LimitFields
                form={limits}
                defaults={
                  Object.keys(validateBalance(balance)).length === 0
                    ? toForm(defaultLimits(balance))
                    : undefined
                }
                errors={errors}
                prefix="limits."
                testId="wizard-limits"
                onChange={(field, value) => {
                  setLimits({ ...limits, [field]: value });
                  setTouched(new Set(touched).add(field));
                }}
              />
              <div className={actionsClasses}>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'secondary' })}
                  data-testid="wizard-back-limits"
                  onClick={() => setStep(3)}
                >
                  {text.back}
                </button>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'primary' })}
                  disabled={busy}
                  data-testid="wizard-next-3"
                  onClick={() => void saveLimitsAndValidate()}
                >
                  {busy ? text.saving : text.next}
                </button>
              </div>
            </section>
          )}
          {step === 5 && !realBot && (
            <section className={STEP_CLASSES} data-testid="wizard-step-3">
              {review}
              <div className={actionsClasses}>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'secondary' })}
                  data-testid="wizard-back-3"
                  onClick={() => setStep(4)}
                >
                  {text.back}
                </button>
                {startButton}
              </div>
            </section>
          )}
          {step === 4 && realBot && (
            <section className={STEP_CLASSES} data-testid="wizard-step-3">
              {review}
              {asksAcceptance && (
                <RealDiscoveryAcceptance
                  idPrefix="wizard"
                  accepted={accepted}
                  onChange={setAccepted}
                />
              )}
              <div className={actionsClasses}>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'secondary' })}
                  data-testid="wizard-back-3"
                  onClick={() => setStep(3)}
                >
                  {text.back}
                </button>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'primary' })}
                  disabled={busy || (asksAcceptance && !accepted)}
                  aria-describedby={
                    asksAcceptance && !accepted ? acceptanceReasonId('wizard') : undefined
                  }
                  data-testid="wizard-next-3"
                  onClick={() =>
                    void save(
                      5,
                      asksAcceptance ? { step: 3, realDiscoveryAccepted: true } : { step: 3 },
                      {},
                    )
                  }
                >
                  {busy ? text.saving : text.next}
                </button>
              </div>
            </section>
          )}
          {step === 5 && realBot && (
            <section className={STEP_CLASSES} data-testid="wizard-step-4">
              <p className="my-0 text-sm">{text.hypotheses}</p>
              <div className={actionsClasses}>
                <button
                  type="button"
                  className={canvasButtonVariants({ variant: 'secondary' })}
                  data-testid="wizard-back-4"
                  onClick={() => setStep(4)}
                >
                  {text.back}
                </button>
                {startButton}
              </div>
            </section>
          )}
        </div>
      </CanvasCard>
    </BotsShell>
  );
}

function startText(sentence: string): string {
  if (sentence === botMessages.detail.resumeLimit) {
    return text.startLimit;
  }
  if (sentence === botMessages.detail.resumeSystem) {
    return text.startSystem;
  }
  return sentence;
}

function prefixed(errors: FieldErrors): FieldErrors {
  const result: FieldErrors = {};
  for (const [field, message] of Object.entries(errors)) {
    result[`limits.${field}`] = message;
  }
  return result;
}

function scannerToken(search: URLSearchParams): { chain: string; mint: string } | null {
  const mint = search.get('mint');
  return mint ? { chain: search.get('chain') ?? 'solana', mint } : null;
}

function ReviewLine({ label, value }: { label: string; value: string }) {
  return (
    <>
      <dt>{label}</dt>
      <dd>{/^-?\d+(\.\d+)?$/.test(value) ? formatDecimal(value) : value}</dd>
    </>
  );
}

/** A parameter with its label, unit, default, range and step; the error in text next to it (AC4.1.2). */
function ParameterField({
  spec,
  value,
  error,
  onChange,
}: {
  spec: StrategyParameter;
  value: string;
  error?: string;
  onChange: (value: string) => void;
}) {
  const id = `wizard-param-${spec.key}`;
  return (
    <div className={cn(fieldClasses, 'max-w-md')}>
      <label htmlFor={id} className="text-sm font-medium">
        {GLOSSARY[spec.key] ? (
          <Term
            label={spec.label}
            explanation={GLOSSARY[spec.key] as string}
            testId={`${id}-term`}
          />
        ) : (
          spec.label
        )}{' '}
        ({spec.unit})
      </label>
      <Input
        id={id}
        inputMode="decimal"
        value={value}
        aria-invalid={error ? true : undefined}
        aria-describedby={`${id}-help${error ? ` ${id}-error` : ''}`}
        data-testid={id}
        onChange={(event) => onChange(event.target.value)}
      />
      <p id={`${id}-help`} className={mutedText}>
        {text.range(spec.min, spec.max, spec.step, spec.unit)}. {text.defaultValue(spec.default)}
      </p>
      {error && (
        <p id={`${id}-error`} className={fieldErrorText} data-testid={`${id}-error`}>
          {error}
        </p>
      )}
    </div>
  );
}
