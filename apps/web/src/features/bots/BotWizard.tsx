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
  sectionTitleClasses,
  subTitleClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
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
import { useDefaultFilter } from '@/features/bots/useDefaultFilter';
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

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; bot: BotDetail; template: StrategyTemplate };

/**
 * S4, the wizard in 4 steps (F1; US4.1 to US4.3; BR1.1 to BR1.7, BR6.4): each accepted step is saved on the server
 * and the draft reopens at the last saved step on another computer; "Voltar" sends nothing and keeps the data; step 1
 * without a token nor a rule cannot continue and says why; the limits default to the proportions of the balance until
 * edited; the start shows "Iniciando bot PAPER" and accepts no second click. Keyboard only, visible focus.
 */
export function BotWizard() {
  const params = useParams<{ botId: string }>();
  const botId = params.botId;
  const status = useRequireSession(`/bots/new/${botId}`);
  const api = useApi();
  const router = useRouter();
  const scanQuery = useSearchParams().toString();
  const { expire } = useSession();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [step, setStep] = useState(1);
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
      const scanned = scannerToken(new URLSearchParams(scanQuery));
      const tokens = bot.tokenSelection.tokens ?? [];
      // 261201-bot-delete-discovery U1 (BR1.1, BR1.3, BR4.4): a new draft starts in DISCOVERY; a token from the
      // scanner starts with chosen tokens. U3 (BR1.7): a REAL draft keeps the discovery too.
      const stored = kindOf(bot.tokenSelection);
      const kind = scanned ? 'TOKENS' : stored;
      setSelection({
        kind,
        tokens:
          scanned && !tokens.some((t) => t.mint === scanned.mint) ? [...tokens, scanned] : tokens,
        rules: kind === 'TOKENS' && stored !== 'TOKENS' ? [] : (bot.tokenSelection.rules ?? []),
      });
      if (scanned) {
        setNotice(text.fromScanner);
      }
      if (bot.virtualBalance) {
        setBalance(bot.virtualBalance);
      }
      if (bot.limits) {
        setLimits(toForm(bot.limits));
        setTouched(new Set(Object.keys(bot.limits)));
      }
      setStep(
        bot.state === 'VALIDATED'
          ? Math.max(bot.draftStep, 4)
          : Math.min(Math.max(bot.draftStep, 1), 3),
      );
      setLoad({ kind: 'ready', bot, template });
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, botId, expire, scanQuery]);

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchDraft();
    }
  }, [status, fetchDraft]);

  // 261206-frontend-redesign U2 (BR2.2): a change of step (forward or back) puts the focus on the h2 of the step; the
  // first step shown keeps the first focus on the h1 of the screen (BotsShell).
  const stepTitle = useRef<HTMLHeadingElement>(null);
  const shownStep = useRef<number | null>(null);
  const loaded = load.kind === 'ready';
  useEffect(() => {
    if (!loaded) {
      return;
    }
    if (shownStep.current !== null && shownStep.current !== step) {
      stepTitle.current?.focus();
    }
    shownStep.current = step;
  }, [loaded, step]);

  const realBot = load.kind === 'ready' && load.bot.market === 'REAL';
  const filter = useDefaultFilter(
    load.kind === 'ready' && step === 1 && selection.kind === 'DISCOVERY',
  );
  useEffect(() => {
    if (realBot && step === 2) {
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

  async function save(
    nextStep: number,
    body: Parameters<typeof api.saveBotDraft>[1],
    local: FieldErrors,
  ) {
    if (Object.keys(local).length > 0) {
      setErrors(local);
      return;
    }
    setBusy(true);
    setErrors({});
    setNotice(null);
    try {
      await api.saveBotDraft(botId, body);
      setStep(nextStep);
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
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
    } finally {
      setBusy(false);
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
              className={buttonVariants({ variant: 'outline' })}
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
  const steps = realBot
    ? text.steps.map((name, index) => (index === 1 ? realLimitsMessages.title : name))
    : text.steps;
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
      {/* 261210-restyle-v2 U2 (W6; BR2.2): the same list of steps as the pills of the base of WebBotNovo; the current
          step takes the accent surface and stays marked by aria-current, the text of today unchanged. */}
      <ol
        className="my-0 flex list-none flex-wrap gap-2 p-0 text-sm text-muted-foreground"
        aria-label={text.title}
      >
        {steps.map((name, index) => (
          <li
            key={name}
            aria-current={index + 1 === step ? 'step' : undefined}
            className="rounded-full border border-border px-3 py-1 aria-[current=step]:border-primary aria-[current=step]:bg-accent aria-[current=step]:font-semibold aria-[current=step]:text-accent-foreground"
          >
            {index + 2}. {name}
          </li>
        ))}
      </ol>
      {notice && (
        <p role="alert" className={noticeClasses('warning')} data-testid="wizard-notice">
          {notice}
        </p>
      )}
      {/* 261206-frontend-redesign U2 (W6; BR2.2): the step in a Card whose h2 is the progress in text of today; moving
          forward or back puts the focus on it. */}
      <CardSection aria-labelledby="wizard-step" className="max-w-3xl">
        <h2
          id="wizard-step"
          ref={stepTitle}
          tabIndex={-1}
          className={sectionTitleClasses}
          data-testid="wizard-step"
        >
          {text.stepIndicator(step, steps[step - 1] as string)}
        </h2>
        {step === 1 && (
          <section className={STEP_CLASSES} data-testid="wizard-step-1">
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
            <fieldset className={fieldsetClasses}>
              <legend className={legendClasses}>{text.selection}</legend>
              <SelectionStep
                selection={selection}
                errors={errors}
                filter={filter.load}
                onRetryFilter={filter.retry}
                onChange={setSelection}
                idPrefix="wizard"
              />
            </fieldset>
            {reason && (
              <p className={mutedText} data-testid="wizard-next-reason">
                {reason}
              </p>
            )}
            <button
              type="button"
              className={cn(buttonVariants(), 'justify-self-start')}
              disabled={busy || !ready}
              data-testid="wizard-next-1"
              onClick={() =>
                void save(
                  2,
                  { step: 1, parameters, tokenSelection: selection as BotTokenSelection },
                  {
                    ...validateParameters(template.parameters, parameters),
                    ...validateSelection(selection),
                  },
                )
              }
            >
              {busy ? text.saving : text.next}
            </button>
          </section>
        )}
        {step === 2 && realBot && (
          <RealBotLimitsStep
            load={accountLimits}
            busy={busy}
            onRetry={() => void fetchAccountLimits()}
            onBack={() => setStep(1)}
            onContinue={() => void save(3, { step: 2 }, {})}
          />
        )}
        {step === 2 && !realBot && (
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
                className={buttonVariants({ variant: 'outline' })}
                data-testid="wizard-back-2"
                onClick={() => setStep(1)}
              >
                {text.back}
              </button>
              <button
                type="button"
                className={buttonVariants()}
                disabled={busy}
                data-testid="wizard-next-2"
                onClick={() =>
                  void save(
                    3,
                    { step: 2, virtualBalance: balance, limits: fromForm(limits) },
                    { ...validateBalance(balance), ...prefixed(validateLimits(fromForm(limits))) },
                  )
                }
              >
                {busy ? text.saving : text.next}
              </button>
            </div>
          </section>
        )}
        {step === 3 && (
          <section className={STEP_CLASSES} data-testid="wizard-step-3">
            <h3 className={subTitleClasses}>{text.review}</h3>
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
                className={buttonVariants({ variant: 'outline' })}
                data-testid="wizard-back-3"
                onClick={() => setStep(2)}
              >
                {text.back}
              </button>
              <button
                type="button"
                className={buttonVariants()}
                disabled={busy || (asksAcceptance && !accepted)}
                aria-describedby={
                  asksAcceptance && !accepted ? acceptanceReasonId('wizard') : undefined
                }
                data-testid="wizard-next-3"
                onClick={() =>
                  void save(
                    4,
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
        {step === 4 && (
          <section className={STEP_CLASSES} data-testid="wizard-step-4">
            <p className="my-0 text-sm">{text.hypotheses}</p>
            <div className={actionsClasses}>
              <button
                type="button"
                className={buttonVariants({ variant: 'outline' })}
                data-testid="wizard-back-4"
                onClick={() => setStep(3)}
              >
                {text.back}
              </button>
              <button
                type="button"
                className={buttonVariants()}
                disabled={busy}
                data-testid="wizard-start"
                onClick={() => void start()}
              >
                {busy
                  ? realBot
                    ? text.startingReal
                    : text.starting
                  : realBot
                    ? text.startReal
                    : text.start}
              </button>
            </div>
          </section>
        )}
      </CardSection>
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
