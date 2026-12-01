# Calibration subsystem readiness — Task 084

## Scope
Recognition decisions, physical practice, guided sessions, local history, historical analytics and JSON evidence export.

## Evidence
Task 083 final CI run 46695831421 passed at commit 53a07f3a69ea0e05eee5ecc031af0f92460f159d.
Task 084 storage hardening and regression coverage are committed; CI verification is required before closure.

## Integration review
MainActivity.finishPractice consumes PhysicalPractice.finish results, records matching guided session outcomes, rearms active sessions and persists completed sessions. Cancellation clears the armed practice target. Export checks storage integrity, seals the report and validates its semantics before writing.

## Closure gates
- Automated: latest Android assembleDebug, testDebugUnitTest and lintDebug must pass.
- Physical: exercise successful, missed and interrupted casts with the actual wand; check duplicate event handling and reconnect behavior.
- Persistence: verify history after process restart, storage write failure and cancellation.
- Export: verify Android document picker, cancellation, write failure and exported bytes using an external reader.
- Security: checksums are not signatures; reports do not establish independent authenticity.

## Residual risks
Active sessions are not durable across process death. Failed completed-session saves have no dedicated retry workflow. Corrupt history is preserved and blocked from append/export, but recovery tooling is not implemented. Legacy records may lack IDs. Retention is bounded to 200 sessions. A document provider may create an empty or partial file on export failure. Device testing and independent external verification remain open.

## Readiness disposition
Software implementation candidate; not hardware-validated or release-certified. Do not claim physical recognition accuracy from automated tests.
