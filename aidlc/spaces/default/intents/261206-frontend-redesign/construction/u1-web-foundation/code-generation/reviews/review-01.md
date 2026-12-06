## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-06T21:45:51Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | apps/web/src/lib/csp/NonceProvider.tsx > useEffect(setNonce) | The nonce is registered with `get-nonce` in an effect of the provider. React runs child effects before the parent's, so a Radix Dialog, AlertDialog or Sheet that is already open in the very first client render of a screen would inject its scroll-lock `<style>` without the nonce, and the strict CSP would block it silently. I found no screen that opens a dialog on mount, and the new e2e spec only covers dialogs opened by a click. | Add a Jest case or a note in the NonceProvider comment that dialogs must never be rendered open on first mount. Alternatively, register the nonce in a layout effect or before the children render, in the browser only. | New |
| R-02 | Minor | apps/web/e2e/csp-radix/csp.spec.ts (not run in this review) | The CSP spec and the 79 existing specs are Playwright specs that need the full environment (`verify.sh`), which this review was forbidden to run. The `data-testid` values the specs read were checked against `src`. The ones missing from `src` all belong to the admin app or to other units, or are generated from templates (`app-nav-${section}-link`). The `<dialog>` to Radix change keeps `role=dialog` and `alertdialog` with accessible names. The browser behaviour of the nonce, the focus return and the 1280 px sidebar cutover was not proven here. | Before approval, rely on a green `scripts/verify.sh` or on the `ci` run of the same commit as evidence for the e2e part. | New |
| R-03 | Minor | apps/web/src/app/legacy.css (617 lines) and apps/web/src/app/globals.css | `legacy.css` is a hand-written stylesheet kept on purpose until U3. The cascade is correct: `@layer theme, base, legacy, components, utilities` is declared first and `legacy.css` is imported with `layer(legacy)`, so utilities always win. The file is 617 lines long, so it is still large CSS written by hand, against the team rule "sem CSS escrito à mão", which says the old CSS leaves at the end of each app's migration. | Make sure U3 deletes `legacy.css` and its `dashboard-layout.test.ts` read of it. Track this in the plan so it is not forgotten. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Jest of the unit (command from unit-test-instructions.md) | PASS: 55 suites, 717 passed, 1 todo (the paridade com `apps/admin`, as planned) | The unit tests, `real-lint.test.ts`, `lint-rules.test.ts`, the contrast tests and `middleware.test.ts` are green. |
| `tsc --noEmit` | No output (clean) | Types are consistent. |
| `eslint` over the unit's files | No output (clean) | The `style` prop ban (`react/forbid-dom-props`, `react/forbid-component-props`) and `react/no-danger` are active in `eslint.config.mjs`. |
| `prettier --check` | All matched files use Prettier code style | Formatting is fine. |
| grep for `style=`, `unsafe-inline`, `dangerouslySetInnerHTML` and `<style` in non-test `src` | Only comments match | There is no inline style and no `unsafe-inline`. `buildCsp` keeps `style-src 'self' 'nonce-…'`. |
| `jest.config.ts` diff and the traceability targets | No change to `jest.config.ts`, so threshold and exclusions are unchanged. All `target` files in `traceability.json` exist. | The coverage floor was not lowered. I did not run `jest --coverage`. |

### Summary

I found no Critical or Major defect. The CSP is coherent: the middleware sets `x-nonce`, the layout reads it, `NonceProvider` sets it in `get-nonce` only in the browser, and the dialogs are Radix with a focus trap. The dependency list is closed and exact in `real-lint.test.ts`, no text lives in `src/components/ui`, and the unit's Jest, tsc, eslint and prettier all pass. What remains is an edge case of the nonce timing on mount and proof of the e2e behaviour in the browser, both Minor.
