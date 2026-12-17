'use client';

import Link from 'next/link';
import type {
  BotSummary,
  PaperBotPnlLine,
  PaperModeBlock,
  RealBotPnlLine,
  RealModeBlock,
} from '@/lib/api/guest-api';
import { stateText } from '@/features/bots/states';
import { dashboardMessages } from '@/features/dashboard/messages';
import {
  formatSol,
  formatUsd,
  solSign,
  usdSign,
  type MoneySign,
} from '@/features/pnl/money-format';
import type { BlockLoad } from '@/features/pnl/PnlModeBlock';
import { Badge } from '@/components/ui/badge';
import { RelativeTime } from '@/components/ui/canvas/relative-time';
import { StatusDot } from '@/components/ui/canvas/status-dot';
import { cn } from '@/lib/utils';

const text = dashboardMessages.bots;

const SIGN_CLASSES: Record<MoneySign, string> = {
  gain: 'text-gain',
  loss: 'text-loss',
  zero: 'text-text-secondary',
};

/** BR2.8: the P&L since the start of ONE bot, in its own mode and unit; "desconhecido" without its line. */
function botPnl(
  bot: BotSummary,
  load: BlockLoad<PaperModeBlock> | BlockLoad<RealModeBlock>,
): { text: string; className: string } {
  if (load.kind === 'loading') {
    return { text: text.pnlLoading, className: 'text-muted-foreground' };
  }
  const unknown = { text: dashboardMessages.unknown, className: 'text-muted-foreground' };
  if (load.kind === 'error') {
    return unknown;
  }
  if (bot.market === 'REAL') {
    const line = (load.block as RealModeBlock).bots.find(
      (entry: RealBotPnlLine) => entry.botId === bot.botId,
    );
    if (!line || line.totalLamports.status !== 'KNOWN') {
      return unknown;
    }
    return {
      text: formatSol(line.totalLamports.value),
      className: SIGN_CLASSES[solSign(line.totalLamports.value)],
    };
  }
  const line = (load.block as PaperModeBlock).bots.find(
    (entry: PaperBotPnlLine) => entry.botId === bot.botId,
  );
  if (!line || line.total.status !== 'KNOWN') {
    return unknown;
  }
  return { text: formatUsd(line.total.value), className: SIGN_CLASSES[usdSign(line.total.value)] };
}

/**
 * 261216-web-canvas-fidelity U2 (BR2.8, BR2.9; board Main): one bot of the table "Seus bots" - the name (the link to the
 * screen of the bot, where the pause stays), the mode badge, the state with its dot and in text, the P&L since the start
 * in its own mode and unit (mono 13, the color of its sign beside the sign written) and the last order: relative time
 * with the full instant in the time zone of the person (`AT`), "Nenhuma ordem" (`NONE`) or "desconhecido" (`UNKNOWN`,
 * or a summary without it). The test ids of today stay (`dashboard-bot-row-*`, `dashboard-bot-state-*`).
 */
export function BotRow({
  bot,
  pnl,
  now,
  timeZone,
}: {
  bot: BotSummary;
  pnl: BlockLoad<PaperModeBlock> | BlockLoad<RealModeBlock>;
  now: Date;
  timeZone: string;
}) {
  const shown = botPnl(bot, pnl);
  const last = bot.lastOrder;
  return (
    <tr className="border-t border-divider" data-testid={`dashboard-bot-row-${bot.botId}`}>
      <td className="px-3 py-3.5 font-semibold">
        <Link
          href={`/bots/${bot.botId}`}
          className="text-foreground no-underline hover:text-link hover:underline"
        >
          {bot.name}
        </Link>
      </td>
      <td className="px-3 py-3.5">
        <Badge variant={bot.market === 'REAL' ? 'real' : 'paper'}>{bot.market}</Badge>
      </td>
      <td className="px-3 py-3.5">
        <StatusDot
          tone={bot.state === 'ACTIVE' ? 'active' : 'idle'}
          testId={`dashboard-bot-state-${bot.botId}`}
        >
          {stateText(bot.state)}
        </StatusDot>
      </td>
      <td
        className={cn(
          'px-3 py-3.5 text-right font-mono text-support tabular-nums',
          shown.className,
        )}
        data-testid={`dashboard-bot-pnl-${bot.botId}`}
      >
        {shown.text}
      </td>
      <td
        className="px-3 py-3.5 text-right text-muted-foreground"
        data-testid={`dashboard-bot-last-order-${bot.botId}`}
        data-kind={last?.kind ?? 'UNKNOWN'}
      >
        {last?.kind === 'AT' ? (
          <RelativeTime iso={last.at} now={now} timeZone={timeZone} label={text.lastOrderLabel} />
        ) : last?.kind === 'NONE' ? (
          text.noOrder
        ) : (
          dashboardMessages.unknown
        )}
      </td>
    </tr>
  );
}
