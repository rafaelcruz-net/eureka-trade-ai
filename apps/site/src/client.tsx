import '@/app/globals.css';
import { activate } from '@/activate';
import { countVisit } from '@/features/visits/count-visit';

/**
 * The entry of the browser build: the single script and the single stylesheet of the page. The count of the visit (U6)
 * comes first and never throws, so a failure of one of the two never stops the other; a failure of the activation still
 * shows as before.
 */
void countVisit();
activate();
