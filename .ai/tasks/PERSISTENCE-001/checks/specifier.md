# PERSISTENCE-001 — Specifier checks

## Actual results

`parse-gherkin` and `check-gherkin-dry` were executed against each current file in `features/`: `local-data.feature`, `manual-transfer.feature`, `failure-safety.feature`. All six final commands exited 0. Their parser IR and advisory reports are in `acceptance/`; no runtime or generated executable tests were created.

A separate inline Node check read the final IR, the acceptance-criteria document and QA procedure. It verified 3 unique feature IDs, 13 unique scenario IDs, exactly one matching QA section per scenario, 14 expanded cases and used/supplied Examples placeholders. See `specification-consistency.json`. This first check failed because the parser correctly emits `null` when there is no Background; the check was corrected to handle optional Background, **without adding an artificial common setup to Gherkin**. The final check passed.

## Advisory DRY review

17 findings total: 1 duplicate-in-scenario, 4 near-duplicates, 12 possible-synonyms. The duplicate is S13's same reminder choices asserted after relaunch **and again after import**, distinct transitions intentionally requiring both checks. Near-duplicates distinguish initial vs post-relaunch steps, save vs delete failures, and original vs unsaved data. Possible synonyms distinguish setup from assertion, cancel vs confirm, different event types and failure outcomes; merging would weaken traceability. No placeholder variants or irrelevant Examples columns. Reports are advisory; zero findings is not claimed.

## Scope and limitations

No code, app storage, dependencies, QA scripts or architecture choice were made. No app build, unit/acceptance execution, manifest audit or phone QA was run in this role. Current manifest/data extraction were inspected and already disable platform backup; implementation must preserve and verify that behavior. S09–S12 need safe genuine failures/fixtures for external GUI QA; S13 depends on REMINDERS-001. They must not receive a fabricated PASS if prerequisites are unavailable. EVENTS-001 and MONOREPO-001 histories are unchanged.

Owner approval of the full specification remains pending. Only approved behavior may be coded, and work must remain in the existing `:calendar` module and shared task directories. Storage format/technology is intentionally not selected. No commits or pushes.
