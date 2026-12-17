import Link from 'next/link';
import { messages } from '@/lib/i18n/messages';
import { Logo } from '@/components/shell/Logo';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { SimpleHeader } from '@/components/ui/canvas/simple-header';

const text = messages.notFound;

/**
 * 261216-web-canvas-fidelity U3 (F10; BR3.17; FR8.3; US3.7; board WebConvite): the page of a route that does not exist,
 * in the pattern of the invitation: the simple header of the canvas (the brand and "Tema escuro") and the central card
 * of 480 px with the h1 "Página não encontrada", the sentence and the way to the entry. No data, no session needed.
 */
export default function NotFound() {
  return (
    <div className="flex min-h-screen flex-col">
      <SimpleHeader brand={<Logo name={messages.invite.brand} />} actions={<ThemeToggle />} />
      <main
        id="conteudo"
        aria-labelledby="not-found-title"
        className="mx-auto flex w-full max-w-[30rem] flex-1 flex-col justify-center px-4 py-10"
      >
        <CanvasCard size="large" className="w-full p-6 md:p-9" data-testid="not-found">
          <h1 id="not-found-title" className="m-0 text-[1.75rem] font-bold tracking-title">
            {text.title}
          </h1>
          <p className="my-0 text-text-secondary">{text.body}</p>
          <div>
            <Link
              href="/entrar"
              className={canvasButtonVariants({ variant: 'primary' })}
              data-testid="not-found-entry"
            >
              {text.toEntry}
            </Link>
          </div>
        </CanvasCard>
      </main>
    </div>
  );
}
