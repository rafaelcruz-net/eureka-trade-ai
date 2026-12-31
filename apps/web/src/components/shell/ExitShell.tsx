'use client';

import type { ReactNode } from 'react';
import { ExitNav, type ExitSection } from '@/components/shell/ExitNav';
import { Logo } from '@/components/shell/Logo';
import { TopBar } from '@/components/shell/TopBar';
import { WalletChip } from '@/components/shell/WalletBadge';
import { SignOutButton } from '@/features/auth/SignOutButton';
import { navMessages } from '@/features/dashboard/messages';
import { SaleBanner, useExits } from '@/features/real/exits/SaleToSignProvider';
import { ExitOnlyNotice } from '@/features/standing/ExitOnlyNotice';
import { abbreviateMint } from '@/lib/format/format';

/**
 * 261229-cadastro-usuario U5 (frontend-components.md "Moldura"; SD-5, PD-2; NFR5.1; boards 11 and 19 to 22): the frame
 * of the screens of who can only leave: the short menu, the top without "Feedback" (a closed route), the notice of the
 * sale to sign and the band that says why, with the way back to what is available.
 *
 * The only reading of the frame is the bot wallet, shared with the list and the notice. It never reads the data of the
 * account, the release of the REAL nor the live channel, which are closed for this account.
 */
export function ExitShell({
  current,
  titleId,
  title,
  titleTag = null,
  sentence,
  children,
}: {
  current: ExitSection;
  titleId: string;
  title: ReactNode;
  titleTag?: ReactNode;
  /** What this screen still does, in the band; without it there is no band (screen 22). */
  sentence?: string;
  children: ReactNode;
}) {
  const { wallet } = useExits();
  const masked =
    wallet.kind === 'ready' && wallet.wallet.mainWalletAddress !== ''
      ? abbreviateMint(wallet.wallet.mainWalletAddress)
      : null;
  return (
    <div data-testid="exit-shell" className="min-h-screen xl:pl-nav">
      <div
        className="fixed inset-y-0 left-0 z-30 hidden w-nav flex-col gap-7 overflow-y-auto border-r border-border bg-sidebar px-4 py-6 xl:flex"
        data-testid="exit-sidebar"
      >
        <Logo className="px-2" name={navMessages.brand} />
        <ExitNav current={current} wallet={wallet} />
      </div>
      <div className="flex min-h-screen min-w-0 flex-col">
        <TopBar
          titleId={titleId}
          titleTestId={titleId}
          title={title}
          titleTag={titleTag}
          focusTitleKey={titleId}
          navigation={(onNavigate) => (
            <ExitNav current={current} wallet={wallet} inPanel onNavigate={onNavigate} />
          )}
          actionArea={
            <>
              <WalletChip masked={masked} /> <SignOutButton />
            </>
          }
        />
        <SaleBanner />
        <main
          id="conteudo"
          aria-labelledby={titleId}
          className="mx-auto grid w-full max-w-[60rem] min-w-0 flex-1 grid-cols-[minmax(0,1fr)] content-start gap-5 px-4 py-6 md:px-8 md:py-7"
        >
          {sentence !== undefined && <ExitOnlyNotice sentence={sentence} />}
          {children}
        </main>
      </div>
    </div>
  );
}
