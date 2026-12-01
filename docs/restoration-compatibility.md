# Restoration compatibility audit

Source: https://github.com/Blues-Hailfire/OpenCaster/blob/main/media/spellbook.json
Inspected 2026-11-30. No source assets copied into ReCaster.

Manifest: 61 spells; 65 wand variants and 65 box variants. Existing JSON envelope and command fields match. Observed commands are buzz, changeled, delay, setloops, loop, clearleds and turnonsmartlights. Existing compiler skips buzz and smart-light commands deliberately. Observed colors are six-digit hex or $house_color. Independent structural expansion check across 130 variants found maximum 91 steps and 29.4 seconds summed duration, within existing 256-step and 120-second limits. This is a structural check, not execution of Android importer or hardware verification.

Media: quota raised from 512 MiB to 768 MiB because the upstream documented 533 MB bundle may exceed the previous quota when unpacked. Actual unpacked size remains unverified. Archive limit remains 768 MiB expanded; individual limits remain 16 MiB audio and 64 MiB video. Large imports may require separate archives.

## Private restoration procedure
1. Obtain lawful local copies of spellbook.json, gesture SVGs and media files. Do not commit them.
2. On Android, open Restore and import the JSON manifest and gesture SVGs. Import media through the existing file picker or ZIP restoration feature.
3. Review accepted/rejected counts and storage usage. Keep the original local files as backup.
4. Preview effects and media without enabling physical output.
5. Verify actual wand and box effects only after gift opening.

Source documentation: https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/media.md
Remaining gates: inspect all SVG path syntax, execute actual Android imports, confirm media codecs and unpacked sizes, deduplicate repeated imports, validate archive error recovery. No claim of complete original asset restoration.
