'use client';

import { useEffect, useRef, useState } from 'react';
import { AppShell } from '@/components/shell/AppShell';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { BotsCard } from '@/features/dashboard/BotsCard';
import { DashboardBalanceCards } from '@/features/dashboard/DashboardBalanceCards';
import { DashboardProvider } from '@/features/dashboard/DashboardProvider';
import { DataNoticesBanner } from '@/features/dashboard/DataNoticesBanner';
import { PnlChartCard } from '@/features/dashboard/PnlChartCard';
import { DASHBOARD_MAIN_CLASSES, DASHBOARD_MAIN_ROW_CLASSES } from '@/features/dashboard/layout';
import { ScannerTokensCard } from '@/features/dashboard/ScannerTokensCard';
import { dashboardMessages } from '@/features/dashboard/messages';
import { formatClock } from '@/lib/format/format';

/**
 * S2 - Painel, route `/` (US5.3, US5.4; FR12.1, FR12.2; BR1.1, BR6.5). The first screen after the entry without a
 * pending origin. The cards render in LOADING at once (no call blocks the first paint, NFR3.2), the focus goes to the
 * title of the first card, and an anonymous or expired session goes to the entry with the return to the dashboard
 * (U3).
 *
 * 261216-web-canvas-fidelity U2 (F3; US2.1, US2.2; BR2.6 to BR2.9, BR2.13, BR2.14; board Main): the screen of the board
 * - the h1 "Painel" with the badges PAPER and REAL beside it and the time of the update ("Atualizado às HH:MM") in the
 * area of metadata of the top bar; then the notice of the sources, the two balance cards ("Simulado · PAPER" and "Real
 * · carteira do bot", never added), the chart of the P&L PAPER at the whole width with "Do scanner" below it (manual
 * validation of the founder, a deviation from the board, where they share one row), and "Seus bots". The main is at
 * most 1180 px, on the left. The first focus goes to the title of the first balance card.
 */
export function DashboardScreen({ now, timeZone }: { now?: () => Date; timeZone?: string }) {
  useRequireSession('/');
  const firstCardTitle = useRef<HTMLHeadingElement>(null);
  const [lastEventAt, setLastEventAt] = useState<string | null>(null);
  useEffect(() => firstCardTitle.current?.focus(), []);
  return (
    <AppShell
      current="dashboard"
      titleId="dashboard-title"
      titleTestId="dashboard-title"
      title={dashboardMessages.title}
      // 261216-web-canvas-fidelity U1 (BR1.11; board Main): PAPER and REAL beside the h1.
      badge="both"
      meta={
        lastEventAt
          ? dashboardMessages.updatedAt(formatClock(new Date(lastEventAt), timeZone))
          : dashboardMessages.notYetUpdated
      }
      metaTestId="dashboard-updated-at"
      className={DASHBOARD_MAIN_CLASSES}
    >
      <DashboardProvider now={now} timeZone={timeZone} onUpdated={setLastEventAt}>
        <DataNoticesBanner />
        <DashboardBalanceCards titleRef={firstCardTitle} />
        <div className={DASHBOARD_MAIN_ROW_CLASSES} data-testid="dashboard-main-row">
          <PnlChartCard />
          <ScannerTokensCard />
        </div>
        <BotsCard />
      </DashboardProvider>
    </AppShell>
  );
}
