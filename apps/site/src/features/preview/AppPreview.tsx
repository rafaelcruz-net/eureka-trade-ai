import { Badge, type BadgeVariant } from '@/components/Badge';
import { PREVIEW_REGION } from '@/islands';
import { messages } from '@/lib/i18n/messages';

const text = messages.preview;

/** Real memecoins of Solana with the real prices of the date in the source line (founder decision, 2026-12-29). */
const ROWS: ReadonlyArray<{
  token: { symbol: string; price: string; change: string; coverage: string };
  dot: string;
  change: string;
  coverage: BadgeVariant;
}> = [
  { token: text.tokens.wif, dot: 'bg-site-dot-1', change: 'text-gain', coverage: 'success' },
  { token: text.tokens.bonk, dot: 'bg-site-dot-2', change: 'text-gain', coverage: 'success' },
  { token: text.tokens.useless, dot: 'bg-site-dot-3', change: 'text-loss', coverage: 'success' },
  { token: text.tokens.pengu, dot: 'bg-site-dot-4', change: 'text-gain', coverage: 'success' },
];

/** The scrolling region takes the focus as it leaves the build; the script drops it while the table fits (F4). */
const FOCUSABLE = 0;

const COLUMNS = 'grid grid-cols-[1.2fr_1.25fr_0.8fr_0.9fr] gap-2';
const NUMBER = 'font-mono text-[13px]';

function ScannerTable() {
  return (
    <div aria-hidden="true" className="flex flex-col gap-3.5">
      <div className="flex items-center justify-between gap-3">
        <span className="text-[17px] font-bold">{text.title}</span>
        <span className="text-[12px] text-muted-foreground">{text.source}</span>
      </div>
      <div className={`${COLUMNS} px-1 text-[12px] font-semibold text-muted-foreground`}>
        <span>{text.columns.token}</span>
        <span>{text.columns.price}</span>
        <span>{text.columns.change}</span>
        <span>{text.columns.coverage}</span>
      </div>
      {ROWS.map(({ token, dot, change, coverage }) => (
        <div
          key={token.symbol}
          className={`${COLUMNS} items-center rounded-md bg-site-chip py-2.5 pr-1 pl-2.5 text-[14px]`}
        >
          <span className="flex items-center gap-2 font-semibold">
            <span className={`size-6.5 flex-none rounded-full ${dot}`} />
            {token.symbol}
          </span>
          <span className={NUMBER}>{token.price}</span>
          <span className={`${NUMBER} ${change}`}>{token.change}</span>
          <span>
            <Badge variant={coverage}>{token.coverage}</Badge>
          </span>
        </div>
      ))}
    </div>
  );
}

function Balance({
  balance,
  variant,
}: {
  balance: { mode: string; label: string; value: string };
  variant: BadgeVariant;
}) {
  return (
    <div className="flex min-w-0 flex-col items-start gap-1.5 rounded-lg border border-border bg-card p-4.5">
      <Badge variant={variant}>{balance.mode}</Badge>
      <span className="text-[13px] text-muted-foreground">{balance.label}</span>
      <span className="font-mono text-[22px] font-medium">{balance.value}</span>
    </div>
  );
}

/**
 * 261221-site-comercial U4 (T7, T8, F4; D1, D7, D12): the preview of the app beside the form, with real tokens and
 * made-up balances. The founder took the visible tag "Exemplo ilustrativo" out on 2026-12-29; the names for the screen
 * reader still say it. The table and the two balances are two images for the screen reader, because a region that
 * scrolls cannot live inside an image. PAPER and REAL are two blocks, without a total.
 *
 * It is plain HTML: the script of the site only turns the focus of the region on and off (scroll-region.ts).
 */
export function AppPreview() {
  return (
    <div className="flex min-w-0 flex-col gap-4 min-[1120px]:flex-[1_1_460px]">
      <div className="rounded-xl border border-border bg-card p-5.5 shadow-(--site-preview-shadow)">
        <div
          role="region"
          aria-label={text.region}
          tabIndex={FOCUSABLE}
          className="overflow-x-auto"
          data-testid={PREVIEW_REGION}
        >
          <div role="img" aria-label={text.image} className="min-w-preview-table">
            <ScannerTable />
          </div>
        </div>
      </div>
      <div role="img" aria-label={text.balances}>
        <div aria-hidden="true" className="grid grid-cols-1 gap-4 min-[640px]:grid-cols-2">
          <Balance balance={text.paper} variant="paper" />
          <Balance balance={text.real} variant="real" />
        </div>
      </div>
    </div>
  );
}
