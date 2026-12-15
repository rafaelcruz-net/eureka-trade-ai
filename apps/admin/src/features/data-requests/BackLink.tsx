'use client';

import { ArrowLeft } from 'lucide-react';
import Link from 'next/link';
import { textLinkClasses } from '@/components/screen-classes';
import { cn } from '@/lib/utils';

/**
 * 261213-canvas-fidelity U5 (BR9.2, BR9.3; artboards AdminPedidoNovo and AdminPedido): the link back to the list of
 * the requests, with the arrow before the text. The arrow is hidden from assistive technology, so the accessible name
 * is only the text it receives (from the catalog); the data-testid comes by property. No text of its own, no target,
 * no style attribute.
 */
export function BackLink({ label, testId }: { label: string; testId: string }) {
  return (
    <p className="my-0">
      <Link
        href="/pedidos"
        className={cn(textLinkClasses, 'inline-flex items-center gap-1.5')}
        data-testid={testId}
      >
        <ArrowLeft aria-hidden="true" className="size-4 shrink-0" />
        {label}
      </Link>
    </p>
  );
}
