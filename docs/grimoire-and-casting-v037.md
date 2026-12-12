# Spellbook and casting visual pass (v0.3.7)

This pass uses the [original designer’s screen boards](https://turnoffyourbrain.com/harry-poter-magic-caster-wand) and the [studio case study](https://www.storyarcinc.com/harrypotter) as reference, not as assets to bundle. The boards document the design composition; they are not a recording of every Android state.

- **Spellbook:** The portrait two-column gallery starts directly below the compact masthead and tools. Existing bundled artwork takes the full tile, with the movement mark, spell name, and unlock or mastery status over the lower edge. Search and all three sort modes remain together; progress remains one tap away. Large Android font sizes get one column.
- **Spell study:** The illustration now frames the back control, larger movement mark, title, and pronunciation in one composition. The mastery panel keeps the real wand-cast count and movement-study shortcut. Practice, notes, optional imports, and per-spell tools remain available.
- **Casting:** The projected trail is the central screen element. It has a ring at the starting point, a bright moving tip, and a separate finish for an actual match, a valid movement without a match, or an incomplete attempt. Offline and wand-native-only states are distinct. The success pulse is driven by Compose's animation clock and does not repeat. This is a presentation change: the recognizer, scoring, Bluetooth transport, hardware/room effects, and storage are unchanged.

There is no exact original casting-screen recording for comparison and no physical-wand verification in this pass. Licensed community diagrams retain their source labels in the separate guide; proposed movements are still labeled unverified.
