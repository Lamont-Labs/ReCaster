# Original-design visual reconstruction

This is a native, offline ReCaster visual reconstruction, not a claim of a byte-for-byte copy of the discontinued Android app.

Reference: [original product and artwork case study](https://www.storyarcinc.com/harrypotter) and [original designer screen boards](https://turnoffyourbrain.com/harry-poter-magic-caster-wand). Public design boards establish documented composition and motifs; their iPhone frames and prototype text do not establish every shipped Android state. Original Home and all settings, diagnostics, and various device/failure states were not independently verified.

| Surface | Reconstruction | What is not claimed |
| --- | --- | --- |
| Welcome and wand shop | Star-lit full cover, four illustrated pages, House crest grid, choice and pairing, preserved offline exit | Original Ollivander dialogue, actor likeness, narration and exact parallax timing |
| Spellbook and spell study | Two-column illustrated tiles, white movement traces, artwork-led study and mastery; bundled painted art for every catalog entry | The original publisher's painted image files, fonts, exact animation and original account unlock table |
| House profile and Patronus | Full-length wand portrait in each House palette, shield marks, slim level rail, local Patronus selection | Original Fan Club sync, official crests or all original Patronus assets |
| Magic Devices and casting | Dark device scene and original-style hierarchy with connection, motion and fallback paths intact | Physical-wand/box validation or metadata hidden by discontinued services |
| Duelling Club and companion tools | Illustrated club, concise active-round view, shared typography and palette across secondary screens | Original online matching, exact original scoreboards or undocumented secondary screens |
| Navigation | Floating four-icon dock (Spellbook, Duel, Devices, Wizard), with accessible labels and a Home shortcut | Unverified original Android nav behavior on every screen |

All painted backgrounds are original generated art prepared for ReCaster; no publisher artwork, audio, logos, or screenshots are embedded in the APK. Keep artwork and runtime data offline. The visual layer does not change the permanent signing key, package identifier, data stores, BLE transport, scoring, or how optional imports are handled.

The signed-release emulator gate captures Welcome, Spellbook, Profile, Devices, Duel, the Lumos detail and movement study, then records simulated practice and confirms same-signer update retention. Animation scales are disabled for deterministic static captures; that test does not establish motion fidelity or physical hardware behavior.
