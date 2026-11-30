# ReCaster

Unofficial native Android companion for discontinued Magic Caster Wand hardware.

## Mission
Restore offline Bluetooth connectivity, spell recognition, wand and box effects, training, progression and dueling.

## Architecture
Kotlin, Jetpack Compose, BLE transport abstraction, simulated transport, local persistence. Application ID: com.lamontlabs.recaster.

## Constraints
Preserve original firmware. Never invoke DFU or undocumented writes. Audit upstream licenses before reuse. No proprietary media committed. Simulated tests do not establish physical compatibility.

## References
- https://github.com/Blues-Hailfire/OpenCaster
- https://github.com/TeamRECaster/magic-caster-ble
- https://github.com/Dakewlmancoding/OpenMagicCasterWand

## Milestones
1. Protocol and license audit
2. Android foundation and CI
3. BLE diagnostics and simulator
4. Spell recognition and effects
5. Training and progression
6. Physical acceptance and signed APK

Status: initialized; hardware compatibility and builds unverified.
