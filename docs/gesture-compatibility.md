# Gesture compatibility audit

Source: https://github.com/Blues-Hailfire/OpenCaster/tree/main/spells
Inspected 2026-11-30. All 52 listed SVG files were fetched in batches and their extracted path strings matched the absolute M followed by explicit L coordinate pairs format. No SVG assets are bundled as recognition templates; spell pages now include visual diagrams or clearly labeled suggestions. This check is not execution of the Kotlin importer, nor a full XML validation or recognition accuracy test.

Nine catalog entries still have no source SVG: Depulso, Descendo, Everte Statum, Langlock, Locomotor, Lumos Maxima, Pestis Incendium, Sonorus, The Pepper-Breath Hex. The separate MIT-licensed eigger movement gallery provides PNG diagrams for 53 catalog spells, including Lumos Maxima. ReCaster supplies original visual-only suggestions for the other eight; they are not used for matching or scored practice.

The spellbook now shows a built-in movement guide for all 61 catalog entries. Fifty-three diagrams come from the MIT-licensed eigger gallery; the remaining eight are marked as unverified ReCaster suggestions. The Restore page keeps local matching-template coverage separate from visual-guide coverage. Physical gesture accuracy remains unverified.
