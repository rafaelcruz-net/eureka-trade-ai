'use client';

import { useMemo, useRef, useState } from 'react';
import Link from 'next/link';
import type { GuestApi } from '@/lib/api/guest-api';
import { encodeBase58 } from '@/lib/base58';
import { abbreviateMint, formatInstant } from '@/lib/format/format';
import { cn } from '@/lib/utils';
import { CardSection } from '@/components/ui/card';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { actionsClasses, noticeClasses } from '@/components/screen-classes';
import {
  realInsetClasses,
  realInsetLabelClasses,
  realInsetValueClasses,
  realNoteClasses,
  realPanelClasses,
} from '@/features/real/components/real-classes';
import type { WalletPort } from '@/features/auth/wallets';
import { realCall, realReads, toBotWallet, toRealError, type BotWallet } from '@/features/real/api';
import { useLoad } from '@/features/real/hooks/useLoad';
import { useMoneyAction } from '@/features/real/hooks/useMoneyAction';
import { formatSolAmount, MAX_CAP_LAMPORTS, parseSol } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { MoneyConfirmDialog } from '@/features/real/components/MoneyConfirmDialog';
import { PauseBanner } from '@/features/real/components/PauseBanner';
import { RealArea } from '@/features/real/components/RealArea';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { RealPnlCard } from '@/features/real/components/RealPnlCard';
import { ConditionalDialog } from '@/features/real/components/ConditionalDialog';
import { ReleaseStatus } from '@/features/real/components/ReleaseStatus';
import { SolAmountInput } from '@/features/real/components/SolAmountInput';
import { firstWallet } from '@/features/real/components/SigningBanner';

const copy = text.overview;

/**
 * 261113-trading-real-bot U6, R2 `/real` (US2.1, US2.2, US4.2, US8.2; BR5, BR7.2, BR8.2, BR8.3; S8 to S11, S30 to S32,
 * S36): the balance in its parts, the pause with its reason, the release when it is not in force, the mode, the cap
 * and the P&L REAL in its own card. Each part has its own state: an error of the P&L never takes the balance down.
 */
export function OverviewScreen({
  pickWallet = firstWallet,
  timeZone,
  newKey,
}: {
  pickWallet?: () => Promise<WalletPort | null>;
  timeZone?: string;
  newKey?: () => string;
}) {
  return (
    <RealArea origin="/real" title={copy.title} titleId="real-overview-title">
      {({ wallet, release, api, reads, setWallet }) => (
        <>
          <PauseBanner reason={wallet.pausedReason} />
          {release && release.release.state !== 'ACTIVE' && (
            <ReleaseStatus release={release.release} timeZone={timeZone} />
          )}
          <BalanceGrid wallet={wallet} timeZone={timeZone} />
          {/* 261210-restyle-v2 U3 (W15; BR2.1): the cards of the mode and of the cap side by side when they fit, one
              below the other at 360 px. */}
          <div className="grid grid-cols-[repeat(auto-fit,minmax(min(100%,20rem),1fr))] items-start gap-5">
            <ModeCard mode={wallet.mode} />
            <CapSection
              wallet={wallet}
              api={api}
              pickWallet={pickWallet}
              newKey={newKey}
              onSaved={setWallet}
            />
          </div>
          <PnlPart
            reads={reads}
            api={api}
            mode={wallet.mode}
            exitsEnabled={release?.exitsEnabled === true}
            pickWallet={pickWallet}
            timeZone={timeZone}
            newKey={newKey}
          />
        </>
      )}
    </RealArea>
  );
}

/**
 * 261210-restyle-v2 U3 (W15 WebReal; BR2.1, BR3.1): the balance card. The total the server sends ("Saldo total", never
 * a sum made here), the shortcuts "Depósito e saque" and "Ordens" (the links and test ids of today, now drawn as the
 * pills of the canvas), and the four parts of the balance, as many per row as fit and one per row at 360 px. Every
 * value comes only from money.ts.
 *
 * 261213-canvas-fidelity U4 (BR1.2, BR1.3; deviation no. 34): the section "Saldo" of WebReal: the total in 44 px, 700,
 * in the font of the text with digits of the same width (no longer JetBrains Mono); the four parts on the muted blocks
 * of 14 px with a base of 180 px and the value in JetBrains Mono of 15 px; the time of the balance below, in 13 px.
 *
 * 261216-web-canvas-fidelity U4 (BR4.4, BR4.5; D4-1, D4-2): the large card of the canvas (28 px, gap 20), "Depósito e
 * saque" the primary pill and "Ordens" the secondary pill of the canvas; the labels of the blocks in 12 px and the
 * values in JetBrains Mono with the weight of the text, never broken in the middle; the 9 decimals and the time of the
 * balance stay.
 */
function BalanceGrid({ wallet, timeZone }: { wallet: BotWallet; timeZone?: string }) {
  const balance = wallet.balance;
  const cells: Array<[string, string, bigint | undefined]> = [
    ['free', copy.free, balance?.free],
    ['reserved', copy.reserved, balance?.reserved],
    ['fee-reserve', copy.feeReserve, balance?.feeReserve],
    ['above-cap', copy.aboveCap, balance?.aboveCap],
  ];
  return (
    <CardSection
      aria-label={copy.section}
      className={cn(realPanelClasses, 'gap-5')}
      data-testid="real-overview-balance"
    >
      <div className="flex flex-wrap items-end gap-4">
        <p className="my-0 grid min-w-0 gap-1">
          <span className="text-sm text-muted-foreground">{copy.total}</span>
          <span
            className="text-[2rem] leading-tight font-bold tracking-[-0.03em] tabular-nums md:text-[2.75rem]"
            data-testid="real-overview-total"
          >
            {balance ? formatSolAmount(balance.total) : text.noData}
          </span>
        </p>
        <p className={cn(actionsClasses, 'my-0 gap-2.5 md:ml-auto')}>
          <Link
            href="/real/deposito-saque"
            className={canvasButtonVariants({ variant: 'primary' })}
            data-testid="real-overview-deposit-link"
          >
            {copy.deposit}
          </Link>{' '}
          <Link
            href="/real/ordens"
            className={canvasButtonVariants({ variant: 'secondary' })}
            data-testid="real-overview-orders-link"
          >
            {copy.orders}
          </Link>
        </p>
      </div>
      <dl className="my-0 grid grid-cols-[repeat(auto-fit,minmax(min(100%,11.25rem),1fr))] gap-3">
        {cells.map(([id, label, value]) => (
          <div key={id} className={realInsetClasses}>
            <dt className={realInsetLabelClasses}>{label}</dt>
            <dd className={realInsetValueClasses} data-testid={`real-overview-${id}`}>
              {value === undefined ? text.noData : formatSolAmount(value)}
            </dd>
          </div>
        ))}
      </dl>
      {balance?.asOf && (
        <p className={realNoteClasses} data-testid="real-overview-as-of">
          {copy.lastReconciliation(formatInstant(balance.asOf, timeZone))}
        </p>
      )}
    </CardSection>
  );
}

/**
 * 261210-restyle-v2 U3 (W15 WebReal; BR2.1): the card of the mode: the name of the mode (the text the specs read), the
 * description of the mode from the catalog, and "Trocar modo" (the link of today) as an outline pill.
 *
 * 261213-canvas-fidelity U4 (BR1.4): the h2 "Modo" (17 px, 700) names the section; the name of the mode in 22 px, 700.
 *
 * 261216-web-canvas-fidelity U4 (BR4.4, BR4.5): the compact card of the canvas (24 px, gap 12), the description in the
 * support color and "Trocar modo" the secondary pill of 40 px.
 */
function ModeCard({ mode }: { mode: BotWallet['mode'] }) {
  const option = text.mode.options[mode];
  return (
    <CanvasCard
      as="section"
      data-slot="card"
      aria-labelledby="real-overview-mode-title"
      className="gap-3"
    >
      <h2 id="real-overview-mode-title" className={canvasCardTitleClasses}>
        {copy.mode}
      </h2>
      <p className="my-0 text-[1.375rem] leading-7 font-bold" data-testid="real-overview-mode">
        {option?.name ?? mode}
      </p>
      {option && <p className="my-0 text-sm text-text-secondary">{option.description}</p>}
      <Link
        href="/real/modo"
        className={cn(canvasButtonVariants({ variant: 'secondary', size: 'sm' }), 'self-start')}
        data-testid="real-overview-mode-link"
      >
        {copy.changeMode}
      </Link>
    </CanvasCard>
  );
}

/**
 * 261113-trading-real-bot U7 (BR8.1, BR8.2): each position gets "Definir stop e alvo"; it opens the dialog in the mode
 * "Automática nas saídas" with the exits on, and otherwise stays disabled saying why ("Em breve" or the mode).
 */
function PnlPart({
  reads,
  api,
  mode,
  exitsEnabled,
  pickWallet,
  timeZone,
  newKey,
}: {
  reads: ReturnType<typeof realReads>;
  api: GuestApi;
  mode: BotWallet['mode'];
  exitsEnabled: boolean;
  pickWallet: () => Promise<WalletPort | null>;
  timeZone?: string;
  newKey?: () => string;
}) {
  const pnl = useLoad(reads.pnl);
  const [open, setOpen] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const opener = useRef<HTMLButtonElement | null>(null);
  const reason = !exitsEnabled
    ? text.exits.soon
    : mode !== 'AUTO_EXITS'
      ? text.exits.needsMode
      : null;
  return (
    <>
      <RealPnlCard
        load={pnl.load}
        onRetry={pnl.reload}
        positionAction={(mint) => (
          <span className="inline-flex flex-wrap items-center gap-2 align-middle">
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
              disabled={reason !== null}
              aria-label={text.exits.defineLabel(abbreviateMint(mint))}
              aria-describedby={reason ? `real-exits-reason-${mint}` : undefined}
              onClick={(event) => {
                opener.current = event.currentTarget;
                setNotice(null);
                setOpen(mint);
              }}
              data-testid={`real-exits-define-${mint}`}
            >
              {text.exits.define}
            </button>
            {reason && (
              <span id={`real-exits-reason-${mint}`} className="text-sm text-muted-foreground">
                {' '}
                {reason}
              </span>
            )}
          </span>
        )}
      />
      {notice && (
        <p role="status" className={noticeClasses()} data-testid="real-exits-created">
          {notice}
        </p>
      )}
      {open && (
        <ConditionalDialog
          api={api}
          mint={open}
          tokenLabel={abbreviateMint(open)}
          pickWallet={pickWallet}
          timeZone={timeZone}
          newKey={newKey}
          returnFocusTo={opener.current}
          onClose={() => setOpen(null)}
          onCreated={() => {
            setOpen(null);
            setNotice(text.exits.created);
          }}
        />
      )}
    </>
  );
}

type CapBody = { capLamports: string; challengeId?: string; signature?: string };

/**
 * BR5.1 to BR5.4, S8 to S11, S36: the cap field. The text becomes lamports only in money.ts; empty, negative, above
 * 10 SOL or with more than 9 decimals is refused before sending. Lowering goes straight with PATCH; raising asks the
 * challenge RAISE_CAP with the new value and the signature first. The screen says which path it will take.
 */
function CapSection({
  wallet,
  api,
  pickWallet,
  newKey,
  onSaved,
}: {
  wallet: BotWallet;
  api: GuestApi;
  pickWallet: () => Promise<WalletPort | null>;
  newKey?: () => string;
  onSaved: (wallet: BotWallet) => void;
}) {
  const [value, setValue] = useState('');
  const [touched, setTouched] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [signing, setSigning] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [problem, setProblem] = useState<string | null>(null);
  const opener = useRef<HTMLButtonElement>(null);
  const max = wallet.maxCap < MAX_CAP_LAMPORTS ? wallet.maxCap : MAX_CAP_LAMPORTS;
  const parsed = useMemo(() => parseSol(value, { max: MAX_CAP_LAMPORTS }), [value]);
  const error = touched && !parsed.ok ? (text.cap.invalid[parsed.reason] ?? null) : null;
  const raising = parsed.ok && parsed.lamports > wallet.cap;
  const save = useMoneyAction(
    (body: CapBody, key: string) =>
      realCall(() => api.changeRealPreferences(body, key), { maxCap: max }).then(toBotWallet),
    { newKey, maxCap: max },
  );

  function saved(next: BotWallet, lowered: boolean) {
    onSaved(next);
    setNotice(lowered ? `${text.cap.saved} ${text.cap.belowExposure}` : text.cap.saved);
    setValue('');
    setTouched(false);
  }

  async function lower() {
    if (!parsed.ok) {
      return;
    }
    const result = await save.submit({ capLamports: parsed.lamports.toString() });
    if (result) {
      saved(result, true);
    }
  }

  async function raise() {
    if (!parsed.ok || signing || save.sending) {
      return;
    }
    setProblem(null);
    const main = await pickWallet();
    if (!main) {
      setProblem(text.activation.noWallet);
      return;
    }
    setSigning(true);
    let body: CapBody;
    try {
      await main.connect();
      const challenge = await realCall(() =>
        api.requestRealChallenge({ kind: 'RAISE_CAP', capLamports: parsed.lamports.toString() }),
      );
      const signature = await main.signMessage(new TextEncoder().encode(challenge.message ?? ''));
      body = {
        capLamports: parsed.lamports.toString(),
        challengeId: challenge.challengeId ?? '',
        signature: encodeBase58(signature),
      };
    } catch (failure) {
      setSigning(false);
      setProblem(
        failure instanceof Error && failure.name === 'RealError'
          ? toRealError(failure).text
          : text.walletRefused,
      );
      return;
    }
    setSigning(false);
    raised(await save.submit(body));
  }

  function raised(result: BotWallet | null) {
    if (result) {
      setConfirming(false);
      saved(result, false);
    }
  }

  function onSubmit() {
    setTouched(true);
    setNotice(null);
    if (!parsed.ok) {
      return;
    }
    if (raising) {
      setConfirming(true);
    } else {
      void lower();
    }
  }

  return (
    // 261206-frontend-redesign U3 (BR3.1): the cap in its own Card of the theme.
    // 261213-canvas-fidelity U4 (BR1.5; deviation no. 35): the card of WebReal; the current cap above, then the field and
    // "Salvar teto" on one line that wraps at 360 px, with the sentence of the path below the field.
    // 261216-web-canvas-fidelity U4 (BR4.4, BR4.5; D4-3): the compact card of the canvas (24 px, gap 12); the field of
    // the canvas and "Salvar teto" (primary) aligned by their base; below the form the FIXED note of WebReal with its two
    // sentences, each in its own element (the tests and the spec real-ui find each one), in place of the hint that
    // changed with the value. The line of the current cap stays (D4-3).
    <CanvasCard
      as="section"
      data-slot="card"
      aria-labelledby="real-cap-title"
      className="gap-3"
      data-testid="real-cap"
    >
      <h2 id="real-cap-title" className={canvasCardTitleClasses}>
        {text.cap.title}
      </h2>
      <p className="my-0 tabular-nums" data-testid="real-cap-current">
        {text.cap.current(formatSolAmount(wallet.cap), formatSolAmount(max))}
        {wallet.capSetBy === 'ADMIN' && (
          <>
            {' '}
            <strong data-testid="real-cap-admin">· {text.cap.setByAdmin}</strong>
          </>
        )}
      </p>
      <div className="flex flex-wrap items-end gap-3">
        <SolAmountInput
          id="real-cap-input"
          label={text.cap.label}
          value={value}
          onChange={(next) => {
            setValue(next);
            setNotice(null);
          }}
          describedBy="real-cap-note"
          error={error}
          testId="real-cap-input"
          className="flex-[1_1_10rem]"
        />
        <button
          ref={opener}
          type="button"
          className={canvasButtonVariants({ variant: 'primary' })}
          disabled={save.sending}
          onClick={onSubmit}
          data-testid="real-cap-save"
        >
          {save.sending && !confirming ? text.sending : text.cap.save}
        </button>
      </div>
      <p id="real-cap-note" className={realNoteClasses} data-testid="real-cap-note">
        <span>{text.cap.lowerPath}</span> <span>{text.cap.raisePath}</span>
      </p>
      {notice && (
        <p role="status" className={noticeClasses()} data-testid="real-cap-notice">
          {notice}
        </p>
      )}
      {problem && !confirming && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="real-cap-problem">
          {problem}
        </p>
      )}
      {!confirming && save.state.kind === 'error' && (
        <RealErrorNotice
          error={save.state.error}
          onRetry={() => void save.retry().then((result) => result && saved(result, true))}
          testId="real-cap-error"
        />
      )}
      {confirming && parsed.ok && (
        <MoneyConfirmDialog
          title={text.cap.confirmRaiseTitle}
          amount={formatSolAmount(parsed.lamports)}
          effect={text.cap.confirmRaise(formatSolAmount(parsed.lamports))}
          action={{ ...save, sending: save.sending || signing }}
          onConfirm={() => void raise()}
          onClose={() => {
            save.reset();
            setProblem(null);
            setConfirming(false);
          }}
          returnFocusTo={opener.current}
          notice={problem}
          onRetry={() => void save.retry().then(raised)}
          testId="real-cap-confirm"
        />
      )}
    </CanvasCard>
  );
}
