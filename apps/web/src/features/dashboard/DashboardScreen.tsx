'use client';

import { useEffect, useRef } from 'react';
import { AppShell } from '@/components/shell/AppShell';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { BotsCard } from '@/features/dashboard/BotsCard';
import { DashboardHeader } from '@/features/dashboard/DashboardHeader';
import { DashboardModeCards } from '@/features/dashboard/DashboardModeCards';
import { DashboardProvider } from '@/features/dashboard/DashboardProvider';
import { DataNoticesBanner } from '@/features/dashboard/DataNoticesBanner';
import { PnlChartCard } from '@/features/dashboard/PnlChartCard';
import { DASHBOARD_GRID_CLASSES, DASHBOARD_MAIN_ROW_CLASSES } from '@/features/dashboard/layout';
import { ScannerTokensCard } from '@/features/dashboard/ScannerTokensCard';
import { dashboardMessages } from '@/features/dashboard/messages';

/**
 * S2 - Painel, route `/` (US5.3, US5.4; FR12.1, FR12.2; BR1.1, BR6.5). The first screen after the entry without a
 * pending origin. The cards render in LOADING at once (no call blocks the first paint, NFR3.2), the focus goes to the
 * title of the first card, "Bots PAPER", and an anonymous or expired session goes to the entry with the return to the
 * dashboard (U3).
 *
 * 261121-paper-real-unico U3 (BR7.1): the two cards by mode ("Resultado simulado" and "Resultado real", since the
 * start, never added) replace the PnlCard of the UTC day and the DashboardRealPnl; the BotsCard stays.
 */
export function DashboardScreen({ now, timeZone }: { now?: () => Date; timeZone?: string }) {
  useRequireSession('/');
  const firstCardTitle = useRef<HTMLHeadingElement>(null);
  useEffect(() => firstCardTitle.current?.focus(), []);
  return (
    // 261213-canvas-fidelity U1 (BR2.1, BR2.11): the h1 "Painel" (dashboard-title) is drawn by the frame; the focus
    // still goes to the title of the first card.
    <AppShell
      current="dashboard"
      titleId="dashboard-title"
      titleTestId="dashboard-title"
      title={dashboardMessages.title}
      // 261216-web-canvas-fidelity U1 (BR1.11; board Main): PAPER and REAL side by side in the top bar.
      badge="both"
    >
      <DashboardProvider now={now} timeZone={timeZone}>
        {/* 261213-canvas-fidelity U2 (BR5.7; board "Main"): the notices, the cards by mode, the chart beside "Do
            scanner", then the bots; one column below 1280 px. */}
        <div className="grid gap-6">
          <DashboardHeader />
          <DataNoticesBanner />
          <DashboardModeCards titleRef={firstCardTitle} />
          <div className={DASHBOARD_MAIN_ROW_CLASSES} data-testid="dashboard-main-row">
            <PnlChartCard />
            <ScannerTokensCard />
          </div>
          <div className={DASHBOARD_GRID_CLASSES} data-testid="dashboard-cards">
            <BotsCard />
          </div>
        </div>
      </DashboardProvider>
    </AppShell>
  );
}
