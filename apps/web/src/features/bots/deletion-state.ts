/**
 * 261201-bot-delete-discovery U2 (BR7.2, BR7.3): what the screens of the bots remember of the deletions of this tab, in
 * memory only (never in the browser storage):
 *
 * - the bots whose deletion succeeded, so a 404 right after a success is "já excluído" (BR7.3);
 * - the last deletion made on the screen of a bot, so the list it navigates to shows the notice "Desfazer" (BR7.2).
 *
 * Leaving the list ends the notice and the bot stays deleted (Q5): the pending notice is taken once.
 */
export type PendingUndo = { botId: string; name: string };

const deleted = new Set<string>();
let pending: PendingUndo | null = null;

export function rememberDeleted(botId: string): void {
  deleted.add(botId);
}

export function wasDeleted(botId: string): boolean {
  return deleted.has(botId);
}

export function forgetDeleted(botId: string): void {
  deleted.delete(botId);
}

/** The screen of the bot hands its MARKED deletion to the list. */
export function handOverUndo(undo: PendingUndo): void {
  pending = undo;
}

/** The list takes the pending notice once; a second read gives nothing. */
export function takePendingUndo(): PendingUndo | null {
  const taken = pending;
  pending = null;
  return taken;
}

/** For the tests: forgets everything. */
export function resetDeletionState(): void {
  deleted.clear();
  pending = null;
}
