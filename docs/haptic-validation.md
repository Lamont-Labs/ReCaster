# Haptic restoration gate

Reference: https://github.com/Blues-Hailfire/OpenCaster/blob/main/opencaster/wand/protocol.py

The documented initialization contains eight 0xDC touch-threshold writes and readback operations. Their necessity for vibration, persistence and effect on this wand SKU are not independently established. Do not send them before physical acceptance. The existing transport and macro compiler continue to block vibration writes.

Acceptance: capture baseline touch thresholds; investigate whether read-only initialization suffices; obtain owner approval before any threshold changes; verify a short pulse and motor stop on actual hardware; verify disconnect behavior and unchanged touch recognition. Never invoke DFU.

Provisional policy: opt-in, wand only, verified initialization required, maximum 1000 ms per pulse and 3000 ms aggregate per effect. These are engineering limits, not manufacturer safety specifications. No hardware readiness flag is set by the app.
