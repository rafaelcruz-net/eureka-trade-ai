'use client';

import { useCallback, useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import { bulletListClasses, denseTableClasses, mutedText } from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Table } from '@/components/ui/table';
import { useApi } from '@/lib/api/ApiProvider';
import { divergenceVariant } from '@/lib/status-variants';
import type { RealAdminDivergence } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { useAdminAction } from '@/features/real/hooks/useAdminAction';
import { useAdminLoad } from '@/features/real/hooks/useAdminLoad';
import { formatSol, toBaseUnits } from '@/features/real/money';
import { adminRealMessages as text } from '@/features/real/messages';
import { AdminActionDialog } from '@/features/real/components/AdminActionDialog';
import { abbreviate, RealLoadError, RealSection } from '@/features/real/components/RealSection';

const copy = text.divergences;

/** BR9.6: the items of the compensation are the measure of the last reconciliation, per asset, without zeros. */
export function compensationItems(
  divergence: RealAdminDivergence,
): Array<{ asset: string; amount: string }> {
  const items: Array<{ asset: string; amount: string }> = [];
  if (divergence.lamportsDiff && toBaseUnits(divergence.lamportsDiff) !== 0n) {
    items.push({ asset: 'SOL', amount: toBaseUnits(divergence.lamportsDiff).toString() });
  }
  for (const diff of divergence.tokenDiffs ?? []) {
    if (diff.mint && diff.diffBaseUnits && toBaseUnits(diff.diffBaseUnits) !== 0n) {
      items.push({ asset: diff.mint, amount: toBaseUnits(diff.diffBaseUnits).toString() });
    }
  }
  return items;
}

function itemText(item: { asset: string; amount: string }): string {
  return item.asset === 'SOL'
    ? `${formatSol(toBaseUnits(item.amount))} ${copy.sol}`
    : `${toBaseUnits(item.amount).toString()} ${abbreviate(item.asset)}`;
}

/**
 * 261113-trading-real-bot U6, A1 `/real/divergencias` (US8.2; BR9.2, BR9.3, BR9.6; S34): the divergences open or
 * compensated. The compensation form shows the measure of the last reconciliation per asset and fills the values with
 * it; the person confirms with the reason and never types the values.
 */
export function RealDivergencesScreen({ timeZone }: { timeZone?: string }) {
  const api = useApi();
  const zone = timeZone ?? browserTimeZone();
  const { load, reload } = useAdminLoad(useCallback(() => api.listRealDivergences(null), [api]));
  const [target, setTarget] = useState<RealAdminDivergence | null>(null);
  const opener = useRef<HTMLElement | null>(null);
  const compensate = useAdminAction(
    (
      body: {
        divergenceId: string;
        items: Array<{ asset: string; amount: string }>;
        reason: string;
      },
      key: string,
    ) =>
      api.compensateRealDivergence(
        body.divergenceId,
        { items: body.items, reason: body.reason },
        key,
      ),
    api.newKey,
  );
  const items = target ? compensationItems(target) : [];

  return (
    <RealSection title={copy.title} testId="admin-real-divergences">
      {/* 261213-canvas-fidelity U5 (BR10.7; artboard AdminRealDivergencias): the list in its named section, the table
          region "Tabela de divergências" and the column "Estado"; "Compensar" only on an open one (deviation nº 16). */}
      <section aria-label={copy.listLabel} className="grid min-w-0 gap-4">
        {load.kind === 'loading' && (
          <LoadingState testId="admin-real-divergences-loading">{text.loading}</LoadingState>
        )}
        {load.kind === 'error' && (
          <RealLoadError
            error={load.error}
            message={copy.error}
            onRetry={reload}
            testId="admin-real-divergences-error"
          />
        )}
        {load.kind === 'ready' && (load.data.items ?? []).length === 0 && (
          <p className={mutedText} data-testid="admin-real-divergences-empty">
            {copy.empty}
          </p>
        )}
        {load.kind === 'ready' && (load.data.items ?? []).length > 0 && (
          // 261206-frontend-redesign U4 (BR4.10; AC4.2.1): a dense table in its own scroll region, with a fixed header.
          <TableScroll label={copy.tableLabel} testId="admin-real-divergences-scroll">
            <Table className={denseTableClasses} data-testid="admin-real-divergences-list">
              <thead>
                <tr>
                  <th scope="col">{copy.columns.state}</th>
                  <th scope="col">{copy.columns.wallet}</th>
                  <th scope="col">{copy.columns.openedAt}</th>
                  <th scope="col">{copy.columns.measure}</th>
                  <th scope="col">{copy.columns.actions}</th>
                </tr>
              </thead>
              <tbody>
                {(load.data.items ?? []).map((divergence) => (
                  <tr
                    key={divergence.divergenceId}
                    data-testid={`admin-real-divergence-${divergence.divergenceId}`}
                  >
                    <td data-testid={`admin-real-divergence-state-${divergence.divergenceId}`}>
                      {/* 261210-restyle-v2 U4 (BR3.5): the state in its badge, the text of today. */}
                      <Badge variant={divergenceVariant(divergence.state ?? '')}>
                        {copy.states[divergence.state ?? ''] ?? divergence.state}
                      </Badge>
                    </td>
                    <td className="font-mono">{abbreviate(divergence.botWalletId)}</td>
                    <td className="whitespace-nowrap">
                      {divergence.openedAt ? dateTime(divergence.openedAt, zone) : text.noData}
                    </td>
                    <td className="min-w-48">
                      {compensationItems(divergence).map(itemText).join('; ') || text.noData}
                    </td>
                    <td>
                      {divergence.state === 'OPEN' && (
                        <Button
                          type="button"
                          size="sm"
                          onClick={(event) => {
                            opener.current = event.currentTarget;
                            setTarget(divergence);
                          }}
                          data-testid={`admin-real-divergence-compensate-${divergence.divergenceId}`}
                        >
                          {copy.compensate}
                        </Button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </TableScroll>
        )}
      </section>
      {target && (
        <AdminActionDialog
          title={copy.compensateTitle}
          effect={copy.compensateEffect}
          testId="admin-real-compensation-dialog"
          state={compensate.state}
          ready={items.length > 0}
          returnFocusTo={opener.current}
          onClose={() => {
            compensate.reset();
            setTarget(null);
          }}
          onSubmit={(reason) =>
            void compensate
              .submit({ divergenceId: target.divergenceId ?? '', items, reason })
              .then((result) => {
                if (result) {
                  setTarget(null);
                  reload();
                }
              })
          }
        >
          <ul className={bulletListClasses} data-testid="admin-real-compensation-items">
            {items.map((item) => (
              <li key={item.asset}>{itemText(item)}</li>
            ))}
          </ul>
        </AdminActionDialog>
      )}
    </RealSection>
  );
}
